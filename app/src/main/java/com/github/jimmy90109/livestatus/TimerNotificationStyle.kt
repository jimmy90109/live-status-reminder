package com.github.jimmy90109.livestatus

import android.app.Notification
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi

enum class TimerState {
    RUNNING,
    PAUSED,
}

enum class TimerLanguage {
    CHINESE,
    ENGLISH,
}

internal data class NotificationPromotionState(
    val requested: Boolean,
    val promoted: Boolean,
) {
    val shouldMirror: Boolean
        get() = !promoted
}

internal object NotificationPromotionPolicy {
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    fun evaluate(
        notificationFlags: Int,
        requested: Boolean,
    ): NotificationPromotionState =
        NotificationPromotionState(
            requested = requested,
            promoted = notificationFlags and Notification.FLAG_PROMOTED_ONGOING != 0,
        )

    fun evaluate(notification: Notification): NotificationPromotionState =
        evaluate(
            notificationFlags = notification.flags,
            requested = notification.extras.getBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, false),
        )
}

internal object TimerNotificationStyle {
    fun apply(
        builder: Notification.Builder,
        timer: LiveStatusTimer,
        criticalText: String,
    ) {
        if (Build.VERSION.SDK_INT >= 37) {
            TimerStyleApi37.apply(builder, timer, criticalText)
            return
        }
        when (timer.state) {
            TimerState.RUNNING -> {
                val endElapsedRealtimeMillis = timer.endElapsedRealtimeMillis ?: return
                val remainingMillis = endElapsedRealtimeMillis - SystemClock.elapsedRealtime()
                builder
                    .setWhen(System.currentTimeMillis() + remainingMillis.coerceAtLeast(0))
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
            }
            TimerState.PAUSED -> builder.setStyle(
                Notification.BigTextStyle().bigText(
                    if (timer.language == TimerLanguage.CHINESE) {
                        "倒數已暫停"
                    } else {
                        "Timer paused"
                    },
                ),
            )
        }
    }
}

internal object TimerMetricPresentation {
    fun usesFixedText(timer: LiveStatusTimer, nowElapsedRealtimeMillis: Long): Boolean =
        when (timer.state) {
            TimerState.PAUSED -> true
            TimerState.RUNNING ->
                requireNotNull(timer.endElapsedRealtimeMillis) - nowElapsedRealtimeMillis <= 60_000L
        }
}

@RequiresApi(37)
private object TimerStyleApi37 {
    fun apply(
        builder: Notification.Builder,
        timer: LiveStatusTimer,
        criticalText: String,
    ) {
        val metricValue = if (
            TimerMetricPresentation.usesFixedText(timer, SystemClock.elapsedRealtime())
        ) {
            Notification.Metric.FixedText(criticalText)
        } else {
            Notification.Metric.TimeDifference.forTimer(
                requireNotNull(timer.endElapsedRealtimeMillis),
                Notification.Metric.TimeDifference.FORMAT_CHRONOMETER,
            )
        }
        val metricLabel = if (timer.language == TimerLanguage.CHINESE) {
            "剩餘時間"
        } else {
            "Time remaining"
        }
        val style = Notification.MetricStyle()
            .addMetric(Notification.Metric(metricValue, metricLabel))
            .setCriticalMetric(0)
        builder.setStyle(style)
    }
}
