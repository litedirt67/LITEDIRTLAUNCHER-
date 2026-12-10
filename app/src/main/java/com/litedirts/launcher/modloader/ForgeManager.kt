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

class ForgeManager(
    private val storage: StorageManager,
    private val console: ConsoleManager
) {
    private val promotionsUrl = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json"

    suspend fun getSupportedVersions(gameVersion: String): Result<List<ModLoaderVersion>> = withContext(Dispatchers.IO) {
        ApiClient.fetchJson(promotionsUrl).mapCatching { root ->
            val promos = root.getJSONObject("promos")
            val results = mutableListOf<ModLoaderVersion>()
            val recKey = "$gameVersion-recommended"
            val latKey = "$gameVersion-latest"

            if (promos.has(recKey)) {
                val ver = promos.getString(recKey)
                results.add(
                    ModLoaderVersion(
                        loaderType = ModLoaderType.FORGE,
                        version = ver,
                        isStable = true,
                        downloadUrl = buildInstallerUrl(gameVersion, ver)
                    )
                )
            }
            if (promos.has(latKey)) {
                val ver = promos.getString(latKey)
                if (results.none { it.version == ver }) {
                    results.add(
                        ModLoaderVersion(
                            loaderType = ModLoaderType.FORGE,
                            version = ver,
                            isStable = false,
                            downloadUrl = buildInstallerUrl(gameVersion, ver)
                        )
                    )
                }
            }
            results
        }
    }

    fun buildInstallerUrl(gameVersion: String, forgeVersion: String): String {
        val full = "$gameVersion-$forgeVersion"
        return "https://maven.minecraftforge.net/net/minecraftforge/forge/$full/forge-$full-installer.jar"
    }

    /**
     * Downloads the Forge installer JAR and extracts its version.json/install_profile.json.
     * Note: Full Forge client installation on 1.13+ requires executing Forge's Java installer
     * processors with an installed Android OpenJDK runtime.
     */
    suspend fun downloadAndPrepareInstaller(
        gameVersion: String,
        forgeVersion: String,
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = buildInstallerUrl(gameVersion, forgeVersion)
        val profileId = "$gameVersion-forge-$forgeVersion"
        val versionDir = storage.getVersionDirectory(profileId)
        val installerJar = File(versionDir, "forge-installer.jar")

        console.info("Forge", "Downloading Forge installer from $url")
        val dlRes = ApiClient.downloadFile(url, installerJar) { down, total ->
            if (total > 0) {
                val pct = ((down * 100) / total).toInt().coerceIn(0, 100)
                onProgress(InstallProgress("Downloading Forge Installer", pct, 100, installerJar.name))
            }
        }
        if (dlRes.isFailure) {
            return@withContext Result.failure(dlRes.exceptionOrNull() ?: Exception("Failed to download Forge installer"))
        }

        try {
            ZipFile(installerJar).use { zip ->
                val versionEntry = zip.getEntry("version.json")
                if (versionEntry != null) {
                    val content = zip.getInputStream(versionEntry).bufferedReader().use { it.readText() }
                    File(versionDir, "$profileId.json").writeText(content)
                    console.info("Forge", "Extracted version.json for $profileId.")
                }
                val profileEntry = zip.getEntry("install_profile.json")
                if (profileEntry != null) {
                    val content = zip.getInputStream(profileEntry).bufferedReader().use { it.readText() }
                    File(versionDir, "install_profile.json").writeText(content)
                }
            }
        } catch (e: Exception) {
            console.warn("Forge", "Could not inspect installer JAR: ${e.message}")
        }

        console.warn("Forge", "Forge 1.13+ installer processors require an active Android OpenJDK runtime to remap client libraries.")
        Result.success(installerJar)
    }
}
