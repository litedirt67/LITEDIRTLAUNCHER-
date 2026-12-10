package com.litedirts.launcher.diagnostics

import android.os.Build
import com.litedirts.launcher.auth.MicrosoftAuth
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.runtime.JavaRuntimeInfo
import com.litedirts.launcher.runtime.NativeBackendStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReportSummary(
    val fileName: String,
    val createdAt: Long,
    val summary: String,
    val fullContent: String
)

class CrashReporter(private val storage: StorageManager) {

    suspend fun listCrashReports(gameDir: File = storage.defaultRootDir): List<CrashReportSummary> = withContext(Dispatchers.IO) {
        val crashDir = storage.getCrashReportsDirectory(gameDir)
        val files = crashDir.listFiles { _, name -> name.endsWith(".txt") } ?: return@withContext emptyList()
        files.sortedByDescending { it.lastModified() }.take(20).map { file ->
            val content = file.readText()
            val firstLine = content.lineSequence().firstOrNull { it.startsWith("Description:") || it.contains("Exception") || it.contains("Error") }
                ?: content.lineSequence().firstOrNull().orEmpty()
            CrashReportSummary(
                fileName = file.name,
                createdAt = file.lastModified(),
                summary = firstLine.trim().take(140),
                fullContent = content
            )
        }
    }

    suspend fun recordLauncherCrash(
        profile: GameProfile?,
        exitCode: Int,
        reason: String,
        recentLogs: String,
        gameDir: File = storage.defaultRootDir
    ): CrashReportSummary = withContext(Dispatchers.IO) {
        val crashDir = storage.getCrashReportsDirectory(gameDir)
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH.mm.ss", Locale.US).format(Date())
        val fileName = "crash-$stamp-litedirt.txt"
        val reportFile = File(crashDir, fileName)

        val content = buildString {
            appendLine("---- Litedirt Launcher Crash Report ----")
            appendLine("Time: $stamp")
            appendLine("Description: ${MicrosoftAuth.redactTokens(reason)}")
            appendLine("Exit Code: $exitCode")
            appendLine()
            appendLine("-- Profile Details --")
            appendLine("Profile: ${profile?.name ?: "None"}")
            appendLine("Minecraft Version: ${profile?.minecraftVersion ?: "Unknown"}")
            appendLine("ModLoader: ${profile?.modLoader?.name ?: "VANILLA"} ${profile?.modLoaderVersion ?: ""}")
            appendLine("Allocated RAM: ${profile?.allocatedRamMb ?: 0} MB")
            appendLine("Target Java: ${profile?.javaVersion ?: 17}")
            appendLine()
            appendLine("-- Android Host Details --")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
            appendLine("ABIs: ${(Build.SUPPORTED_ABIS ?: emptyArray()).joinToString(", ")}")
            appendLine()
            appendLine("-- Recent Console Output --")
            appendLine(MicrosoftAuth.redactTokens(recentLogs).ifBlank { "(no console output captured)" })
        }

        reportFile.writeText(content)
        CrashReportSummary(
            fileName = fileName,
            createdAt = reportFile.lastModified(),
            summary = reason,
            fullContent = content
        )
    }

    suspend fun exportDiagnosticBundle(
        profile: GameProfile?,
        backendStatus: NativeBackendStatus?,
        javaRuntimes: List<JavaRuntimeInfo>,
        consoleLogs: String
    ): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val outFile = File(storage.logsDir, "litedirt-diagnostics-$stamp.txt")
        outFile.parentFile?.mkdirs()

        val report = buildString {
            appendLine("=== Litedirt Launcher Diagnostic Bundle (@litedirts) ===")
            appendLine("Generated: $stamp")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${(Build.SUPPORTED_ABIS ?: emptyArray()).joinToString(", ")}")
            appendLine()
            appendLine("-- Active Profile --")
            appendLine("Name: ${profile?.name ?: "None"}")
            appendLine("Minecraft: ${profile?.minecraftVersion ?: "N/A"}")
            appendLine("Loader: ${profile?.modLoader?.displayName ?: "Vanilla"} ${profile?.modLoaderVersion ?: ""}")
            appendLine()
            appendLine("-- Java Runtimes --")
            javaRuntimes.forEach { rt ->
                appendLine("Java ${rt.majorVersion}: installed=${rt.isInstalled}, executable=${rt.isExecutable}, path=${rt.javaBinary.absolutePath}")
            }
            appendLine()
            appendLine("-- Native Backend Checks --")
            if (backendStatus != null) {
                backendStatus.checks.forEach { chk ->
                    appendLine("${chk.libraryName}: present=${chk.isPresent}, required=${chk.isRequired}, path=${chk.foundPath ?: "missing"}")
                }
            }
            appendLine()
            appendLine("-- Console Output (Tokens Redacted) --")
            appendLine(MicrosoftAuth.redactTokens(consoleLogs).ifBlank { "(empty)" })
        }

        outFile.writeText(report)
        outFile
    }
}
