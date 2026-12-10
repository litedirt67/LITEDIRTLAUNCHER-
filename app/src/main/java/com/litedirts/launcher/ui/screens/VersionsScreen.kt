package com.litedirts.launcher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.model.VersionManifest
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface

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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Minecraft Versions", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (manifest != null) "Latest Release: ${manifest.latestRelease}" else "Fetching piston-meta.mojang.com...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onRefreshManifest) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Manifest")
                }
                Button(
                    onClick = { showCreateProfileDialog = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Profile")
                }
            }
        }

        if (installProgress != null) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = NebulaSurface),
                border = BorderStroke(1.dp, NebulaAccent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${installProgress.stage} (${installProgress.completedItems}/${installProgress.totalItems})",
                        style = MaterialTheme.typography.labelMedium,
                        color = NebulaAccentBright
                    )
                    LinearProgressIndicator(progress = { installProgress.fraction }, modifier = Modifier.fillMaxWidth())
                    Text(installProgress.currentFile, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search version (1.20.4, 1.21, 1.16.5)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Releases") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Snapshots") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Installed (${installedVersions.size})") })
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredVersions, key = { it.id }) { version ->
                val isInstalled = installedVersions.contains(version.id)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NebulaBorder),
                    colors = CardDefaults.cardColors(containerColor = NebulaSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(version.id, style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = NebulaAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = version.type.uppercase(),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NebulaAccentBright
                                    )
                                }
                            }
                            Text(
                                text = "Released ${version.releaseTime.take(10)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    loaderTargetVersion = version.id
                                    onFetchLoaderVersions(version.id, ModLoaderType.FABRIC)
                                },
                                enabled = installProgress == null,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Loaders")
                            }

                            if (isInstalled) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NebulaSuccess.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = NebulaSuccess)
                                        Text("Installed", style = MaterialTheme.typography.labelMedium, color = NebulaSuccess)
                                    }
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { onInstallVersion(version) },
                                    enabled = installProgress == null,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Install")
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
            title = { Text("Install ModLoader for $gameVer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ModLoaderType.FABRIC, ModLoaderType.QUILT, ModLoaderType.FORGE, ModLoaderType.NEOFORGE).forEach { loader ->
                            FilterChip(
                                selected = activeLoader == loader,
                                onClick = {
                                    activeLoader = loader
                                    onFetchLoaderVersions(gameVer, loader)
                                },
                                label = { Text(loader.displayName) }
                            )
                        }
                    }

                    if (loaderVersions.isEmpty()) {
                        Text(
                            "No ${activeLoader.displayName} builds returned yet for $gameVer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(loaderVersions.take(12)) { lv ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(lv.version, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text(if (lv.isStable) "Stable" else "Beta/Latest", style = MaterialTheme.typography.bodySmall)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onInstallModLoader(gameVer, activeLoader, lv.version)
                                            loaderTargetVersion = null
                                        }
                                    ) {
                                        Text("Install")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { loaderTargetVersion = null }) { Text("Close") }
            }
        )
    }

    // Create Profile Dialog
    if (showCreateProfileDialog) {
        var profileName by remember { mutableStateOf("") }
        var selectedVersionId by remember { mutableStateOf(manifest?.latestRelease ?: "1.20.4") }
        var selectedLoader by remember { mutableStateOf(ModLoaderType.VANILLA) }
        var allocatedRam by remember { mutableIntStateOf(3072) }

        AlertDialog(
            onDismissRequest = { showCreateProfileDialog = false },
            title = { Text("Create Game Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = selectedVersionId,
                        onValueChange = { selectedVersionId = it },
                        label = { Text("Minecraft Version") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("ModLoader", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ModLoaderType.entries.forEach { loader ->
                            FilterChip(
                                selected = selectedLoader == loader,
                                onClick = { selectedLoader = loader },
                                label = { Text(loader.displayName) }
                            )
                        }
                    }
                    Text("RAM: $allocatedRam MB", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = allocatedRam.toFloat(),
                        onValueChange = { allocatedRam = it.toInt() },
                        valueRange = 1024f..8192f,
                        steps = 13
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProfile(profileName, selectedVersionId, selectedLoader, null, allocatedRam)
                        showCreateProfileDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProfileDialog = false }) { Text("Cancel") }
            }
        )
    }
}
