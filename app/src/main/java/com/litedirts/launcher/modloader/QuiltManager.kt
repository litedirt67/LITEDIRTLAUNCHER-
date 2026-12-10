package com.litedirts.launcher.modloader

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.model.ModLoaderVersion
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.minecraft.LibraryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class QuiltManager(
    private val storage: StorageManager,
    private val libraryManager: LibraryManager,
    private val console: ConsoleManager
) {
    private val baseUrl = "https://meta.quiltmc.org/v3/versions/loader"

    suspend fun getSupportedVersions(gameVersion: String): Result<List<ModLoaderVersion>> = withContext(Dispatchers.IO) {
        ApiClient.fetchJsonArray("$baseUrl/$gameVersion").mapCatching { array ->
            val list = mutableListOf<ModLoaderVersion>()
            for (i in 0 until array.length()) {
                val loaderObj = array.getJSONObject(i).getJSONObject("loader")
                list.add(
                    ModLoaderVersion(
                        loaderType = ModLoaderType.QUILT,
                        version = loaderObj.getString("version"),
                        isStable = !loaderObj.getString("version").contains("beta", ignoreCase = true)
                    )
                )
            }
            list
        }
    }

    suspend fun installQuiltProfile(
        gameVersion: String,
        loaderVersion: String,
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val profileUrl = "$baseUrl/$gameVersion/$loaderVersion/profile/json"
        val profileId = profileVersionId(gameVersion, loaderVersion)
        console.info("Quilt", "Fetching Quilt profile JSON from $profileUrl")

        val jsonRes = ApiClient.fetchJson(profileUrl)
        val profileJson = jsonRes.getOrElse {
            console.error("Quilt", "Failed to fetch Quilt profile: ${it.message}")
            return@withContext Result.failure(it)
        }

        val versionDir = storage.getVersionDirectory(profileId)
        File(versionDir, "$profileId.json").writeText(profileJson.toString(2))

        console.info("Quilt", "Downloading Quilt libraries...")
        val libsRes = libraryManager.downloadLibraries(
            versionJson = profileJson,
            verifyChecksums = false,
            isPaused = isPaused,
            onProgress = onProgress
        )
        if (libsRes.isFailure) {
            return@withContext Result.failure(libsRes.exceptionOrNull() ?: Exception("Quilt library download failed"))
        }

        console.info("Quilt", "Installed Quilt profile $profileId.")
        Result.success(profileId)
    }

    companion object {
        fun profileVersionId(gameVersion: String, loaderVersion: String): String =
            "quilt-loader-$loaderVersion-$gameVersion"
    }
}
