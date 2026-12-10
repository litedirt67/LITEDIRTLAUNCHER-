package com.litedirts.launcher.minecraft

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VersionIntegrityReport(
    val versionId: String,
    val hasVersionJson: Boolean,
    val hasClientJar: Boolean,
    val libraryValidation: LibraryValidationResult,
    val hasAssetIndex: Boolean
) {
    val isValid: Boolean
        get() = hasVersionJson && hasClientJar && libraryValidation.isComplete && hasAssetIndex
}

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
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            console.info("Installer", "Starting installation for Minecraft ${version.id}...")
            onProgress(InstallProgress("Fetching Package Metadata", 0, 1, "${version.id}.json"))

            val pkgResult = versionManager.getVersionPackage(
                versionUrl = version.url,
                expectedSha1 = if (verifyChecksums) version.sha1.takeIf { it.isNotBlank() } else null
            )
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
            val clientSize = clientObj?.optLong("size", -1L)?.takeIf { it >= 0L }
            val clientJar = storage.getClientJar(version.id)

            if (clientUrl.isNullOrBlank()) {
                if (!clientJar.exists() || clientJar.length() == 0L) {
                    val err = IllegalStateException("Version ${version.id} is missing required downloads.client.url")
                    console.error("Installer", err.message ?: "Missing client URL")
                    return@withContext Result.failure(err)
                }
            } else {
                val sizeMismatch = verifyChecksums && clientSize != null && clientSize > 0L && clientJar.length() != clientSize
                val sha1Mismatch = verifyChecksums && clientSha1 != null && !ApiClient.computeSha1(clientJar).equals(clientSha1, ignoreCase = true)
                val needsJar = !clientJar.exists() || clientJar.length() == 0L || sizeMismatch || sha1Mismatch

                if (needsJar) {
                    console.info("Installer", "Downloading client.jar for ${version.id}...")
                    onProgress(InstallProgress("Downloading Client JAR", 0, 100, clientJar.name))
                    val jarRes = ApiClient.downloadFile(
                        urlStr = clientUrl,
                        targetFile = clientJar,
                        expectedSha1 = if (verifyChecksums) clientSha1 else null,
                        expectedSize = if (verifyChecksums) clientSize else null,
                        isPaused = isPaused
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

            // 2. Download Libraries & Extract Compatible Native Classifiers
            console.info("Installer", "Resolving and downloading Java libraries for ${version.id}...")
            val nativesDir = storage.getVersionNativesDirectory(version.id)
            val libsRes = libraryManager.downloadLibraries(
                versionJson = pkgJson,
                verifyChecksums = verifyChecksums,
                extractNativesDir = nativesDir,
                allowUnresolvedLocalArtifacts = false,
                isPaused = isPaused,
                onLog = { msg -> console.info("LibraryResolver", msg) },
                onProgress = onProgress
            )
            if (libsRes.isFailure) {
                val err = libsRes.exceptionOrNull() ?: Exception("Library installation failed")
                console.error("Installer", err.message ?: "Library installation failed")
                return@withContext Result.failure(err)
            }
            console.info("Installer", "Verified ${libsRes.getOrDefault(emptyList()).size} libraries for ${version.id}.")

            // 3. Download Assets
            if (downloadAssets) {
                console.info("Installer", "Synchronizing Minecraft assets for ${version.id}...")
                val assetsRes = assetManager.downloadAssetsForVersion(pkgJson, verifyChecksums, onProgress, isPaused)
                if (assetsRes.isFailure) {
                    val err = assetsRes.exceptionOrNull() ?: Exception("Asset download failed")
                    console.error("Installer", err.message ?: "Asset download failed")
                    return@withContext Result.failure(err)
                }
                console.info("Installer", "Synchronized ${assetsRes.getOrDefault(0)} assets for ${version.id}.")
            }

            console.info("Installer", "Minecraft ${version.id} installation completed.")
            Result.success(clientJar)
        } catch (e: CancellationException) {
            console.warn("Installer", "Installation cancelled for ${version.id}.")
            throw e
        } catch (e: Exception) {
            console.error("Installer", "Unexpected installation error: ${e.message}")
            Result.failure(e)
        }
    }

    fun validateInstallation(versionId: String, verifyChecksums: Boolean = false): VersionIntegrityReport {
        val json = versionManager.readLocalVersionJson(versionId)
        val clientJar = storage.getClientJar(versionId)
        val clientObj = json?.optJSONObject("downloads")?.optJSONObject("client")
        val expectedJarSha1 = clientObj?.optString("sha1")?.takeIf { it.isNotBlank() }
        val expectedJarSize = clientObj?.optLong("size", -1L)?.takeIf { it >= 0L }
        val jarOk = clientJar.exists() && clientJar.length() > 0 &&
            (!verifyChecksums || expectedJarSize == null || expectedJarSize <= 0L || clientJar.length() == expectedJarSize) &&
            (!verifyChecksums || expectedJarSha1 == null || ApiClient.computeSha1(clientJar).equals(expectedJarSha1, true))

        val libResult = if (json != null) {
            libraryManager.validateLibraries(json, verifyChecksums)
        } else {
            LibraryValidationResult(0, 0, listOf("$versionId.json"))
        }

        val assetIndexId = json?.optJSONObject("assetIndex")?.optString("id")
        val assetIndexOk = assetIndexId.isNullOrBlank() || File(storage.assetIndexesDir, "$assetIndexId.json").exists()

        return VersionIntegrityReport(
            versionId = versionId,
            hasVersionJson = json != null,
            hasClientJar = jarOk,
            libraryValidation = libResult,
            hasAssetIndex = assetIndexOk
        )
    }
}
