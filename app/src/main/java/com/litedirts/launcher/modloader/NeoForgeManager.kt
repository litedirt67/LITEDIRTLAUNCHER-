package com.litedirts.launcher.modloader

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

class NeoForgeManager(
    private val storage: StorageManager,
    private val console: ConsoleManager
) {
    private val mavenVersionsUrl = "https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge"

    suspend fun getSupportedVersions(gameVersion: String): Result<List<ModLoaderVersion>> = withContext(Dispatchers.IO) {
        // NeoForge versions track MC minor version: e.g. 1.20.4 -> 20.4.x, 1.21.1 -> 21.1.x
        val prefix = mcVersionToNeoForgePrefix(gameVersion)
            ?: return@withContext Result.success(emptyList())

        ApiClient.fetchJson(mavenVersionsUrl).mapCatching { root ->
            val arr = root.getJSONArray("versions")
            val list = mutableListOf<ModLoaderVersion>()
            for (i in arr.length() - 1 downTo 0) {
                val ver = arr.getString(i)
                if (ver.startsWith(prefix)) {
                    list.add(
                        ModLoaderVersion(
                            loaderType = ModLoaderType.NEOFORGE,
                            version = ver,
                            isStable = !ver.contains("beta", ignoreCase = true) && !ver.contains("alpha", ignoreCase = true),
                            downloadUrl = buildInstallerUrl(ver)
                        )
                    )
                }
                if (list.size >= 15) break
            }
            list
        }
    }

    fun mcVersionToNeoForgePrefix(gameVersion: String): String? {
        val parts = gameVersion.split(".")
        if (parts.size < 2 || parts[0] != "1") return null
        val minor = parts[1]
        val patch = if (parts.size >= 3) parts[2] else "0"
        return "$minor.$patch."
    }

    fun buildInstallerUrl(neoForgeVersion: String): String {
        return "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neoForgeVersion/neoforge-$neoForgeVersion-installer.jar"
    }

    suspend fun downloadAndPrepareInstaller(
        gameVersion: String,
        neoForgeVersion: String,
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = buildInstallerUrl(neoForgeVersion)
        val profileId = "neoforge-$neoForgeVersion"
        val versionDir = storage.getVersionDirectory(profileId)
        val installerJar = File(versionDir, "neoforge-installer.jar")

        console.info("NeoForge", "Downloading NeoForge installer for $gameVersion ($neoForgeVersion)...")
        val dlRes = ApiClient.downloadFile(url, installerJar) { down, total ->
            if (total > 0) {
                val pct = ((down * 100) / total).toInt().coerceIn(0, 100)
                onProgress(InstallProgress("Downloading NeoForge Installer", pct, 100, installerJar.name))
            }
        }
        if (dlRes.isFailure) {
            return@withContext Result.failure(dlRes.exceptionOrNull() ?: Exception("NeoForge download failed"))
        }

        try {
            ZipFile(installerJar).use { zip ->
                val versionEntry = zip.getEntry("version.json")
                if (versionEntry != null) {
                    val content = zip.getInputStream(versionEntry).bufferedReader().use { it.readText() }
                    File(versionDir, "$profileId.json").writeText(content)
                }
            }
        } catch (e: Exception) {
            console.warn("NeoForge", "Could not extract version.json: ${e.message}")
        }

        console.warn("NeoForge", "NeoForge installation requires executing Java installer processors with an installed OpenJDK 17/21 runtime.")
        Result.success(installerJar)
    }
}
