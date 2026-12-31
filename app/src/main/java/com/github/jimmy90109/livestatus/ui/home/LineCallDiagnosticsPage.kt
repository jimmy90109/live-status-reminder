package com.github.jimmy90109.livestatus.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.jimmy90109.livestatus.LineCallDiagnosticEntry
import com.github.jimmy90109.livestatus.LineCallDiagnosticsStore
import com.github.jimmy90109.livestatus.R
import com.github.jimmy90109.livestatus.ui.theme.LocalAppColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LineCallDiagnosticsPage(
    topPadding: Dp,
    bottomPadding: Dp,
    onBack: () -> Unit,
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val diagnosticsTitle = stringResource(R.string.line_diagnostics_title)
    val isRecording by LineCallDiagnosticsStore.isRecording.collectAsState()
    val listenerConnected by LineCallDiagnosticsStore.listenerConnected.collectAsState()
    val entries by LineCallDiagnosticsStore.entries.collectAsState()
    var environment by remember(listenerConnected, entries.size) {
        mutableStateOf(LineCallDiagnosticsStore.captureEnvironment(context))
    }
    var expandedEntryId by rememberSaveable { mutableLongStateOf(-1L) }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = HOME_SINGLE_PANE_MAX_WIDTH)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = topPadding, end = 20.dp, bottom = bottomPadding),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = rememberHapticAction(action = onBack)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = colors.onSurface,
                    )
                }
                Column(Modifier.weight(1f)) {
                    AppText(
                        stringResource(R.string.line_diagnostics_title),
                        26,
                        colors.onSurface,
                        true,
                    )
                    Spacer(Modifier.height(3.dp))
                    AppText(
                        stringResource(R.string.line_diagnostics_subtitle),
                        14,
                        colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            CardSurface(background = colors.boltContainer, radius = 28, padding = 18) {
                AppText(
                    stringResource(R.string.line_diagnostics_privacy_title),
                    17,
                    colors.onSurface,
                    true,
                )
                Spacer(Modifier.height(6.dp))
                AppText(
                    stringResource(R.string.line_diagnostics_privacy_body),
                    14,
                    colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        AppText(
                            stringResource(R.string.line_diagnostics_recording_title),
                            16,
                            colors.onSurface,
                            true,
                        )
                        Spacer(Modifier.height(2.dp))
                        AppText(
                            if (isRecording) {
                                stringResource(R.string.line_diagnostics_recording_on)
                            } else {
                                stringResource(R.string.line_diagnostics_recording_off)
                            },
                            13,
                            colors.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = isRecording,
                        onCheckedChange = { checked ->
                            LineCallDiagnosticsStore.setRecording(checked)
                            environment = LineCallDiagnosticsStore.captureEnvironment(context)
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppCardActionButton(
                        stringResource(R.string.line_diagnostics_capture_now),
                        colors.boltPrimary,
                        colors.boltText,
                        onClick = {
                            environment = LineCallDiagnosticsStore.captureEnvironment(context)
                            val captured = LineCallDiagnosticsStore.captureActiveLineSnapshot(context)
                            val message = when {
                                captured < 0 -> resources.getString(R.string.line_diagnostics_listener_disconnected_toast)
                                captured == 0 -> resources.getString(R.string.line_diagnostics_capture_empty_toast)
                                else -> resources.getString(R.string.line_diagnostics_capture_count_toast, captured)
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        },
                    )
                    AppCardActionButton(
                        stringResource(R.string.line_diagnostics_copy_report),
                        colors.boltPrimary,
                        colors.boltText,
                        onClick = {
                            val freshEnv = LineCallDiagnosticsStore.captureEnvironment(context)
                            environment = freshEnv
                            val report = LineCallDiagnosticsStore.formatFullReport(freshEnv, entries)
                            val clip = ClipData.newPlainText(
                                diagnosticsTitle,
                                report,
                            )
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(clip)
                            Toast.makeText(
                                context,
                                R.string.line_diagnostics_report_copied,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            CardSurface(background = colors.commonContainer, radius = 28, padding = 18) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AppText(
                            stringResource(R.string.line_diagnostics_env_title),
                            18,
                            colors.onSurface,
                            true,
                        )
                        Spacer(Modifier.height(3.dp))
                        AppText(
                            "${environment.manufacturer} ${environment.model} · Android ${environment.androidRelease} (SDK ${environment.sdkInt})",
                            13,
                            colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.line_diagnostics_refresh),
                        color = colors.boltText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .hapticClickable(role = Role.Button, effect = HapticEffect.PRESS) {
                                environment = LineCallDiagnosticsStore.captureEnvironment(context)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                EnvironmentStatusLine(
                    label = stringResource(R.string.line_diagnostics_status_listener),
                    ok = environment.notificationAccessEnabled && environment.listenerConnected,
                    detail = if (environment.listenerConnected) {
                        stringResource(R.string.line_diagnostics_connected)
                    } else if (environment.notificationAccessEnabled) {
                        stringResource(R.string.line_diagnostics_authorized_not_connected)
                    } else {
                        stringResource(R.string.line_diagnostics_not_authorized)
                    },
                )
                EnvironmentStatusLine(
                    label = stringResource(R.string.line_diagnostics_status_switch),
                    ok = environment.lineCallShouldMirror,
                    detail = "switch=${environment.lineCallSwitchEnabled}, device=${environment.lineCallDeviceSupported}, hyperIsland=${environment.hyperIslandShouldRender}",
                )
                EnvironmentStatusLine(
                    label = stringResource(R.string.line_diagnostics_status_notify),
                    ok = environment.appNotificationsEnabled,
                    detail = "notify=${environment.appNotificationsEnabled}, promoted=${environment.canPostPromotedNotifications}, channelImp=${environment.lineCallChannelImportance ?: -1}",
                )
                EnvironmentStatusLine(
                    label = stringResource(R.string.line_diagnostics_status_line_app),
                    ok = environment.lineInstalled,
                    detail = if (environment.lineInstalled) {
                        "v${environment.lineVersionName.ifEmpty { "?" }} | ownActive=${environment.ownActiveLineNotificationPresent}"
                    } else {
                        stringResource(R.string.line_diagnostics_not_installed)
                    },
                )
            }

            Spacer(Modifier.height(14.dp))

            CardSurface(background = colors.boltContainer, radius = 28, padding = 18) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AppText(
                            stringResource(R.string.line_diagnostics_events_title),
                            18,
                            colors.onSurface,
                            true,
                        )
                        Spacer(Modifier.height(4.dp))
                        AppText(
                            if (entries.isEmpty()) {
                                stringResource(R.string.line_diagnostics_events_empty)
                            } else {
                                stringResource(R.string.line_diagnostics_events_count, entries.size)
                            },
                            13,
                            colors.onSurfaceVariant,
                        )
                    }
                    if (entries.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.line_diagnostics_clear),
                            color = colors.boltText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .hapticClickable(role = Role.Button, effect = HapticEffect.CONFIRM) {
                                    expandedEntryId = -1L
                                    LineCallDiagnosticsStore.clear()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
                if (entries.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    entries.forEachIndexed { index, entry ->
                        LineDiagnosticEntryRow(
                            entry = entry,
                            index = index,
                            actionColor = colors.boltText,
                            expanded = expandedEntryId == entry.id ||
                                (expandedEntryId == -1L && index == 0),
                            onToggle = {
                                expandedEntryId = if (
                                    expandedEntryId == entry.id ||
                                    (expandedEntryId == -1L && index == 0)
                                ) {
                                    -2L
                                } else {
                                    entry.id
                                }
                            },
                        )
                        if (index != entries.lastIndex) Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvironmentStatusLine(
    label: String,
    ok: Boolean,
    detail: String,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = "${if (ok) "●" else "○"} $label",
            color = colors.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = detail,
            color = colors.onSurfaceVariant,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun LineDiagnosticEntryRow(
    entry: LineCallDiagnosticEntry,
    index: Int,
    actionColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val diagnosticsTitle = stringResource(R.string.line_diagnostics_title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.commonSurface, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .hapticClickable(
                role = Role.Button,
                effect = toggleHapticEffect(!expanded),
                onClick = onToggle,
            )
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${entry.capturedAt}  ${entry.lifecycle}${if (entry.isCallCandidate) " · CALL?" else ""}",
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = entry.summary,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            IconButton(
                onClick = rememberHapticAction {
                    val clip = ClipData.newPlainText(
                        diagnosticsTitle,
                        entry.toReportBlock(index),
                    )
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(clip)
                    Toast.makeText(
                        context,
                        R.string.line_diagnostics_single_copied,
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.line_diagnostics_copy_single),
                    tint = actionColor,
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            SelectionContainer {
                Text(
                    text = entry.toReportBlock(index),
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }
}
