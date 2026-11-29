package com.github.jimmy90109.livestatus

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Votes remain in memory. Only county, deadline and interrupted-session metadata persist. */
internal object ElectionTrackingSession {
    private val mutableState = MutableStateFlow(ElectionTrackingState())
    val state = mutableState.asStateFlow()

    private fun preferences(context: Context) = context.getSharedPreferences("election_preferences", Context.MODE_PRIVATE)

    fun restore(context: Context) {
        if (mutableState.value.phase != ElectionTrackingPhase.IDLE) return
        val preferences = preferences(context)
        if (!preferences.getBoolean("tracking_requested", false)) return
        val expiresAt = preferences.getLong("expires_at", 0)
        if (ElectionTrackingExpiry.remaining(expiresAt, System.currentTimeMillis()) == 0L) {
            stop(context)
            ElectionNotifications.clearTracking(context)
            return
        }
        val county = ElectionCounty.entries.firstOrNull { it.name == preferences.getString("county", null) } ?: return
        mutableState.value = ElectionTrackingState(
            county, phase = ElectionTrackingPhase.PAUSED,
            simulation = BuildConfig.DEBUG && preferences.getBoolean("simulation", false),
            expiresAtMillis = expiresAt,
        )
    }

    fun update(context: Context, state: ElectionTrackingState) {
        mutableState.value = state
        preferences(context).edit {
            putBoolean("tracking_requested", state.active || state.phase == ElectionTrackingPhase.PAUSED)
            putBoolean("simulation", state.simulation)
            putLong("expires_at", state.expiresAtMillis)
            state.county?.let { putString("county", it.name) }
        }
    }

    fun stop(context: Context) = update(context, ElectionTrackingState())
}

internal object ElectionSources {
    fun official(): ElectionResultSource? = OfficialElectionSource()
}
