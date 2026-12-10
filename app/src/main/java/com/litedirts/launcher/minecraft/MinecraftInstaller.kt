package com.litedirts.launcher.minecraft

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MinecraftInstaller(
    private val storage: StorageManager,
    private val versionManager: VersionManager,
    private val libraryManager: LibraryManager,
    private val assetManager: AssetManager,
    private val console: ConsoleManager
) {
    suspend fun installVersion(
        version: MinecraftVersion,
        downloadAssets: Boolean = true,
        verifyChecksums: Boolean = true,
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            console.info("Installer", "Starting installation for Minecraft ${version.id}...")
            onProgress(InstallProgress("Fetching Package Metadata", 0, 1, "${version.id}.json"))

            val pkgResult = versionManager.getVersionPackage(version.url)
            val pkgJson = pkgResult.getOrElse {
                console.error("Installer", "Failed to fetch package metadata for ${version.id}: ${it.message}")
                return@withContext Result.failure(it)
            }

            val versionJsonFile = storage.getVersionJson(version.id)
            versionJsonFile.parentFile?.mkdirs()
            versionJsonFile.writeText(pkgJson.toString(2))

            // 1. Download Client JAR
            val clientObj = pkgJson.optJSONObject("downloads")?.optJSONObject("client")
            val clientUrl = clientObj?.optString("url")
            val clientSha1 = clientObj?.optString("sha1")?.takeIf { it.isNotBlank() }
            val clientJar = storage.getClientJar(version.id)

            if (!clientUrl.isNullOrBlank()) {
                val needsJar = !clientJar.exists() ||
                    (verifyChecksums && clientSha1 != null && ApiClient.computeSha1(clientJar) != clientSha1)

                if (needsJar) {
                    console.info("Installer", "Downloading client.jar for ${version.id}...")
                    onProgress(InstallProgress("Downloading Client JAR", 0, 100, clientJar.name))
                    val jarRes = ApiClient.downloadFile(
                        urlStr = clientUrl,
                        targetFile = clientJar,
                        expectedSha1 = if (verifyChecksums) clientSha1 else null
                    ) { downloaded, total ->
                        if (total > 0) {
                            val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            onProgress(InstallProgress("Downloading Client JAR", pct, 100, clientJar.name))
                        }
                    }
                    if (jarRes.isFailure) {
                        val err = jarRes.exceptionOrNull() ?: Exception("Client JAR download failed")
                        console.error("Installer", err.message ?: "Client JAR download failed")
                        return@withContext Result.failure(err)
                    }
                }
            }

            // 2. Download Libraries
            console.info("Installer", "Resolving and downloading Java libraries for ${version.id}...")
            val libsRes = libraryManager.downloadLibraries(pkgJson, verifyChecksums, onProgress)
            if (libsRes.isFailure) {
                val err = libsRes.exceptionOrNull() ?: Exception("Library installation failed")
                console.error("Installer", err.message ?: "Library installation failed")
                return@withContext Result.failure(err)
            }
            console.info("Installer", "Verified ${libsRes.getOrDefault(emptyList()).size} libraries for ${version.id}.")

            // 3. Download Assets (Optional toggle for fast validation vs full assets)
            if (downloadAssets) {
                console.info("Installer", "Synchronizing Minecraft assets for ${version.id}...")
                val assetsRes = assetManager.downloadAssetsForVersion(pkgJson, verifyChecksums, onProgress)
                if (assetsRes.isFailure) {
                    val err = assetsRes.exceptionOrNull() ?: Exception("Asset download failed")
                    console.error("Installer", err.message ?: "Asset download failed")
                    return@withContext Result.failure(err)
                }
                console.info("Installer", "Synchronized ${assetsRes.getOrDefault(0)} assets for ${version.id}.")
            }

            console.info("Installer", "Minecraft ${version.id} installation completed.")
            Result.success(clientJar)
        } catch (e: Exception) {
            console.error("Installer", "Unexpected installation error: ${e.message}")
            Result.failure(e)
        }
    }
}
