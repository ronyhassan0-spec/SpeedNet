package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.export.CsvExporter
import com.example.data.prefs.DataLimitDisconnectAction
import com.example.domain.DataLimitStage
import com.example.service.DataLimitNotifier
import com.example.service.SpeedMonitorService
import com.example.ui.components.DataLimitTopAlertBanner
import com.example.ui.screens.MeterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalNetPulseColors
import com.example.ui.theme.NetPulseTheme
import com.example.ui.viewmodel.SpeedMeterViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.util.DisconnectExecutionResult
import com.example.util.NetworkControlHelper
import kotlinx.coroutines.launch

private enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    METER(R.string.nav_meter, Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_meter_tab"),
    STATS(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats_tab"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings_tab")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as NetPulseApp
        val factory = SpeedMeterViewModel.Factory(
            engine = app.container.speedMonitorEngine,
            preferencesRepository = app.container.preferencesRepository,
            trafficRepository = app.container.trafficRepository
        )

        setContent {
            val vm: SpeedMeterViewModel = viewModel(factory = factory)
            val preferences by vm.preferences.collectAsStateWithLifecycle()

            // Keep status/nav bar icon luminance matched to instrument theme
            DisposableEffect(preferences.darkInstrumentTheme) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !preferences.darkInstrumentTheme
                controller.isAppearanceLightNavigationBars = !preferences.darkInstrumentTheme
                onDispose {}
            }

            NetPulseTheme(
                darkTheme = preferences.darkInstrumentTheme,
                indicatorPreset = preferences.indicatorColor
            ) {
                NetPulseRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun NetPulseRoot(viewModel: SpeedMeterViewModel) {
    val context = LocalContext.current
    val customColors = LocalNetPulseColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val liveHistory by viewModel.liveHistory.collectAsStateWithLifecycle()
    val chartPoints by viewModel.chartPoints.collectAsStateWithLifecycle()
    val usageBuckets by viewModel.usageBuckets.collectAsStateWithLifecycle()
    val recentLogs by viewModel.recentLogs.collectAsStateWithLifecycle()
    val statsSummary by viewModel.statsSummary.collectAsStateWithLifecycle()
    val savedLogCount by viewModel.savedLogCount.collectAsStateWithLifecycle()
    val rangeLogCount by viewModel.rangeLogCount.collectAsStateWithLifecycle()
    val selectedRange by viewModel.selectedRange.collectAsStateWithLifecycle()
    val selectedChartMode by viewModel.selectedChartMode.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeries.collectAsStateWithLifecycle()
    val dataLimitStatus by viewModel.dataLimitStatus.collectAsStateWithLifecycle()
    val dismissedAlertStage by viewModel.dismissedAlertStage.collectAsStateWithLifecycle()
    val previewAlertStatus by viewModel.previewAlertStatus.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppDestination.METER) }
    var initializedAutoStart by rememberSaveable { mutableStateOf(false) }
    var pendingExportScope by remember { mutableStateOf(com.example.ui.viewmodel.CsvExportScope.ALL_LOGS) }
    var lastForegroundAlertStage by remember { mutableStateOf(DataLimitStage.SAFE) }

    val permissionDeniedMsg = stringResource(R.string.settings_notification_denied)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setQuickPanelEnabled(true)
            SpeedMonitorService.start(context)
        } else {
            viewModel.setQuickPanelEnabled(false)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(permissionDeniedMsg)
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(context, uri, pendingExportScope)
        }
    }

    fun requestQuickPanelChange(enable: Boolean) {
        if (!enable) {
            viewModel.setQuickPanelEnabled(false)
            SpeedMonitorService.stop(context)
            return
        }
        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

        if (needsRuntimePermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setQuickPanelEnabled(true)
            SpeedMonitorService.start(context)
        }
    }

    // Start live monitoring automatically when preferences indicate auto-start
    LaunchedEffect(preferences.autoStartOnLaunch, preferences.quickPanelEnabled) {
        if (!initializedAutoStart) {
            initializedAutoStart = true
            viewModel.startIfAutoEnabled(preferences.autoStartOnLaunch)
        }
        if (preferences.quickPanelEnabled) {
            val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                SpeedMonitorService.start(context)
            }
        }
    }

    // Evaluate foreground data limit alerts so users get instant top heads-up popups
    LaunchedEffect(dataLimitStatus.stage, preferences.dataLimitEnabled, preferences.dataLimitPopupEnabled) {
        if (!preferences.dataLimitEnabled || dataLimitStatus.stage == DataLimitStage.SAFE) {
            lastForegroundAlertStage = DataLimitStage.SAFE
            return@LaunchedEffect
        }
        val escalated = (dataLimitStatus.stage == DataLimitStage.APPROACHING && lastForegroundAlertStage == DataLimitStage.SAFE) ||
            (dataLimitStatus.stage == DataLimitStage.REACHED && lastForegroundAlertStage != DataLimitStage.REACHED)
        if (escalated) {
            lastForegroundAlertStage = dataLimitStatus.stage
            if (preferences.dataLimitPopupEnabled) {
                val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    DataLimitNotifier.showLimitNotification(
                        context = context,
                        status = dataLimitStatus,
                        disconnectAction = preferences.dataLimitDisconnectAction
                    )
                }
            }
            if (dataLimitStatus.stage == DataLimitStage.REACHED &&
                preferences.dataLimitAutoOpenPanel &&
                preferences.dataLimitDisconnectAction != DataLimitDisconnectAction.ALERT_ONLY
            ) {
                val result = NetworkControlHelper.executeDisconnectAction(
                    context,
                    preferences.dataLimitDisconnectAction
                )
                if (result is DisconnectExecutionResult.WifiTurnedOffDirectly) {
                    snackbarHostState.showSnackbar("Data limit reached — Wi-Fi turned off.")
                }
            }
        }
    }

    // Collect one-shot UI events (CSV messages, share intent, and test alert popups)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.ShareCsv -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share SpeedNet CSV"))
                }
                is UiEvent.DataLimitAlert -> {
                    val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        DataLimitNotifier.showLimitNotification(
                            context = context,
                            status = event.status,
                            disconnectAction = event.action,
                            isTestPreview = event.isPreview
                        )
                    } else if (event.isPreview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }

    // Handle system Back button from secondary tabs cleanly
    BackHandler(enabled = currentTab != AppDestination.METER) {
        currentTab = AppDestination.METER
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = customColors.indicator,
                                    selectedTextColor = customColors.indicator,
                                    indicatorColor = customColors.indicatorSoft,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppDestination.METER -> MeterScreen(
                            snapshot = snapshot,
                            liveHistory = liveHistory,
                            preferences = preferences,
                            onSetViewMode = viewModel::setViewMode,
                            onTogglePause = viewModel::togglePause,
                            onResetSession = viewModel::resetSession,
                            onSetQuickPanelEnabled = ::requestQuickPanelChange,
                            onOpenStats = { currentTab = AppDestination.STATS },
                            dataLimitStatus = dataLimitStatus,
                            onOpenLimitSettings = { currentTab = AppDestination.SETTINGS }
                        )

                        AppDestination.STATS -> StatsScreen(
                            chartPoints = chartPoints,
                            usageBuckets = usageBuckets,
                            recentLogs = recentLogs,
                            summary = statsSummary,
                            savedLogCount = savedLogCount,
                            rangeLogCount = rangeLogCount,
                            selectedRange = selectedRange,
                            selectedChartMode = selectedChartMode,
                            selectedSeries = selectedSeries,
                            onSelectRange = viewModel::selectRange,
                            onSelectChartMode = viewModel::selectChartMode,
                            onSelectSeries = viewModel::selectSeries,
                            onExportCsv = { scope ->
                                pendingExportScope = scope
                                createCsvLauncher.launch(CsvExporter.suggestedFileName())
                            },
                            onShareCsv = {
                                viewModel.prepareShareCsv(context)
                            },
                            onClearLogs = viewModel::clearAllLogs
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            currentSpeedBps = snapshot.combinedBps,
                            savedLogCount = savedLogCount,
                            onToggleQuickPanel = ::requestQuickPanelChange,
                            onToggleLockScreen = viewModel::setShowOnLockScreen,
                            onToggleAutoStart = viewModel::setAutoStartOnLaunch,
                            onSetViewMode = viewModel::setViewMode,
                            onToggleDarkTheme = viewModel::setDarkInstrumentTheme,
                            onSelectIndicatorColor = viewModel::setIndicatorColor,
                            onSelectRefreshInterval = viewModel::setRefreshInterval,
                            onToggleHideWifi = viewModel::setHideWifi,
                            onToggleHideMobile = viewModel::setHideMobile,
                            onToggleHideEthernet = viewModel::setHideEthernet,
                            onToggleHideVpn = viewModel::setHideVpn,
                            onSelectRetention = viewModel::setLogRetention,
                            onExportCsv = {
                                pendingExportScope = com.example.ui.viewmodel.CsvExportScope.ALL_LOGS
                                createCsvLauncher.launch(CsvExporter.suggestedFileName())
                            },
                            onClearLogs = viewModel::clearAllLogs,
                            dataLimitStatus = dataLimitStatus,
                            onToggleDataLimit = viewModel::setDataLimitEnabled,
                            onSelectDataLimitBytes = viewModel::setDataLimitBytes,
                            onToggleSpeedAware = viewModel::setDataLimitSpeedAware,
                            onSelectLeadSeconds = viewModel::setDataLimitLeadSeconds,
                            onToggleLimitPopup = viewModel::setDataLimitPopupEnabled,
                            onSelectDisconnectAction = viewModel::setDataLimitDisconnectAction,
                            onToggleAutoOpenPanel = viewModel::setDataLimitAutoOpenPanel,
                            onTestLimitAlert = viewModel::triggerTestLimitAlert,
                            onResetDataUsage = viewModel::resetSession
                        )
                    }

                    // Top heads-up in-app alert banner (shown for real alerts and preview test)
                    val activeBannerStatus = previewAlertStatus ?: dataLimitStatus.takeIf {
                        preferences.dataLimitEnabled &&
                            (it.stage == DataLimitStage.APPROACHING || it.stage == DataLimitStage.REACHED) &&
                            dismissedAlertStage != it.stage
                    }
                    DataLimitTopAlertBanner(
                        status = activeBannerStatus,
                        isPreview = previewAlertStatus != null,
                        disconnectAction = preferences.dataLimitDisconnectAction,
                        onDisconnectClick = {
                            val result = NetworkControlHelper.executeDisconnectAction(
                                context,
                                preferences.dataLimitDisconnectAction
                            )
                            val msg = when (result) {
                                is DisconnectExecutionResult.WifiTurnedOffDirectly -> "Wi-Fi turned off."
                                is DisconnectExecutionResult.OpenedSystemPanel -> "Opened ${result.label} to disconnect."
                                is DisconnectExecutionResult.Failed -> result.reason
                            }
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                        onDismiss = viewModel::dismissLimitBanner
                    )
                }
            }
        }
    }
}
