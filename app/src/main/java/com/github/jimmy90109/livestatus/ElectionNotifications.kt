package com.github.jimmy90109.livestatus

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.github.jimmy90109.livestatus.ui.home.MainActivity
import java.text.NumberFormat
import java.util.Locale

/** Shared rendering for foreground tracking, paused/final results, and explicit Debug previews. */
internal object ElectionNotifications {
    private const val LEGACY_CHANNEL_ID = "election_results"
    private const val CHANNEL_ID = "election_results_live"
    private const val PREVIEW_NOTIFICATION_ID = 20261128
    internal const val TRACKING_NOTIFICATION_ID = 20261129

    fun showPreview(context: Context, county: ElectionCounty) {
        if (!BuildConfig.DEBUG || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(context)
        val result = ElectionResult(
            county = county,
            candidates = listOf(
                ElectionCandidate(1, context.getString(R.string.election_simulated_candidate_a), 512345),
                ElectionCandidate(2, context.getString(R.string.election_simulated_candidate_b), 498210),
            ),
            reportedStations = 680,
            totalStations = 1000,
            updatedAtMillis = System.currentTimeMillis(),
        )
        manager.notify(PREVIEW_NOTIFICATION_ID, buildPreview(context, result))
    }

    internal fun createChannel(
        context: Context,
        channelId: String = CHANNEL_ID,
        legacyChannelId: String = LEGACY_CHANNEL_ID,
    ): String {
        val manager = context.getSystemService(NotificationManager::class.java)
        val legacy = manager.getNotificationChannel(legacyChannelId)
        // Channel importance cannot be increased in place. Migrate the old app default,
        // but preserve explicit user choices (including disabled/private channels).
        if (legacy != null && (
                legacy.importance == NotificationManager.IMPORTANCE_NONE ||
                    legacy.hasUserSetImportance() || legacy.hasUserSetSound() ||
                    legacy.lockscreenVisibility == Notification.VISIBILITY_PRIVATE ||
                    legacy.lockscreenVisibility == Notification.VISIBILITY_SECRET
                )) return legacyChannelId
        manager.createNotificationChannel(
            NotificationChannel(channelId, context.getString(R.string.election_channel_live_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                // Lock-screen channel overrides belong to the user/system. Public
                // election content is requested on each notification instead.
                setSound(null, null)
                vibrationPattern = legacy?.vibrationPattern
                enableVibration(legacy?.shouldVibrate() ?: false)
                enableLights(legacy?.shouldShowLights() ?: false)
                legacy?.let { lightColor = it.lightColor; setShowBadge(it.canShowBadge()) }
            },
        )
        return channelId
    }

    internal fun chipText(result: ElectionResult?, waitingText: String, tiedText: String): String {
        val leader = result?.leaders?.firstOrNull()
        return when {
            leader == null || leader.votes == 0 -> waitingText
            result.gap == 0 -> tiedText
            else -> ShortCriticalTextFormatter.format(leader.name.trim())
        }
    }

    internal fun buildPreview(context: Context, result: ElectionResult): Notification =
        build(context, ElectionTrackingState(result.county, result, ElectionTrackingPhase.LIVE, simulation = true), preview = true)

    fun buildTracking(context: Context, state: ElectionTrackingState): Notification = build(context, state, preview = false)

    fun postTracking(context: Context, state: ElectionTrackingState): Boolean {
        if (!ElectionTrackingService.canNotify(context)) return false
        return try {
            context.getSystemService(NotificationManager::class.java).notify(TRACKING_NOTIFICATION_ID, buildTracking(context, state))
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun clearTracking(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(TRACKING_NOTIFICATION_ID)
    }

    fun statusText(context: Context, state: ElectionTrackingState): String = context.getString(when (state.phase) {
        ElectionTrackingPhase.IDLE -> R.string.election_tracking_idle
        ElectionTrackingPhase.STARTING -> R.string.election_tracking_starting
        ElectionTrackingPhase.WAITING -> R.string.election_tracking_waiting
        ElectionTrackingPhase.LIVE -> R.string.election_tracking_live
        ElectionTrackingPhase.RETRYING -> R.string.election_tracking_retrying
        ElectionTrackingPhase.COMPLETED -> R.string.election_tracking_completed
        ElectionTrackingPhase.PAUSED -> R.string.election_tracking_paused
    })

    private fun build(context: Context, state: ElectionTrackingState, preview: Boolean): Notification {
        val county = requireNotNull(state.county)
        val result = state.result
        val notificationId = if (preview) PREVIEW_NOTIFICATION_ID else TRACKING_NOTIFICATION_ID
        val countyLabel = context.resources.getStringArray(R.array.election_counties)[county.ordinal]
        val numbers = NumberFormat.getIntegerInstance(Locale.TAIWAN)
        val leaders = result?.leaders.orEmpty()
        val lines = leaders.map {
            context.getString(R.string.election_candidate_line, it.name, numbers.format(it.votes))
        }
        val content = lines.joinToString(" · ").ifEmpty {
            if (preview) context.getString(R.string.election_waiting) else statusText(context, state)
        }
        val details = listOfNotNull(
            result?.gap?.let {
                if (it == 0) context.getString(R.string.election_tied)
                else context.getString(R.string.election_gap, numbers.format(it))
            },
            result?.let { context.getString(R.string.election_station_progress, it.stationProgressPercent) },
            if (!preview && lines.isNotEmpty()) statusText(context, state) else null,
            if (state.isStale(System.currentTimeMillis())) context.getString(R.string.election_tracking_stale) else null,
        ).joinToString(" · ")
        val open = PendingIntent.getActivity(
            context, notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val clear = PendingIntent.getBroadcast(
            context, notificationId,
            if (preview) Intent().setClassName(context.packageName, "com.github.jimmy90109.livestatus.ElectionPreviewStopReceiver")
            else Intent(context, ElectionTrackingActionReceiver::class.java).setAction(ElectionTrackingActionReceiver.ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(context, createChannel(context))
            .setSmallIcon(R.drawable.ic_election_notification)
            .setContentTitle(
                if (state.simulation) context.getString(R.string.election_simulation_title, countyLabel)
                else context.getString(R.string.election_tracking_title, countyLabel),
            )
            .setContentText(content)
            .setSubText(details.takeIf { it.isNotBlank() })
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_STATUS)
            .setOnlyAlertOnce(true)
            .setOngoing(state.active)
            .setWhen(result?.updatedAtMillis ?: System.currentTimeMillis())
            .setVisibility(Notification.VISIBILITY_PUBLIC)
        if (preview) builder.setTimeoutAfter(60_000)
        else if (state.expiresAtMillis > 0) builder.setTimeoutAfter(
            ElectionTrackingExpiry.remaining(state.expiresAtMillis, System.currentTimeMillis()).coerceAtLeast(1),
        )
        if (!preview) builder.setDeleteIntent(clear)
        if (state.active) builder.addAction(Notification.Action.Builder(
            null, context.getString(if (preview) R.string.election_clear_preview else R.string.election_tracking_stop), clear,
        ).build())
        if (Build.VERSION.SDK_INT >= 37 && leaders.isNotEmpty()) {
            builder.setStyle(Notification.MetricStyle().apply {
                leaders.forEach { candidate ->
                    addMetric(Notification.Metric(Notification.Metric.FixedInt(candidate.votes), candidate.name))
                }
                setCriticalMetric(Notification.MetricStyle.METRIC_INDEX_NONE)
            })
        } else {
            // BigTextStyle replaces the collapsed body. Metadata stays solely in
            // subText so SystemUI does not repeat it in the expanded body.
            builder.setStyle(Notification.BigTextStyle().bigText(
                if (lines.isEmpty()) content else lines.joinToString("\n"),
            ))
        }
        if (state.active) {
            builder.setShortCriticalText(chipText(
                result, context.getString(R.string.election_chip_waiting), context.getString(R.string.election_chip_tied),
            ))
            builder.extras.putBoolean("android.requestPromotedOngoing", true)
        }
        return builder.build()
    }

    fun clearPreview(context: Context) {
        if (BuildConfig.DEBUG) context.getSystemService(NotificationManager::class.java).cancel(PREVIEW_NOTIFICATION_ID)
    }
}
