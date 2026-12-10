package com.litedirts.launcher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.litedirts.launcher.controls.ControlButtonSpec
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
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.ConcaveGlassWell
import com.litedirts.launcher.ui.components.GlassDialog
import com.litedirts.launcher.ui.components.GlassPillSwitch
import com.litedirts.launcher.ui.components.GlassTextField
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherChipBadge
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherProgressBanner
import com.litedirts.launcher.ui.components.LauncherSectionTitle
import com.litedirts.launcher.ui.components.ModLoaderTag
import com.litedirts.launcher.ui.components.PlayActionButton
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassAccentSoft
import com.litedirts.launcher.ui.theme.GlassBevelShadow
import com.litedirts.launcher.ui.theme.GlassDropShadow
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassRecessedTint
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceMid
import com.litedirts.launcher.ui.theme.GlassSurfaceTint
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.GlassWarning
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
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
    onUpdateProfile: (GameProfile) -> Unit,
    onDeleteProfile: (GameProfile) -> Unit,
    onLaunch: () -> Unit,
    onTerminate: () -> Unit,
    onCancelActiveDownload: () -> Unit,
    onNavigateVersions: () -> Unit,
    onNavigateMods: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onTouchInput: (InputDispatchEvent) -> Unit,
    onMoveTouchControl: (String, Float, Float) -> Unit,
    onAddOrUpdateTouchControl: (ControlButtonSpec) -> Unit,
    onRemoveTouchControl: (String) -> Unit,
    onResetTouchLayout: () -> Unit
) {
    var showProfilePicker by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<GameProfile?>(null) }
    var showControlsEditor by remember { mutableStateOf(false) }

    val isVersionInstalled = selectedProfile != null && installedVersions.contains(selectedProfile.minecraftVersion)
    val isRunning = lifecycleState == ProcessLifecycleState.RUNNING

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.3f)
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
                        onEditProfile = { selectedProfile?.let { editingProfile = it } },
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
                            onClick = { showControlsEditor = true }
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
                        onEditProfile = { selectedProfile?.let { editingProfile = it } },
                        onNavigateAccounts = onNavigateAccounts,
                        onNavigateSettings = onNavigateSettings,
                        onNavigateVersions = onNavigateVersions,
                        onLaunch = onLaunch,
                        onTerminate = onTerminate,
                        onCancelActiveDownload = onCancelActiveDownload,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LauncherPanel(
                        containerColor = GlassSurfaceMid,
                        borderColor = GlassHighlightBright,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
                                    color = GlassAccentDeep
                                )
                                Text(
                                    text = "Java Edition Android • @litedirts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GlassTextSecondary
                                )
                            }
                            StatusPill(
                                label = "${profiles.size} PROFILES",
                                color = GlassAccent
                            )
                        }
                    }
                }
            }
        } else {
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
                    onEditProfile = { selectedProfile?.let { editingProfile = it } },
                    onNavigateAccounts = onNavigateAccounts,
                    onNavigateSettings = onNavigateSettings,
                    onNavigateVersions = onNavigateVersions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp)
                )

                LaunchCommandDeck(
                    selectedProfile = selectedProfile,
                    selectedAccount = selectedAccount,
                    backendStatus = backendStatus,
                    isVersionInstalled = isVersionInstalled,
                    isRunning = isRunning,
                    installProgress = installProgress,
                    onOpenProfilePicker = { showProfilePicker = true },
                    onEditProfile = { selectedProfile?.let { editingProfile = it } },
                    onNavigateAccounts = onNavigateAccounts,
                    onNavigateSettings = onNavigateSettings,
                    onNavigateVersions = onNavigateVersions,
                    onLaunch = onLaunch,
                    onTerminate = onTerminate,
                    onCancelActiveDownload = onCancelActiveDownload,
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
                        onClick = { showControlsEditor = true }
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
                    color = GlassTextMuted,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 6.dp)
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
            onEditProfile = {
                showProfilePicker = false
                editingProfile = it
            },
            onDeleteProfile = onDeleteProfile,
            onCreateNew = {
                showProfilePicker = false
                onNavigateVersions()
            },
            onDismiss = { showProfilePicker = false }
        )
    }

    if (editingProfile != null) {
        ProfileEditorDialog(
            profile = editingProfile!!,
            onSave = { updated ->
                onUpdateProfile(updated)
                editingProfile = null
            },
            onDismiss = { editingProfile = null }
        )
    }

    if (showControlsEditor) {
        TouchControlsEditorDialog(
            controlLayout = controlLayout,
            touchOpacity = touchOpacity,
            onTouchInput = onTouchInput,
            onMoveTouchControl = onMoveTouchControl,
            onAddOrUpdateTouchControl = onAddOrUpdateTouchControl,
            onRemoveTouchControl = onRemoveTouchControl,
            onResetTouchLayout = onResetTouchLayout,
            onDismiss = { showControlsEditor = false }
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
    onEditProfile: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateVersions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    val bevelRim = Brush.linearGradient(
        listOf(GlassHighlightBright, GlassSurfaceMid.copy(0.75f), GlassBevelShadow.copy(0.6f))
    )

    Box(
        modifier = modifier
            .shadow(12.dp, shape, ambientColor = GlassDropShadow.copy(0.38f), spotColor = GlassDropShadow.copy(0.45f))
            .clip(shape)
            .background(GlassSurfaceMid, shape)
            .border(1.5.dp, bevelRim, shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.hero_voxel_nebula),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cool frosted silver-slate gradient overlay for clean Liquid Glass readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            GlassSurfaceLight.copy(alpha = 0.72f),
                            GlassSurfaceMid.copy(alpha = 0.42f),
                            GlassSurfaceLight.copy(alpha = 0.90f)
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
                            .size(34.dp)
                            .shadow(4.dp, CircleShape, ambientColor = GlassAccent.copy(0.35f))
                            .background(Brush.verticalGradient(listOf(GlassAccentBright, GlassAccentDeep)), CircleShape)
                            .border(1.2.dp, Color.White.copy(0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "LITEDIRT",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.6.sp,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "@litedirts",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GlassAccentDeep
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusText, statusColor, statusAction) = when {
                        isRunning -> Triple("RUNNING", GlassSuccess, {})
                        !isVersionInstalled -> Triple("INSTALL NEEDED", GlassWarning, onNavigateVersions)
                        backendStatus?.isFullyReady == true -> Triple("READY • ${backendStatus.abi}", GlassSuccess, onNavigateSettings)
                        backendStatus != null -> Triple("RUNTIME CHECK", GlassWarning, onNavigateSettings)
                        else -> Triple("INITIALIZING", GlassTextSecondary, onNavigateSettings)
                    }

                    StatusPill(
                        label = statusText,
                        color = statusColor,
                        onClick = statusAction
                    )

                    Row(
                        modifier = Modifier
                            .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.35f))
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(GlassHighlightBright.copy(0.92f), GlassSurfaceTint.copy(0.76f))),
                                CircleShape
                            )
                            .border(1.2.dp, Color.White, CircleShape)
                            .clickable(onClick = onNavigateAccounts)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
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
                            tint = GlassAccentDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedAccount?.username ?: "Sign In",
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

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
                            .background(GlassHighlightBright.copy(0.8f), CircleShape)
                            .border(1.dp, Color.White, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "MC ${selectedProfile?.minecraftVersion ?: "N/A"}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = GlassTextPrimary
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
                            color = GlassTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${selectedProfile?.allocatedRamMb ?: 2048} MB Heap • Java ${selectedProfile?.javaVersion ?: 17}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            color = GlassTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedProfile != null) {
                            CircularGlassButton(
                                icon = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                onClick = onEditProfile,
                                size = 40.dp
                            )
                        }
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
    onEditProfile: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateVersions: () -> Unit,
    onLaunch: () -> Unit,
    onTerminate: () -> Unit,
    onCancelActiveDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    LauncherPanel(
        modifier = modifier,
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(
            title = "Launch Configuration",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedProfile != null) {
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassTextSecondary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onEditProfile)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassAccentDeep,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfilePicker)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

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

        ConcaveGlassWell(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onNavigateAccounts),
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(36.dp)
                            .background(
                                if (selectedAccount?.type == AccountType.MICROSOFT) {
                                    Brush.verticalGradient(listOf(GlassAccentBright, GlassAccent))
                                } else {
                                    Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint))
                                },
                                CircleShape
                            )
                            .border(1.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedAccount?.type == AccountType.MICROSOFT) {
                                Icons.Default.VerifiedUser
                            } else {
                                Icons.Default.AccountCircle
                            },
                            contentDescription = null,
                            tint = if (selectedAccount?.type == AccountType.MICROSOFT) Color.White else GlassAccentDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = selectedAccount?.username ?: "No Active Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary,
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
                            color = GlassTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = GlassTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (backendStatus != null) {
            Spacer(modifier = Modifier.height(10.dp))
            val ready = backendStatus.isFullyReady && isVersionInstalled
            val diagColor = if (ready) GlassSuccess else GlassWarning
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassHighlightBright.copy(0.66f), RoundedCornerShape(14.dp))
                    .border(1.dp, diagColor.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .clickable {
                        if (!isVersionInstalled) onNavigateVersions() else onNavigateSettings()
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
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
                    color = GlassTextPrimary,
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
                    LauncherProgressBanner(
                        progress = installProgress,
                        onCancel = onCancelActiveDownload
                    )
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
    ConcaveGlassWell(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GlassAccentDeep,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextMuted,
                    fontSize = 9.5.sp
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = GlassTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        cornerRadius = 20.dp,
        elevation = 8.dp,
        contentPadding = PaddingValues(13.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.35f))
                    .background(
                        Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint)),
                        CircleShape
                    )
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GlassAccentDeep,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = GlassTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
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
    onEditProfile: (GameProfile) -> Unit,
    onDeleteProfile: (GameProfile) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    GlassDialog(
        eyebrow = "GAME PROFILES",
        title = "Select Installation",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEach { profile ->
                    val isSelected = profile.id == selectedProfile?.id
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isSelected) GlassAccentSoft else GlassSurfaceMid,
                        borderColor = if (isSelected) GlassAccent else GlassHighlightBright,
                        cornerRadius = 16.dp,
                        elevation = if (isSelected) 6.dp else 3.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onSelectProfile(profile.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    color = GlassTextPrimary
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
                                        color = GlassTextSecondary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CircularGlassButton(
                                    icon = Icons.Default.Edit,
                                    contentDescription = "Edit Profile",
                                    onClick = { onEditProfile(profile) },
                                    size = 34.dp
                                )
                                if (profiles.size > 1) {
                                    CircularGlassButton(
                                        icon = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Profile",
                                        onClick = { onDeleteProfile(profile) },
                                        size = 34.dp,
                                        tint = GlassError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        actions = {
            LauncherActionButton(
                text = "New Profile",
                emphasized = false,
                onClick = onCreateNew
            )
            Spacer(modifier = Modifier.width(8.dp))
            LauncherActionButton(
                text = "Close",
                onClick = onDismiss
            )
        }
    )
}

@Composable
private fun ProfileEditorDialog(
    profile: GameProfile,
    onSave: (GameProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(profile) { mutableStateOf(profile.name) }
    var mcVersion by remember(profile) { mutableStateOf(profile.minecraftVersion) }
    var modLoader by remember(profile) { mutableStateOf(profile.modLoader) }
    var loaderVer by remember(profile) { mutableStateOf(profile.modLoaderVersion ?: "") }
    var allocatedRam by remember(profile) { mutableIntStateOf(profile.allocatedRamMb) }
    var javaVersion by remember(profile) { mutableIntStateOf(profile.javaVersion) }
    var resScale by remember(profile) { mutableIntStateOf(profile.resolutionScalePercent) }
    var jvmArgs by remember(profile) { mutableStateOf(profile.customJvmArgs) }
    var gameDir by remember(profile) { mutableStateOf(profile.gameDirectory) }

    GlassDialog(
        eyebrow = "EDIT PROFILE",
        title = profile.name,
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTextField(value = name, onValueChange = { name = it }, label = "Profile Name")
                GlassTextField(value = mcVersion, onValueChange = { mcVersion = it }, label = "Minecraft Version", monospace = true)

                Text("ModLoader", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModLoaderType.entries.forEach { loader ->
                        LauncherChipBadge(
                            label = loader.displayName,
                            selected = modLoader == loader,
                            onClick = { modLoader = loader }
                        )
                    }
                }

                if (modLoader != ModLoaderType.VANILLA) {
                    GlassTextField(
                        value = loaderVer,
                        onValueChange = { loaderVer = it },
                        label = "${modLoader.displayName} Loader Version",
                        placeholder = "e.g. 0.16.10",
                        monospace = true
                    )
                }

                Text("Java Runtime", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(8, 17, 21).forEach { ver ->
                        LauncherChipBadge(
                            label = "JRE $ver",
                            selected = javaVersion == ver,
                            onClick = { javaVersion = ver }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Memory Allocation", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                    Text("$allocatedRam MB", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassAccentDeep)
                }
                Slider(
                    value = allocatedRam.toFloat(),
                    onValueChange = { allocatedRam = it.toInt() },
                    valueRange = 1024f..8192f,
                    steps = 13,
                    colors = SliderDefaults.colors(
                        thumbColor = GlassAccent,
                        activeTrackColor = GlassAccent,
                        inactiveTrackColor = GlassRecessedTint
                    )
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Resolution Scale", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                    Text("$resScale%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassAccentDeep)
                }
                Slider(
                    value = resScale.toFloat(),
                    onValueChange = { resScale = it.toInt() },
                    valueRange = 50f..120f,
                    steps = 6,
                    colors = SliderDefaults.colors(
                        thumbColor = GlassAccent,
                        activeTrackColor = GlassAccent,
                        inactiveTrackColor = GlassRecessedTint
                    )
                )

                GlassTextField(
                    value = jvmArgs,
                    onValueChange = { jvmArgs = it },
                    label = "Custom JVM Flags",
                    singleLine = false,
                    maxLines = 2,
                    monospace = true
                )
                GlassTextField(
                    value = gameDir,
                    onValueChange = { gameDir = it },
                    label = "Custom Game Directory",
                    placeholder = "Leave empty for default .minecraft",
                    monospace = true
                )
            }
        },
        actions = {
            LauncherActionButton(text = "Cancel", emphasized = false, onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            LauncherActionButton(
                text = "Save",
                icon = Icons.Default.CheckCircle,
                onClick = {
                    onSave(
                        profile.copy(
                            name = name.ifBlank { profile.name },
                            minecraftVersion = mcVersion.ifBlank { profile.minecraftVersion },
                            modLoader = modLoader,
                            modLoaderVersion = if (modLoader == ModLoaderType.VANILLA) null else loaderVer.ifBlank { null },
                            allocatedRamMb = allocatedRam,
                            javaVersion = javaVersion,
                            resolutionScalePercent = resScale,
                            customJvmArgs = jvmArgs,
                            gameDirectory = gameDir
                        )
                    )
                }
            )
        }
    )
}

@Composable
private fun TouchControlsEditorDialog(
    controlLayout: ControlLayout,
    touchOpacity: Float,
    onTouchInput: (InputDispatchEvent) -> Unit,
    onMoveTouchControl: (String, Float, Float) -> Unit,
    onAddOrUpdateTouchControl: (ControlButtonSpec) -> Unit,
    onRemoveTouchControl: (String) -> Unit,
    onResetTouchLayout: () -> Unit,
    onDismiss: () -> Unit
) {
    var editMode by remember { mutableStateOf(true) }
    var newLabel by remember { mutableStateOf("") }
    var newKeyCodeText by remember { mutableStateOf("70") }

    GlassDialog(
        eyebrow = "INPUT OVERLAY EDITOR",
        title = "Touch Controls (${controlLayout.name})",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editMode) "Drag Mode (Move controls)" else "Test Mode (Tap keys)",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassTextPrimary
                    )
                    GlassPillSwitch(checked = editMode, onCheckedChange = { editMode = it })
                }

                ConcaveGlassWell(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    TouchControllerOverlay(
                        layout = controlLayout,
                        opacity = touchOpacity,
                        editMode = editMode,
                        onMoveButton = onMoveTouchControl,
                        onInputEvent = onTouchInput
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    GlassTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it.take(6).uppercase() },
                        label = "Key Label",
                        placeholder = "F",
                        modifier = Modifier.weight(1f)
                    )
                    GlassTextField(
                        value = newKeyCodeText,
                        onValueChange = { newKeyCodeText = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = "GLFW Code",
                        placeholder = "70",
                        monospace = true,
                        modifier = Modifier.weight(1f)
                    )
                    CircularGlassButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Add Key",
                        active = newLabel.isNotBlank(),
                        enabled = newLabel.isNotBlank(),
                        onClick = {
                            val code = newKeyCodeText.toIntOrNull() ?: 70
                            val id = "custom_${newLabel.lowercase()}_${System.currentTimeMillis() % 1000}"
                            onAddOrUpdateTouchControl(
                                ControlButtonSpec(
                                    id = id,
                                    label = newLabel.trim(),
                                    keyCode = code,
                                    isMouseButton = false,
                                    xPercent = 0.45f,
                                    yPercent = 0.35f,
                                    widthDp = 50,
                                    heightDp = 42
                                )
                            )
                            newLabel = ""
                        }
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    controlLayout.buttons.filter { it.id.startsWith("custom_") }.forEach { customBtn ->
                        LauncherChipBadge(
                            label = "× ${customBtn.label}",
                            selected = false,
                            onClick = { onRemoveTouchControl(customBtn.id) }
                        )
                    }
                }
            }
        },
        actions = {
            LauncherActionButton(
                text = "Reset",
                emphasized = false,
                onClick = onResetTouchLayout
            )
            Spacer(modifier = Modifier.width(8.dp))
            LauncherActionButton(
                text = "Done",
                onClick = onDismiss
            )
        }
    )
}
