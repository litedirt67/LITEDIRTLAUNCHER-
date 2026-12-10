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
        val indexSize = assetIndexObj.optLong("size", -1L).takeIf { it >= 0L }

        val indexFile = File(storage.assetIndexesDir, "$indexId.json")
        val indexNeedsDownload = !indexFile.exists() ||
            (verifyChecksums && indexSize != null && indexSize > 0L && indexFile.length() != indexSize) ||
            (verifyChecksums && indexSha1 != null && !ApiClient.computeSha1(indexFile).equals(indexSha1, ignoreCase = true))
        if (indexNeedsDownload) {
            onProgress(InstallProgress("Asset Index", 0, 1, "$indexId.json"))
            val indexRes = ApiClient.downloadFile(
                urlStr = indexUrl,
                targetFile = indexFile,
                expectedSha1 = if (verifyChecksums) indexSha1 else null,
                expectedSize = if (verifyChecksums) indexSize else null,
                isPaused = isPaused
            )
            if (indexRes.isFailure) {
                return@withContext Result.failure(indexRes.exceptionOrNull() ?: Exception("Failed to download asset index"))
            }
        }

        val indexJson = JSONObject(indexFile.readText())
        val isVirtual = indexJson.optBoolean("virtual", false)
        val mapToResources = indexJson.optBoolean("map_to_resources", false)
        val objectsJson = indexJson.optJSONObject("objects") ?: return@withContext Result.success(0)
        val specs = parseAssetIndex(objectsJson)
        val total = specs.size
        var completed = 0

        for (spec in specs) {
            val target = File(storage.assetObjectsDir, "${spec.subDir}/${spec.hash}")
            val needsDownload = !target.exists() ||
                (spec.size > 0L && target.length() != spec.size) ||
                (verifyChecksums && !ApiClient.computeSha1(target).equals(spec.hash, ignoreCase = true))

            if (needsDownload) {
                val res = ApiClient.downloadFile(
                    urlStr = spec.downloadUrl,
                    targetFile = target,
                    expectedSha1 = if (verifyChecksums) spec.hash else null,
                    expectedSize = if (verifyChecksums && spec.size > 0L) spec.size else null,
                    isPaused = isPaused
                )
                if (res.isFailure) {
                    return@withContext Result.failure(res.exceptionOrNull() ?: Exception("Asset failed: ${spec.key}"))
                }
            }

            if (target.exists() && (isVirtual || mapToResources)) {
                materializeLegacyAsset(target, spec.key, isVirtual = isVirtual, mapToResources = mapToResources)
            }

            completed++
            if (completed % 25 == 0 || completed == total) {
                onProgress(InstallProgress("Downloading Assets", completed, total, spec.key))
            }
        }

        Result.success(total)
    }

    internal fun materializeLegacyAsset(
        objectFile: File,
        assetKey: String,
        isVirtual: Boolean,
        mapToResources: Boolean
    ) {
        if (!objectFile.exists()) return
        if (isVirtual) {
            val virtualDest = File(File(storage.assetsDir, "virtual/legacy"), assetKey)
            if (!virtualDest.exists() || virtualDest.length() != objectFile.length()) {
                virtualDest.parentFile?.mkdirs()
                objectFile.copyTo(virtualDest, overwrite = true)
            }
        }
        if (mapToResources) {
            val resourcesDest = File(File(storage.defaultRootDir, "resources"), assetKey)
            if (!resourcesDest.exists() || resourcesDest.length() != objectFile.length()) {
                resourcesDest.parentFile?.mkdirs()
                objectFile.copyTo(resourcesDest, overwrite = true)
            }
        }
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
