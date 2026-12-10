package com.litedirts.launcher.core.storage

import android.content.Context
import java.io.File

data class StorageBreakdown(
    val versionsBytes: Long,
    val librariesBytes: Long,
    val assetsBytes: Long,
    val runtimesBytes: Long,
    val modsAndPacksBytes: Long,
    val logsAndCrashesBytes: Long
) {
    val totalBytes: Long
        get() = versionsBytes + librariesBytes + assetsBytes + runtimesBytes + modsAndPacksBytes + logsAndCrashesBytes
}

class StorageManager(private val context: Context) {

    val defaultRootDir: File = File(context.filesDir, ".minecraft").apply { mkdirs() }
    val runtimesDir: File = File(context.filesDir, "runtimes").apply { mkdirs() }
    val nativeLibrariesDir: File = File(context.filesDir, "native_libs").apply { mkdirs() }
    val controlLayoutsDir: File = File(context.filesDir, "control_layouts").apply { mkdirs() }

    val versionsDir: File get() = File(defaultRootDir, "versions").apply { mkdirs() }
    val librariesDir: File get() = File(defaultRootDir, "libraries").apply { mkdirs() }
    val assetsDir: File get() = File(defaultRootDir, "assets").apply { mkdirs() }
    val assetIndexesDir: File get() = File(assetsDir, "indexes").apply { mkdirs() }
    val assetObjectsDir: File get() = File(assetsDir, "objects").apply { mkdirs() }
    val modsDir: File get() = File(defaultRootDir, "mods").apply { mkdirs() }
    val shaderpacksDir: File get() = File(defaultRootDir, "shaderpacks").apply { mkdirs() }
    val resourcepacksDir: File get() = File(defaultRootDir, "resourcepacks").apply { mkdirs() }
    val crashReportsDir: File get() = File(defaultRootDir, "crash-reports").apply { mkdirs() }
    val logsDir: File get() = File(defaultRootDir, "logs").apply { mkdirs() }

    fun resolveGameDirectory(customPath: String?): File {
        if (customPath.isNullOrBlank()) return defaultRootDir
        val custom = File(customPath.trim())
        return if (custom.exists() || custom.mkdirs()) custom else defaultRootDir
    }

    fun getModsDirectory(gameDir: File = defaultRootDir): File = File(gameDir, "mods").apply { mkdirs() }
    fun getShaderpacksDirectory(gameDir: File = defaultRootDir): File = File(gameDir, "shaderpacks").apply { mkdirs() }
    fun getResourcepacksDirectory(gameDir: File = defaultRootDir): File = File(gameDir, "resourcepacks").apply { mkdirs() }
    fun getCrashReportsDirectory(gameDir: File = defaultRootDir): File = File(gameDir, "crash-reports").apply { mkdirs() }

    fun getVersionDirectory(versionId: String): File = File(versionsDir, versionId).apply { mkdirs() }
    fun getVersionNativesDirectory(versionId: String): File = File(getVersionDirectory(versionId), "natives").apply { mkdirs() }
    fun getClientJar(versionId: String): File = File(getVersionDirectory(versionId), "$versionId.jar")
    fun getVersionJson(versionId: String): File = File(getVersionDirectory(versionId), "$versionId.json")
    fun getLatestLog(): File = File(logsDir, "latest.log")

    fun computeStorageBreakdown(gameDir: File = defaultRootDir): StorageBreakdown {
        return StorageBreakdown(
            versionsBytes = directorySize(versionsDir),
            librariesBytes = directorySize(librariesDir),
            assetsBytes = directorySize(assetsDir),
            runtimesBytes = directorySize(runtimesDir),
            modsAndPacksBytes = directorySize(getModsDirectory(gameDir)) +
                directorySize(getShaderpacksDirectory(gameDir)) +
                directorySize(getResourcepacksDirectory(gameDir)),
            logsAndCrashesBytes = directorySize(logsDir) + directorySize(getCrashReportsDirectory(gameDir))
        )
    }

    fun deleteInstalledVersion(versionId: String): Boolean {
        val dir = File(versionsDir, versionId)
        return if (dir.exists()) dir.deleteRecursively() else false
    }

    fun pruneTempPartFiles(): Int {
        var count = 0
        listOf(defaultRootDir, runtimesDir).forEach { root ->
            root.walkTopDown().filter { it.isFile && it.name.endsWith(".part") }.forEach {
                if (it.delete()) count++
            }
        }
        return count
    }

    fun clearLogsAndCrashReports(gameDir: File = defaultRootDir) {
        logsDir.listFiles()?.forEach { it.deleteRecursively() }
        getCrashReportsDirectory(gameDir).listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
