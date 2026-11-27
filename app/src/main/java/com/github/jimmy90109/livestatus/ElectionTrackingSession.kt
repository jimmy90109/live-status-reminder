package com.github.jimmy90109.livestatus

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Votes remain in memory. Only the selected county and an interrupted-session marker persist. */
internal object ElectionTrackingSession {
    private val mutableState = MutableStateFlow(ElectionTrackingState())
    val state = mutableState.asStateFlow()

    private fun preferences(context: Context) = context.getSharedPreferences("election_preferences", Context.MODE_PRIVATE)

    fun restore(context: Context) {
        if (mutableState.value.phase != ElectionTrackingPhase.IDLE) return
        val preferences = preferences(context)
        if (!preferences.getBoolean("tracking_requested", false)) return
        val county = ElectionCounty.entries.firstOrNull { it.name == preferences.getString("county", null) } ?: return
        mutableState.value = ElectionTrackingState(
            county, phase = ElectionTrackingPhase.PAUSED,
            simulation = BuildConfig.DEBUG && preferences.getBoolean("simulation", false),
        )
    }

    fun update(context: Context, state: ElectionTrackingState) {
        mutableState.value = state
        preferences(context).edit {
            putBoolean("tracking_requested", state.active || state.phase == ElectionTrackingPhase.PAUSED)
            putBoolean("simulation", state.simulation)
            state.county?.let { putString("county", it.name) }
        }
    }

    fun stop(context: Context) = update(context, ElectionTrackingState())
}

internal object ElectionSources {
    // Replace only after this election's official public endpoint and schema are verified.
    fun official(): ElectionResultSource? = null
}
