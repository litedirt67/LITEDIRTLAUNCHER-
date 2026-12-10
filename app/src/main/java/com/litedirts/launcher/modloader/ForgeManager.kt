package com.litedirts.launcher.modloader

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.runtime.JavaRuntimeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

class ForgeManager(
    private val storage: StorageManager,
    private val libraryManager: LibraryManager,
    private val javaRuntimeManager: JavaRuntimeManager,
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

    suspend fun downloadAndPrepareInstaller(
        gameVersion: String,
        forgeVersion: String,
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val url = buildInstallerUrl(gameVersion, forgeVersion)
        val profileId = profileVersionId(gameVersion, forgeVersion)
        val versionDir = storage.getVersionDirectory(profileId)
        val installerJar = File(versionDir, "forge-installer.jar")

        console.info("Forge", "Downloading Forge installer from $url")
        val dlRes = ApiClient.downloadFile(url, installerJar, isPaused = isPaused) { down, total ->
            if (total > 0) {
                val pct = ((down * 100) / total).toInt().coerceIn(0, 100)
                onProgress(InstallProgress("Downloading Forge Installer", pct, 100, installerJar.name))
            }
        }
        if (dlRes.isFailure) {
            return@withContext Result.failure(dlRes.exceptionOrNull() ?: Exception("Failed to download Forge installer"))
        }

        var versionJson: JSONObject? = null
        var installProfileJson: JSONObject? = null
        try {
            ZipFile(installerJar).use { zip ->
                zip.getEntry("version.json")?.let { entry ->
                    val content = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    File(versionDir, "$profileId.json").writeText(content)
                    versionJson = JSONObject(content)
                    console.info("Forge", "Extracted version.json for $profileId.")
                }
                zip.getEntry("install_profile.json")?.let { entry ->
                    val content = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    File(versionDir, "install_profile.json").writeText(content)
                    installProfileJson = JSONObject(content)
                }
            }
        } catch (e: Exception) {
            console.warn("Forge", "Could not inspect installer JAR: ${e.message}")
        }

        versionJson?.let { vJson ->
            console.info("Forge", "Downloading Forge version libraries...")
            val libRes = libraryManager.downloadLibraries(
                versionJson = vJson,
                verifyChecksums = false,
                allowUnresolvedLocalArtifacts = true,
                isPaused = isPaused,
                onProgress = onProgress
            )
            if (libRes.isFailure) {
                return@withContext Result.failure(libRes.exceptionOrNull() ?: Exception("Failed to download Forge libraries"))
            }
        }

        installProfileJson?.let { pJson ->
            console.info("Forge", "Downloading Forge installer processor libraries...")
            libraryManager.downloadLibraries(
                versionJson = pJson,
                verifyChecksums = false,
                allowUnresolvedLocalArtifacts = true,
                isPaused = isPaused,
                onProgress = onProgress
            )
        }

        // Execute headless installer if an executable Android OpenJDK runtime is available
        val reqJava = JavaRuntimeManager.getRequiredJavaVersion(gameVersion)
        val jre = javaRuntimeManager.findBestRuntime(reqJava)
        if (jre != null && jre.isExecutable) {
            console.info("Forge", "Running Forge installer via OpenJDK ${jre.majorVersion}...")
            runHeadlessInstaller(jre.javaBinary, installerJar, storage.defaultRootDir)
        } else {
            console.warn("Forge", "Forge version/processor libraries downloaded. Install OpenJDK $reqJava to run installer processors on-device.")
        }

        Result.success(profileId)
    }

    private fun runHeadlessInstaller(javaBin: File, installerJar: File, minecraftDir: File) {
        try {
            val profilesJson = File(minecraftDir, "launcher_profiles.json")
            if (!profilesJson.exists()) {
                profilesJson.writeText("""{"profiles":{}}""")
            }
            val process = ProcessBuilder(
                javaBin.absolutePath,
                "-Djava.awt.headless=true",
                "-jar",
                installerJar.absolutePath,
                "--installClient",
                minecraftDir.absolutePath
            )
                .directory(minecraftDir)
                .redirectErrorStream(true)
                .start()

            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { console.info("ForgeInstaller", it) }
            }
            val exit = process.waitFor()
            if (exit == 0) {
                console.info("Forge", "Forge headless client installation succeeded.")
            } else {
                console.warn("Forge", "Forge installer exited with code $exit.")
            }
        } catch (e: Exception) {
            console.warn("Forge", "Could not run Forge installer process: ${e.message}")
        }
    }

    companion object {
        fun profileVersionId(gameVersion: String, forgeVersion: String): String =
            "$gameVersion-forge-$forgeVersion"
    }
}
