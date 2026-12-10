package com.litedirts.launcher.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaSurface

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
            Column(modifier = Modifier.weight(1f)) {
                Text("Mods, Shaders & Packs", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Manage .minecraft content directories",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
                Button(
                    onClick = {
                        val mimeTypes = if (selectedCategory == ModType.MOD) {
                            arrayOf("application/java-archive", "application/octet-stream", "*/*")
                        } else {
                            arrayOf("application/zip", "*/*")
                        }
                        filePicker.launch(mimeTypes)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import")
                }
            }
        }

        TabRow(selectedTabIndex = selectedCategory.ordinal) {
            Tab(selected = selectedCategory == ModType.MOD, onClick = { selectedCategory = ModType.MOD }, text = { Text("Mods (${mods.size})") })
            Tab(selected = selectedCategory == ModType.SHADER, onClick = { selectedCategory = ModType.SHADER }, text = { Text("Shaders (${shaders.size})") })
            Tab(selected = selectedCategory == ModType.RESOURCE_PACK, onClick = { selectedCategory = ModType.RESOURCE_PACK }, text = { Text("Packs (${resourcePacks.size})") })
        }

        if (activeItems.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Directory is empty", fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Tap Import to add ${selectedCategory.name.lowercase()} files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeItems, key = { it.id }) { item ->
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
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                val verText = item.version?.let { "v$it - " } ?: ""
                                Text(
                                    text = "$verText${(item.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                item.description?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Switch(checked = item.isEnabled, onCheckedChange = { onToggleItem(item) })
                                IconButton(onClick = { onDeleteItem(item) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NebulaError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
