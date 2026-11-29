package com.github.jimmy90109.livestatus

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.IBinder
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive

class ElectionTrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trackingJob: Job? = null
    private var expiryJob: Job? = null
    private var activeStartId = 0
    private var ownsSession = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val county = ElectionCounty.entries.firstOrNull { it.name == intent?.getStringExtra(EXTRA_COUNTY) }
        val simulation = intent?.getBooleanExtra(EXTRA_SIMULATION, false) == true
        val source = if (simulation && BuildConfig.DEBUG) ElectionSimulationSourceFactory.create(this) else if (!simulation) ElectionSources.official() else null
        if (intent?.action != ACTION_START || county == null || source == null || !canNotify(this)) {
            if (ownsSession) stop(this) else stopSelfResult(startId)
            return START_NOT_STICKY
        }
        activeStartId = startId
        ownsSession = true
        val previous = trackingJob
        previous?.cancel()
        expiryJob?.cancel()
        val previousState = ElectionTrackingSession.state.value
        val expiresAt = ElectionTrackingExpiry.deadline(
            if (previousState.active || previousState.phase == ElectionTrackingPhase.PAUSED) previousState.expiresAtMillis else 0,
            System.currentTimeMillis(),
        )
        val initial = ElectionTrackingState(county, phase = ElectionTrackingPhase.STARTING, simulation = simulation, expiresAtMillis = expiresAt)
        if (ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()) == 0L) {
            expire()
            return START_NOT_STICKY
        }
        ElectionNotifications.createChannel(this)
        try {
            startForeground(
                ElectionNotifications.TRACKING_NOTIFICATION_ID,
                ElectionNotifications.buildTracking(this, initial),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } catch (_: IllegalStateException) {
            pause(initial)
            return START_NOT_STICKY
        } catch (_: SecurityException) {
            pause(initial)
            return START_NOT_STICKY
        }
        ElectionNotifications.clearPreview(this)
        ElectionTrackingSession.update(this, initial)
        expiryJob = scope.launch {
            delay(ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()))
            if (activeStartId == startId) expire()
        }
        trackingJob = scope.launch(start = CoroutineStart.LAZY) {
            try {
                // Wait for cancellation to finish before starting another county's request.
                previous?.join()
                val timedSource = ElectionResultSource {
                    if (ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()) == 0L) {
                        throw CancellationException("Election tracking window expired")
                    }
                    source.fetch(it)
                }
                ElectionTracker(timedSource, if (simulation) 5_000 else 60_000).run(county, simulation) { update ->
                    val state = update.copy(expiresAtMillis = expiresAt)
                    if (activeStartId == startId && ElectionTrackingSession.state.value.active) {
                        if (ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()) == 0L) {
                            expire()
                        } else if (!canNotify(this@ElectionTrackingService)) {
                            pause(state)
                        } else {
                            ElectionTrackingSession.update(this@ElectionTrackingService, state)
                            if (state.phase == ElectionTrackingPhase.COMPLETED) {
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                ElectionNotifications.postTracking(this@ElectionTrackingService, state)
                                stopSelfResult(startId)
                            } else {
                                if (!ElectionNotifications.postTracking(this@ElectionTrackingService, state)) pause(state)
                            }
                        }
                    }
                }
            } finally {
                if (scope.isActive && activeStartId == startId && ElectionTrackingSession.state.value.active) {
                    if (ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()) == 0L) expire()
                    else pause(ElectionTrackingSession.state.value)
                }
            }
        }
        trackingJob?.start()
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // The system's dataSync budget is shared across service starts. Never restart here.
        expire()
    }

    private fun expire() {
        activeStartId = 0
        trackingJob?.cancel()
        expiryJob?.cancel()
        ElectionTrackingSession.stop(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        ElectionNotifications.clearTracking(this)
        stopSelf()
    }

    private fun pause(state: ElectionTrackingState) {
        activeStartId = 0
        trackingJob?.cancel()
        expiryJob?.cancel()
        val paused = state.copy(phase = ElectionTrackingPhase.PAUSED)
        ElectionTrackingSession.update(this, paused)
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (canNotify(this)) ElectionNotifications.postTracking(this, paused)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        if (ownsSession && ElectionTrackingSession.state.value.active) {
            ElectionTrackingSession.update(this, ElectionTrackingSession.state.value.copy(phase = ElectionTrackingPhase.PAUSED))
            ElectionNotifications.clearTracking(this)
        }
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "com.github.jimmy90109.livestatus.ELECTION_START"
        private const val EXTRA_COUNTY = "county"
        private const val EXTRA_SIMULATION = "simulation"

        internal fun canNotify(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
                context.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()

        /** Call only from an explicit interaction in a visible activity. */
        internal fun start(context: Context, county: ElectionCounty, simulation: Boolean = false): Boolean {
            if (System.currentTimeMillis() >= ElectionTrackingExpiry.CUTOFF_MILLIS) return false
            if (!canNotify(context) || (simulation && !BuildConfig.DEBUG) || (!simulation && ElectionSources.official() == null)) return false
            val intent = Intent(context, ElectionTrackingService::class.java).setAction(ACTION_START)
                .putExtra(EXTRA_COUNTY, county.name).putExtra(EXTRA_SIMULATION, simulation)
            return try {
                context.startForegroundService(intent)
                true
            } catch (_: IllegalStateException) {
                ElectionTrackingSession.update(context, ElectionTrackingState(county, phase = ElectionTrackingPhase.PAUSED, simulation = simulation))
                false
            } catch (_: SecurityException) {
                false
            }
        }

        internal fun stop(context: Context) {
            ElectionTrackingSession.stop(context)
            context.stopService(Intent(context, ElectionTrackingService::class.java))
            ElectionNotifications.clearTracking(context)
        }
    }
}
