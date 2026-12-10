package com.litedirts.launcher.runtime

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

data class JavaRuntimeInfo(
    val majorVersion: Int,
    val displayName: String,
    val installDirectory: File,
    val javaBinary: File,
    val isInstalled: Boolean,
    val isExecutable: Boolean,
    val downloadUrl: String,
    val sizeBytes: Long = 0L
)

data class JavaCompatibilityCheck(
    val requiredMajor: Int,
    val selectedMajor: Int,
    val isCompatible: Boolean,
    val message: String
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
            val bytes = if (dir.exists()) dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
            JavaRuntimeInfo(
                majorVersion = ver,
                displayName = "OpenJDK $ver ($abi)",
                installDirectory = dir,
                javaBinary = bin,
                isInstalled = bin.exists() && bin.length() > 0,
                isExecutable = bin.exists() && bin.canExecute(),
                downloadUrl = getRuntimeDownloadUrl(ver, abi),
                sizeBytes = bytes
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
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val abi = getDeviceAbi()
        val url = getRuntimeDownloadUrl(majorVersion, abi)
        val runtimeDir = File(storage.runtimesDir, "java-$majorVersion").apply { mkdirs() }
        val archiveFile = File(runtimeDir, "jre$majorVersion-android-$abi.tar.xz")

        console.info("JavaRuntime", "Downloading OpenJDK $majorVersion for $abi from $url")
        val dlRes = ApiClient.downloadFile(url, archiveFile, isPaused = isPaused) { down, total ->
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

        val extracted = trySystemTarExtract(archiveFile, runtimeDir)
        if (!extracted) {
            console.warn(
                "JavaRuntime",
                "Downloaded ${archiveFile.name}, but .tar.xz extraction requires native XZ/libarchive or importing a .tar.gz / .zip JRE bundle."
            )
        } else {
            markBinariesExecutable(runtimeDir)
            console.info("JavaRuntime", "OpenJDK $majorVersion extracted and marked executable.")
        }
        Result.success(archiveFile)
    }

    suspend fun importRuntimeArchive(
        context: Context,
        uri: Uri,
        majorVersion: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val runtimeDir = File(storage.runtimesDir, "java-$majorVersion").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val displayName = resolveDisplayName(context, uri) ?: "jre-$majorVersion.zip"
            val tempFile = File(runtimeDir, displayName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(Exception("Could not open selected JRE archive"))

            val extracted = when {
                displayName.endsWith(".zip", ignoreCase = true) -> extractZip(tempFile, runtimeDir)
                displayName.endsWith(".tar.gz", ignoreCase = true) || displayName.endsWith(".tgz", ignoreCase = true) ->
                    extractTarGz(tempFile, runtimeDir)
                displayName.endsWith(".tar.xz", ignoreCase = true) -> trySystemTarExtract(tempFile, runtimeDir)
                else -> extractZip(tempFile, runtimeDir) || extractTarGz(tempFile, runtimeDir)
            }

            if (!extracted) {
                return@withContext Result.failure(Exception("Unsupported or corrupt JRE archive ($displayName). Use .zip or .tar.gz Android JRE bundle."))
            }

            normalizeNestedJreRoot(runtimeDir)
            markBinariesExecutable(runtimeDir)
            tempFile.delete()

            val javaBin = File(runtimeDir, "bin/java")
            if (!javaBin.exists()) {
                return@withContext Result.failure(Exception("Archive extracted, but bin/java was not found inside JRE root."))
            }

            console.info("JavaRuntime", "Imported OpenJDK $majorVersion from $displayName.")
            Result.success(javaBin)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteRuntime(majorVersion: Int): Boolean {
        val dir = File(storage.runtimesDir, "java-$majorVersion")
        return if (dir.exists()) dir.deleteRecursively() else false
    }

    private fun extractZip(archive: File, destDir: File): Boolean {
        return try {
            ZipInputStream(BufferedInputStream(FileInputStream(archive))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val target = File(destDir, entry.name)
                    if (!target.canonicalPath.startsWith(destDir.canonicalPath)) {
                        throw SecurityException("Blocked zip slip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { out -> zis.copyTo(out) }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Pure-Kotlin POSIX ustar `.tar.gz` extractor so Android devices without `tar`/`gzip` shell tools
     * can still unpack compressed OpenJDK bundles cleanly.
     */
    fun extractTarGz(archive: File, destDir: File): Boolean {
        return try {
            GZIPInputStream(BufferedInputStream(FileInputStream(archive))).use { gzis ->
                extractTarStream(gzis, destDir)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun extractTarStream(input: InputStream, destDir: File) {
        val header = ByteArray(512)
        while (true) {
            val read = readFully(input, header)
            if (read < 512 || header.all { it == 0.toByte() }) break

            val name = readTarString(header, 0, 100)
            val prefix = readTarString(header, 345, 155)
            val fullName = if (prefix.isNotBlank()) "$prefix/$name" else name
            if (fullName.isBlank()) break

            val sizeOctal = readTarString(header, 124, 12).trim()
            val fileSize = sizeOctal.toLongOrNull(8) ?: 0L
            val typeFlag = header[156].toInt().toChar()

            val target = File(destDir, fullName)
            if (!target.canonicalPath.startsWith(destDir.canonicalPath)) {
                throw SecurityException("Blocked tar traversal entry: $fullName")
            }

            if (typeFlag == '5') {
                target.mkdirs()
            } else if (typeFlag == '0' || typeFlag == '\u0000') {
                target.parentFile?.mkdirs()
                FileOutputStream(target).use { out ->
                    var remaining = fileSize
                    val buf = ByteArray(8192)
                    while (remaining > 0L) {
                        val toRead = minOf(buf.size.toLong(), remaining).toInt()
                        val n = input.read(buf, 0, toRead)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        remaining -= n
                    }
                }
                val padding = ((512 - (fileSize % 512)) % 512).toInt()
                if (padding > 0) skipFully(input, padding.toLong())
            } else {
                if (fileSize > 0) {
                    val totalSkip = fileSize + ((512 - (fileSize % 512)) % 512)
                    skipFully(input, totalSkip)
                }
            }
        }
    }

    private fun normalizeNestedJreRoot(runtimeDir: File) {
        if (File(runtimeDir, "bin/java").exists()) return
        val subDirs = runtimeDir.listFiles()?.filter { it.isDirectory } ?: return
        val candidate = subDirs.firstOrNull { File(it, "bin/java").exists() } ?: return
        candidate.listFiles()?.forEach { child ->
            val dest = File(runtimeDir, child.name)
            if (!dest.exists()) {
                child.renameTo(dest)
            }
        }
        candidate.deleteRecursively()
    }

    private fun markBinariesExecutable(runtimeDir: File) {
        File(runtimeDir, "bin").listFiles()?.forEach { it.setExecutable(true, false) }
        File(runtimeDir, "lib").listFiles()?.filter { it.name.endsWith(".so") }?.forEach {
            it.setExecutable(true, false)
        }
    }

    private fun trySystemTarExtract(archive: File, destDir: File): Boolean {
        return try {
            val process = ProcessBuilder("tar", "-xJf", archive.absolutePath, "-C", destDir.absolutePath)
                .redirectErrorStream(true)
                .start()
            val exit = process.waitFor()
            normalizeNestedJreRoot(destDir)
            exit == 0 && File(destDir, "bin/java").exists()
        } catch (_: Exception) {
            false
        }
    }

    private fun readFully(input: InputStream, buf: ByteArray): Int {
        var offset = 0
        while (offset < buf.size) {
            val n = input.read(buf, offset, buf.size - offset)
            if (n <= 0) break
            offset += n
        }
        return offset
    }

    private fun skipFully(input: InputStream, bytes: Long) {
        var rem = bytes
        val dump = ByteArray(1024)
        while (rem > 0) {
            val n = input.read(dump, 0, minOf(dump.size.toLong(), rem).toInt())
            if (n <= 0) break
            rem -= n
        }
    }

    private fun readTarString(buf: ByteArray, offset: Int, len: Int): String {
        val end = (offset until offset + len).firstOrNull { buf[it] == 0.toByte() } ?: (offset + len)
        return String(buf, offset, end - offset, Charsets.UTF_8)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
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

        fun validateJavaCompatibility(minecraftVersion: String, selectedJavaMajor: Int): JavaCompatibilityCheck {
            val required = getRequiredJavaVersion(minecraftVersion)
            val compatible = when (required) {
                21 -> selectedJavaMajor >= 21
                17 -> selectedJavaMajor >= 17
                else -> selectedJavaMajor >= 8
            }
            val msg = if (compatible) {
                "Java $selectedJavaMajor is compatible with Minecraft $minecraftVersion (requires Java $required+)."
            } else {
                "Minecraft $minecraftVersion requires OpenJDK $required+, but Java $selectedJavaMajor is configured."
            }
            return JavaCompatibilityCheck(required, selectedJavaMajor, compatible, msg)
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
