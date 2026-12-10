package com.litedirts.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.litedirts.launcher.runtime.ProcessLifecycleState
import com.litedirts.launcher.ui.LauncherTab
import com.litedirts.launcher.ui.LauncherViewModel
import com.litedirts.launcher.ui.screens.AccountsScreen
import com.litedirts.launcher.ui.screens.ConsoleScreen
import com.litedirts.launcher.ui.screens.HomeScreen
import com.litedirts.launcher.ui.screens.ModsScreen
import com.litedirts.launcher.ui.screens.SettingsScreen
import com.litedirts.launcher.ui.screens.VersionsScreen
import com.litedirts.launcher.ui.theme.LitedirtTheme
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaAccentContainer
import com.litedirts.launcher.ui.theme.NebulaBg
import com.litedirts.launcher.ui.theme.NebulaBorderSubtle
import com.litedirts.launcher.ui.theme.NebulaRail
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurfaceElevated
import com.litedirts.launcher.ui.theme.NebulaTextMuted
import com.litedirts.launcher.ui.theme.NebulaTextPrimary
import com.litedirts.launcher.ui.theme.NebulaTextSecondary
import com.litedirts.launcher.ui.theme.SpaceGroteskFamily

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NebulaBg)
    ) {
        val useRail = maxWidth >= 700.dp
        val isGameRunning = lifecycleState == ProcessLifecycleState.RUNNING

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NebulaBg,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NebulaSurfaceElevated,
                        contentColor = NebulaTextPrimary,
                        actionColor = NebulaAccentBright,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    LitedirtBottomDock(
                        activeTab = activeTab,
                        isGameRunning = isGameRunning,
                        onSelectTab = { viewModel.setActiveTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    LitedirtSideRail(
                        activeTab = activeTab,
                        isGameRunning = isGameRunning,
                        onSelectTab = { viewModel.setActiveTab(it) }
                    )
                }

                AnimatedContent(
                    targetState = activeTab,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                    },
                    label = "launcherTabTransition"
                ) { tab ->
                    when (tab) {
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

@Composable
private fun LitedirtSideRail(
    activeTab: LauncherTab,
    isGameRunning: Boolean,
    onSelectTab: (LauncherTab) -> Unit
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
                .background(NebulaRail)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Minimal Launcher Brand Emblem
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(NebulaAccentContainer, RoundedCornerShape(11.dp))
                    .border(1.dp, NebulaAccent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = NebulaAccentBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            LitedirtDestination.entries.forEach { dest ->
                val selected = activeTab == dest.tab
                val bgColor by animateColorAsState(
                    targetValue = if (selected) NebulaAccentContainer else Color.Transparent,
                    label = "railItemBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) NebulaAccentBright else NebulaTextSecondary,
                    label = "railItemFg"
                )
                val labelText = stringResource(dest.labelRes)
                val shortLabel = when (dest) {
                    LitedirtDestination.MODS -> "Mods"
                    else -> labelText
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(bgColor, RoundedCornerShape(11.dp))
                        .then(
                            if (selected) Modifier.border(1.dp, NebulaAccent.copy(alpha = 0.4f), RoundedCornerShape(11.dp))
                            else Modifier
                        )
                        .clickable { onSelectTab(dest.tab) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = labelText,
                                tint = fgColor,
                                modifier = Modifier.size(20.dp)
                            )
                            if (dest == LitedirtDestination.CONSOLE && isGameRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(NebulaSuccess, CircleShape)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                        Text(
                            text = shortLabel,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(NebulaBorderSubtle)
        )
    }
}

@Composable
private fun LitedirtBottomDock(
    activeTab: LauncherTab,
    isGameRunning: Boolean,
    onSelectTab: (LauncherTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NebulaRail)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(NebulaBorderSubtle)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LitedirtDestination.entries.forEach { dest ->
                val selected = activeTab == dest.tab
                val bgColor by animateColorAsState(
                    targetValue = if (selected) NebulaAccentContainer else Color.Transparent,
                    label = "dockItemBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) NebulaAccentBright else NebulaTextMuted,
                    label = "dockItemFg"
                )
                val fullLabel = stringResource(dest.labelRes)
                val compactLabel = when (dest) {
                    LitedirtDestination.MODS -> "Mods"
                    LitedirtDestination.ACCOUNTS -> "Account"
                    else -> fullLabel
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor, RoundedCornerShape(10.dp))
                        .then(
                            if (selected) Modifier.border(1.dp, NebulaAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            else Modifier
                        )
                        .clickable { onSelectTab(dest.tab) }
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = fullLabel,
                            tint = fgColor,
                            modifier = Modifier.size(20.dp)
                        )
                        if (dest == LitedirtDestination.CONSOLE && isGameRunning) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(NebulaSuccess, CircleShape)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }
                    Text(
                        text = compactLabel,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 9.5.sp,
                        color = if (selected) NebulaTextPrimary else fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
