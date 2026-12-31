package com.github.jimmy90109.livestatus.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.github.jimmy90109.livestatus.AppReminderPreferences
import com.github.jimmy90109.livestatus.BuildConfig
import com.github.jimmy90109.livestatus.R
import com.github.jimmy90109.livestatus.ui.theme.LocalAppColors

@Composable
internal fun MainScreen(
    status: StatusSnapshot,
    onOpenNotificationAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenSamsungNowBarGuide: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onDismissBrandWarning: () -> Unit,
    onAppEnabledChange: (AppReminderPreferences.App, Boolean) -> Unit,
    uiState: HomeUiState = rememberHomeUiState(status.requiredSettingsComplete),
    safeDrawingInsets: WindowInsets = WindowInsets.safeDrawing,
    verticalHinge: HomeVerticalHinge? = null,
) {
    val context = LocalContext.current
    var windowOrigin by remember { mutableStateOf<Offset?>(null) }
    var settingsExpanded by rememberSaveable { mutableStateOf(!status.requiredSettingsComplete) }
    var previousSettingsComplete by rememberSaveable {
        mutableStateOf(status.requiredSettingsComplete)
    }
    var showNotificationAccessDisclosure by rememberSaveable { mutableStateOf(false) }
    val backStack = rememberNavBackStack(HomeRoute.Home)

    fun navigateTo(route: HomeRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    fun openLineDiagnostics() {
        context.startActivity(LineCallDiagnosticsActivity.createIntent(context))
    }

    fun openDebug(target: DebugTarget) {
        context.startActivity(NotificationDebugActivity.createIntent(context, target))
    }

    LaunchedEffect(status.requiredSettingsComplete) {
        if (previousSettingsComplete != status.requiredSettingsComplete) {
            settingsExpanded = !status.requiredSettingsComplete
            previousSettingsComplete = status.requiredSettingsComplete
        }
    }

    val safeDrawingPadding = safeDrawingInsets.asPaddingValues()
    val safeTopPadding = safeDrawingPadding.calculateTopPadding()
    val scrollTopPadding = maxOf(safeTopPadding, 20.dp)
    val heroTopPadding = scrollTopPadding
    val scrollBottomPadding = maxOf(safeDrawingPadding.calculateBottomPadding(), 20.dp)
    val appPagerBottomPadding = scrollBottomPadding

    CompositionLocalProvider(LocalHomeUiState provides uiState) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = LocalAppColors.current.background,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { windowOrigin = it.positionInWindow() },
                contentAlignment = Alignment.TopStart,
            ) {
                val horizontalInsets = safeDrawingInsets.only(WindowInsetsSides.Horizontal)
                val horizontalPadding = horizontalInsets.asPaddingValues()
                val layoutDirection = LocalLayoutDirection.current
                val availableWidth = maxWidth -
                    horizontalPadding.calculateLeftPadding(layoutDirection) -
                    horizontalPadding.calculateRightPadding(layoutDirection)
                val twoPane = useTwoPaneHome(availableWidth)
                val density = LocalDensity.current
                // Await the local coordinate origin before measuring restored content across a fold.
                if (twoPane && verticalHinge != null && windowOrigin == null) return@BoxWithConstraints
                val paneSplit = if (twoPane) {
                    windowOrigin?.let { origin ->
                        resolveHomePaneSplit(
                            verticalHinge,
                            origin,
                            with(density) { IntSize(maxWidth.roundToPx(), maxHeight.roundToPx()) },
                            density,
                        )
                    }
                } else {
                    null
                }

                @Composable
                fun WideHomeShell(
                    settingsVisible: Boolean,
                    settingsContent: @Composable () -> Unit,
                ) {
                    HomeBackgroundLayer(progress = 1f) {
                        HomeContentWide(
                            safeDrawingInsets = safeDrawingInsets,
                            paneSplit = paneSplit,
                            status = status,
                            settingsExpanded = settingsExpanded,
                            scrollTopPadding = scrollTopPadding,
                            settingsVisible = settingsVisible,
                            onSelectCategory = {
                                if (backStack.lastOrNull() == HomeRoute.Settings) {
                                    popBack()
                                }
                            },
                            settingsContent = settingsContent,
                            appPagerBottomPadding = appPagerBottomPadding,
                            onOpenSettings = { navigateTo(HomeRoute.Settings) },
                            onToggleSettings = { settingsExpanded = !settingsExpanded },
                            onOpenNotificationAccess = {
                                showNotificationAccessDisclosure = true
                            },
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onOpenSamsungNowBarGuide = onOpenSamsungNowBarGuide,
                            onOpenAppSettings = onOpenAppSettings,
                            onDismissBrandWarning = onDismissBrandWarning,
                            onAppEnabledChange = onAppEnabledChange,
                            onOpenTaiwanPayDebug = { openDebug(DebugTarget.TAIWAN_PAY) },
                            onOpenYouBikeDebug = { openDebug(DebugTarget.YOU_BIKE) },
                            onOpenFoodpandaDebug = { openDebug(DebugTarget.FOODPANDA) },
                            onOpenMcDonaldsDebug = { openDebug(DebugTarget.MCDONALDS) },
                            onOpenTaiwanTaxiDebug = { openDebug(DebugTarget.TAIWAN_TAXI) },
                            onOpenUberDebug = { openDebug(DebugTarget.UBER) },
                            onOpenBoltDebug = { openDebug(DebugTarget.BOLT) },
                            onOpenLineDiagnostics = { openLineDiagnostics() },
                            onOpenLineDebug = { openDebug(DebugTarget.LINE) },
                            onOpenCitymapperDebug = { openDebug(DebugTarget.CITYMAPPER) },
                            onOpenUberEatsDebug = { openDebug(DebugTarget.UBER_EATS) },
                            onOpenYptDebug = { openDebug(DebugTarget.YPT) },
                            onOpenHevyDebug = { openDebug(DebugTarget.HEVY) },
                            onOpenPikminBloomDebug = { openDebug(DebugTarget.PIKMIN_BLOOM) },
                            onOpenStravaDebug = { openDebug(DebugTarget.STRAVA) },
                            onOpenDiscordDebug = { openDebug(DebugTarget.DISCORD) },
                            onOpenTeamsDebug = { openDebug(DebugTarget.TEAMS) },
                            onOpenGoogleRecorderDebug = { openDebug(DebugTarget.GOOGLE_RECORDER) },
                        )
                    }
                }

                val currentWideSettingsHost by rememberUpdatedState<@Composable (@Composable () -> Unit) -> Unit>(
                    { settingsContent ->
                        WideHomeShell(
                            settingsVisible = true,
                            settingsContent = settingsContent,
                        )
                    },
                )
                val sceneStrategy = remember(twoPane) {
                    TwoPaneSettingsSceneStrategy(
                        twoPane = twoPane,
                        host = { settingsContent ->
                            currentWideSettingsHost(settingsContent)
                        },
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(if (twoPane) "home_two_pane" else "home_single_pane"),
                ) {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { popBack() },
                        sceneStrategies = listOf(sceneStrategy),
                        transitionSpec = { HomeNavTransitions.forward() },
                        popTransitionSpec = { HomeNavTransitions.pop() },
                        predictivePopTransitionSpec = { HomeNavTransitions.pop() },
                        entryProvider = entryProvider<NavKey> {
                            entry<HomeRoute.Home>(
                                metadata = TwoPaneSettingsScene.homeMetadata(),
                            ) {
                                if (twoPane) {
                                    WideHomeShell(
                                        settingsVisible = false,
                                        settingsContent = {},
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .windowInsetsPadding(horizontalInsets),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = HOME_SINGLE_PANE_MAX_WIDTH)
                                                .fillMaxSize(),
                                        ) {
                                            HomeContentNarrow(
                                                status = status,
                                                settingsExpanded = settingsExpanded,
                                                scrollTopPadding = heroTopPadding,
                                                appPagerBottomPadding = appPagerBottomPadding,
                                                onOpenSettings = { navigateTo(HomeRoute.Settings) },
                                                onToggleSettings = {
                                                    settingsExpanded = !settingsExpanded
                                                },
                                                onOpenNotificationAccess = {
                                                    showNotificationAccessDisclosure = true
                                                },
                                                onRequestNotificationPermission =
                                                    onRequestNotificationPermission,
                                                onOpenSamsungNowBarGuide = onOpenSamsungNowBarGuide,
                                                onOpenAppSettings = onOpenAppSettings,
                                                onDismissBrandWarning = onDismissBrandWarning,
                                                onAppEnabledChange = onAppEnabledChange,
                                                onOpenTaiwanPayDebug = {
                                                    openDebug(DebugTarget.TAIWAN_PAY)
                                                },
                                                onOpenYouBikeDebug = {
                                                    openDebug(DebugTarget.YOU_BIKE)
                                                },
                                                onOpenFoodpandaDebug = {
                                                    openDebug(DebugTarget.FOODPANDA)
                                                },
                                                onOpenMcDonaldsDebug = {
                                                    openDebug(DebugTarget.MCDONALDS)
                                                },
                                                onOpenTaiwanTaxiDebug = {
                                                    openDebug(DebugTarget.TAIWAN_TAXI)
                                                },
                                                onOpenUberDebug = { openDebug(DebugTarget.UBER) },
                                                onOpenBoltDebug = { openDebug(DebugTarget.BOLT) },
                                                onOpenLineDiagnostics = { openLineDiagnostics() },
                                                onOpenLineDebug = { openDebug(DebugTarget.LINE) },
                                                onOpenCitymapperDebug = {
                                                    openDebug(DebugTarget.CITYMAPPER)
                                                },
                                                onOpenUberEatsDebug = {
                                                    openDebug(DebugTarget.UBER_EATS)
                                                },
                                                onOpenYptDebug = { openDebug(DebugTarget.YPT) },
                                                onOpenHevyDebug = { openDebug(DebugTarget.HEVY) },
                                                onOpenPikminBloomDebug = {
                                                    openDebug(DebugTarget.PIKMIN_BLOOM)
                                                },
                                                onOpenStravaDebug = {
                                                    openDebug(DebugTarget.STRAVA)
                                                },
                                                onOpenDiscordDebug = {
                                                    openDebug(DebugTarget.DISCORD)
                                                },
                                                onOpenTeamsDebug = {
                                                    openDebug(DebugTarget.TEAMS)
                                                },
                                                onOpenGoogleRecorderDebug = {
                                                    openDebug(DebugTarget.GOOGLE_RECORDER)
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            entry<HomeRoute.Settings>(
                                metadata = TwoPaneSettingsScene.settingsMetadata(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (twoPane) {
                                                Modifier
                                            } else {
                                                Modifier.windowInsetsPadding(horizontalInsets)
                                            },
                                        ),
                                ) {
                                    SettingsPage(
                                        status = status,
                                        topPadding = scrollTopPadding,
                                        bottomPadding = scrollBottomPadding,
                                        onBack = { popBack() },
                                        onOpenNotificationAccess = {
                                            showNotificationAccessDisclosure = true
                                        },
                                        onRequestNotificationPermission =
                                            onRequestNotificationPermission,
                                        onOpenSamsungNowBarGuide = onOpenSamsungNowBarGuide,
                                        onOpenAppSettings = onOpenAppSettings,
                                        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                                    )
                                }
                            }
                        },
                    )
                }

                if (!twoPane) StatusBarProtection(safeDrawingInsets)
            }
        }
    }

    if (showNotificationAccessDisclosure) {
        NotificationAccessDisclosureDialog(
            onDismiss = { showNotificationAccessDisclosure = false },
            onContinue = {
                showNotificationAccessDisclosure = false
                onOpenNotificationAccess()
            },
        )
    }
}

@Composable
internal fun StatusBarProtection(safeDrawingInsets: WindowInsets) {
    val color = LocalAppColors.current.background

    Box(Modifier.fillMaxSize()) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(safeDrawingInsets)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to color.copy(alpha = 0.8f),
                            0.35f to color.copy(alpha = 0.72f),
                            0.72f to color.copy(alpha = 0.32f),
                            1f to color.copy(alpha = 0f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
private fun NotificationAccessDisclosureDialog(
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    val disclosureBody = buildString {
        append(stringResource(R.string.notification_access_disclosure_body))
        if (BuildConfig.DEBUG) {
            append("\n\n")
            append(stringResource(R.string.notification_access_disclosure_debug_addendum))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_access_disclosure_title)) },
        text = { Text(disclosureBody) },
        confirmButton = {
            TextButton(
                onClick = rememberHapticAction(HapticEffect.CONFIRM, onContinue),
            ) {
                Text(stringResource(R.string.notification_access_disclosure_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = rememberHapticAction(action = onDismiss)) {
                Text(stringResource(R.string.notification_access_disclosure_dismiss))
            }
        },
    )
}
