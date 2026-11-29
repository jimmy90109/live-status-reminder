package com.github.jimmy90109.livestatus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ElectionTrackingActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP) ElectionTrackingService.stop(context)
    }

    companion object {
        internal const val ACTION_STOP = "com.github.jimmy90109.livestatus.ELECTION_STOP"
    }
}
