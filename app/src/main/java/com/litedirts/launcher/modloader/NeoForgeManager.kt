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

class NeoForgeManager(
    private val storage: StorageManager,
    private val libraryManager: LibraryManager,
    private val javaRuntimeManager: JavaRuntimeManager,
    private val console: ConsoleManager
) {
    private val mavenVersionsUrl = "https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge"

    suspend fun getSupportedVersions(gameVersion: String): Result<List<ModLoaderVersion>> = withContext(Dispatchers.IO) {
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
                if (list.size >= 20) break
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
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val url = buildInstallerUrl(neoForgeVersion)
        val profileId = profileVersionId(neoForgeVersion)
        val versionDir = storage.getVersionDirectory(profileId)
        val installerJar = File(versionDir, "neoforge-installer.jar")

        console.info("NeoForge", "Downloading NeoForge installer for $gameVersion ($neoForgeVersion)...")
        val dlRes = ApiClient.downloadFile(url, installerJar, isPaused = isPaused) { down, total ->
            if (total > 0) {
                val pct = ((down * 100) / total).toInt().coerceIn(0, 100)
                onProgress(InstallProgress("Downloading NeoForge Installer", pct, 100, installerJar.name))
            }
        }
        if (dlRes.isFailure) {
            return@withContext Result.failure(dlRes.exceptionOrNull() ?: Exception("NeoForge download failed"))
        }

        var versionJson: JSONObject? = null
        var installProfileJson: JSONObject? = null
        try {
            ZipFile(installerJar).use { zip ->
                zip.getEntry("version.json")?.let { entry ->
                    val content = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    File(versionDir, "$profileId.json").writeText(content)
                    versionJson = JSONObject(content)
                }
                zip.getEntry("install_profile.json")?.let { entry ->
                    val content = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    File(versionDir, "install_profile.json").writeText(content)
                    installProfileJson = JSONObject(content)
                }
            }
        } catch (e: Exception) {
            console.warn("NeoForge", "Could not extract installer metadata: ${e.message}")
        }

        versionJson?.let { vJson ->
            console.info("NeoForge", "Downloading NeoForge version libraries...")
            val libRes = libraryManager.downloadLibraries(
                versionJson = vJson,
                verifyChecksums = false,
                allowUnresolvedLocalArtifacts = true,
                isPaused = isPaused,
                onProgress = onProgress
            )
            if (libRes.isFailure) {
                return@withContext Result.failure(libRes.exceptionOrNull() ?: Exception("Failed to download NeoForge libraries"))
            }
        }

        installProfileJson?.let { pJson ->
            console.info("NeoForge", "Downloading NeoForge processor libraries...")
            libraryManager.downloadLibraries(
                versionJson = pJson,
                verifyChecksums = false,
                allowUnresolvedLocalArtifacts = true,
                isPaused = isPaused,
                onProgress = onProgress
            )
        }

        val reqJava = JavaRuntimeManager.getRequiredJavaVersion(gameVersion)
        val jre = javaRuntimeManager.findBestRuntime(reqJava)
        if (jre != null && jre.isExecutable) {
            runHeadlessInstaller(jre.javaBinary, installerJar, storage.defaultRootDir)
        } else {
            console.warn("NeoForge", "NeoForge libraries prepared. OpenJDK $reqJava is required to execute installer processors.")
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
                lines.forEach { console.info("NeoForgeInstaller", it) }
            }
            val exit = process.waitFor()
            if (exit == 0) {
                console.info("NeoForge", "NeoForge headless client installation succeeded.")
            } else {
                console.warn("NeoForge", "NeoForge installer exited with code $exit.")
            }
        } catch (e: Exception) {
            console.warn("NeoForge", "Could not run NeoForge installer: ${e.message}")
        }
    }

    companion object {
        fun profileVersionId(neoForgeVersion: String): String = "neoforge-$neoForgeVersion"
    }
}
