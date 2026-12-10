package com.litedirts.launcher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.R
import com.litedirts.launcher.controls.ControlLayout
import com.litedirts.launcher.controls.InputDispatchEvent
import com.litedirts.launcher.controls.TouchControllerOverlay
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.runtime.NativeBackendStatus
import com.litedirts.launcher.runtime.ProcessLifecycleState
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherProgressBanner
import com.litedirts.launcher.ui.components.LauncherSectionTitle
import com.litedirts.launcher.ui.components.ModLoaderTag
import com.litedirts.launcher.ui.components.PlayActionButton
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaAccentContainer
import com.litedirts.launcher.ui.theme.NebulaBg
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaBorderSubtle
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaRail
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
import com.litedirts.launcher.ui.theme.NebulaSurfaceElevated
import com.litedirts.launcher.ui.theme.NebulaTextMuted
import com.litedirts.launcher.ui.theme.NebulaTextPrimary
import com.litedirts.launcher.ui.theme.NebulaTextSecondary
import com.litedirts.launcher.ui.theme.NebulaWarning
import com.litedirts.launcher.ui.theme.SpaceGroteskFamily

@Composable
fun HomeScreen(
    profiles: List<GameProfile>,
    selectedProfile: GameProfile?,
    selectedAccount: Account?,
    backendStatus: NativeBackendStatus?,
    lifecycleState: ProcessLifecycleState,
    installProgress: InstallProgress?,
    installedVersions: Set<String>,
    controlLayout: ControlLayout,
    touchOpacity: Float,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (GameProfile) -> Unit,
    onLaunch: () -> Unit,
    onTerminate: () -> Unit,
    onNavigateVersions: () -> Unit,
    onNavigateMods: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onTouchInput: (InputDispatchEvent) -> Unit,
    onResetTouchLayout: () -> Unit
) {
    var showProfilePicker by remember { mutableStateOf(false) }
    var showControlsPreview by remember { mutableStateOf(false) }

    val isVersionInstalled = selectedProfile != null && installedVersions.contains(selectedProfile.minecraftVersion)
    val isRunning = lifecycleState == ProcessLifecycleState.RUNNING

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            // Wide / Landscape Tablet Gaming Launcher Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HeroShowcasePanel(
                        selectedProfile = selectedProfile,
                        selectedAccount = selectedAccount,
                        backendStatus = backendStatus,
                        isVersionInstalled = isVersionInstalled,
                        isRunning = isRunning,
                        onOpenProfilePicker = { showProfilePicker = true },
                        onNavigateAccounts = onNavigateAccounts,
                        onNavigateSettings = onNavigateSettings,
                        onNavigateVersions = onNavigateVersions,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAccessTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Download,
                            title = "Versions",
                            subtitle = "${installedVersions.size} installed",
                            onClick = onNavigateVersions
                        )
                        QuickAccessTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Extension,
                            title = "Mods & Packs",
                            subtitle = "Addons & shaders",
                            onClick = onNavigateMods
                        )
                        QuickAccessTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Gamepad,
                            title = "Controls",
                            subtitle = "${controlLayout.buttons.size} keys",
                            onClick = { showControlsPreview = true }
                        )
                        QuickAccessTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Tune,
                            title = "Settings",
                            subtitle = "JVM & renderer",
                            onClick = onNavigateSettings
                        )
                    }
                }

                // Right Command Deck
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LaunchCommandDeck(
                        selectedProfile = selectedProfile,
                        selectedAccount = selectedAccount,
                        backendStatus = backendStatus,
                        isVersionInstalled = isVersionInstalled,
                        isRunning = isRunning,
                        installProgress = installProgress,
                        onOpenProfilePicker = { showProfilePicker = true },
                        onNavigateAccounts = onNavigateAccounts,
                        onNavigateSettings = onNavigateSettings,
                        onNavigateVersions = onNavigateVersions,
                        onLaunch = onLaunch,
                        onTerminate = onTerminate,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LauncherPanel(
                        containerColor = NebulaRail,
                        borderColor = NebulaBorderSubtle,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "LITEDIRT LAUNCHER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NebulaAccentBright
                                )
                                Text(
                                    text = "Java Edition Android • @litedirts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NebulaTextMuted
                                )
                            }
                            Text(
                                text = "${profiles.size} PROFILES",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = NebulaTextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            // Compact Portrait Phone Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroShowcasePanel(
                    selectedProfile = selectedProfile,
                    selectedAccount = selectedAccount,
                    backendStatus = backendStatus,
                    isVersionInstalled = isVersionInstalled,
                    isRunning = isRunning,
                    onOpenProfilePicker = { showProfilePicker = true },
                    onNavigateAccounts = onNavigateAccounts,
                    onNavigateSettings = onNavigateSettings,
                    onNavigateVersions = onNavigateVersions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                )

                LaunchCommandDeck(
                    selectedProfile = selectedProfile,
                    selectedAccount = selectedAccount,
                    backendStatus = backendStatus,
                    isVersionInstalled = isVersionInstalled,
                    isRunning = isRunning,
                    installProgress = installProgress,
                    onOpenProfilePicker = { showProfilePicker = true },
                    onNavigateAccounts = onNavigateAccounts,
                    onNavigateSettings = onNavigateSettings,
                    onNavigateVersions = onNavigateVersions,
                    onLaunch = onLaunch,
                    onTerminate = onTerminate,
                    modifier = Modifier.fillMaxWidth()
                )

                LauncherSectionTitle(title = "Quick Workspace")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Download,
                        title = "Versions",
                        subtitle = "${installedVersions.size} installed",
                        onClick = onNavigateVersions
                    )
                    QuickAccessTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Extension,
                        title = "Mods & Packs",
                        subtitle = "Manage addons",
                        onClick = onNavigateMods
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Gamepad,
                        title = "Touch Controls",
                        subtitle = "${controlLayout.buttons.size} mapped keys",
                        onClick = { showControlsPreview = true }
                    )
                    QuickAccessTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Tune,
                        title = "Runtime & JVM",
                        subtitle = "RAM & Renderer",
                        onClick = onNavigateSettings
                    )
                }

                Text(
                    text = "Litedirt Launcher • Created by @litedirts",
                    style = MaterialTheme.typography.bodySmall,
                    color = NebulaTextMuted,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 4.dp)
                )
            }
        }
    }

    if (showProfilePicker) {
        ProfilePickerDialog(
            profiles = profiles,
            selectedProfile = selectedProfile,
            onSelectProfile = {
                onSelectProfile(it)
                showProfilePicker = false
            },
            onDeleteProfile = onDeleteProfile,
            onCreateNew = {
                showProfilePicker = false
                onNavigateVersions()
            },
            onDismiss = { showProfilePicker = false }
        )
    }

    if (showControlsPreview) {
        TouchControlsPreviewDialog(
            controlLayout = controlLayout,
            touchOpacity = touchOpacity,
            onTouchInput = onTouchInput,
            onResetTouchLayout = onResetTouchLayout,
            onDismiss = { showControlsPreview = false }
        )
    }
}

@Composable
private fun HeroShowcasePanel(
    selectedProfile: GameProfile?,
    selectedAccount: Account?,
    backendStatus: NativeBackendStatus?,
    isVersionInstalled: Boolean,
    isRunning: Boolean,
    onOpenProfilePicker: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateVersions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(NebulaSurface, shape)
            .border(1.dp, NebulaBorder, shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.hero_voxel_nebula),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Charcoal readability scrim over artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NebulaBg.copy(alpha = 0.62f),
                            NebulaBg.copy(alpha = 0.30f),
                            NebulaBg.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Brand + Runtime Pill + Account Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(NebulaAccentContainer.copy(alpha = 0.9f), RoundedCornerShape(7.dp))
                            .border(1.dp, NebulaAccent.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = NebulaAccentBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "LITEDIRT",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.6.sp,
                            color = NebulaTextPrimary
                        )
                        Text(
                            text = "@litedirts",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = NebulaAccentBright
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusText, statusColor, statusAction) = when {
                        isRunning -> Triple("RUNNING", NebulaSuccess, {})
                        !isVersionInstalled -> Triple("INSTALL NEEDED", NebulaWarning, onNavigateVersions)
                        backendStatus?.isFullyReady == true -> Triple("READY • ${backendStatus.abi}", NebulaSuccess, onNavigateSettings)
                        backendStatus != null -> Triple("RUNTIME CHECK", NebulaWarning, onNavigateSettings)
                        else -> Triple("INITIALIZING", NebulaTextSecondary, onNavigateSettings)
                    }

                    StatusPill(
                        label = statusText,
                        color = statusColor,
                        onClick = statusAction
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NebulaRail.copy(alpha = 0.85f))
                            .border(1.dp, NebulaBorder, RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateAccounts)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedAccount?.type == AccountType.MICROSOFT) {
                                Icons.Default.VerifiedUser
                            } else {
                                Icons.Default.AccountCircle
                            },
                            contentDescription = null,
                            tint = NebulaAccentBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedAccount?.username ?: "Sign In",
                            style = MaterialTheme.typography.labelMedium,
                            color = NebulaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom showcase: Selected Profile & ModLoader identity
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModLoaderTag(
                        loader = selectedProfile?.modLoader ?: ModLoaderType.VANILLA,
                        loaderVersion = selectedProfile?.modLoaderVersion
                    )
                    Box(
                        modifier = Modifier
                            .background(NebulaRail.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                            .border(1.dp, NebulaBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "MC ${selectedProfile?.minecraftVersion ?: "N/A"}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = NebulaTextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedProfile?.name ?: "No Game Profile",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NebulaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${selectedProfile?.allocatedRamMb ?: 2048} MB Heap • Java ${selectedProfile?.javaVersion ?: 17}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            color = NebulaTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    LauncherActionButton(
                        text = "Switch",
                        icon = Icons.Default.SwapHoriz,
                        emphasized = false,
                        onClick = onOpenProfilePicker
                    )
                }
            }
        }
    }
}

@Composable
private fun LaunchCommandDeck(
    selectedProfile: GameProfile?,
    selectedAccount: Account?,
    backendStatus: NativeBackendStatus?,
    isVersionInstalled: Boolean,
    isRunning: Boolean,
    installProgress: InstallProgress?,
    onOpenProfilePicker: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateVersions: () -> Unit,
    onLaunch: () -> Unit,
    onTerminate: () -> Unit,
    modifier: Modifier = Modifier
) {
    LauncherPanel(
        modifier = modifier,
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(
            title = "Launch Configuration",
            trailing = {
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelMedium,
                    color = NebulaAccentBright,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenProfilePicker)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Spec Grid (Version / Heap / Java / Account)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SpecBadgeTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Layers,
                label = "VERSION",
                value = selectedProfile?.minecraftVersion ?: "None",
                onClick = onNavigateVersions
            )
            SpecBadgeTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Memory,
                label = "MEMORY",
                value = "${selectedProfile?.allocatedRamMb ?: 2048} MB",
                onClick = onNavigateSettings
            )
            SpecBadgeTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Code,
                label = "RUNTIME",
                value = "JRE ${selectedProfile?.javaVersion ?: 17}",
                onClick = onNavigateSettings
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Account Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(NebulaRail, RoundedCornerShape(11.dp))
                .border(1.dp, NebulaBorderSubtle, RoundedCornerShape(11.dp))
                .clickable(onClick = onNavigateAccounts)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (selectedAccount?.type == AccountType.MICROSOFT) NebulaAccentContainer else NebulaSurfaceElevated,
                            CircleShape
                        )
                        .border(1.dp, NebulaBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedAccount?.type == AccountType.MICROSOFT) {
                            Icons.Default.VerifiedUser
                        } else {
                            Icons.Default.AccountCircle
                        },
                        contentDescription = null,
                        tint = NebulaAccentBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = selectedAccount?.username ?: "No Active Account",
                        style = MaterialTheme.typography.titleMedium,
                        color = NebulaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (selectedAccount?.type) {
                            AccountType.MICROSOFT -> "Microsoft Account • Authenticated"
                            AccountType.OFFLINE -> "Offline Profile • Local Only"
                            null -> "Tap to sign in or add offline account"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NebulaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = NebulaTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        // Honest Runtime / Install Diagnostic
        if (backendStatus != null) {
            Spacer(modifier = Modifier.height(10.dp))
            val ready = backendStatus.isFullyReady && isVersionInstalled
            val diagColor = if (ready) NebulaSuccess else NebulaWarning
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(diagColor.copy(alpha = 0.08f))
                    .border(1.dp, diagColor.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                    .clickable {
                        if (!isVersionInstalled) onNavigateVersions() else onNavigateSettings()
                    }
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (ready) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = diagColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when {
                        !isVersionInstalled -> "Minecraft ${selectedProfile?.minecraftVersion ?: ""} is not downloaded yet. Tap to install."
                        !backendStatus.isRenderCapable -> backendStatus.missingSummary
                        else -> "Native Android backend (${backendStatus.abi}) verified."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NebulaTextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedVisibility(
            visible = installProgress != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (installProgress != null) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    LauncherProgressBanner(progress = installProgress)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val launchSubtitle = when {
            isRunning -> "Active JVM process running • Tap to stop"
            selectedProfile == null -> "Create or select a game profile first"
            else -> "${selectedProfile.name} • ${selectedProfile.minecraftVersion} (${selectedProfile.modLoader.displayName})"
        }

        PlayActionButton(
            isRunning = isRunning,
            enabled = installProgress == null && selectedProfile != null,
            subtitle = launchSubtitle,
            onClick = { if (isRunning) onTerminate() else onLaunch() },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SpecBadgeTile(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NebulaRail, RoundedCornerShape(10.dp))
            .border(1.dp, NebulaBorderSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NebulaAccentBright,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NebulaTextMuted,
                fontSize = 9.5.sp
            )
        }
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = NebulaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LauncherPanel(
        modifier = modifier,
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        cornerRadius = 13.dp,
        contentPadding = PaddingValues(13.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(NebulaAccentContainer, RoundedCornerShape(9.dp))
                    .border(1.dp, NebulaAccent.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NebulaAccentBright,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NebulaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NebulaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProfilePickerDialog(
    profiles: List<GameProfile>,
    selectedProfile: GameProfile?,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (GameProfile) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurface,
        titleContentColor = NebulaTextPrimary,
        textContentColor = NebulaTextSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("GAME PROFILES", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                Text("Select Installation", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { profile ->
                    val isSelected = profile.id == selectedProfile?.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProfile(profile.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) NebulaAccentContainer else NebulaRail,
                        border = BorderStroke(1.dp, if (isSelected) NebulaAccent else NebulaBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NebulaTextPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ModLoaderTag(loader = profile.modLoader)
                                    Text(
                                        text = "${profile.minecraftVersion} • ${profile.allocatedRamMb} MB",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = NebulaTextSecondary
                                    )
                                }
                            }
                            if (profiles.size > 1) {
                                IconButton(onClick = { onDeleteProfile(profile) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Profile",
                                        tint = NebulaError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCreateNew) {
                Text("New in Versions", color = NebulaAccentBright)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NebulaTextPrimary)
            }
        }
    )
}

@Composable
private fun TouchControlsPreviewDialog(
    controlLayout: ControlLayout,
    touchOpacity: Float,
    onTouchInput: (InputDispatchEvent) -> Unit,
    onResetTouchLayout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurface,
        titleContentColor = NebulaTextPrimary,
        textContentColor = NebulaTextSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("INPUT OVERLAY", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                Text("Touch Controls (${controlLayout.name})", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(NebulaBg, RoundedCornerShape(12.dp))
                        .border(1.dp, NebulaBorder, RoundedCornerShape(12.dp))
                ) {
                    TouchControllerOverlay(
                        layout = controlLayout,
                        opacity = touchOpacity,
                        onInputEvent = onTouchInput
                    )
                }
                Text(
                    text = "Tap any mapped control to verify GLFW keycode dispatch in Console.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NebulaTextSecondary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onResetTouchLayout) {
                Text("Reset Default", color = NebulaTextSecondary)
            }
        },
        confirmButton = {
            LauncherActionButton(
                text = "Done",
                onClick = onDismiss
            )
        }
    )
}
