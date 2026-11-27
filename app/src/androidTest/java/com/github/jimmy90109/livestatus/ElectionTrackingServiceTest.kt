package com.github.jimmy90109.livestatus

import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.github.jimmy90109.livestatus.ui.home.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

class ElectionTrackingServiceTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val manager get() = context.getSystemService(NotificationManager::class.java)

    @Before fun prepare() {
        instrumentation.uiAutomation.executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS").use {
            java.io.FileInputStream(it.fileDescriptor).readBytes()
        }
        ElectionTrackingService.stop(context)
    }

    @After fun cleanup() { ElectionTrackingService.stop(context) }

    private fun awaitCondition(timeout: Long = 10_000, condition: () -> Boolean) {
        val deadline = android.os.SystemClock.elapsedRealtime() + timeout
        while (!condition()) {
            check(android.os.SystemClock.elapsedRealtime() < deadline) { "Election service condition timed out: ${ElectionTrackingSession.state.value.phase}" }
            Thread.sleep(50)
        }
    }

    @Test fun startsForegroundAndNotificationStopCancelsSession() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.TAIPEI, simulation = true)) }
            awaitCondition { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.LIVE }
            val notification = manager.activeNotifications.single { it.id == ElectionNotifications.TRACKING_NOTIFICATION_ID }.notification
            assertTrue(notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0)
            notification.actions.single().actionIntent.send()
            awaitCondition { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.IDLE && manager.activeNotifications.none { it.id == ElectionNotifications.TRACKING_NOTIFICATION_ID } }
        }
    }

    @Test fun switchingCountyCannotPublishPreviousCountyResults() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.TAIPEI, simulation = true)) }
            awaitCondition { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.LIVE }
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.KAOHSIUNG, simulation = true)) }
            awaitCondition { ElectionTrackingSession.state.value.result?.county == ElectionCounty.KAOHSIUNG }
            assertEquals(ElectionCounty.KAOHSIUNG, ElectionTrackingSession.state.value.county)
        }
    }

    @Test fun completionStopsServiceAndLeavesDismissibleFinalResult() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.TAIPEI, simulation = true)) }
            awaitCondition(40_000) {
                ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.COMPLETED &&
                    manager.activeNotifications.any { it.id == ElectionNotifications.TRACKING_NOTIFICATION_ID && it.notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) == 0 }
            }
            assertTrue(ElectionTrackingSession.state.value.result!!.complete)
        }
    }

    @Test fun officialTrackingCannotStartBeforeSourceIsVerified() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertFalse(ElectionTrackingService.start(it, ElectionCounty.TAIPEI)) }
            assertFalse(ElectionTrackingSession.state.value.active)
        }
    }

    @Test fun restoresInterruptedSessionWithoutPersistingVotesOrAutomaticallyStarting() {
        context.getSharedPreferences("election_preferences", android.content.Context.MODE_PRIVATE).edit()
            .putString("county", ElectionCounty.TAIPEI.name)
            .putBoolean("tracking_requested", true)
            .putBoolean("simulation", true)
            .commit()
        ElectionTrackingSession.restore(context)
        assertEquals(ElectionTrackingPhase.PAUSED, ElectionTrackingSession.state.value.phase)
        assertEquals(ElectionCounty.TAIPEI, ElectionTrackingSession.state.value.county)
        assertEquals(null, ElectionTrackingSession.state.value.result)
        assertFalse(ElectionTrackingSession.state.value.active)
    }

    /** Run with data_sync_fgs_timeout_duration shortened on an isolated emulator. */
    @Test fun systemTimeoutPausesInsteadOfRestarting() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("electionTimeoutTest") == "true")
        val settings = instrumentation.uiAutomation.executeShellCommand("dumpsys activity settings").use {
            java.io.FileInputStream(it.fileDescriptor).bufferedReader().readText()
        }
        val timeout = Regex("data_sync_fgs_timeout_duration=(\\d+)").find(settings)?.groupValues?.get(1)?.toLongOrNull()
        check(timeout != null && timeout in 1..5_000) { "Configure an isolated emulator's actual dataSync budget to 1–5000 ms before this test" }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.TAIPEI, simulation = true)) }
            awaitCondition { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.LIVE }
            instrumentation.uiAutomation.executeShellCommand("input keyevent KEYCODE_HOME").use {
                java.io.FileInputStream(it.fileDescriptor).readBytes()
            }
            awaitCondition(15_000) { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.PAUSED }
            awaitCondition {
                manager.activeNotifications.any { it.id == ElectionNotifications.TRACKING_NOTIFICATION_ID && it.notification.flags and Notification.FLAG_ONGOING_EVENT == 0 }
            }
            assertFalse(ElectionTrackingSession.state.value.active)
            assertTrue(ElectionTrackingSession.state.value.simulation)
        }
        // Relaunch just as a user opening the launcher/paused notification would do.
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertTrue(ElectionTrackingService.start(it, ElectionCounty.TAIPEI, simulation = true)) }
            awaitCondition { ElectionTrackingSession.state.value.phase == ElectionTrackingPhase.LIVE }
        }
    }
}
