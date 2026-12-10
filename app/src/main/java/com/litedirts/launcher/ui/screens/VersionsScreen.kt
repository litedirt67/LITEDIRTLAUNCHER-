package com.litedirts.launcher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.model.VersionManifest
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherChipBadge
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherProgressBanner
import com.litedirts.launcher.ui.components.LauncherSearchField
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaAccentContainer
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaBorderSubtle
import com.litedirts.launcher.ui.theme.NebulaInfo
import com.litedirts.launcher.ui.theme.NebulaRail
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
import com.litedirts.launcher.ui.theme.NebulaSurfaceElevated
import com.litedirts.launcher.ui.theme.NebulaTextMuted
import com.litedirts.launcher.ui.theme.NebulaTextPrimary
import com.litedirts.launcher.ui.theme.NebulaTextSecondary
import com.litedirts.launcher.ui.theme.NebulaWarning

@Composable
fun VersionsScreen(
    manifest: VersionManifest?,
    installedVersions: Set<String>,
    loaderVersions: List<ModLoaderVersion>,
    installProgress: InstallProgress?,
    onInstallVersion: (MinecraftVersion) -> Unit,
    onFetchLoaderVersions: (String, ModLoaderType) -> Unit,
    onInstallModLoader: (String, ModLoaderType, String) -> Unit,
    onCreateProfile: (name: String, version: String, loader: ModLoaderType, loaderVer: String?, ram: Int) -> Unit,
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
            Box(
                modifier = Modifier
                    .background(NebulaSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, NebulaBorder, RoundedCornerShape(10.dp))
            ) {
                IconButton(onClick = onRefreshManifest, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Manifest",
                        tint = NebulaTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            LauncherActionButton(
                text = "New Profile",
                icon = Icons.Default.Add,
                onClick = { showCreateProfileDialog = true }
            )
        }

        AnimatedVisibility(visible = installProgress != null) {
            if (installProgress != null) {
                LauncherProgressBanner(progress = installProgress)
            }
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
                modifier = Modifier.fillMaxWidth().weight(1f),
                containerColor = NebulaSurface,
                borderColor = NebulaBorderSubtle
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (manifest == null) "Waiting for Mojang manifest..." else "No matching versions found",
                            style = MaterialTheme.typography.titleMedium,
                            color = NebulaTextPrimary
                        )
                        Text(
                            text = "Try refreshing the manifest or clearing your search filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NebulaTextSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredVersions, key = { it.id }) { version ->
                    val isInstalled = installedVersions.contains(version.id)
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = NebulaSurface,
                        borderColor = if (isInstalled) NebulaSuccess.copy(alpha = 0.35f) else NebulaBorder,
                        cornerRadius = 13.dp,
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
                                        color = NebulaTextPrimary
                                    )
                                    val typeColor = if (version.isRelease) NebulaAccentBright else NebulaWarning
                                    Box(
                                        modifier = Modifier
                                            .background(typeColor.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                            .border(1.dp, typeColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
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
                                                .background(NebulaInfo.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "LATEST",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                color = NebulaInfo
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Released ${version.releaseTime.take(10)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = NebulaTextMuted
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LauncherActionButton(
                                    text = "Loaders",
                                    icon = Icons.Default.Extension,
                                    emphasized = false,
                                    enabled = installProgress == null,
                                    onClick = {
                                        loaderTargetVersion = version.id
                                        onFetchLoaderVersions(version.id, ModLoaderType.FABRIC)
                                    }
                                )

                                if (isInstalled) {
                                    StatusPill(
                                        label = "Installed",
                                        color = NebulaSuccess
                                    )
                                } else {
                                    LauncherActionButton(
                                        text = "Install",
                                        icon = Icons.Default.Download,
                                        emphasized = true,
                                        enabled = installProgress == null,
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

    // ModLoader Installer Dialog
    if (loaderTargetVersion != null) {
        val gameVer = loaderTargetVersion!!
        var activeLoader by remember { mutableStateOf(ModLoaderType.FABRIC) }

        AlertDialog(
            onDismissRequest = { loaderTargetVersion = null },
            containerColor = NebulaSurface,
            titleContentColor = NebulaTextPrimary,
            textContentColor = NebulaTextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("MODLOADER INSTALLER", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                    Text("Minecraft $gameVer", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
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
                        LauncherPanel(
                            containerColor = NebulaRail,
                            borderColor = NebulaBorderSubtle,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "No ${activeLoader.displayName} builds returned yet for $gameVer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NebulaTextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(loaderVersions.take(16)) { lv ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NebulaRail,
                                    border = BorderStroke(1.dp, NebulaBorderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lv.version,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = NebulaTextPrimary
                                            )
                                            Text(
                                                text = if (lv.isStable) "Stable release" else "Beta / Latest",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (lv.isStable) NebulaSuccess else NebulaWarning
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
            confirmButton = {
                TextButton(onClick = { loaderTargetVersion = null }) {
                    Text("Close", color = NebulaTextPrimary)
                }
            }
        )
    }

    // Create Profile Dialog
    if (showCreateProfileDialog) {
        var profileName by remember { mutableStateOf("") }
        var selectedVersionId by remember { mutableStateOf(manifest?.latestRelease ?: "1.20.4") }
        var selectedLoader by remember { mutableStateOf(ModLoaderType.VANILLA) }
        var allocatedRam by remember { mutableIntStateOf(3072) }

        val textFieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NebulaAccent,
            unfocusedBorderColor = NebulaBorder,
            focusedContainerColor = NebulaRail,
            unfocusedContainerColor = NebulaRail,
            focusedTextColor = NebulaTextPrimary,
            unfocusedTextColor = NebulaTextPrimary,
            focusedLabelColor = NebulaAccentBright,
            unfocusedLabelColor = NebulaTextSecondary
        )

        AlertDialog(
            onDismissRequest = { showCreateProfileDialog = false },
            containerColor = NebulaSurface,
            titleContentColor = NebulaTextPrimary,
            textContentColor = NebulaTextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("NEW INSTALLATION", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                    Text("Create Game Profile", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = selectedVersionId,
                        onValueChange = { selectedVersionId = it },
                        label = { Text("Minecraft Version") },
                        singleLine = true,
                        colors = textFieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("ModLoader", style = MaterialTheme.typography.labelMedium, color = NebulaTextSecondary)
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
                        Text("Memory Allocation", style = MaterialTheme.typography.labelMedium, color = NebulaTextSecondary)
                        Text(
                            text = "$allocatedRam MB",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NebulaAccentBright
                        )
                    }
                    Slider(
                        value = allocatedRam.toFloat(),
                        onValueChange = { allocatedRam = it.toInt() },
                        valueRange = 1024f..8192f,
                        steps = 13,
                        colors = SliderDefaults.colors(
                            thumbColor = NebulaAccentBright,
                            activeTrackColor = NebulaAccent,
                            inactiveTrackColor = NebulaSurfaceElevated
                        )
                    )
                }
            },
            confirmButton = {
                LauncherActionButton(
                    text = "Save Profile",
                    icon = Icons.Default.CheckCircle,
                    onClick = {
                        onCreateProfile(profileName, selectedVersionId, selectedLoader, null, allocatedRam)
                        showCreateProfileDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateProfileDialog = false }) {
                    Text("Cancel", color = NebulaTextSecondary)
                }
            }
        )
    }
}
