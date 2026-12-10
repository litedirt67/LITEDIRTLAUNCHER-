package com.litedirts.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.auth.DeviceCodeAuth
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.ConcaveGlassWell
import com.litedirts.launcher.ui.components.GlassDialog
import com.litedirts.launcher.ui.components.GlassTextField
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.StatusPill
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassAccentSoft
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
fun AccountsScreen(
    accounts: List<Account>,
    deviceAuth: DeviceCodeAuth?,
    onAddOfflineAccount: (String) -> Unit,
    onStartMicrosoftAuth: () -> Unit,
    onDismissDeviceAuth: () -> Unit,
    onSelectAccount: (String) -> Unit,
    onRefreshMicrosoftAccount: (Account) -> Unit,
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                containerColor = GlassSurfaceLight,
                borderColor = GlassHighlightBright
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No Accounts Registered", style = MaterialTheme.typography.titleMedium, color = GlassTextPrimary)
                        Text(
                            text = "Sign in with Microsoft or create an offline player profile.",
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
                items(accounts, key = { it.id }) { acc ->
                    val isMsa = acc.type == AccountType.MICROSOFT
                    LauncherPanel(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (acc.isSelected) GlassAccentSoft else GlassSurfaceLight,
                        borderColor = if (acc.isSelected) GlassAccent else GlassHighlightBright,
                        cornerRadius = 20.dp,
                        elevation = if (acc.isSelected) 10.dp else 6.dp,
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
                                        .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.35f))
                                        .background(
                                            if (isMsa) {
                                                Brush.verticalGradient(listOf(GlassAccentBright, GlassAccent))
                                            } else {
                                                Brush.verticalGradient(listOf(GlassHighlightBright, GlassSurfaceTint))
                                            },
                                            CircleShape
                                        )
                                        .border(1.2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMsa) Icons.Default.VerifiedUser else Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = if (isMsa) Color.White else GlassAccentDeep,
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
                                            color = GlassTextPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    (if (isMsa) GlassSuccess else GlassTextMuted).copy(alpha = 0.14f),
                                                    CircleShape
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isMsa) "MICROSOFT" else "OFFLINE",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.5.sp,
                                                color = if (isMsa) GlassSuccess else GlassTextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "UUID ${acc.uuid.take(12)}...",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = GlassTextMuted
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (acc.isSelected) {
                                    StatusPill(label = "ACTIVE", color = GlassAccentDeep)
                                }
                                if (isMsa && !acc.refreshToken.isNullOrBlank()) {
                                    CircularGlassButton(
                                        icon = Icons.Default.Refresh,
                                        contentDescription = "Refresh Session",
                                        onClick = { onRefreshMicrosoftAccount(acc) },
                                        size = 36.dp
                                    )
                                }
                                if (accounts.size > 1) {
                                    CircularGlassButton(
                                        icon = Icons.Default.DeleteOutline,
                                        contentDescription = "Logout Account",
                                        tint = GlassError,
                                        onClick = { onDeleteAccount(acc) },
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

    if (showOfflineDialog) {
        var username by remember { mutableStateOf("") }
        GlassDialog(
            eyebrow = "LOCAL PROFILE",
            title = "Add Offline Account",
            onDismiss = { showOfflineDialog = false },
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter a Minecraft username for local singleplayer or offline servers:",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )
                    GlassTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = "Username",
                        placeholder = "PlayerName"
                    )
                }
            },
            actions = {
                LauncherActionButton(
                    text = "Cancel",
                    emphasized = false,
                    onClick = { showOfflineDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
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
            }
        )
    }

    if (deviceAuth != null) {
        GlassDialog(
            eyebrow = "MICROSOFT OAUTH",
            title = "Device Sign-In",
            onDismiss = onDismissDeviceAuth,
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Open the Microsoft verification page and enter this one-time code:",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )

                    ConcaveGlassWell(
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = deviceAuth.userCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = GlassAccentDeep,
                                letterSpacing = 3.sp
                            )
                            CircularGlassButton(
                                icon = Icons.Default.ContentCopy,
                                contentDescription = "Copy Code",
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Microsoft Device Code", deviceAuth.userCode))
                                },
                                size = 36.dp
                            )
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
                        color = GlassTextMuted
                    )
                }
            },
            actions = {
                LauncherActionButton(
                    text = "Cancel",
                    emphasized = false,
                    onClick = onDismissDeviceAuth
                )
            }
        )
    }
}
