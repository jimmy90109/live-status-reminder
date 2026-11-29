package com.github.jimmy90109.livestatus

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeoutOrNull

internal enum class ElectionTrackingPhase { IDLE, STARTING, WAITING, LIVE, RETRYING, COMPLETED, PAUSED }

internal data class ElectionTrackingState(
    val county: ElectionCounty? = null,
    val result: ElectionResult? = null,
    val phase: ElectionTrackingPhase = ElectionTrackingPhase.IDLE,
    val simulation: Boolean = false,
    val expiresAtMillis: Long = 0,
) {
    val active: Boolean
        get() = phase in setOf(ElectionTrackingPhase.STARTING, ElectionTrackingPhase.WAITING, ElectionTrackingPhase.LIVE, ElectionTrackingPhase.RETRYING)

    fun isStale(nowMillis: Long): Boolean = result?.let { nowMillis - it.updatedAtMillis > 180_000 } ?: false
}

/** Sources must cooperate with cancellation, including closing any active HTTP request. */
internal class ElectionTracker(
    private val source: ElectionResultSource,
    private val intervalMillis: Long = 60_000,
    private val sleep: suspend (Long) -> Unit = { delay(it) },
    private val requestTimeoutMillis: Long = 15_000,
) {
    init {
        require(intervalMillis in 1..60_000)
        require(requestTimeoutMillis > 0)
    }

    suspend fun run(
        county: ElectionCounty,
        simulation: Boolean = false,
        onUpdate: (ElectionTrackingState) -> Unit,
    ) {
        var last: ElectionResult? = null
        var failures = 0
        onUpdate(ElectionTrackingState(county, phase = ElectionTrackingPhase.STARTING, simulation = simulation))
        while (true) {
            currentCoroutineContext().ensureActive()
            val result = try {
                val fetched = withTimeoutOrNull(requestTimeoutMillis) {
                    withContext(Dispatchers.IO) { source.fetch(county) }
                } ?: error("Election request timed out")
                require(fetched.county == county)
                require(last == null || fetched.updatedAtMillis >= last.updatedAtMillis)
                fetched
            } catch (_: ElectionNotPublishedException) {
                // Only a verified pre-count page can produce WAITING. A missing
                // result during counting is an error, never an invented zero.
                if (last == null) {
                    failures = 0
                    onUpdate(ElectionTrackingState(county, phase = ElectionTrackingPhase.WAITING, simulation = simulation))
                    sleep(intervalMillis)
                    continue
                }
                failures = (failures + 1).coerceAtMost(4)
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failures = (failures + 1).coerceAtMost(4)
                null
            }
            currentCoroutineContext().ensureActive()
            if (result == null) {
                onUpdate(ElectionTrackingState(county, last, ElectionTrackingPhase.RETRYING, simulation))
                sleep((intervalMillis * (1L shl (failures - 1))).coerceAtMost(300_000))
            } else {
                failures = 0
                last = result
                onUpdate(ElectionTrackingState(
                    county, result,
                    when {
                        result.complete -> ElectionTrackingPhase.COMPLETED
                        result.reportedStations == 0 -> ElectionTrackingPhase.WAITING
                        else -> ElectionTrackingPhase.LIVE
                    },
                    simulation,
                ))
                if (result.complete) return
                sleep(intervalMillis)
            }
        }
    }
}
