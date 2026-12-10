package com.litedirts.launcher.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaBg
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
import com.litedirts.launcher.ui.theme.NebulaWarning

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
    onDeleteProfile: (GameProfile) -> Unit,
    onLaunch: () -> Unit,
    onTerminate: () -> Unit,
    onNavigateVersions: () -> Unit,
    onNavigateMods: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onTouchInput: (InputDispatchEvent) -> Unit,
    onResetTouchLayout: () -> Unit
) {
    var showProfilePicker by remember { mutableStateOf(false) }
    var showControlsPreview by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, NebulaBorder),
            colors = CardDefaults.cardColors(containerColor = NebulaSurface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LITEDIRT LAUNCHER",
                            style = MaterialTheme.typography.labelSmall,
                            color = NebulaAccentBright,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedProfile?.name ?: "No Profile Selected",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }

                    val loader = selectedProfile?.modLoader ?: ModLoaderType.VANILLA
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NebulaAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NebulaAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = loader.displayName.uppercase(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = NebulaAccentBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val isVersionInstalled = selectedProfile != null && installedVersions.contains(selectedProfile.minecraftVersion)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { showProfilePicker = true },
                        label = { Text("MC ${selectedProfile?.minecraftVersion ?: "N/A"}") },
                        leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = onNavigateSettings,
                        label = { Text("${selectedProfile?.allocatedRamMb ?: 2048} MB") },
                        leadingIcon = { Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = onNavigateSettings,
                        label = { Text("Java ${selectedProfile?.javaVersion ?: 17}") },
                        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NebulaBg, RoundedCornerShape(12.dp))
                        .clickable { onNavigateAccounts() }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = NebulaAccentBright,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = selectedAccount?.username ?: "No Account",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (selectedAccount?.type == AccountType.MICROSOFT) "Microsoft MSA" else "Offline Profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showProfilePicker = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Profiles")
                    }
                }

                if (backendStatus != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val ready = backendStatus.isFullyReady && isVersionInstalled
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (ready) NebulaSuccess.copy(alpha = 0.12f) else NebulaWarning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (ready) NebulaSuccess.copy(alpha = 0.35f) else NebulaWarning.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (ready) Icons.Default.Check else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (ready) NebulaSuccess else NebulaWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    !isVersionInstalled -> "Version ${selectedProfile?.minecraftVersion} not downloaded yet. Install in Versions tab."
                                    !backendStatus.isRenderCapable -> backendStatus.missingSummary
                                    else -> "Native Android backend (${backendStatus.abi}) verified."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (installProgress != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { installProgress.fraction },
                            modifier = Modifier.fillMaxWidth().height(7.dp)
                        )
                        Text(
                            text = "${installProgress.stage}: ${installProgress.currentFile} (${installProgress.completedItems}/${installProgress.totalItems})",
                            style = MaterialTheme.typography.bodySmall,
                            color = NebulaAccentBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (lifecycleState == ProcessLifecycleState.RUNNING) {
                    Button(
                        onClick = onTerminate,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NebulaError)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("TERMINATE MINECRAFT", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onLaunch,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = installProgress == null && selectedProfile != null
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LAUNCH MINECRAFT", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick Actions Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Download,
                title = "Versions",
                subtitle = "${installedVersions.size} installed",
                onClick = onNavigateVersions
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Extension,
                title = "Mods & Packs",
                subtitle = "Manage addons",
                onClick = onNavigateMods
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Gamepad,
                title = "Touch Controls",
                subtitle = "${controlLayout.buttons.size} mapped keys",
                onClick = { showControlsPreview = true }
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Tune,
                title = "Runtime & JVM",
                subtitle = "RAM & Renderer",
                onClick = onNavigateSettings
            )
        }

        Text(
            text = "Litedirt Launcher by @litedirts",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    if (showProfilePicker) {
        AlertDialog(
            onDismissRequest = { showProfilePicker = false },
            title = { Text("Game Profiles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profiles.forEach { p ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectProfile(p.id)
                                    showProfilePicker = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (p.id == selectedProfile?.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "MC ${p.minecraftVersion} - ${p.modLoader.displayName} - ${p.allocatedRamMb} MB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (profiles.size > 1) {
                                    IconButton(onClick = { onDeleteProfile(p) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Profile")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProfilePicker = false }) { Text("Close") }
            }
        )
    }

    if (showControlsPreview) {
        AlertDialog(
            onDismissRequest = { showControlsPreview = false },
            title = { Text("Touch Controls Overlay (${controlLayout.name})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(NebulaBg, RoundedCornerShape(12.dp))
                    ) {
                        TouchControllerOverlay(
                            layout = controlLayout,
                            opacity = touchOpacity,
                            onInputEvent = onTouchInput
                        )
                    }
                    Text(
                        text = "Tap any control to test GLFW keycode dispatch in Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onResetTouchLayout) { Text("Reset Default") }
            },
            confirmButton = {
                Button(onClick = { showControlsPreview = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NebulaBorder),
        colors = CardDefaults.outlinedCardColors(containerColor = NebulaSurface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = NebulaAccentBright, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
