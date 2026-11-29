package com.github.jimmy90109.livestatus.ui.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.github.jimmy90109.livestatus.BuildConfig
import com.github.jimmy90109.livestatus.ElectionCounty
import com.github.jimmy90109.livestatus.ElectionNotifications
import com.github.jimmy90109.livestatus.ElectionTrackingSession
import com.github.jimmy90109.livestatus.ElectionTrackingPhase
import com.github.jimmy90109.livestatus.ElectionTrackingExpiry
import com.github.jimmy90109.livestatus.ElectionTrackingService
import com.github.jimmy90109.livestatus.ElectionSources
import com.github.jimmy90109.livestatus.R
import com.github.jimmy90109.livestatus.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

internal const val ELECTION_CARD_ID = "limited:election_2026"

@Composable
internal fun ElectionCard(notificationPermission: Boolean, nowMillis: () -> Long = System::currentTimeMillis) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("election_preferences", android.content.Context.MODE_PRIVATE)
    }
    var countyId by rememberSaveable { mutableStateOf(preferences.getString("county", null)) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val county = ElectionCounty.entries.firstOrNull { it.name == countyId }
    val labels = stringArrayResource(R.array.election_counties)
    val countyLabel = county?.let { labels[it.ordinal] }
    val tracking by ElectionTrackingSession.state.collectAsState()
    var cutoffReached by remember { mutableStateOf(nowMillis() >= ElectionTrackingExpiry.CUTOFF_MILLIS) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, nowMillis) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && nowMillis() >= ElectionTrackingExpiry.CUTOFF_MILLIS) {
                cutoffReached = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(context) {
        ElectionTrackingSession.restore(context)
        delay(ElectionTrackingExpiry.remaining(ElectionTrackingExpiry.CUTOFF_MILLIS, nowMillis()))
        cutoffReached = true
    }
    LaunchedEffect(cutoffReached) {
        if (cutoffReached) {
            pickerOpen = false
            ElectionTrackingService.stop(context)
            ElectionNotifications.clearPreview(context)
        }
    }
    if (cutoffReached) {
        ElectionEndedCard()
        return
    }
    val sourceReady = ElectionSources.official() != null
    AppCard(
        appName = stringResource(R.string.election_card_name),
        appPackageName = ELECTION_CARD_ID,
        fallbackIconRes = R.drawable.ic_election_notification,
        title = stringResource(R.string.election_card_title),
        description = stringResource(R.string.election_card_description),
        supportedLanguages = emptyList(),
        installed = true,
        usePackageIcon = false,
        enabled = tracking.active,
        interactionEnabled = true,
        enabledSwitchInteractionEnabled = tracking.active || (!cutoffReached && sourceReady && notificationPermission && county != null),
        onEnabledChange = { enabled ->
            if (!enabled) ElectionTrackingService.stop(context)
            else county?.let { ElectionTrackingService.start(context, it) }
        },
        cardColor = colors.texpressContainer,
        labelColor = colors.texpressSecondaryContainer,
        foregroundColor = colors.texpressText,
        actionColor = colors.texpressPrimary,
        actionsCollapsible = false,
        notices = {
            Text(stringResource(when {
                cutoffReached -> R.string.election_tracking_closed
                sourceReady -> R.string.election_source_ready
                else -> R.string.election_source_pending
            }))
            if (tracking.phase != ElectionTrackingPhase.IDLE) {
                val statusText = ElectionNotifications.statusText(context, tracking)
                Text(if (tracking.simulation) stringResource(R.string.election_tracking_simulation, statusText) else statusText)
            }
        },
    ) {
        AppActionDivider(colors.texpressText)
        AppCardActionButton(
            countyLabel?.let { stringResource(R.string.election_selected_county, it) }
                ?: stringResource(R.string.election_select_county),
            colors.texpressPrimary,
            colors.texpressText,
        ) { pickerOpen = true }
        if (BuildConfig.DEBUG) {
            AppCardActionButton(
                stringResource(if (tracking.phase == ElectionTrackingPhase.PAUSED) R.string.election_tracking_simulate_resume else R.string.election_tracking_simulate_start),
                colors.texpressPrimary,
                colors.texpressText,
                supportingText = stringResource(R.string.election_tracking_simulate_description),
                enabled = !cutoffReached && notificationPermission && county != null && !tracking.active,
            ) { county?.let { ElectionTrackingService.start(context, it, simulation = true) } }
            if (tracking.active || tracking.phase == ElectionTrackingPhase.PAUSED) {
                AppCardActionButton(
                    stringResource(R.string.election_tracking_stop),
                    colors.texpressPrimary,
                    colors.texpressText,
                ) { ElectionTrackingService.stop(context) }
            }
            AppCardActionButton(
                stringResource(R.string.election_preview),
                colors.texpressPrimary,
                colors.texpressText,
                supportingText = stringResource(R.string.election_preview_description),
                enabled = notificationPermission && county != null,
            ) { county?.let { ElectionNotifications.showPreview(context, it) } }
            if (!notificationPermission || county == null) {
                Text(stringResource(R.string.election_preview_permission))
            }
            AppCardActionButton(
                stringResource(R.string.election_clear_preview),
                colors.texpressPrimary,
                colors.texpressText,
            ) { ElectionNotifications.clearPreview(context) }
        }
    }
    if (pickerOpen) {
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text(stringResource(R.string.election_county_dialog)) },
            text = {
                LazyColumn {
                    items(ElectionCounty.entries, key = { it.name }) { item ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (countyId != item.name) ElectionTrackingService.stop(context)
                                ElectionNotifications.clearPreview(context)
                                countyId = item.name
                                preferences.edit { putString("county", item.name) }
                                pickerOpen = false
                            },
                        ) { Text(labels[item.ordinal]) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerOpen = false }) {
                    Text(stringResource(R.string.election_close))
                }
            },
        )
    }
}

@Composable
private fun ElectionEndedCard() {
    val colors = LocalAppColors.current
    AppCard(
        appName = stringResource(R.string.election_card_name),
        appPackageName = ELECTION_CARD_ID,
        fallbackIconRes = R.drawable.ic_election_notification,
        title = stringResource(R.string.election_ended_title),
        description = stringResource(R.string.election_tracking_closed),
        supportedLanguages = emptyList(),
        installed = true,
        enabled = false,
        interactionEnabled = false,
        onEnabledChange = {},
        usePackageIcon = false,
        cardColor = colors.commonSurface,
        labelColor = colors.commonContainer,
        foregroundColor = colors.onSurface,
        statusContent = {
            LanguageTag(stringResource(R.string.election_ended_badge), colors.commonContainer, colors.onSurfaceVariant)
        },
        notices = {
            Text(stringResource(R.string.election_ended_result_notice), color = colors.onSurfaceVariant)
        },
    )
}
