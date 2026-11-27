package com.github.jimmy90109.livestatus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ElectionPreviewStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ElectionNotifications.clearPreview(context)
    }
}
