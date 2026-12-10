package com.litedirts.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.auth.DeviceCodeAuth
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.NebulaAccent
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaAccentContainer
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaRail
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
import com.litedirts.launcher.ui.theme.NebulaSurfaceElevated
import com.litedirts.launcher.ui.theme.NebulaTextMuted
import com.litedirts.launcher.ui.theme.NebulaTextPrimary
import com.litedirts.launcher.ui.theme.NebulaTextSecondary

@Composable
fun AccountsScreen(
    accounts: List<Account>,
    deviceAuth: DeviceCodeAuth?,
    onAddOfflineAccount: (String) -> Unit,
    onStartMicrosoftAuth: () -> Unit,
    onDismissDeviceAuth: () -> Unit,
    onSelectAccount: (String) -> Unit,
    onDeleteAccount: (Account) -> Unit
) {
    var showOfflineDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LauncherPageHeader(
            eyebrow = "PLAYER IDENTITY",
            title = "Minecraft Accounts",
            subtitle = "Microsoft OAuth (MSA/Xbox/MC) & Offline profiles"
        ) {
            LauncherActionButton(
                text = "Offline",
                icon = Icons.Default.PersonAdd,
                emphasized = false,
                onClick = { showOfflineDialog = true }
            )
            LauncherActionButton(
                text = "Microsoft",
                icon = Icons.Default.Login,
                emphasized = true,
                onClick = onStartMicrosoftAuth
            )
        }

        if (accounts.isEmpty()) {
            LauncherPanel(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                containerColor = NebulaSurface,
                borderColor = NebulaBorder
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No Accounts Registered", style = MaterialTheme.typography.titleMedium, color = NebulaTextPrimary)
                        Text(
                            text = "Sign in with Microsoft or create an offline player profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NebulaTextSecondary
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(accounts, key = { it.id }) { acc ->
                    val isMsa = acc.type == AccountType.MICROSOFT
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (acc.isSelected) NebulaAccentContainer.copy(alpha = 0.65f) else NebulaSurface,
                        borderColor = if (acc.isSelected) NebulaAccent else NebulaBorder,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(16.dp),
                        onClick = { onSelectAccount(acc.id) }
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
                                        .size(44.dp)
                                        .background(
                                            if (isMsa) NebulaAccentContainer else NebulaSurfaceElevated,
                                            CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            if (isMsa) NebulaAccent.copy(alpha = 0.65f) else NebulaBorder,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMsa) Icons.Default.VerifiedUser else Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = if (isMsa) NebulaAccentBright else NebulaTextSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = acc.username,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NebulaTextPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    (if (isMsa) NebulaSuccess else NebulaTextMuted).copy(alpha = 0.12f),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isMsa) "MICROSOFT" else "OFFLINE",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                color = if (isMsa) NebulaSuccess else NebulaTextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "UUID ${acc.uuid.take(12)}...",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = NebulaTextMuted
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (acc.isSelected) {
                                    StatusPill(label = "ACTIVE", color = NebulaAccentBright)
                                }
                                if (accounts.size > 1) {
                                    IconButton(onClick = { onDeleteAccount(acc) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove Account",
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

    if (showOfflineDialog) {
        var username by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            containerColor = NebulaSurface,
            titleContentColor = NebulaTextPrimary,
            textContentColor = NebulaTextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("LOCAL PROFILE", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                    Text("Add Offline Account", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter a Minecraft username for local singleplayer or offline servers:",
                        style = MaterialTheme.typography.bodySmall,
                        color = NebulaTextSecondary
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = { Text("PlayerName") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NebulaAccent,
                            unfocusedBorderColor = NebulaBorder,
                            focusedContainerColor = NebulaRail,
                            unfocusedContainerColor = NebulaRail,
                            focusedTextColor = NebulaTextPrimary,
                            unfocusedTextColor = NebulaTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                LauncherActionButton(
                    text = "Add Account",
                    enabled = username.isNotBlank(),
                    onClick = {
                        if (username.isNotBlank()) {
                            onAddOfflineAccount(username)
                            showOfflineDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showOfflineDialog = false }) {
                    Text("Cancel", color = NebulaTextSecondary)
                }
            }
        )
    }

    if (deviceAuth != null) {
        AlertDialog(
            onDismissRequest = onDismissDeviceAuth,
            containerColor = NebulaSurface,
            titleContentColor = NebulaTextPrimary,
            textContentColor = NebulaTextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("MICROSOFT OAUTH", style = MaterialTheme.typography.labelSmall, color = NebulaAccentBright)
                    Text("Device Sign-In", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Open the Microsoft verification page and enter this one-time code:",
                        style = MaterialTheme.typography.bodySmall,
                        color = NebulaTextSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NebulaAccentContainer,
                        border = BorderStroke(1.dp, NebulaAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = deviceAuth.userCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = NebulaAccentBright,
                                letterSpacing = 3.sp
                            )
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Microsoft Device Code", deviceAuth.userCode))
                            }) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Code",
                                    tint = NebulaTextPrimary
                                )
                            }
                        }
                    }

                    LauncherActionButton(
                        text = "Copy Code & Open Browser",
                        icon = Icons.Default.OpenInBrowser,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Microsoft Device Code", deviceAuth.userCode))
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deviceAuth.verificationUri))
                            context.startActivity(intent)
                        }
                    )

                    Text(
                        text = "Waiting for Xbox Live & Minecraft Services authorization...",
                        style = MaterialTheme.typography.bodySmall,
                        color = NebulaTextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissDeviceAuth) {
                    Text("Cancel", color = NebulaTextSecondary)
                }
            }
        )
    }
}
