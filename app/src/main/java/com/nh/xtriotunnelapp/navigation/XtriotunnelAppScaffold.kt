package com.nh.xtriotunnelapp.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nh.xtriotunnelapp.ui.components.AdminPinDialog
import com.nh.xtriotunnelapp.ui.components.ForceUpdateDialog
import com.nh.xtriotunnelapp.ui.components.MaintenanceModeDialog
import com.nh.xtriotunnelapp.ui.screens.AdminPanelScreen
import com.nh.xtriotunnelapp.ui.screens.HomeScreen
import com.nh.xtriotunnelapp.ui.screens.LogsScreen
import com.nh.xtriotunnelapp.ui.screens.ServersScreen
import com.nh.xtriotunnelapp.ui.screens.SettingsScreen
import com.nh.xtriotunnelapp.ui.screens.TweaksScreen
import com.nh.xtriotunnelapp.viewmodel.AdminViewModel
import com.nh.xtriotunnelapp.viewmodel.XtriotunnelViewModel
import kotlinx.coroutines.launch

private const val ADMIN_PANEL_ROUTE = "admin_panel"

@Composable
fun XtriotunnelAppScaffold(
    viewModel: XtriotunnelViewModel,
    adminViewModel: AdminViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoute.HOME.route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var logsInitialTab by remember { mutableIntStateOf(0) }
    var showAdminPinDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    LaunchedEffect(adminState.statusMessage) {
        val msg = adminState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.consumeStatusMessage()
        }
    }

    fun navigateTo(route: AppRoute) {
        navController.navigate(route.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAdminPanel() {
        navController.navigate(ADMIN_PANEL_ROUTE) {
            launchSingleTop = true
        }
    }

    fun openAdminEntry() {
        if (adminState.isAdminUnlocked) {
            openAdminPanel()
        } else {
            showAdminPinDialog = true
        }
    }

    fun notify(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (currentRoute != ADMIN_PANEL_ROUTE) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    AppRoute.entries.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (destination == AppRoute.LOGS && currentRoute != AppRoute.LOGS.route) {
                                    logsInitialTab = 0
                                }
                                navigateTo(destination)
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.HOME.route
            ) {
                composable(AppRoute.HOME.route) {
                    HomeScreen(
                        state = state,
                        onToggleConnection = viewModel::toggleConnection,
                        onReconnect = viewModel::reconnect,
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onOpenServers = { navigateTo(AppRoute.SERVERS) },
                        onOpenTweaks = { navigateTo(AppRoute.TWEAKS) },
                        onOpenDiagnostics = {
                            logsInitialTab = 1
                            navigateTo(AppRoute.LOGS)
                        },
                        onToggleAutoReconnect = {
                            viewModel.updateSettings { it.copy(autoReconnect = !it.autoReconnect) }
                        },
                        onTogglePayloadInjection = {
                            viewModel.updateSettings {
                                it.copy(payloadInjectionEnabled = !it.payloadInjectionEnabled)
                            }
                        },
                        onToggleSniOverride = {
                            viewModel.updateSettings {
                                it.copy(sniOverrideEnabled = !it.sniOverrideEnabled)
                            }
                        },
                        onToggleDnsGuard = {
                            viewModel.updateSettings { it.copy(dnsGuardEnabled = !it.dnsGuardEnabled) }
                        },
                        liveBanners = adminState.activeBanners,
                        remoteAppConfig = adminState.appConfig,
                        isAdminUnlocked = adminState.isAdminUnlocked,
                        onOpenAdminEntry = ::openAdminEntry
                    )
                }

                composable(AppRoute.SERVERS.route) {
                    ServersScreen(
                        state = state,
                        onSelectServer = viewModel::selectServer,
                        onSaveServer = viewModel::saveServer,
                        onDuplicateServer = viewModel::duplicateServer,
                        onDeleteServer = viewModel::deleteServer,
                        onToggleFavorite = viewModel::toggleServerFavorite,
                        onRunPingChecks = viewModel::runPingChecks,
                        onImportServersJson = viewModel::importServersJson,
                        onExportServersJson = viewModel::exportAllServersJson,
                        onNotify = ::notify
                    )
                }

                composable(AppRoute.TWEAKS.route) {
                    TweaksScreen(
                        state = state,
                        onSelectTweak = viewModel::selectTweak,
                        onSaveTweak = viewModel::saveTweak,
                        onDuplicateTweak = viewModel::duplicateTweak,
                        onDeleteTweak = viewModel::deleteTweak,
                        onToggleFavorite = viewModel::toggleTweakFavorite,
                        onResetDefaults = viewModel::resetDefaultTweaks,
                        onUpdateBuilder = viewModel::updateBuilderState,
                        onSaveBuilderAsTweak = viewModel::saveBuilderAsTweak,
                        onNotify = ::notify
                    )
                }

                composable(AppRoute.LOGS.route) {
                    LogsScreen(
                        state = state,
                        initialTab = logsInitialTab,
                        onClearLogs = viewModel::clearLogs,
                        onExportLogsText = viewModel::exportLogsText,
                        onRunDiagnostics = viewModel::runDiagnostics,
                        onClearHistory = viewModel::clearSessionHistory,
                        onNotify = ::notify
                    )
                }

                composable(AppRoute.SETTINGS.route) {
                    SettingsScreen(
                        state = state,
                        onUpdateSettings = viewModel::updateSettings,
                        onToggleSplitApp = viewModel::toggleSplitApp,
                        onAddSplitApp = viewModel::addSplitApp,
                        onRemoveSplitApp = viewModel::removeSplitApp,
                        onExportBackupJson = viewModel::exportBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        onClearHistory = viewModel::clearSessionHistory,
                        onResetAllSampleData = viewModel::resetAllSampleData,
                        onNotify = ::notify,
                        isAdminUnlocked = adminState.isAdminUnlocked,
                        adminProductCount = adminState.stats.totalItems,
                        adminPendingOrderCount = adminState.stats.pendingOrders,
                        onOpenAdminEntry = ::openAdminEntry,
                        onLockAdmin = adminViewModel::lockAdmin
                    )
                }

                composable(ADMIN_PANEL_ROUTE) {
                    AdminPanelScreen(
                        state = adminState,
                        onNavigateBack = { navController.popBackStack() },
                        onLockAdmin = {
                            adminViewModel.lockAdmin()
                            navController.popBackStack()
                        },
                        onRefreshRemote = { adminViewModel.refreshAllFromRemote(silent = false) },
                        onPushAllRemote = adminViewModel::pushAllToRemote,
                        onSaveProduct = adminViewModel::saveProduct,
                        onDeleteProduct = adminViewModel::deleteProduct,
                        onToggleProductActive = adminViewModel::toggleProductActive,
                        onSaveCategory = adminViewModel::saveCategory,
                        onDeleteCategory = adminViewModel::deleteCategory,
                        onSaveOrder = adminViewModel::saveOrder,
                        onUpdateOrderStatus = adminViewModel::updateOrderStatus,
                        onDeleteOrder = adminViewModel::deleteOrder,
                        onSaveBanner = adminViewModel::saveBanner,
                        onToggleBannerActive = adminViewModel::toggleBannerActive,
                        onDeleteBanner = adminViewModel::deleteBanner,
                        onUpdateAppConfig = adminViewModel::updateAppConfig,
                        onResetDemoData = adminViewModel::resetSeedData
                    )
                }
            }
        }
    }

    // Remote Maintenance Mode & Force Update Dialogs (bypassed when Admin is unlocked)
    if (adminState.shouldShowMaintenance && !showAdminPinDialog) {
        MaintenanceModeDialog(
            config = adminState.appConfig,
            onRequestAdminUnlock = { showAdminPinDialog = true }
        )
    } else if (adminState.shouldShowForceUpdate && !showAdminPinDialog) {
        ForceUpdateDialog(
            config = adminState.appConfig,
            onDismissForSession = adminViewModel::dismissUpdateDialogForSession,
            onRequestAdminUnlock = { showAdminPinDialog = true }
        )
    }

    // Secret PIN Unlock Dialog
    if (showAdminPinDialog) {
        AdminPinDialog(
            onDismiss = { showAdminPinDialog = false },
            onSubmitPin = { enteredPin ->
                val unlocked = adminViewModel.unlockAdmin(enteredPin)
                if (unlocked) {
                    showAdminPinDialog = false
                    openAdminPanel()
                }
                unlocked
            }
        )
    }
}
