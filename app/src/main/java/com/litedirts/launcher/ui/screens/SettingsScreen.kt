package com.litedirts.launcher.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.RendererBackend
import com.litedirts.launcher.core.storage.StorageBreakdown
import com.litedirts.launcher.runtime.JavaRuntimeInfo
import com.litedirts.launcher.runtime.NativeBackendStatus
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.ConcaveGlassWell
import com.litedirts.launcher.ui.components.GlassPillSwitch
import com.litedirts.launcher.ui.components.GlassTextField
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSectionTitle
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassAccentSoft
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassRecessedTint
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.GlassWarning
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    javaRuntimes: List<JavaRuntimeInfo>,
    backendStatus: NativeBackendStatus?,
    storageBreakdown: StorageBreakdown?,
    isBusy: Boolean,
    onSaveSettings: (LauncherSettings) -> Unit,
    onDownloadRuntime: (Int) -> Unit,
    onImportRuntimeArchive: (Uri, Int) -> Unit,
    onDeleteRuntime: (Int) -> Unit,
    onPruneTempFiles: () -> Unit,
    onClearAllLogs: () -> Unit,
    onRefreshStorage: () -> Unit
) {
    var maxRam by remember(settings) { mutableIntStateOf(settings.maxRamMb) }
    var minRam by remember(settings) { mutableIntStateOf(settings.minRamMb) }
    var selectedRenderer by remember(settings) { mutableStateOf(settings.renderer) }
    var resolutionScale by remember(settings) { mutableIntStateOf(settings.resolutionScale) }
    var enableVsync by remember(settings) { mutableStateOf(settings.enableVsync) }
    var jvmFlags by remember(settings) { mutableStateOf(settings.customJvmFlags) }
    var customGameDir by remember(settings) { mutableStateOf(settings.customGameDirectory) }
    var autoJava by remember(settings) { mutableStateOf(settings.autoSelectJava) }
    var checkHash by remember(settings) { mutableStateOf(settings.checkGameHash) }
    var touchOpacity by remember(settings) { mutableFloatStateOf(settings.touchControlsOpacity) }
    var mouseSensitivity by remember(settings) { mutableFloatStateOf(settings.mouseSensitivity) }
    var importTargetJava by remember { mutableIntStateOf(17) }

    val jreArchivePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportRuntimeArchive(uri, importTargetJava)
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LauncherPageHeader(
            eyebrow = "ENGINE & ENVIRONMENT",
            title = "Runtime & JVM Settings",
            subtitle = "Memory heap, graphics translation, Java runtimes, and storage"
        ) {
            LauncherActionButton(
                text = "Save",
                icon = Icons.Default.Save,
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            maxRamMb = maxRam,
                            minRamMb = minRam.coerceAtMost(maxRam),
                            renderer = selectedRenderer,
                            resolutionScale = resolutionScale,
                            enableVsync = enableVsync,
                            customJvmFlags = jvmFlags,
                            customGameDirectory = customGameDir,
                            autoSelectJava = autoJava,
                            checkGameHash = checkHash,
                            touchControlsOpacity = touchOpacity,
                            mouseSensitivity = mouseSensitivity
                        )
                    )
                }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 720.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MemoryAllocationPanel(
                            maxRam = maxRam,
                            minRam = minRam,
                            onMaxRamChange = { maxRam = it },
                            onMinRamChange = { minRam = it }
                        )
                        RendererSelectionPanel(
                            selectedRenderer = selectedRenderer,
                            onSelectRenderer = { selectedRenderer = it }
                        )
                        DisplayControlsPanel(
                            resolutionScale = resolutionScale,
                            touchOpacity = touchOpacity,
                            mouseSensitivity = mouseSensitivity,
                            enableVsync = enableVsync,
                            onResolutionChange = { resolutionScale = it },
                            onTouchOpacityChange = { touchOpacity = it },
                            onMouseSensitivityChange = { mouseSensitivity = it },
                            onVsyncChange = { enableVsync = it }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        JvmArgumentsPanel(
                            jvmFlags = jvmFlags,
                            customGameDir = customGameDir,
                            autoJava = autoJava,
                            checkHash = checkHash,
                            onJvmFlagsChange = { jvmFlags = it },
                            onCustomDirChange = { customGameDir = it },
                            onAutoJavaChange = { autoJava = it },
                            onCheckHashChange = { checkHash = it }
                        )
                        JavaRuntimePanel(
                            javaRuntimes = javaRuntimes,
                            isBusy = isBusy,
                            onDownloadRuntime = onDownloadRuntime,
                            onImportArchive = { major ->
                                importTargetJava = major
                                jreArchivePicker.launch(arrayOf("*/*"))
                            },
                            onDeleteRuntime = onDeleteRuntime
                        )
                        StorageManagementPanel(
                            breakdown = storageBreakdown,
                            onRefresh = onRefreshStorage,
                            onPruneTemp = onPruneTempFiles,
                            onClearLogs = onClearAllLogs
                        )
                        if (backendStatus != null) {
                            NativeLibrariesPanel(backendStatus = backendStatus)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    MemoryAllocationPanel(
                        maxRam = maxRam,
                        minRam = minRam,
                        onMaxRamChange = { maxRam = it },
                        onMinRamChange = { minRam = it }
                    )
                    RendererSelectionPanel(
                        selectedRenderer = selectedRenderer,
                        onSelectRenderer = { selectedRenderer = it }
                    )
                    DisplayControlsPanel(
                        resolutionScale = resolutionScale,
                        touchOpacity = touchOpacity,
                        mouseSensitivity = mouseSensitivity,
                        enableVsync = enableVsync,
                        onResolutionChange = { resolutionScale = it },
                        onTouchOpacityChange = { touchOpacity = it },
                        onMouseSensitivityChange = { mouseSensitivity = it },
                        onVsyncChange = { enableVsync = it }
                    )
                    JvmArgumentsPanel(
                        jvmFlags = jvmFlags,
                        customGameDir = customGameDir,
                        autoJava = autoJava,
                        checkHash = checkHash,
                        onJvmFlagsChange = { jvmFlags = it },
                        onCustomDirChange = { customGameDir = it },
                        onAutoJavaChange = { autoJava = it },
                        onCheckHashChange = { checkHash = it }
                    )
                    JavaRuntimePanel(
                        javaRuntimes = javaRuntimes,
                        isBusy = isBusy,
                        onDownloadRuntime = onDownloadRuntime,
                        onImportArchive = { major ->
                            importTargetJava = major
                            jreArchivePicker.launch(arrayOf("*/*"))
                        },
                        onDeleteRuntime = onDeleteRuntime
                    )
                    StorageManagementPanel(
                        breakdown = storageBreakdown,
                        onRefresh = onRefreshStorage,
                        onPruneTemp = onPruneTempFiles,
                        onClearLogs = onClearAllLogs
                    )
                    if (backendStatus != null) {
                        NativeLibrariesPanel(backendStatus = backendStatus)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryAllocationPanel(
    maxRam: Int,
    minRam: Int,
    onMaxRamChange: (Int) -> Unit,
    onMinRamChange: (Int) -> Unit
) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Memory Allocation")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Max Heap (-Xmx)", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                Text("$maxRam MB", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GlassAccentDeep)
            }
            Slider(
                value = maxRam.toFloat(),
                onValueChange = { onMaxRamChange(it.toInt()) },
                valueRange = 1024f..8192f,
                steps = 13,
                colors = SliderDefaults.colors(
                    thumbColor = GlassAccent,
                    activeTrackColor = GlassAccent,
                    inactiveTrackColor = GlassRecessedTint
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Initial Heap (-Xms)", style = MaterialTheme.typography.bodySmall, color = GlassTextSecondary)
                Text("$minRam MB", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassTextPrimary)
            }
            Slider(
                value = minRam.toFloat(),
                onValueChange = { onMinRamChange(it.toInt()) },
                valueRange = 512f..4096f,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = GlassAccent,
                    activeTrackColor = GlassAccent,
                    inactiveTrackColor = GlassRecessedTint
                )
            )
        }
    }
}

@Composable
private fun RendererSelectionPanel(
    selectedRenderer: RendererBackend,
    onSelectRenderer: (RendererBackend) -> Unit
) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Graphics Translation Backend")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RendererBackend.entries.forEach { backend ->
                val selected = selectedRenderer == backend
                ConcaveGlassWell(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectRenderer(backend) },
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (selected) Modifier.background(GlassAccentSoft.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(4.dp)
                                else Modifier
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .border(
                                    width = if (selected) 5.5.dp else 1.5.dp,
                                    color = if (selected) GlassAccent else GlassTextMuted,
                                    shape = CircleShape
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(backend.displayName, style = MaterialTheme.typography.titleMedium, color = GlassTextPrimary)
                            Text(backend.description, style = MaterialTheme.typography.bodySmall, color = GlassTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayControlsPanel(
    resolutionScale: Int,
    touchOpacity: Float,
    mouseSensitivity: Float,
    enableVsync: Boolean,
    onResolutionChange: (Int) -> Unit,
    onTouchOpacityChange: (Float) -> Unit,
    onMouseSensitivityChange: (Float) -> Unit,
    onVsyncChange: (Boolean) -> Unit
) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Display & Input Controls")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Render Resolution Scale", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                Text("$resolutionScale%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassAccentDeep)
            }
            Slider(
                value = resolutionScale.toFloat(),
                onValueChange = { onResolutionChange(it.toInt()) },
                valueRange = 50f..120f,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = GlassAccent,
                    activeTrackColor = GlassAccent,
                    inactiveTrackColor = GlassRecessedTint
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Touch Overlay Opacity", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                Text("${(touchOpacity * 100).toInt()}%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassAccentDeep)
            }
            Slider(
                value = touchOpacity,
                onValueChange = onTouchOpacityChange,
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = GlassAccent,
                    activeTrackColor = GlassAccent,
                    inactiveTrackColor = GlassRecessedTint
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mouse / Aim Sensitivity", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                Text(String.format("%.1fx", mouseSensitivity), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GlassAccentDeep)
            }
            Slider(
                value = mouseSensitivity,
                onValueChange = onMouseSensitivityChange,
                valueRange = 0.4f..2.5f,
                colors = SliderDefaults.colors(
                    thumbColor = GlassAccent,
                    activeTrackColor = GlassAccent,
                    inactiveTrackColor = GlassRecessedTint
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Renderer VSync", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                GlassPillSwitch(checked = enableVsync, onCheckedChange = onVsyncChange)
            }
        }
    }
}

@Composable
private fun JvmArgumentsPanel(
    jvmFlags: String,
    customGameDir: String,
    autoJava: Boolean,
    checkHash: Boolean,
    onJvmFlagsChange: (String) -> Unit,
    onCustomDirChange: (String) -> Unit,
    onAutoJavaChange: (Boolean) -> Unit,
    onCheckHashChange: (Boolean) -> Unit
) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "JVM Flags & Directory")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassTextField(
                value = jvmFlags,
                onValueChange = onJvmFlagsChange,
                label = "Custom JVM Arguments",
                singleLine = false,
                maxLines = 3,
                monospace = true
            )
            GlassTextField(
                value = customGameDir,
                onValueChange = onCustomDirChange,
                label = "Custom .minecraft Directory (Optional)",
                placeholder = "Default: app internal .minecraft",
                monospace = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-select Java version per release", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                GlassPillSwitch(checked = autoJava, onCheckedChange = onAutoJavaChange)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify SHA-1 file checksums", style = MaterialTheme.typography.bodyMedium, color = GlassTextPrimary)
                GlassPillSwitch(checked = checkHash, onCheckedChange = onCheckHashChange)
            }
        }
    }
}

@Composable
private fun JavaRuntimePanel(
    javaRuntimes: List<JavaRuntimeInfo>,
    isBusy: Boolean,
    onDownloadRuntime: (Int) -> Unit,
    onImportArchive: (Int) -> Unit,
    onDeleteRuntime: (Int) -> Unit
) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Java Runtime Manager (OpenJDK)")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            javaRuntimes.forEach { rt ->
                ConcaveGlassWell(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rt.displayName, style = MaterialTheme.typography.titleMedium, color = GlassTextPrimary)
                            Text(
                                text = when {
                                    rt.isExecutable -> "Ready (${rt.javaBinary.name}) • ${(rt.sizeBytes / (1024 * 1024)).coerceAtLeast(1)} MB"
                                    rt.isInstalled -> "Extracted / Archive present (not executable)"
                                    else -> "Not installed locally"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = if (rt.isExecutable) GlassSuccess else GlassTextMuted
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularGlassButton(
                                icon = Icons.Default.FolderOpen,
                                contentDescription = "Import .zip or .tar.gz JRE",
                                onClick = { onImportArchive(rt.majorVersion) },
                                size = 34.dp
                            )
                            if (rt.isInstalled || rt.sizeBytes > 0L) {
                                CircularGlassButton(
                                    icon = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Runtime",
                                    tint = GlassError,
                                    onClick = { onDeleteRuntime(rt.majorVersion) },
                                    size = 34.dp
                                )
                            } else {
                                LauncherActionButton(
                                    text = "Fetch",
                                    icon = Icons.Default.Download,
                                    enabled = !isBusy,
                                    onClick = { onDownloadRuntime(rt.majorVersion) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageManagementPanel(
    breakdown: StorageBreakdown?,
    onRefresh: () -> Unit,
    onPruneTemp: () -> Unit,
    onClearLogs: () -> Unit
) {
    fun mb(bytes: Long): String = "${String.format("%.1f", bytes / (1024f * 1024f))} MB"

    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(
            title = "Storage & Cleanup",
            trailing = {
                CircularGlassButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh Storage",
                    onClick = onRefresh,
                    size = 32.dp
                )
            }
        )
        Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (breakdown != null) {
                ConcaveGlassWell(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StorageStatRow("Versions & JARs", mb(breakdown.versionsBytes))
                        StorageStatRow("Libraries", mb(breakdown.librariesBytes))
                        StorageStatRow("Assets", mb(breakdown.assetsBytes))
                        StorageStatRow("Java Runtimes", mb(breakdown.runtimesBytes))
                        StorageStatRow("Mods & Packs", mb(breakdown.modsAndPacksBytes))
                        StorageStatRow("Logs & Crashes", mb(breakdown.logsAndCrashesBytes))
                        Spacer(modifier = Modifier.height(2.dp))
                        StorageStatRow("Total Used", mb(breakdown.totalBytes), bold = true)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherActionButton(
                    text = "Prune Temp",
                    icon = Icons.Default.CleaningServices,
                    emphasized = false,
                    modifier = Modifier.weight(1f),
                    onClick = onPruneTemp
                )
                LauncherActionButton(
                    text = "Clear Logs",
                    icon = Icons.Default.DeleteOutline,
                    emphasized = false,
                    modifier = Modifier.weight(1f),
                    onClick = onClearLogs
                )
            }
        }
    }
}

@Composable
private fun StorageStatRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
            color = if (bold) GlassTextPrimary else GlassTextSecondary
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.5.sp,
            color = if (bold) GlassAccentDeep else GlassTextPrimary
        )
    }
}

@Composable
private fun NativeLibrariesPanel(backendStatus: NativeBackendStatus) {
    LauncherPanel(
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(
            title = "Native Libraries",
            trailing = {
                StatusPill(
                    label = backendStatus.abi,
                    color = if (backendStatus.isRenderCapable) GlassSuccess else GlassWarning
                )
            }
        )
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            backendStatus.checks.forEach { check ->
                ConcaveGlassWell(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (check.isPresent) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (check.isPresent) GlassSuccess else GlassError,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = check.libraryName,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = GlassTextPrimary
                            )
                            Text(
                                text = check.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
