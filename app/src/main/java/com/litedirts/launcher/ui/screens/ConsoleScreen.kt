package com.litedirts.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.LaunchLogEntry
import com.litedirts.launcher.core.model.LogLevel
import com.litedirts.launcher.diagnostics.CrashReportSummary
import com.litedirts.launcher.ui.components.LauncherActionButton
import com.litedirts.launcher.ui.components.LauncherChipBadge
import com.litedirts.launcher.ui.components.LauncherPageHeader
import com.litedirts.launcher.ui.components.LauncherPanel
import com.litedirts.launcher.ui.components.LauncherSegmentedSwitch
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaBg
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaBorderSubtle
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaRail
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
import com.litedirts.launcher.ui.theme.NebulaTextMuted
import com.litedirts.launcher.ui.theme.NebulaTextPrimary
import com.litedirts.launcher.ui.theme.NebulaTextSecondary
import com.litedirts.launcher.ui.theme.NebulaWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsoleScreen(
    logs: List<LaunchLogEntry>,
    crashReports: List<CrashReportSummary>,
    onClearLogs: () -> Unit,
    onRefreshCrashes: () -> Unit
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
            Box(
                modifier = Modifier
                    .background(NebulaSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, NebulaBorder, RoundedCornerShape(10.dp))
            ) {
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val text = logs.joinToString("\n") {
                            "[${timeFormat.format(Date(it.timestamp))}] [${it.level}] [${it.tag}] ${it.message}"
                        }
                        clipboard.setPrimaryClip(ClipData.newPlainText("Litedirt Console", text))
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Logs",
                        tint = NebulaTextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .background(NebulaSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, NebulaBorder, RoundedCornerShape(10.dp))
            ) {
                IconButton(onClick = onClearLogs, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Logs",
                        tint = NebulaTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(NebulaBg, RoundedCornerShape(13.dp))
                    .border(1.dp, NebulaBorder, RoundedCornerShape(13.dp))
            ) {
                if (filteredLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No console output recorded yet.",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = NebulaTextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filteredLogs) { entry ->
                            val color = when (entry.level) {
                                LogLevel.INFO -> NebulaSuccess
                                LogLevel.WARN -> NebulaWarning
                                LogLevel.ERROR, LogLevel.FATAL -> NebulaError
                                LogLevel.DEBUG -> NebulaAccentBright
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = timeFormat.format(Date(entry.timestamp)),
                                    color = NebulaTextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Text(
                                    text = "[${entry.tag}]",
                                    color = NebulaAccentBright,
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
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    containerColor = NebulaSurface,
                    borderColor = NebulaBorderSubtle
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = NebulaTextMuted,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No crash reports in .minecraft/crash-reports/",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NebulaTextSecondary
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(crashReports, key = { it.fileName }) { report ->
                        LauncherPanel(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = NebulaSurface,
                            borderColor = NebulaError.copy(alpha = 0.4f),
                            cornerRadius = 13.dp,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { selectedCrash = report }
                        ) {
                            Text(
                                text = report.fileName,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = NebulaError
                            )
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = NebulaTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedCrash != null) {
        val crash = selectedCrash!!
        AlertDialog(
            onDismissRequest = { selectedCrash = null },
            containerColor = NebulaSurface,
            titleContentColor = NebulaTextPrimary,
            textContentColor = NebulaTextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("CRASH LOG", style = MaterialTheme.typography.labelSmall, color = NebulaError)
                    Text(crash.fileName, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .background(NebulaRail, RoundedCornerShape(10.dp))
                        .border(1.dp, NebulaBorderSubtle, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = crash.fullContent,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = NebulaTextPrimary,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCrash = null }) {
                    Text("Close", color = NebulaTextPrimary)
                }
            }
        )
    }
}
