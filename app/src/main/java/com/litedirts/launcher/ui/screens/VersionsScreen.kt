package com.litedirts.launcher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.model.VersionManifest
import com.litedirts.launcher.core.storage.DownloadTask
import com.litedirts.launcher.core.storage.DownloadTaskStatus
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.ConcaveGlassWell
import com.litedirts.launcher.ui.components.GlassDialog
import com.litedirts.launcher.ui.components.GlassTextField
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherChipBadge
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherProgressBanner
import com.litedirts.launcher.ui.components.LauncherSearchField
import com.litedirts.launcher.ui.components.LauncherSectionTitle
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassInfo
import com.litedirts.launcher.ui.theme.GlassRecessedTint
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceMid
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.GlassWarning
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily

@Composable
fun VersionsScreen(
    manifest: VersionManifest?,
    installedVersions: Set<String>,
    loaderVersions: List<ModLoaderVersion>,
    downloadTasks: List<DownloadTask>,
    installProgress: InstallProgress?,
    onInstallVersion: (MinecraftVersion) -> Unit,
    onValidateVersion: (String) -> Unit,
    onDeleteVersion: (String) -> Unit,
    onFetchLoaderVersions: (String, ModLoaderType) -> Unit,
    onInstallModLoader: (String, ModLoaderType, String) -> Unit,
    onCreateProfile: (name: String, version: String, loader: ModLoaderType, loaderVer: String?, ram: Int) -> Unit,
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onClearFinishedTasks: () -> Unit,
    onRefreshManifest: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var loaderTargetVersion by remember { mutableStateOf<String?>(null) }

    val allVersions = manifest?.versions ?: emptyList()
    val filteredVersions = remember(allVersions, searchQuery, selectedTab, installedVersions) {
        allVersions.filter { v ->
            val matchesQuery = v.id.contains(searchQuery, ignoreCase = true)
            val matchesTab = when (selectedTab) {
                0 -> v.isRelease
                1 -> v.isSnapshot
                2 -> installedVersions.contains(v.id)
                else -> true
            }
            matchesQuery && matchesTab
        }
    }

    val activeTask = downloadTasks.firstOrNull {
        it.status == DownloadTaskStatus.RUNNING || it.status == DownloadTaskStatus.PAUSED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LauncherPageHeader(
            eyebrow = "MOJANG PISTON MANIFEST",
            title = "Versions & Loaders",
            subtitle = if (manifest != null) "Latest Release: ${manifest.latestRelease} • ${installedVersions.size} installed" else "Fetching piston-meta.mojang.com..."
        ) {
            CircularGlassButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh Manifest",
                onClick = onRefreshManifest
            )
            LauncherActionButton(
                text = "New Profile",
                icon = Icons.Default.Add,
                onClick = { showCreateProfileDialog = true }
            )
        }

        AnimatedVisibility(visible = installProgress != null) {
            if (installProgress != null) {
                LauncherProgressBanner(
                    progress = installProgress,
                    onCancel = activeTask?.let { t -> { onCancelTask(t.id) } }
                )
            }
        }

        AnimatedVisibility(visible = downloadTasks.isNotEmpty()) {
            DownloadQueuePanel(
                tasks = downloadTasks,
                onPause = onPauseTask,
                onResume = onResumeTask,
                onCancel = onCancelTask,
                onRetry = onRetryTask,
                onClearFinished = onClearFinishedTasks
            )
        }

        LauncherSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Filter versions (e.g. 1.21.4, 1.20.1, 24w)..."
        )

        LauncherSegmentedSwitch(
            options = listOf("Releases", "Snapshots", "Installed (${installedVersions.size})"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        if (filteredVersions.isEmpty()) {
            LauncherPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                containerColor = GlassSurfaceLight,
                borderColor = GlassHighlightBright
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manifest == null) "Waiting for Mojang manifest..." else "No matching versions found",
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "Try refreshing the manifest or clearing your search filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GlassTextSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredVersions, key = { it.id }) { version ->
                    val isInstalled = installedVersions.contains(version.id)
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = GlassSurfaceLight,
                        borderColor = if (isInstalled) GlassSuccess.copy(alpha = 0.7f) else GlassHighlightBright,
                        cornerRadius = 18.dp,
                        elevation = 7.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = version.id,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = GlassTextPrimary
                                    )
                                    val typeColor = if (version.isRelease) GlassAccentDeep else GlassWarning
                                    Box(
                                        modifier = Modifier
                                            .background(Color.White.copy(alpha = 0.72f), CircleShape)
                                            .border(1.dp, typeColor.copy(alpha = 0.45f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = version.type.uppercase(),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                            color = typeColor
                                        )
                                    }
                                    if (version.id == manifest?.latestRelease) {
                                        Box(
                                            modifier = Modifier
                                                .background(GlassInfo.copy(alpha = 0.14f), CircleShape)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "LATEST",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                color = GlassInfo
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Released ${version.releaseTime.take(10)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = GlassTextMuted
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularGlassButton(
                                    icon = Icons.Default.Extension,
                                    contentDescription = "Install ModLoader",
                                    onClick = {
                                        loaderTargetVersion = version.id
                                        onFetchLoaderVersions(version.id, ModLoaderType.FABRIC)
                                    },
                                    size = 38.dp
                                )

                                if (isInstalled) {
                                    CircularGlassButton(
                                        icon = Icons.Default.Verified,
                                        contentDescription = "Verify Version Integrity",
                                        tint = GlassSuccess,
                                        onClick = { onValidateVersion(version.id) },
                                        size = 38.dp
                                    )
                                    CircularGlassButton(
                                        icon = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Installed Version",
                                        tint = GlassError,
                                        onClick = { onDeleteVersion(version.id) },
                                        size = 38.dp
                                    )
                                } else {
                                    LauncherActionButton(
                                        text = "Install",
                                        icon = Icons.Default.Download,
                                        emphasized = true,
                                        onClick = { onInstallVersion(version) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (loaderTargetVersion != null) {
        val gameVer = loaderTargetVersion!!
        var activeLoader by remember { mutableStateOf(ModLoaderType.FABRIC) }

        GlassDialog(
            eyebrow = "MODLOADER INSTALLER",
            title = "Minecraft $gameVer",
            onDismiss = { loaderTargetVersion = null },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ModLoaderType.FABRIC,
                            ModLoaderType.QUILT,
                            ModLoaderType.FORGE,
                            ModLoaderType.NEOFORGE
                        ).forEach { loader ->
                            LauncherChipBadge(
                                label = loader.displayName,
                                selected = activeLoader == loader,
                                onClick = {
                                    activeLoader = loader
                                    onFetchLoaderVersions(gameVer, loader)
                                }
                            )
                        }
                    }

                    if (loaderVersions.isEmpty()) {
                        ConcaveGlassWell(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "No ${activeLoader.displayName} builds returned yet for $gameVer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(loaderVersions.take(16)) { lv ->
                                LauncherPanel(
                                    containerColor = GlassSurfaceMid,
                                    borderColor = GlassHighlightBright,
                                    cornerRadius = 15.dp,
                                    elevation = 4.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lv.version,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = GlassTextPrimary
                                            )
                                            Text(
                                                text = if (lv.isStable) "Stable release" else "Beta / Latest",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (lv.isStable) GlassSuccess else GlassWarning
                                            )
                                        }
                                        LauncherActionButton(
                                            text = "Install",
                                            onClick = {
                                                onInstallModLoader(gameVer, activeLoader, lv.version)
                                                loaderTargetVersion = null
                                            }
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
                    text = "Close",
                    emphasized = false,
                    onClick = { loaderTargetVersion = null }
                )
            }
        )
    }

    if (showCreateProfileDialog) {
        var profileName by remember { mutableStateOf("") }
        var selectedVersionId by remember { mutableStateOf(manifest?.latestRelease ?: "1.20.4") }
        var selectedLoader by remember { mutableStateOf(ModLoaderType.VANILLA) }
        var allocatedRam by remember { mutableIntStateOf(3072) }

        GlassDialog(
            eyebrow = "NEW INSTALLATION",
            title = "Create Game Profile",
            onDismiss = { showCreateProfileDialog = false },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = "Profile Name",
                        placeholder = "Survival 1.21"
                    )
                    GlassTextField(
                        value = selectedVersionId,
                        onValueChange = { selectedVersionId = it },
                        label = "Minecraft Version",
                        monospace = true
                    )
                    Text("ModLoader", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModLoaderType.entries.forEach { loader ->
                            LauncherChipBadge(
                                label = loader.displayName,
                                selected = selectedLoader == loader,
                                onClick = { selectedLoader = loader }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Memory Allocation", style = MaterialTheme.typography.labelMedium, color = GlassTextSecondary)
                        Text(
                            text = "$allocatedRam MB",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = GlassAccentDeep
                        )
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
                }
            },
            actions = {
                LauncherActionButton(
                    text = "Cancel",
                    emphasized = false,
                    onClick = { showCreateProfileDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                LauncherActionButton(
                    text = "Save Profile",
                    icon = Icons.Default.CheckCircle,
                    onClick = {
                        onCreateProfile(profileName, selectedVersionId, selectedLoader, null, allocatedRam)
                        showCreateProfileDialog = false
                    }
                )
            }
        )
    }
}

@Composable
private fun DownloadQueuePanel(
    tasks: List<DownloadTask>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onClearFinished: () -> Unit
) {
    LauncherPanel(
        modifier = Modifier.fillMaxWidth(),
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        LauncherSectionTitle(
            title = "Download Queue (${tasks.size})",
            trailing = {
                LauncherActionButton(
                    text = "Clear Done",
                    emphasized = false,
                    onClick = onClearFinished
                )
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tasks.take(4).forEach { task ->
                ConcaveGlassWell(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = GlassTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = task.errorMessage ?: "${task.status.name} • ${task.progress.stage}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                color = when (task.status) {
                                    DownloadTaskStatus.FAILED -> GlassError
                                    DownloadTaskStatus.COMPLETED -> GlassSuccess
                                    else -> GlassTextSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            when (task.status) {
                                DownloadTaskStatus.RUNNING -> CircularGlassButton(
                                    icon = Icons.Default.Pause,
                                    contentDescription = "Pause",
                                    onClick = { onPause(task.id) },
                                    size = 32.dp
                                )
                                DownloadTaskStatus.PAUSED -> CircularGlassButton(
                                    icon = Icons.Default.PlayArrow,
                                    contentDescription = "Resume",
                                    onClick = { onResume(task.id) },
                                    size = 32.dp
                                )
                                DownloadTaskStatus.FAILED, DownloadTaskStatus.CANCELLED -> CircularGlassButton(
                                    icon = Icons.Default.Refresh,
                                    contentDescription = "Retry",
                                    onClick = { onRetry(task.id) },
                                    size = 32.dp
                                )
                                else -> Unit
                            }
                            if (task.status == DownloadTaskStatus.QUEUED ||
                                task.status == DownloadTaskStatus.RUNNING ||
                                task.status == DownloadTaskStatus.PAUSED
                            ) {
                                CircularGlassButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = "Cancel",
                                    tint = GlassError,
                                    onClick = { onCancel(task.id) },
                                    size = 32.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
