package com.github.jimmy90109.livestatus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectionNotificationsTest {
    @Test fun trackingStatusIsNotRepeatedInTitleSubtitleAndExpandedBody() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (phase in listOf(ElectionTrackingPhase.STARTING, ElectionTrackingPhase.WAITING,
            ElectionTrackingPhase.RETRYING, ElectionTrackingPhase.PAUSED)) {
            val state = ElectionTrackingState(ElectionCounty.TAIPEI, phase = phase)
            val notification = ElectionNotifications.buildTracking(context, state)
            val status = ElectionNotifications.statusText(context, state)
            assertEquals("臺北市長開票", notification.extras.getCharSequence(Notification.EXTRA_TITLE))
            assertEquals(status, notification.extras.getCharSequence(Notification.EXTRA_TEXT))
            assertEquals(null, notification.extras.getCharSequence(Notification.EXTRA_SUB_TEXT))
            // Android displays bigText instead of text when expanded, not alongside it.
            assertEquals(status, notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
        }
    }

    @Test fun previewIsLabeledAndOnlyDisplaysCurrentTopTwo() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val result = ElectionResult(
            ElectionCounty.TAIPEI,
            listOf(ElectionCandidate(1, "甲", 100), ElectionCandidate(2, "乙", 90), ElectionCandidate(3, "丙", 110)),
            68, 100, 1L,
        )
        val notification = ElectionNotifications.buildPreview(context, result)
        assertTrue(notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString().startsWith("模擬資料"))
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertTrue(text.indexOf("丙") < text.indexOf("甲"))
        assertFalse(text.contains("乙"))
        assertEquals("丙", notification.shortCriticalText)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertTrue(notification.hasPromotableCharacteristics())
        assertEquals(60_000L, notification.timeoutAfter)
        assertEquals(1, notification.actions.size)
        val style = notification.extras.getString(Notification.EXTRA_TEMPLATE)
        assertEquals(
            if (Build.VERSION.SDK_INT >= 37) "android.app.Notification\$MetricStyle" else "android.app.Notification\$BigTextStyle",
            style,
        )
    }

    @Test fun waitingDataDoesNotBuildAnEmptyMetricStyle() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val result = ElectionResult(ElectionCounty.TAIPEI, emptyList(), 0, 100, 1L)
        val notification = ElectionNotifications.buildPreview(context, result)
        assertEquals(context.getString(R.string.election_waiting), notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals("android.app.Notification\$BigTextStyle", notification.extras.getString(Notification.EXTRA_TEMPLATE))
    }

    @Test fun migratesOldDefaultToNormalImportanceWithoutSound() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = context.getSystemService(NotificationManager::class.java)
        val legacyId = "election_test_legacy_low"
        val newId = "election_test_live_normal"
        try {
            manager.createNotificationChannel(NotificationChannel(legacyId, "Migration fixture", NotificationManager.IMPORTANCE_LOW))
            assertEquals(newId, ElectionNotifications.createChannel(context, newId, legacyId))
            val channel = manager.getNotificationChannel(newId)
            assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
            assertEquals(null, channel.sound)
            assertFalse(channel.shouldVibrate())
        } finally {
            manager.deleteNotificationChannel(legacyId)
            manager.deleteNotificationChannel(newId)
        }
    }

    @Test fun preservesBlockedLegacyChannelRatherThanCreatingEnabledReplacement() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = context.getSystemService(NotificationManager::class.java)
        val legacyId = "election_test_legacy_blocked"
        val newId = "election_test_live_blocked"
        try {
            manager.createNotificationChannel(NotificationChannel(legacyId, "User choice fixture", NotificationManager.IMPORTANCE_NONE))
            assertEquals(legacyId, ElectionNotifications.createChannel(context, newId, legacyId))
            assertEquals(null, manager.getNotificationChannel(newId))
            assertEquals(NotificationManager.IMPORTANCE_NONE, manager.getNotificationChannel(legacyId).importance)
        } finally {
            manager.deleteNotificationChannel(legacyId)
            manager.deleteNotificationChannel(newId)
        }
    }

    /** Opt in only on an isolated emulator: temporarily changes lock-screen settings. */
    @Test fun lockscreenShowsElectionWhenSilentNotificationsAreHidden() {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("electionLockscreenTest") == "true")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val automation = instrumentation.uiAutomation
        fun shell(command: String): String = automation.executeShellCommand(command).use {
            java.io.FileInputStream(it.fileDescriptor).bufferedReader().readText().trim()
        }
        fun restoreSetting(key: String, value: Int?) {
            shell(if (value == null) "settings delete secure $key" else "settings put secure $key $value")
        }
        val originalSilent = shell("settings get secure lock_screen_show_silent_notifications").toIntOrNull()
        val originalShow = shell("settings get secure lock_screen_show_notifications").toIntOrNull()
        val originalDisabled = shell("locksettings get-disabled")
        val originalFlags = automation.serviceInfo.flags
        check(originalDisabled == "true" || originalDisabled == "false")
        fun hasTitle(node: android.view.accessibility.AccessibilityNodeInfo?): Boolean {
            if (node == null) return false
            if (node.isVisibleToUser && (node.text?.contains("模擬資料") == true || node.contentDescription?.contains("模擬資料") == true)) return true
            return (0 until node.childCount).any { hasTitle(node.getChild(it)) }
        }
        try {
            automation.serviceInfo = automation.serviceInfo.apply {
                flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            }
            shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
            shell("settings put secure lock_screen_show_silent_notifications 0")
            shell("settings put secure lock_screen_show_notifications 1")
            shell("locksettings set-disabled false")
            ElectionNotifications.showPreview(context, ElectionCounty.TAIPEI)
            shell("input keyevent KEYCODE_SLEEP")
            shell("input keyevent KEYCODE_WAKEUP")
            val keyguard = context.getSystemService(android.app.KeyguardManager::class.java)
            val deadline = android.os.SystemClock.elapsedRealtime() + 10_000
            var visible = false
            while (android.os.SystemClock.elapsedRealtime() < deadline && !visible) {
                visible = keyguard.isKeyguardLocked && automation.windows.any { window ->
                    val root = window.root
                    root?.packageName?.toString() == "com.android.systemui" && hasTitle(root)
                }
                if (!visible) Thread.sleep(100)
            }
            val output = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
                ?.let { java.io.File(it) } ?: java.io.File(context.externalMediaDirs.first(), "additional_test_output")
            output.mkdirs()
            automation.takeScreenshot()?.let { bitmap ->
                java.io.File(output, "election-lockscreen.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
            assertTrue("Public election notification should be visible with silent notifications hidden (keyguard=${keyguard.isKeyguardLocked}, windows=${automation.windows.size})", visible)
        } finally {
            ElectionNotifications.clearPreview(context)
            shell("input keyevent KEYCODE_WAKEUP")
            shell("wm dismiss-keyguard")
            shell("locksettings set-disabled $originalDisabled")
            restoreSetting("lock_screen_show_silent_notifications", originalSilent)
            restoreSetting("lock_screen_show_notifications", originalShow)
            automation.serviceInfo = automation.serviceInfo.apply { flags = originalFlags }
        }
    }

}
