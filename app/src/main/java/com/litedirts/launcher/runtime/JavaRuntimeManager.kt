package com.litedirts.launcher.runtime

import android.os.Build
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class JavaRuntimeInfo(
    val majorVersion: Int,
    val displayName: String,
    val installDirectory: File,
    val javaBinary: File,
    val isInstalled: Boolean,
    val isExecutable: Boolean,
    val downloadUrl: String
)

class JavaRuntimeManager(
    private val storage: StorageManager,
    private val console: ConsoleManager
) {
    fun getInstalledRuntimes(): List<JavaRuntimeInfo> {
        val abi = getDeviceAbi()
        return listOf(8, 17, 21).map { ver ->
            val dir = File(storage.runtimesDir, "java-$ver")
            val bin = File(dir, "bin/java")
            JavaRuntimeInfo(
                majorVersion = ver,
                displayName = "OpenJDK $ver ($abi)",
                installDirectory = dir,
                javaBinary = bin,
                isInstalled = bin.exists() && bin.length() > 0,
                isExecutable = bin.exists() && bin.canExecute(),
                downloadUrl = getRuntimeDownloadUrl(ver, abi)
            )
        }
    }

    fun findBestRuntime(requiredMajorVersion: Int): JavaRuntimeInfo? {
        val all = getInstalledRuntimes()
        return all.firstOrNull { it.majorVersion == requiredMajorVersion && it.isInstalled }
            ?: all.firstOrNull { it.majorVersion >= requiredMajorVersion && it.isInstalled }
    }

    suspend fun downloadRuntimePackage(
        majorVersion: Int,
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val abi = getDeviceAbi()
        val url = getRuntimeDownloadUrl(majorVersion, abi)
        val runtimeDir = File(storage.runtimesDir, "java-$majorVersion").apply { mkdirs() }
        val archiveFile = File(runtimeDir, "jre$majorVersion-android-$abi.tar.xz")

        console.info("JavaRuntime", "Downloading OpenJDK $majorVersion for $abi from $url")
        val dlRes = ApiClient.downloadFile(url, archiveFile) { down, total ->
            if (total > 0) {
                val pct = ((down * 100) / total).toInt().coerceIn(0, 100)
                onProgress(InstallProgress("Downloading OpenJDK $majorVersion", pct, 100, archiveFile.name))
            }
        }
        if (dlRes.isFailure) {
            val err = dlRes.exceptionOrNull() ?: Exception("Failed to download OpenJDK $majorVersion")
            console.error("JavaRuntime", err.message ?: "Download failed")
            return@withContext Result.failure(err)
        }

        // Note: Android stdlib java.util.zip does not natively decode .tar.xz without XZ/libarchive.
        // We retain the downloaded archive and attempt system tar/xz extraction if present on device.
        val extracted = trySystemTarExtract(archiveFile, runtimeDir)
        if (!extracted) {
            console.warn(
                "JavaRuntime",
                "Downloaded ${archiveFile.name}, but .tar.xz extraction requires native XZ/libarchive (e.g., org.tukaani:xz or JNI libarchive) or pre-extracted JRE."
            )
        } else {
            File(runtimeDir, "bin/java").setExecutable(true, false)
            console.info("JavaRuntime", "OpenJDK $majorVersion extracted and marked executable.")
        }
        Result.success(archiveFile)
    }

    private fun trySystemTarExtract(archive: File, destDir: File): Boolean {
        return try {
            val process = ProcessBuilder("tar", "-xJf", archive.absolutePath, "-C", destDir.absolutePath)
                .redirectErrorStream(true)
                .start()
            val exit = process.waitFor()
            exit == 0 && File(destDir, "bin/java").exists()
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        fun getRequiredJavaVersion(minecraftVersion: String): Int {
            val clean = minecraftVersion.trim().lowercase()
            return when {
                clean.startsWith("1.20.5") || clean.startsWith("1.20.6") ||
                    clean.startsWith("1.21") || clean.startsWith("24w") || clean.startsWith("25w") -> 21
                clean.startsWith("1.17") || clean.startsWith("1.18") ||
                    clean.startsWith("1.19") || clean.startsWith("1.20") ||
                    clean.startsWith("21w") || clean.startsWith("22w") || clean.startsWith("23w") -> 17
                else -> 8
            }
        }

        fun getDeviceAbi(): String {
            val abis = Build.SUPPORTED_ABIS
            return if (abis != null && abis.isNotEmpty()) abis[0] else "arm64-v8a"
        }

        fun getRuntimeDownloadUrl(majorVersion: Int, deviceAbi: String = getDeviceAbi()): String {
            val mappedAbi = when (deviceAbi) {
                "x86_64" -> "x86_64"
                "x86" -> "x86"
                "armeabi-v7a" -> "arm"
                else -> "aarch64"
            }
            return "https://github.com/PojavLauncherTeam/openjdk-multiarch-jdk/releases/download/v1.0.0/jre$majorVersion-android-$mappedAbi.tar.xz"
        }
    }
}
