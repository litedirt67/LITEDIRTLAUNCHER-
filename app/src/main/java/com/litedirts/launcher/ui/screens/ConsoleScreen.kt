package com.litedirts.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.litedirts.launcher.core.model.LaunchLogEntry
import com.litedirts.launcher.core.model.LogLevel
import com.litedirts.launcher.diagnostics.CrashReportSummary
import com.litedirts.launcher.ui.components.CircularGlassButton
import com.litedirts.launcher.ui.components.ConcaveGlassWell
import com.litedirts.launcher.ui.components.GlassDialog
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherChipBadge
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassBevelShadow
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassSuccess
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassTerminalBg
import com.litedirts.launcher.ui.theme.GlassTerminalBorder
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.GlassWarning
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsoleScreen(
    logs: List<LaunchLogEntry>,
    crashReports: List<CrashReportSummary>,
    onClearLogs: () -> Unit,
    onRefreshCrashes: () -> Unit,
    onExportDiagnostics: ((File) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by remember { mutableIntStateOf(0) }
    var selectedFilter by remember { mutableStateOf<LogLevel?>(null) }
    var selectedCrash by remember { mutableStateOf<CrashReportSummary?>(null) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    val filteredLogs = remember(logs, selectedFilter) {
        if (selectedFilter == null) logs else logs.filter { it.level == selectedFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LauncherPageHeader(
            eyebrow = "PROCESS TELEMETRY",
            title = "Diagnostics & Console",
            subtitle = "${logs.size} log entries • ${crashReports.size} crash reports"
        ) {
            CircularGlassButton(
                icon = Icons.Default.IosShare,
                contentDescription = "Export Diagnostic Bundle",
                onClick = {
                    onExportDiagnostics { exportedFile ->
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                exportedFile
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Litedirt Diagnostics"))
                        }
                    }
                }
            )
            CircularGlassButton(
                icon = Icons.Default.ContentCopy,
                contentDescription = "Copy Logs",
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val text = logs.joinToString("\n") {
                        "[${timeFormat.format(Date(it.timestamp))}] [${it.level}] [${it.tag}] ${it.message}"
                    }
                    clipboard.setPrimaryClip(ClipData.newPlainText("Litedirt Console", text))
                }
            )
            CircularGlassButton(
                icon = Icons.Default.DeleteSweep,
                contentDescription = "Clear Logs",
                onClick = onClearLogs
            )
        }

        LauncherSegmentedSwitch(
            options = listOf("Console (${logs.size})", "Crash Reports (${crashReports.size})"),
            selectedIndex = activeSubTab,
            onSelect = { idx ->
                activeSubTab = idx
                if (idx == 1) onRefreshCrashes()
            }
        )

        if (activeSubTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherChipBadge(label = "All", selected = selectedFilter == null, onClick = { selectedFilter = null })
                LauncherChipBadge(label = "Info", selected = selectedFilter == LogLevel.INFO, onClick = { selectedFilter = LogLevel.INFO })
                LauncherChipBadge(label = "Warn", selected = selectedFilter == LogLevel.WARN, onClick = { selectedFilter = LogLevel.WARN })
                LauncherChipBadge(label = "Error", selected = selectedFilter == LogLevel.ERROR, onClick = { selectedFilter = LogLevel.ERROR })
            }

            // Concave dark-slate glass terminal well with silver-bevel outer rim for optimal monospace contrast
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(GlassTerminalBg, RoundedCornerShape(20.dp))
                    .border(
                        1.4.dp,
                        Brush.linearGradient(listOf(GlassBevelShadow.copy(0.6f), GlassTerminalBorder, GlassHighlightBright.copy(0.55f))),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                if (filteredLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No console output recorded yet.",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = Color(0xFF93A5BD)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filteredLogs) { entry ->
                            val color = when (entry.level) {
                                LogLevel.INFO -> Color(0xFF5EEAD4)
                                LogLevel.WARN -> Color(0xFFFBBF24)
                                LogLevel.ERROR, LogLevel.FATAL -> Color(0xFFF87171)
                                LogLevel.DEBUG -> Color(0xFF7DD3FC)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = timeFormat.format(Date(entry.timestamp)),
                                    color = Color(0xFF8193AB),
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Text(
                                    text = "[${entry.tag}]",
                                    color = GlassAccentBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Text(
                                    text = entry.message,
                                    color = color,
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (crashReports.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = GlassTextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No crash reports in .minecraft/crash-reports/",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GlassTextSecondary
                            )
                            LauncherActionButton(
                                text = "Refresh",
                                icon = Icons.Default.Refresh,
                                emphasized = false,
                                onClick = onRefreshCrashes
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(crashReports, key = { it.fileName }) { report ->
                        LauncherPanel(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = GlassSurfaceLight,
                            borderColor = GlassError.copy(alpha = 0.55f),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { selectedCrash = report }
                        ) {
                            Text(
                                text = report.fileName,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = GlassError
                            )
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedCrash != null) {
        val crash = selectedCrash!!
        GlassDialog(
            eyebrow = "CRASH LOG",
            eyebrowColor = GlassError,
            title = crash.fileName,
            onDismiss = { selectedCrash = null },
            content = {
                ConcaveGlassWell(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = crash.fullContent,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = GlassTextPrimary,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            },
            actions = {
                LauncherActionButton(
                    text = "Close",
                    onClick = { selectedCrash = null }
                )
            }
        )
    }
}
