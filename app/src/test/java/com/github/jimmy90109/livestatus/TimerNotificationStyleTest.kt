package com.github.jimmy90109.livestatus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerNotificationStyleTest {
    @Test
    fun mirrorsWhenSourceDoesNotRequestOrReceivePromotion() {
        val state = NotificationPromotionPolicy.evaluate(
            notificationFlags = 0,
            requested = false,
        )

        assertEquals(false, state.requested)
        assertEquals(false, state.promoted)
        assertTrue(state.shouldMirror)
    }

    @Test
    fun mirrorsWhenSourceRequestsPromotionButSystemDoesNotPromoteIt() {
        val state = NotificationPromotionPolicy.evaluate(
            notificationFlags = 0,
            requested = true,
        )

        assertTrue(state.requested)
        assertEquals(false, state.promoted)
        assertTrue(state.shouldMirror)
    }

    @Test
    fun skipsMirrorWhenSystemPromotesSourceNotification() {
        val state = NotificationPromotionPolicy.evaluate(
            notificationFlags = android.app.Notification.FLAG_PROMOTED_ONGOING,
            requested = true,
        )

        assertTrue(state.requested)
        assertTrue(state.promoted)
        assertEquals(false, state.shouldMirror)
    }

    @Test
    fun metricUsesChronometerUntilFinalMinuteThenSwitchesToFixedText() {
        val runningTimer = LiveStatusTimer(
            state = TimerState.RUNNING,
            endElapsedRealtimeMillis = 170_000L,
        )
        val pausedTimer = LiveStatusTimer(
            state = TimerState.PAUSED,
            remainingMillis = 120_000L,
        )

        assertEquals(false, TimerMetricPresentation.usesFixedText(runningTimer, 50_000L))
        assertTrue(TimerMetricPresentation.usesFixedText(runningTimer, 110_000L))
        assertTrue(TimerMetricPresentation.usesFixedText(pausedTimer, 50_000L))
    }

}
