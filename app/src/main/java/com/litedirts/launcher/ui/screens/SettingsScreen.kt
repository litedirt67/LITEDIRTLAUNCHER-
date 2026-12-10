package com.litedirts.launcher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.RendererBackend
import com.litedirts.launcher.runtime.JavaRuntimeInfo
import com.litedirts.launcher.runtime.NativeBackendStatus
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    javaRuntimes: List<JavaRuntimeInfo>,
    backendStatus: NativeBackendStatus?,
    isBusy: Boolean,
    onSaveSettings: (LauncherSettings) -> Unit,
    onDownloadRuntime: (Int) -> Unit
) {
    var maxRam by remember(settings) { mutableIntStateOf(settings.maxRamMb) }
    var minRam by remember(settings) { mutableIntStateOf(settings.minRamMb) }
    var selectedRenderer by remember(settings) { mutableStateOf(settings.renderer) }
    var resolutionScale by remember(settings) { mutableIntStateOf(settings.resolutionScale) }
    var jvmFlags by remember(settings) { mutableStateOf(settings.customJvmFlags) }
    var customGameDir by remember(settings) { mutableStateOf(settings.customGameDirectory) }
    var autoJava by remember(settings) { mutableStateOf(settings.autoSelectJava) }
    var checkHash by remember(settings) { mutableStateOf(settings.checkGameHash) }
    var touchOpacity by remember(settings) { mutableFloatStateOf(settings.touchControlsOpacity) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Launcher & Runtime Settings", style = MaterialTheme.typography.titleLarge)
                Text(
                    "RAM, renderer, JVM, Java runtimes, and native backend",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            maxRamMb = maxRam,
                            minRamMb = minRam.coerceAtMost(maxRam),
                            renderer = selectedRenderer,
                            resolutionScale = resolutionScale,
                            customJvmFlags = jvmFlags,
                            customGameDirectory = customGameDir,
                            autoSelectJava = autoJava,
                            checkGameHash = checkHash,
                            touchControlsOpacity = touchOpacity
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
        }

        // Memory
        SettingsSectionCard(title = "Memory Allocation (-Xmx / -Xms)") {
            Text("Max Heap (-Xmx): $maxRam MB", style = MaterialTheme.typography.bodyMedium, color = NebulaAccentBright)
            Slider(
                value = maxRam.toFloat(),
                onValueChange = { maxRam = it.toInt() },
                valueRange = 1024f..8192f,
                steps = 13
            )
            Text("Initial Heap (-Xms): $minRam MB", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = minRam.toFloat(),
                onValueChange = { minRam = it.toInt() },
                valueRange = 512f..4096f,
                steps = 6
            )
        }

        // Renderer
        SettingsSectionCard(title = "Graphics Translation Backend") {
            RendererBackend.entries.forEach { backend ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedRenderer == backend,
                        onClick = { selectedRenderer = backend }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(backend.displayName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(backend.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Resolution & Touch Opacity
        SettingsSectionCard(title = "Display & Touch Controls") {
            Text("Resolution Scale: $resolutionScale%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = resolutionScale.toFloat(),
                onValueChange = { resolutionScale = it.toInt() },
                valueRange = 50f..120f,
                steps = 6
            )
            Text("Touch Overlay Opacity: ${(touchOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = touchOpacity,
                onValueChange = { touchOpacity = it },
                valueRange = 0.2f..1.0f
            )
        }

        // JVM & Game Directory
        SettingsSectionCard(title = "JVM Flags & Game Directory") {
            OutlinedTextField(
                value = jvmFlags,
                onValueChange = { jvmFlags = it },
                label = { Text("Custom JVM Arguments") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            OutlinedTextField(
                value = customGameDir,
                onValueChange = { customGameDir = it },
                label = { Text("Custom .minecraft Directory (Optional)") },
                placeholder = { Text("Default: app internal .minecraft") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-select Java version per release", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = autoJava, onCheckedChange = { autoJava = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify SHA-1 file checksums", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = checkHash, onCheckedChange = { checkHash = it })
            }
        }

        // Java Runtime Manager
        SettingsSectionCard(title = "Java Runtime Manager (OpenJDK 8 / 17 / 21)") {
            javaRuntimes.forEach { rt ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rt.displayName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (rt.isExecutable) "Ready (${rt.javaBinary.name})" else "Not installed locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rt.isExecutable) NebulaSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { onDownloadRuntime(rt.majorVersion) },
                        enabled = !isBusy && !rt.isExecutable,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (rt.isExecutable) "Ready" else "Fetch")
                    }
                }
            }
        }

        // Native Libraries Inspection
        if (backendStatus != null) {
            SettingsSectionCard(title = "Android Native Libraries (${backendStatus.abi})") {
                backendStatus.checks.forEach { check ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (check.isPresent) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (check.isPresent) NebulaSuccess else NebulaError,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(check.libraryName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(check.purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NebulaBorder),
        colors = CardDefaults.cardColors(containerColor = NebulaSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
