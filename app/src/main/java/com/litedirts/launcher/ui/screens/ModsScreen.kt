package com.litedirts.launcher.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaAccentContainer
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

@Composable
fun ModsScreen(
    mods: List<ModItem>,
    shaders: List<ModItem>,
    resourcePacks: List<ModItem>,
    onImportFile: (Uri, ModType) -> Unit,
    onToggleItem: (ModItem) -> Unit,
    onDeleteItem: (ModItem) -> Unit,
    onRefresh: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(ModType.MOD) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFile(uri, selectedCategory)
        }
    }

    val activeItems = when (selectedCategory) {
        ModType.MOD -> mods
        ModType.SHADER -> shaders
        ModType.RESOURCE_PACK -> resourcePacks
    }

    val categoryFolderName = when (selectedCategory) {
        ModType.MOD -> ".minecraft/mods"
        ModType.SHADER -> ".minecraft/shaderpacks"
        ModType.RESOURCE_PACK -> ".minecraft/resourcepacks"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LauncherPageHeader(
            eyebrow = "GAME CONTENT",
            title = "Mods, Shaders & Packs",
            subtitle = "Active directory: $categoryFolderName"
        ) {
            Box(
                modifier = Modifier
                    .background(NebulaSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, NebulaBorder, RoundedCornerShape(10.dp))
            ) {
                IconButton(onClick = onRefresh, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = NebulaTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            LauncherActionButton(
                text = "Import",
                icon = Icons.Default.Add,
                onClick = {
                    val mimeTypes = if (selectedCategory == ModType.MOD) {
                        arrayOf("application/java-archive", "application/octet-stream", "*/*")
                    } else {
                        arrayOf("application/zip", "*/*")
                    }
                    filePicker.launch(mimeTypes)
                }
            )
        }

        LauncherSegmentedSwitch(
            options = listOf(
                "Mods (${mods.size})",
                "Shaders (${shaders.size})",
                "Packs (${resourcePacks.size})"
            ),
            selectedIndex = selectedCategory.ordinal,
            onSelect = { idx -> selectedCategory = ModType.entries[idx] }
        )

        if (activeItems.isEmpty()) {
            LauncherPanel(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                containerColor = NebulaSurface,
                borderColor = NebulaBorderSubtle
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .background(NebulaAccentContainer, RoundedCornerShape(14.dp))
                                .border(1.dp, NebulaAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                                tint = NebulaAccentBright
                            )
                        }
                        Text(
                            text = "No files in $categoryFolderName",
                            style = MaterialTheme.typography.titleMedium,
                            color = NebulaTextPrimary
                        )
                        Text(
                            text = "Tap Import to copy ${if (selectedCategory == ModType.MOD) ".jar mod" else ".zip pack"} archives into this profile.",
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
                items(activeItems, key = { it.id }) { item ->
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = NebulaSurface,
                        borderColor = if (item.isEnabled) NebulaBorder else NebulaBorderSubtle,
                        cornerRadius = 13.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (item.isEnabled) NebulaAccentContainer else NebulaRail,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (item.isEnabled) NebulaAccent.copy(alpha = 0.4f) else NebulaBorderSubtle,
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Extension,
                                        contentDescription = null,
                                        tint = if (item.isEnabled) NebulaAccentBright else NebulaTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (item.isEnabled) NebulaTextPrimary else NebulaTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusPill(
                                            label = if (item.isEnabled) "ON" else "OFF",
                                            color = if (item.isEnabled) NebulaSuccess else NebulaTextMuted
                                        )
                                    }
                                    val verText = item.version?.let { "v$it • " } ?: ""
                                    Text(
                                        text = "$verText${(item.sizeBytes / 1024).coerceAtLeast(1)} KB • ${item.fileName}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = NebulaTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    item.description?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NebulaTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Switch(
                                    checked = item.isEnabled,
                                    onCheckedChange = { onToggleItem(item) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NebulaAccent,
                                        uncheckedThumbColor = NebulaTextMuted,
                                        uncheckedTrackColor = NebulaSurfaceElevated,
                                        uncheckedBorderColor = NebulaBorder
                                    )
                                )
                                IconButton(onClick = { onDeleteItem(item) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = NebulaError
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
