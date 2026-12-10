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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.litedirts.launcher.controls.AndroidInputMapper
import com.litedirts.launcher.controls.InputDispatchEvent
import com.litedirts.launcher.runtime.ProcessLifecycleState
import com.litedirts.launcher.ui.LauncherTab
import com.litedirts.launcher.ui.LauncherViewModel
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LiquidGlassCanvas
import com.litedirts.launcher.ui.screens.AccountsScreen
import com.litedirts.launcher.ui.screens.ConsoleScreen
import com.litedirts.launcher.ui.screens.HomeScreen
import com.litedirts.launcher.ui.screens.ModsScreen
import com.litedirts.launcher.ui.screens.SettingsScreen
import com.litedirts.launcher.ui.screens.VersionsScreen
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassBevelShadow
import com.litedirts.launcher.ui.theme.GlassDropShadow
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceMid
import com.litedirts.launcher.ui.theme.GlassSurfaceTint
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.LitedirtTheme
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
    val downloadTasks by viewModel.downloadTasks.collectAsStateWithLifecycle()
    val installProgress by viewModel.installProgress.collectAsStateWithLifecycle()
    val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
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

    val isGameRunning = lifecycleState == ProcessLifecycleState.RUNNING

    LiquidGlassCanvas(
        modifier = Modifier.onPreviewKeyEvent { keyEvent ->
            if (!isGameRunning) return@onPreviewKeyEvent false
            val glfwCode = AndroidInputMapper.mapAndroidKeyToGlfw(keyEvent.nativeKeyEvent.keyCode)
                ?: return@onPreviewKeyEvent false
            val isPressed = keyEvent.type == KeyEventType.KeyDown
            if (isPressed || keyEvent.type == KeyEventType.KeyUp) {
                viewModel.dispatchTouchControl(
                    InputDispatchEvent(
                        buttonId = "hw_${keyEvent.nativeKeyEvent.keyCode}",
                        label = AndroidInputMapper.formatGlfwKeyName(glfwCode, false),
                        keyCode = glfwCode,
                        isMouseButton = false,
                        isPressed = isPressed
                    )
                )
                true
            } else {
                false
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = GlassSurfaceLight,
                            contentColor = GlassTextPrimary,
                            actionColor = GlassAccent,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .border(1.2.dp, GlassHighlightBright, RoundedCornerShape(18.dp))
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
                                onUpdateProfile = { viewModel.updateProfile(it) },
                                onDeleteProfile = { viewModel.deleteProfile(it) },
                                onLaunch = { viewModel.launchSelectedProfile() },
                                onTerminate = { viewModel.terminateGame() },
                                onCancelActiveDownload = {
                                    downloadTasks.firstOrNull()?.let { viewModel.cancelDownloadTask(it.id) }
                                },
                                onNavigateVersions = { viewModel.setActiveTab(LauncherTab.VERSIONS) },
                                onNavigateMods = { viewModel.setActiveTab(LauncherTab.MODS) },
                                onNavigateAccounts = { viewModel.setActiveTab(LauncherTab.ACCOUNTS) },
                                onNavigateSettings = { viewModel.setActiveTab(LauncherTab.SETTINGS) },
                                onTouchInput = { viewModel.dispatchTouchControl(it) },
                                onMoveTouchControl = { id, x, y -> viewModel.moveTouchControl(id, x, y) },
                                onAddOrUpdateTouchControl = { viewModel.addOrUpdateTouchControl(it) },
                                onRemoveTouchControl = { viewModel.removeTouchControl(it) },
                                onResetTouchLayout = { viewModel.resetTouchLayout() }
                            )

                            LauncherTab.VERSIONS -> VersionsScreen(
                                manifest = manifest,
                                installedVersions = installedVersions,
                                loaderVersions = loaderVersions,
                                downloadTasks = downloadTasks,
                                installProgress = installProgress,
                                onInstallVersion = { viewModel.installMinecraftVersion(it) },
                                onValidateVersion = { viewModel.validateInstalledVersion(it) },
                                onDeleteVersion = { viewModel.deleteInstalledVersion(it) },
                                onFetchLoaderVersions = { ver, loader -> viewModel.fetchLoaderVersions(ver, loader) },
                                onInstallModLoader = { ver, loader, loaderVer -> viewModel.installModLoader(ver, loader, loaderVer) },
                                onCreateProfile = { name, ver, loader, loaderVer, ram ->
                                    viewModel.createProfile(name, ver, loader, loaderVer, ram)
                                },
                                onPauseTask = { viewModel.pauseDownloadTask(it) },
                                onResumeTask = { viewModel.resumeDownloadTask(it) },
                                onCancelTask = { viewModel.cancelDownloadTask(it) },
                                onRetryTask = { viewModel.retryDownloadTask(it) },
                                onClearFinishedTasks = { viewModel.clearFinishedDownloads() },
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
                                onRefreshMicrosoftAccount = { viewModel.refreshMicrosoftAccount(it) },
                                onDeleteAccount = { viewModel.deleteAccount(it) }
                            )

                            LauncherTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                javaRuntimes = javaRuntimes,
                                backendStatus = backendStatus,
                                storageBreakdown = storageBreakdown,
                                isBusy = installProgress != null,
                                onSaveSettings = { viewModel.saveSettings(it) },
                                onDownloadRuntime = { viewModel.downloadJavaRuntime(it) },
                                onImportRuntimeArchive = { uri, major -> viewModel.importJavaRuntimeArchive(uri, major) },
                                onDeleteRuntime = { viewModel.deleteJavaRuntime(it) },
                                onPruneTempFiles = { viewModel.pruneTempFiles() },
                                onClearAllLogs = { viewModel.clearAllLogsAndCrashes() },
                                onRefreshStorage = { viewModel.refreshStorageBreakdown() }
                            )

                            LauncherTab.CONSOLE -> ConsoleScreen(
                                logs = logs,
                                crashReports = crashReports,
                                onClearLogs = { viewModel.clearLogs() },
                                onRefreshCrashes = { viewModel.refreshCrashReports() },
                                onExportDiagnostics = { cb -> viewModel.exportDiagnosticBundle(cb) }
                            )
                        }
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
    LauncherPanel(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(82.dp)
            .fillMaxHeight(),
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        cornerRadius = 26.dp,
        elevation = 12.dp,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape, ambientColor = GlassAccent.copy(0.35f))
                    .background(
                        Brush.verticalGradient(listOf(GlassAccentBright, GlassAccentDeep)),
                        CircleShape
                    )
                    .border(1.3.dp, Color.White.copy(0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            LitedirtDestination.entries.forEach { dest ->
                val selected = activeTab == dest.tab
                val bgBrush = if (selected) {
                    Brush.verticalGradient(listOf(GlassHighlightBright.copy(0.95f), GlassSurfaceMid.copy(0.85f)))
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
                val fgColor by animateColorAsState(
                    targetValue = if (selected) GlassAccentDeep else GlassTextSecondary,
                    label = "railItemFg"
                )
                val labelText = stringResource(dest.labelRes)
                val shortLabel = when (dest) {
                    LitedirtDestination.MODS -> "Mods"
                    else -> labelText
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (selected) {
                                Modifier.shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = GlassDropShadow.copy(0.35f))
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgBrush, RoundedCornerShape(16.dp))
                        .then(
                            if (selected) {
                                Modifier.border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(Color.White, GlassBevelShadow.copy(0.45f))),
                                    RoundedCornerShape(16.dp)
                                )
                            } else Modifier
                        )
                        .clickable { onSelectTab(dest.tab) }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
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
                                    .background(GlassSuccess, CircleShape)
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
}

@Composable
private fun LitedirtBottomDock(
    activeTab: LauncherTab,
    isGameRunning: Boolean,
    onSelectTab: (LauncherTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        LauncherPanel(
            modifier = Modifier.fillMaxWidth(),
            containerColor = GlassSurfaceLight,
            borderColor = GlassHighlightBright,
            cornerRadius = 999.dp,
            elevation = 14.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LitedirtDestination.entries.forEach { dest ->
                    val selected = activeTab == dest.tab
                    val fgColor by animateColorAsState(
                        targetValue = if (selected) GlassAccentDeep else GlassTextMuted,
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
                            .then(
                                if (selected) {
                                    Modifier.shadow(5.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.35f))
                                } else Modifier
                            )
                            .clip(CircleShape)
                            .then(
                                if (selected) {
                                    Modifier
                                        .background(
                                            Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint.copy(0.7f))),
                                            CircleShape
                                        )
                                        .border(1.dp, Color.White, CircleShape)
                                } else Modifier
                            )
                            .clickable { onSelectTab(dest.tab) }
                            .padding(vertical = 7.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = fullLabel,
                                tint = fgColor,
                                modifier = Modifier.size(19.dp)
                            )
                            if (dest == LitedirtDestination.CONSOLE && isGameRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(GlassSuccess, CircleShape)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                        Text(
                            text = compactLabel,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 9.5.sp,
                            color = if (selected) GlassTextPrimary else fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
