package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.R
import com.example.domain.NavScreen
import com.example.shell.ConnectionStatus
import com.example.ui.components.ConnectionWizardDialog
import com.example.ui.components.LiveLogPanel
import com.example.ui.components.TvActionFeedbackBanner
import com.example.ui.components.TvSecondaryButton
import com.example.ui.screens.AnimationsScreen
import com.example.ui.screens.AppManagerScreen
import com.example.ui.screens.BloatwareScreen
import com.example.ui.screens.CleaningScreen
import com.example.ui.screens.DexFstrimScreen
import com.example.ui.screens.FullOptScreen
import com.example.ui.screens.KernelCpuScreen
import com.example.ui.screens.QuickOptScreen
import com.example.ui.screens.RebootScreen
import com.example.ui.screens.RollbackScreen
import com.example.ui.screens.StatusScreen
import com.example.ui.screens.SystemSettingsScreen
import com.example.ui.theme.TvColors

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvOptimizerRoot(viewModel: OptimizerViewModel) {
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val statusSnapshot by viewModel.statusSnapshot.collectAsStateWithLifecycle()
    val animationScales by viewModel.animationScales.collectAsStateWithLifecycle()
    val systemSettings by viewModel.systemSettings.collectAsStateWithLifecycle()
    val bloatwareItems by viewModel.bloatwareItems.collectAsStateWithLifecycle()
    val managedApps by viewModel.managedApps.collectAsStateWithLifecycle()
    val showSystemApps by viewModel.appManagerShowSystem.collectAsStateWithLifecycle()
    val cleanReport by viewModel.cleanReport.collectAsStateWithLifecycle()
    val dexProgress by viewModel.dexProgress.collectAsStateWithLifecycle()
    val kernelState by viewModel.kernelState.collectAsStateWithLifecycle()
    val quickOptProgress by viewModel.quickOptProgress.collectAsStateWithLifecycle()
    val fullOptProgress by viewModel.fullOptProgress.collectAsStateWithLifecycle()
    val showConnectionDialog by viewModel.showConnectionDialog.collectAsStateWithLifecycle()
    val showLogPanel by viewModel.showLogPanel.collectAsStateWithLifecycle()
    val isActionRunning by viewModel.isActionRunning.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    if (currentScreen != NavScreen.STATUS && !showConnectionDialog) {
        BackHandler {
            viewModel.selectScreen(NavScreen.STATUS)
        }
    }

    if (showConnectionDialog) {
        ConnectionWizardDialog(
            status = connectionStatus,
            onAutoConnect = { viewModel.autoConnect() },
            onConnectCustom = { h, p -> viewModel.connectCustomAdb(h, p) },
            onPairWireless = { h, pp, c, cp -> viewModel.pairAndConnectWireless(h, pp, c, cp) },
            onRequestShizuku = { viewModel.requestShizukuPermission() },
            onTryAdbRoot = { viewModel.tryAdbRoot() },
            onDismiss = { viewModel.setShowConnectionDialog(false) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        TopStatusBar(
            status = connectionStatus,
            logCount = logs.size,
            showLogPanel = showLogPanel,
            onReconnect = { viewModel.autoConnect() },
            onOpenWizard = { viewModel.setShowConnectionDialog(true) },
            onToggleLogs = { viewModel.toggleLogPanel() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LeftNavigationMenu(
                currentScreen = currentScreen,
                isRoot = connectionStatus.isRoot,
                onSelectScreen = { viewModel.selectScreen(it) },
                modifier = Modifier.width(275.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                TvActionFeedbackBanner(
                    message = actionMessage,
                    isBusy = isActionRunning,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Box(modifier = Modifier.weight(1f)) {
                    when (currentScreen) {
                        NavScreen.STATUS -> StatusScreen(
                            connectionStatus = connectionStatus,
                            snapshot = statusSnapshot,
                            onRefresh = { viewModel.refreshCurrentScreen() },
                            onOpenConnectionWizard = { viewModel.setShowConnectionDialog(true) }
                        )

                        NavScreen.QUICK_OPT -> QuickOptScreen(
                            isConnected = connectionStatus.isConnected,
                            progress = quickOptProgress,
                            onStartQuickOpt = { viewModel.runQuickOptimization() }
                        )

                        NavScreen.FULL_OPT -> FullOptScreen(
                            isConnected = connectionStatus.isConnected,
                            isRoot = connectionStatus.isRoot,
                            progress = fullOptProgress,
                            onStartFullOpt = { viewModel.runFullOptimization() }
                        )

                        NavScreen.ANIMATIONS -> AnimationsScreen(
                            isConnected = connectionStatus.isConnected,
                            scales = animationScales,
                            isBusy = isActionRunning,
                            onSelectScale = { viewModel.applyAnimationScale(it) }
                        )

                        NavScreen.BLOATWARE -> BloatwareScreen(
                            isConnected = connectionStatus.isConnected,
                            items = bloatwareItems,
                            isBusy = isActionRunning,
                            onRefresh = { viewModel.refreshCurrentScreen() },
                            onDisableAll = { viewModel.disableAllSafeBloatware() },
                            onDisableSingle = { viewModel.disableSingleBloatware(it) }
                        )

                        NavScreen.APP_MANAGER -> AppManagerScreen(
                            isConnected = connectionStatus.isConnected,
                            showSystem = showSystemApps,
                            apps = managedApps,
                            isBusy = isActionRunning,
                            onSwitchTab = { viewModel.setAppManagerTab(it) },
                            onRefresh = { viewModel.refreshCurrentScreen() },
                            onToggleSelect = { viewModel.toggleAppSelection(it) },
                            onClearSelection = { viewModel.clearAppSelection() },
                            onDisableSelected = { viewModel.disableSelectedApps() },
                            onRestrictSelected = { viewModel.restrictSelectedApps() },
                            onUnrestrictSelected = { viewModel.unrestrictSelectedApps() },
                            onForceStopSelected = { viewModel.forceStopSelectedApps() }
                        )

                        NavScreen.SYSTEM_SETTINGS -> SystemSettingsScreen(
                            isConnected = connectionStatus.isConnected,
                            settings = systemSettings,
                            isBusy = isActionRunning,
                            onRefresh = { viewModel.refreshCurrentScreen() },
                            onToggleSetting = { spec, enable -> viewModel.toggleSystemSetting(spec, enable) },
                            onApplyAll = { viewModel.applyAllSystemSettings() }
                        )

                        NavScreen.CLEANING -> CleaningScreen(
                            isConnected = connectionStatus.isConnected,
                            isRoot = connectionStatus.isRoot,
                            report = cleanReport,
                            isBusy = isActionRunning,
                            onRunCleaning = { viewModel.runCleaning() }
                        )

                        NavScreen.DEX_FSTRIM -> DexFstrimScreen(
                            isConnected = connectionStatus.isConnected,
                            progress = dexProgress,
                            isBusy = isActionRunning,
                            onRunDex = { viewModel.runDexCompilation(it) },
                            onRunFstrimOnly = { viewModel.runFstrimOnly() }
                        )

                        NavScreen.KERNEL_CPU -> KernelCpuScreen(
                            isConnected = connectionStatus.isConnected,
                            isRoot = connectionStatus.isRoot,
                            state = kernelState,
                            isBusy = isActionRunning,
                            onRefresh = { viewModel.refreshCurrentScreen() },
                            onTryAdbRoot = { viewModel.tryAdbRoot() },
                            onApplyBalanced = { viewModel.applyBalancedKernel() },
                            onSelectGovernor = { viewModel.applyCpuGovernor(it) }
                        )

                        NavScreen.ROLLBACK -> RollbackScreen(
                            isConnected = connectionStatus.isConnected,
                            history = history,
                            isBusy = isActionRunning,
                            onRollbackSettings = { viewModel.rollbackSettingsOnly() },
                            onRollbackPackages = { viewModel.rollbackDisabledPackagesOnly() },
                            onRollbackRestricted = { viewModel.rollbackRestrictedPackagesOnly() },
                            onRollbackDex = { viewModel.rollbackDexOnly() },
                            onRollbackAll = { viewModel.rollbackEverything() }
                        )

                        NavScreen.REBOOT -> RebootScreen(
                            isConnected = connectionStatus.isConnected,
                            isBusy = isActionRunning,
                            onReboot = { viewModel.rebootDevice(it) }
                        )
                    }
                }
            }

            if (showLogPanel) {
                LiveLogPanel(
                    logs = logs,
                    onClear = { viewModel.clearLogs() },
                    modifier = Modifier.width(340.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopStatusBar(
    status: ConnectionStatus,
    logCount: Int,
    showLogPanel: Boolean,
    onReconnect: () -> Unit,
    onOpenWizard: () -> Unit,
    onToggleLogs: () -> Unit
) {
    val badgeColor = when {
        status.isConnecting -> TvColors.WarningAmber
        !status.isConnected -> TvColors.ErrorRed
        status.isRoot -> TvColors.SuccessGreen
        else -> TvColors.FocusCyan
    }
    val badgeBg = when {
        status.isConnecting -> TvColors.WarningBg
        !status.isConnected -> TvColors.ErrorBg
        status.isRoot -> TvColors.SuccessBg
        else -> TvColors.PrimaryContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TvColors.BackgroundElevated)
            .border(1.dp, TvColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Image(
                painter = painterResource(id = R.drawable.tv_optimizer_icon_1796130943632),
                contentDescription = "TV Box Optimizer simgesi",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "TV Box Optimizer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${status.mode.displayName} • ${status.detail}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = status.topBarLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvSecondaryButton(
                text = "Bağlan",
                icon = Icons.Default.Refresh,
                onClick = onReconnect,
                testTag = "topbar_reconnect_button"
            )
            TvSecondaryButton(
                text = "ADB / Eşleştir",
                icon = Icons.Default.Link,
                onClick = onOpenWizard,
                testTag = "topbar_wizard_button"
            )
            TvSecondaryButton(
                text = if (showLogPanel) "Günlük Gizle ($logCount)" else "Günlük ($logCount)",
                icon = Icons.Default.Terminal,
                onClick = onToggleLogs,
                testTag = "topbar_toggle_logs_button"
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LeftNavigationMenu(
    currentScreen: NavScreen,
    isRoot: Boolean,
    onSelectScreen: (NavScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(TvColors.BackgroundElevated)
            .border(1.dp, TvColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(NavScreen.entries, key = { it.index }) { screen ->
            val selected = screen == currentScreen
            val rootLocked = screen.requiresRoot && !isRoot
            Surface(
                onClick = { onSelectScreen(screen) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nav_item_${screen.index}"),
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
                border = ClickableSurfaceDefaults.border(
                    border = if (selected) {
                        Border(BorderStroke(1.5.dp, TvColors.PrimaryBlue), shape = RoundedCornerShape(12.dp))
                    } else {
                        Border.None
                    },
                    focusedBorder = Border(BorderStroke(3.dp, TvColors.FocusCyan), shape = RoundedCornerShape(12.dp))
                ),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = when {
                        selected -> TvColors.PrimaryContainer
                        rootLocked -> TvColors.SurfaceDisabled
                        else -> TvColors.BackgroundElevated
                    },
                    contentColor = if (rootLocked && !selected) TvColors.TextMuted else TvColors.TextPrimary,
                    focusedContainerColor = TvColors.SurfaceVariant,
                    focusedContentColor = TvColors.TextPrimary
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = screenIcon(screen),
                        contentDescription = null,
                        tint = when {
                            selected -> TvColors.FocusCyan
                            rootLocked -> TvColors.TextMuted
                            else -> TvColors.TextSecondary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${screen.index}. ${screen.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (rootLocked && !selected) TvColors.TextMuted else TvColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (rootLocked) {
                            Text(
                                text = "Root gerekli (gri)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TvColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun screenIcon(screen: NavScreen): ImageVector = when (screen) {
    NavScreen.STATUS -> Icons.Default.Dashboard
    NavScreen.QUICK_OPT -> Icons.Default.Bolt
    NavScreen.FULL_OPT -> Icons.Default.RocketLaunch
    NavScreen.ANIMATIONS -> Icons.Default.Animation
    NavScreen.BLOATWARE -> Icons.Default.Block
    NavScreen.APP_MANAGER -> Icons.Default.Apps
    NavScreen.SYSTEM_SETTINGS -> Icons.Default.Tune
    NavScreen.CLEANING -> Icons.Default.CleaningServices
    NavScreen.DEX_FSTRIM -> Icons.Default.Build
    NavScreen.KERNEL_CPU -> Icons.Default.DeveloperBoard
    NavScreen.ROLLBACK -> Icons.Default.History
    NavScreen.REBOOT -> Icons.Default.PowerSettingsNew
}
