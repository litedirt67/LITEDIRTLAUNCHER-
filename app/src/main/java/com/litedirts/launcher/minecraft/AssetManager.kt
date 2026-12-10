package com.litedirts.launcher.minecraft

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class AssetObjectSpec(
    val key: String,
    val hash: String,
    val size: Long
) {
    val subDir: String get() = hash.take(2)
    val downloadUrl: String get() = "https://resources.download.minecraft.net/$subDir/$hash"
}

class AssetManager(private val storage: StorageManager) {

    suspend fun downloadAssetsForVersion(
        versionJson: JSONObject,
        verifyChecksums: Boolean = true,
        onProgress: (InstallProgress) -> Unit = {},
        isPaused: () -> Boolean = { false }
    ): Result<Int> = withContext(Dispatchers.IO) {
        val assetIndexObj = versionJson.optJSONObject("assetIndex")
            ?: return@withContext Result.success(0)

        val indexId = assetIndexObj.getString("id")
        val indexUrl = assetIndexObj.getString("url")
        val indexSha1 = assetIndexObj.optString("sha1").takeIf { it.isNotBlank() }

        val indexFile = File(storage.assetIndexesDir, "$indexId.json")
        if (!indexFile.exists() || (verifyChecksums && indexSha1 != null && ApiClient.computeSha1(indexFile) != indexSha1)) {
            onProgress(InstallProgress("Asset Index", 0, 1, "$indexId.json"))
            val indexRes = ApiClient.downloadFile(indexUrl, indexFile, indexSha1, isPaused = isPaused)
            if (indexRes.isFailure) {
                return@withContext Result.failure(indexRes.exceptionOrNull() ?: Exception("Failed to download asset index"))
            }
        }

        val indexJson = JSONObject(indexFile.readText())
        val objectsJson = indexJson.optJSONObject("objects") ?: return@withContext Result.success(0)
        val specs = parseAssetIndex(objectsJson)
        val total = specs.size
        var completed = 0

        for (spec in specs) {
            val target = File(storage.assetObjectsDir, "${spec.subDir}/${spec.hash}")
            val needsDownload = !target.exists() ||
                target.length() != spec.size ||
                (verifyChecksums && ApiClient.computeSha1(target) != spec.hash)

            if (needsDownload) {
                val res = ApiClient.downloadFile(spec.downloadUrl, target, if (verifyChecksums) spec.hash else null, isPaused = isPaused)
                if (res.isFailure) {
                    return@withContext Result.failure(res.exceptionOrNull() ?: Exception("Asset failed: ${spec.key}"))
                }
            }
            completed++
            if (completed % 25 == 0 || completed == total) {
                onProgress(InstallProgress("Downloading Assets", completed, total, spec.key))
            }
        }

        Result.success(total)
    }

    fun parseAssetIndex(objectsJson: JSONObject): List<AssetObjectSpec> {
        val list = mutableListOf<AssetObjectSpec>()
        val keys = objectsJson.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val entry = objectsJson.getJSONObject(key)
            val hash = entry.getString("hash")
            val size = entry.optLong("size", 0L)
            list.add(AssetObjectSpec(key = key, hash = hash, size = size))
        }
        return list
    }
}
