package com.litedirts.launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.RendererBackend
import com.litedirts.launcher.runtime.JavaRuntimeInfo
import com.litedirts.launcher.runtime.NativeBackendStatus
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSectionTitle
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
        LauncherPageHeader(
            eyebrow = "ENGINE & ENVIRONMENT",
            title = "Runtime & JVM Settings",
            subtitle = "Memory heap, graphics translation, Java runtimes, and native backend"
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
                            customJvmFlags = jvmFlags,
                            customGameDirectory = customGameDir,
                            autoSelectJava = autoJava,
                            checkGameHash = checkHash,
                            touchControlsOpacity = touchOpacity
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
                            onResolutionChange = { resolutionScale = it },
                            onTouchOpacityChange = { touchOpacity = it }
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
                            onDownloadRuntime = onDownloadRuntime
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
                        onResolutionChange = { resolutionScale = it },
                        onTouchOpacityChange = { touchOpacity = it }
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
                        onDownloadRuntime = onDownloadRuntime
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
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Memory Allocation")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Max Heap (-Xmx)", style = MaterialTheme.typography.bodyMedium, color = NebulaTextPrimary)
                Text(
                    text = "$maxRam MB",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = NebulaAccentBright
                )
            }
            Slider(
                value = maxRam.toFloat(),
                onValueChange = { onMaxRamChange(it.toInt()) },
                valueRange = 1024f..8192f,
                steps = 13,
                colors = SliderDefaults.colors(
                    thumbColor = NebulaAccentBright,
                    activeTrackColor = NebulaAccent,
                    inactiveTrackColor = NebulaRail
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Initial Heap (-Xms)", style = MaterialTheme.typography.bodySmall, color = NebulaTextSecondary)
                Text(
                    text = "$minRam MB",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = NebulaTextPrimary
                )
            }
            Slider(
                value = minRam.toFloat(),
                onValueChange = { onMinRamChange(it.toInt()) },
                valueRange = 512f..4096f,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = NebulaAccentBright,
                    activeTrackColor = NebulaAccent,
                    inactiveTrackColor = NebulaRail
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
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Graphics Translation Backend")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RendererBackend.entries.forEach { backend ->
                val selected = selectedRenderer == backend
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) NebulaAccentContainer else NebulaRail)
                        .border(
                            1.dp,
                            if (selected) NebulaAccent else NebulaBorderSubtle,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onSelectRenderer(backend) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .border(
                                width = if (selected) 5.dp else 1.5.dp,
                                color = if (selected) NebulaAccentBright else NebulaTextMuted,
                                shape = CircleShape
                            )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = backend.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = NebulaTextPrimary
                        )
                        Text(
                            text = backend.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = NebulaTextSecondary
                        )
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
    onResolutionChange: (Int) -> Unit,
    onTouchOpacityChange: (Float) -> Unit
) {
    LauncherPanel(
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Display & Touch Controls")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Render Resolution Scale", style = MaterialTheme.typography.bodyMedium, color = NebulaTextPrimary)
                Text(
                    text = "$resolutionScale%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = NebulaAccentBright
                )
            }
            Slider(
                value = resolutionScale.toFloat(),
                onValueChange = { onResolutionChange(it.toInt()) },
                valueRange = 50f..120f,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = NebulaAccentBright,
                    activeTrackColor = NebulaAccent,
                    inactiveTrackColor = NebulaRail
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Touch Overlay Opacity", style = MaterialTheme.typography.bodyMedium, color = NebulaTextPrimary)
                Text(
                    text = "${(touchOpacity * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = NebulaAccentBright
                )
            }
            Slider(
                value = touchOpacity,
                onValueChange = onTouchOpacityChange,
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = NebulaAccentBright,
                    activeTrackColor = NebulaAccent,
                    inactiveTrackColor = NebulaRail
                )
            )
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
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NebulaAccent,
        unfocusedBorderColor = NebulaBorder,
        focusedContainerColor = NebulaRail,
        unfocusedContainerColor = NebulaRail,
        focusedTextColor = NebulaTextPrimary,
        unfocusedTextColor = NebulaTextPrimary,
        focusedLabelColor = NebulaAccentBright,
        unfocusedLabelColor = NebulaTextSecondary
    )

    LauncherPanel(
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "JVM Flags & Directory")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = jvmFlags,
                onValueChange = onJvmFlagsChange,
                label = { Text("Custom JVM Arguments") },
                colors = fieldColors,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            OutlinedTextField(
                value = customGameDir,
                onValueChange = onCustomDirChange,
                label = { Text("Custom .minecraft Directory (Optional)") },
                placeholder = { Text("Default: app internal .minecraft") },
                colors = fieldColors,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-select Java version per release", style = MaterialTheme.typography.bodyMedium, color = NebulaTextPrimary)
                Switch(
                    checked = autoJava,
                    onCheckedChange = onAutoJavaChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NebulaAccent,
                        uncheckedThumbColor = NebulaTextMuted,
                        uncheckedTrackColor = NebulaSurfaceElevated
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify SHA-1 file checksums", style = MaterialTheme.typography.bodyMedium, color = NebulaTextPrimary)
                Switch(
                    checked = checkHash,
                    onCheckedChange = onCheckHashChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NebulaAccent,
                        uncheckedThumbColor = NebulaTextMuted,
                        uncheckedTrackColor = NebulaSurfaceElevated
                    )
                )
            }
        }
    }
}

@Composable
private fun JavaRuntimePanel(
    javaRuntimes: List<JavaRuntimeInfo>,
    isBusy: Boolean,
    onDownloadRuntime: (Int) -> Unit
) {
    LauncherPanel(
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(title = "Java Runtime Manager (OpenJDK)")
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            javaRuntimes.forEach { rt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NebulaRail, RoundedCornerShape(10.dp))
                        .border(1.dp, NebulaBorderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(rt.displayName, style = MaterialTheme.typography.titleMedium, color = NebulaTextPrimary)
                        Text(
                            text = if (rt.isExecutable) "Ready (${rt.javaBinary.name})" else "Not installed locally",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (rt.isExecutable) NebulaSuccess else NebulaTextMuted
                        )
                    }
                    if (rt.isExecutable) {
                        StatusPill(label = "Ready", color = NebulaSuccess)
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

@Composable
private fun NativeLibrariesPanel(backendStatus: NativeBackendStatus) {
    LauncherPanel(
        containerColor = NebulaSurface,
        borderColor = NebulaBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        LauncherSectionTitle(
            title = "Native Libraries",
            trailing = {
                StatusPill(
                    label = backendStatus.abi,
                    color = if (backendStatus.isRenderCapable) NebulaSuccess else NebulaError
                )
            }
        )
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            backendStatus.checks.forEach { check ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NebulaRail, RoundedCornerShape(10.dp))
                        .border(1.dp, NebulaBorderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (check.isPresent) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = if (check.isPresent) NebulaSuccess else NebulaError,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = check.libraryName,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = NebulaTextPrimary
                        )
                        Text(
                            text = check.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = NebulaTextSecondary
                        )
                    }
                }
            }
        }
    }
}
