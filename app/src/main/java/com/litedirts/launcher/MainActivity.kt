package com.litedirts.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.litedirts.launcher.ui.LauncherTab
import com.litedirts.launcher.ui.LauncherViewModel
import com.litedirts.launcher.ui.screens.AccountsScreen
import com.litedirts.launcher.ui.screens.ConsoleScreen
import com.litedirts.launcher.ui.screens.HomeScreen
import com.litedirts.launcher.ui.screens.ModsScreen
import com.litedirts.launcher.ui.screens.SettingsScreen
import com.litedirts.launcher.ui.screens.VersionsScreen
import com.litedirts.launcher.ui.theme.LitedirtTheme
import com.litedirts.launcher.ui.theme.NebulaSurface

enum class LitedirtDestination(
    val tab: LauncherTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(LauncherTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    VERSIONS(LauncherTab.VERSIONS, R.string.nav_versions, Icons.Filled.Download, Icons.Outlined.Download),
    MODS(LauncherTab.MODS, R.string.nav_mods, Icons.Filled.Extension, Icons.Outlined.Extension),
    ACCOUNTS(LauncherTab.ACCOUNTS, R.string.nav_accounts, Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle),
    SETTINGS(LauncherTab.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
    CONSOLE(LauncherTab.CONSOLE, R.string.nav_console, Icons.Filled.Terminal, Icons.Outlined.Terminal)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LitedirtTheme {
                LitedirtLauncherApp()
            }
        }
    }
}

@Composable
fun LitedirtLauncherApp(viewModel: LauncherViewModel = viewModel()) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val selectedProfileId by viewModel.selectedProfileId.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val manifest by viewModel.manifest.collectAsStateWithLifecycle()
    val installedVersions by viewModel.installedVersions.collectAsStateWithLifecycle()
    val loaderVersions by viewModel.loaderVersions.collectAsStateWithLifecycle()
    val mods by viewModel.mods.collectAsStateWithLifecycle()
    val shaders by viewModel.shaders.collectAsStateWithLifecycle()
    val resourcePacks by viewModel.resourcePacks.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val crashReports by viewModel.crashReports.collectAsStateWithLifecycle()
    val javaRuntimes by viewModel.javaRuntimes.collectAsStateWithLifecycle()
    val backendStatus by viewModel.backendStatus.collectAsStateWithLifecycle()
    val lifecycleState by viewModel.lifecycleState.collectAsStateWithLifecycle()
    val installProgress by viewModel.installProgress.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val deviceAuth by viewModel.deviceAuth.collectAsStateWithLifecycle()
    val controlLayout by viewModel.controlLayout.collectAsStateWithLifecycle()

    val selectedProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }
    val selectedAccount = remember(accounts) {
        accounts.firstOrNull { it.isSelected } ?: accounts.firstOrNull()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = NebulaSurface) {
                        LitedirtDestination.entries.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(dest.tab) },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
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
                    NavigationRail(containerColor = NebulaSurface) {
                        LitedirtDestination.entries.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(dest.tab) },
                                icon = {
                                    Icon(
                                        if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        LauncherTab.HOME -> HomeScreen(
                            profiles = profiles,
                            selectedProfile = selectedProfile,
                            selectedAccount = selectedAccount,
                            backendStatus = backendStatus,
                            lifecycleState = lifecycleState,
                            installProgress = installProgress,
                            installedVersions = installedVersions,
                            controlLayout = controlLayout,
                            touchOpacity = settings.touchControlsOpacity,
                            onSelectProfile = { viewModel.selectProfile(it) },
                            onDeleteProfile = { viewModel.deleteProfile(it) },
                            onLaunch = { viewModel.launchSelectedProfile() },
                            onTerminate = { viewModel.terminateGame() },
                            onNavigateVersions = { viewModel.setActiveTab(LauncherTab.VERSIONS) },
                            onNavigateMods = { viewModel.setActiveTab(LauncherTab.MODS) },
                            onNavigateAccounts = { viewModel.setActiveTab(LauncherTab.ACCOUNTS) },
                            onNavigateSettings = { viewModel.setActiveTab(LauncherTab.SETTINGS) },
                            onTouchInput = { viewModel.dispatchTouchControl(it) },
                            onResetTouchLayout = { viewModel.resetTouchLayout() }
                        )

                        LauncherTab.VERSIONS -> VersionsScreen(
                            manifest = manifest,
                            installedVersions = installedVersions,
                            loaderVersions = loaderVersions,
                            installProgress = installProgress,
                            onInstallVersion = { viewModel.installMinecraftVersion(it) },
                            onFetchLoaderVersions = { ver, loader -> viewModel.fetchLoaderVersions(ver, loader) },
                            onInstallModLoader = { ver, loader, loaderVer -> viewModel.installModLoader(ver, loader, loaderVer) },
                            onCreateProfile = { name, ver, loader, loaderVer, ram ->
                                viewModel.createProfile(name, ver, loader, loaderVer, ram)
                            },
                            onRefreshManifest = { viewModel.fetchManifest() }
                        )

                        LauncherTab.MODS -> ModsScreen(
                            mods = mods,
                            shaders = shaders,
                            resourcePacks = resourcePacks,
                            onImportFile = { uri, type -> viewModel.importPackUri(uri, type) },
                            onToggleItem = { viewModel.togglePack(it) },
                            onDeleteItem = { viewModel.deletePack(it) },
                            onRefresh = { viewModel.refreshModsAndPacks() }
                        )

                        LauncherTab.ACCOUNTS -> AccountsScreen(
                            accounts = accounts,
                            deviceAuth = deviceAuth,
                            onAddOfflineAccount = { viewModel.addOfflineAccount(it) },
                            onStartMicrosoftAuth = { viewModel.startMicrosoftAuth() },
                            onDismissDeviceAuth = { viewModel.dismissMicrosoftAuth() },
                            onSelectAccount = { viewModel.selectAccount(it) },
                            onDeleteAccount = { viewModel.deleteAccount(it) }
                        )

                        LauncherTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            javaRuntimes = javaRuntimes,
                            backendStatus = backendStatus,
                            isBusy = installProgress != null,
                            onSaveSettings = { viewModel.saveSettings(it) },
                            onDownloadRuntime = { viewModel.downloadJavaRuntime(it) }
                        )

                        LauncherTab.CONSOLE -> ConsoleScreen(
                            logs = logs,
                            crashReports = crashReports,
                            onClearLogs = { viewModel.clearLogs() },
                            onRefreshCrashes = { viewModel.refreshCrashReports() }
                        )
                    }
                }
            }
        }
    }
}
