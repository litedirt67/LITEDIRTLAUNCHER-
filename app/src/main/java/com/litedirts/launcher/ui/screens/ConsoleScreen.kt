package com.litedirts.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.LaunchLogEntry
import com.litedirts.launcher.core.model.LogLevel
import com.litedirts.launcher.diagnostics.CrashReportSummary
import com.litedirts.launcher.ui.theme.NebulaAccentBright
import com.litedirts.launcher.ui.theme.NebulaBg
import com.litedirts.launcher.ui.theme.NebulaBorder
import com.litedirts.launcher.ui.theme.NebulaError
import com.litedirts.launcher.ui.theme.NebulaSuccess
import com.litedirts.launcher.ui.theme.NebulaSurface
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Diagnostics & Console", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${logs.size} log entries - ${crashReports.size} crash reports",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row {
                IconButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val text = logs.joinToString("\n") {
                        "[${timeFormat.format(Date(it.timestamp))}] [${it.level}] [${it.tag}] ${it.message}"
                    }
                    clipboard.setPrimaryClip(ClipData.newPlainText("Litedirt Console", text))
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Logs")
                }
                IconButton(onClick = onClearLogs) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Logs")
                }
            }
        }

        TabRow(selectedTabIndex = activeSubTab) {
            Tab(selected = activeSubTab == 0, onClick = { activeSubTab = 0 }, text = { Text("Console (${logs.size})") })
            Tab(selected = activeSubTab == 1, onClick = {
                activeSubTab = 1
                onRefreshCrashes()
            }, text = { Text("Crash Reports (${crashReports.size})") })
        }

        if (activeSubTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedFilter == null, onClick = { selectedFilter = null }, label = { Text("All") })
                FilterChip(selected = selectedFilter == LogLevel.INFO, onClick = { selectedFilter = LogLevel.INFO }, label = { Text("Info") })
                FilterChip(selected = selectedFilter == LogLevel.WARN, onClick = { selectedFilter = LogLevel.WARN }, label = { Text("Warn") })
                FilterChip(selected = selectedFilter == LogLevel.ERROR, onClick = { selectedFilter = LogLevel.ERROR }, label = { Text("Error") })
            }

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = NebulaBg,
                border = BorderStroke(1.dp, NebulaBorder)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                text = "[${timeFormat.format(Date(entry.timestamp))}]",
                                color = Color.Gray,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "[${entry.tag}]",
                                color = NebulaAccentBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = entry.message,
                                color = color,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        } else {
            if (crashReports.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No crash reports recorded in .minecraft/crash-reports/")
                        IconButton(onClick = onRefreshCrashes) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Crash Reports")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(crashReports, key = { it.fileName }) { report ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedCrash = report },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NebulaBorder),
                            colors = CardDefaults.cardColors(containerColor = NebulaSurface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(report.fileName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = NebulaError)
                                Text(report.summary, style = MaterialTheme.typography.bodySmall)
                            }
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
            title = { Text(crash.fileName) },
            text = {
                Text(
                    text = crash.fullContent,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { selectedCrash = null }) { Text("Close") }
            }
        )
    }
}
