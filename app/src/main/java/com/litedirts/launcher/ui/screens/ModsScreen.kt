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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.GlassPillSwitch
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassDropShadow
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceTint
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily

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
            CircularGlassButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh",
                onClick = onRefresh
            )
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                containerColor = GlassSurfaceLight,
                borderColor = GlassHighlightBright
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .shadow(6.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.35f))
                                .background(
                                    Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint)),
                                    CircleShape
                                )
                                .border(1.2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                                tint = GlassAccent
                            )
                        }
                        Text(
                            text = "No files in $categoryFolderName",
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary
                        )
                        Text(
                            text = "Tap Import to copy ${if (selectedCategory == ModType.MOD) ".jar mod" else ".zip pack"} archives into this profile.",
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
                items(activeItems, key = { it.id }) { item ->
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = GlassSurfaceLight,
                        borderColor = if (item.isEnabled) GlassHighlightBright else GlassSurfaceTint,
                        cornerRadius = 18.dp,
                        elevation = if (item.isEnabled) 8.dp else 4.dp,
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
                                        .size(40.dp)
                                        .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.3f))
                                        .background(
                                            if (item.isEnabled) {
                                                Brush.verticalGradient(listOf(GlassAccentBright, GlassAccent))
                                            } else {
                                                Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint))
                                            },
                                            CircleShape
                                        )
                                        .border(1.1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Extension,
                                        contentDescription = null,
                                        tint = if (item.isEnabled) Color.White else GlassTextMuted,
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
                                            color = if (item.isEnabled) GlassTextPrimary else GlassTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusPill(
                                            label = if (item.isEnabled) "ON" else "OFF",
                                            color = if (item.isEnabled) GlassSuccess else GlassTextMuted
                                        )
                                    }
                                    val verText = item.version?.let { "v$it • " } ?: ""
                                    Text(
                                        text = "$verText${(item.sizeBytes / 1024).coerceAtLeast(1)} KB • ${item.fileName}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = GlassTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    item.description?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GlassTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassPillSwitch(
                                    checked = item.isEnabled,
                                    onCheckedChange = { onToggleItem(item) }
                                )
                                CircularGlassButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = GlassError,
                                    onClick = { onDeleteItem(item) },
                                    size = 36.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
