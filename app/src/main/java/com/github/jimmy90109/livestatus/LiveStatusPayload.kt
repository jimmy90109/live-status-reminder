package com.github.jimmy90109.livestatus

import android.app.PendingIntent
import androidx.annotation.DrawableRes

data class LiveStatusPayload(
    val id: Int,
    val appName: String,
    @param:DrawableRes val smallIconRes: Int,
    @param:DrawableRes val leftIconRes: Int,
    val criticalText: String,
    val title: String,
    val contentText: String,
    val progress: Int? = null,
    val timer: LiveStatusTimer? = null,
    val contentIntent: PendingIntent? = null,
    val countUpStartedAtEpochMillis: Long? = null,
)

data class LiveStatusTimer(
    val state: TimerState,
    val endElapsedRealtimeMillis: Long? = null,
    val remainingMillis: Long? = null,
    val language: TimerLanguage = TimerLanguage.ENGLISH,
) {
    init {
        require(
            (state == TimerState.RUNNING && endElapsedRealtimeMillis != null && remainingMillis == null) ||
                (state == TimerState.PAUSED && remainingMillis != null && endElapsedRealtimeMillis == null),
        ) { "Running timers need an end time; paused timers need a remaining duration." }
    }
}
