package com.github.jimmy90109.livestatus

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectionTrackerTest {
    private fun result(time: Long = 1, county: ElectionCounty = ElectionCounty.TAIPEI, complete: Boolean = false) = ElectionResult(
        county, listOf(ElectionCandidate(1, "甲", 1_152_555)), if (complete) 10 else 5, 10, time, complete,
    )

    private suspend fun replay(vararg script: Any): Pair<List<ElectionTrackingState>, List<Long>> {
        val steps = ArrayDeque(script.toList())
        val states = mutableListOf<ElectionTrackingState>()
        val waits = mutableListOf<Long>()
        withTimeout(5_000) { ElectionTracker(
            ElectionResultSource {
                when (val next = steps.removeFirst()) {
                    is Exception -> throw next
                    else -> next as ElectionResult
                }
            },
            sleep = { waits += it },
        ).run(ElectionCounty.TAIPEI, onUpdate = { states += it }) }
        assertTrue(steps.isEmpty())
        return states to waits
    }

    @Test fun retriesPreserveLastGoodDataAndCapBackoff() = runBlocking {
        val first = result()
        val (states, waits) = replay(first, IOException(), IOException(), IOException(), IOException(), result(2, complete = true))
        assertEquals(listOf(60_000L, 60_000L, 120_000L, 240_000L, 300_000L), waits)
        val retrying = states.filter { it.phase == ElectionTrackingPhase.RETRYING }
        assertEquals(4, retrying.size)
        assertTrue(retrying.all { it.result == first })
        assertEquals(ElectionTrackingPhase.COMPLETED, states.last().phase)
        assertFalse(states.last().active)
    }

    @Test fun successResetsBackoffAndFailureBeforeAnyResultDoesNotInventVotes() = runBlocking {
        val (states, waits) = replay(IOException(), result(), IOException(), result(2, complete = true))
        assertNull(states.first { it.phase == ElectionTrackingPhase.RETRYING }.result)
        assertEquals(listOf(60_000L, 60_000L, 60_000L), waits)
    }

    @Test fun rejectsAnotherCountyAndOlderSnapshotWithoutLosingLastResult() = runBlocking {
        val first = result(10)
        val (states, _) = replay(first, result(11, ElectionCounty.KAOHSIUNG), result(9), result(12, complete = true))
        assertTrue(states.filter { it.phase == ElectionTrackingPhase.RETRYING }.all { it.result == first })
        assertEquals(12L, states.last().result!!.updatedAtMillis)
    }

    @Test fun onlyExplicitCompletionStopsPolling() = runBlocking {
        val (states, waits) = replay(result().copy(reportedStations = 10), result(2, complete = true))
        assertTrue(states[1].active)
        assertEquals(listOf(60_000L), waits)
        assertEquals(ElectionTrackingPhase.COMPLETED, states.last().phase)
    }

    @Test fun unpublishedDataWaitsWithoutInventingVotesAndRecovers() = runBlocking {
        val (states, waits) = replay(ElectionNotPublishedException(), result(2, complete = true))
        val waiting = states.single { it.phase == ElectionTrackingPhase.WAITING }
        assertTrue(waiting.active)
        assertNull(waiting.result)
        assertEquals(listOf(60_000L), waits)
        assertEquals(ElectionTrackingPhase.COMPLETED, states.last().phase)
    }

    @Test fun preCountRegressionPreservesExistingVotesAsRetry() = runBlocking {
        val (states, _) = replay(result(), ElectionNotPublishedException(), result(2, complete = true))
        assertFalse(states.any { it.phase == ElectionTrackingPhase.WAITING })
        assertEquals(1_152_555, states.single { it.phase == ElectionTrackingPhase.RETRYING }.result!!.leaders.single().votes)
    }

    @Test fun publishedZeroStationSnapshotWaitsWithoutShowingRankings() = runBlocking {
        val zero = result().copy(candidates = listOf(ElectionCandidate(1, "甲", 0)), reportedStations = 0)
        val (states, waits) = replay(zero, result(2, complete = true))
        val waiting = states.single { it.phase == ElectionTrackingPhase.WAITING }
        assertEquals(zero, waiting.result)
        assertTrue(waiting.active)
        assertTrue(waiting.result!!.leaders.isEmpty())
        assertEquals(listOf(60_000L), waits)
    }

    @Test fun cancellationDuringFetchDoesNotRetryOrPublishLateResults() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val states = mutableListOf<ElectionTrackingState>()
        val job = launch {
            ElectionTracker(ElectionResultSource { started.complete(Unit); awaitCancellation() })
                .run(ElectionCounty.TAIPEI, onUpdate = { states += it })
        }
        withTimeout(5_000) { started.await() }
        job.cancelAndJoin()
        assertEquals(listOf(ElectionTrackingPhase.STARTING), states.map { it.phase })
    }

    @Test fun cancellationDuringWaitPreventsAnotherFetch() = runBlocking {
        var fetches = 0
        val waiting = CompletableDeferred<Unit>()
        val job = launch {
            ElectionTracker(ElectionResultSource { fetches++; result() }, sleep = { waiting.complete(Unit); awaitCancellation() })
                .run(ElectionCounty.TAIPEI, onUpdate = {})
        }
        withTimeout(5_000) { waiting.await() }
        job.cancelAndJoin()
        assertEquals(1, fetches)
    }

    @Test fun requestTimeoutBecomesRetryButExternalCancellationStillPropagates() = runBlocking {
        val states = mutableListOf<ElectionTrackingState>()
        try {
            ElectionTracker(
                ElectionResultSource { awaitCancellation() },
                sleep = { throw CancellationException("Stop test after first timeout") },
                requestTimeoutMillis = 20,
            ).run(ElectionCounty.TAIPEI, onUpdate = { states += it })
        } catch (_: CancellationException) { }
        assertEquals(listOf(ElectionTrackingPhase.STARTING, ElectionTrackingPhase.RETRYING), states.map { it.phase })
    }

    @Test fun staleStateUsesSourceTimestampAndKeepsExactVotes() {
        val state = ElectionTrackingState(ElectionCounty.TAIPEI, result(1), ElectionTrackingPhase.RETRYING)
        assertFalse(state.isStale(180_001))
        assertTrue(state.isStale(180_002))
        assertEquals(1_152_555, state.result!!.leaders.single().votes)
    }
}
