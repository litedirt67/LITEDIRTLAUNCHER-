package com.litedirts.launcher.minecraft

import com.litedirts.launcher.core.model.MinecraftVersion
import com.litedirts.launcher.core.model.VersionManifest
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class VersionManager(private val storage: StorageManager) {
    private val manifestUrl = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"

    suspend fun fetchManifest(): Result<VersionManifest> = withContext(Dispatchers.IO) {
        ApiClient.fetchJson(manifestUrl).mapCatching { root ->
            parseManifestJson(root, getInstalledVersionIds())
        }
    }

    fun parseManifestJson(root: JSONObject, installedIds: Set<String> = emptySet()): VersionManifest {
        val latest = root.getJSONObject("latest")
        val latestRelease = latest.optString("release", "1.20.4")
        val latestSnapshot = latest.optString("snapshot", "")

        val array = root.getJSONArray("versions")
        val list = mutableListOf<MinecraftVersion>()

        for (i in 0 until array.length()) {
            val v = array.getJSONObject(i)
            val id = v.getString("id")
            list.add(
                MinecraftVersion(
                    id = id,
                    type = v.getString("type"),
                    url = v.getString("url"),
                    time = v.optString("time", ""),
                    releaseTime = v.optString("releaseTime", ""),
                    sha1 = v.optString("sha1", ""),
                    complianceLevel = v.optInt("complianceLevel", 1),
                    isInstalled = installedIds.contains(id)
                )
            )
        }

        return VersionManifest(
            latestRelease = latestRelease,
            latestSnapshot = latestSnapshot,
            versions = list
        )
    }

    fun getInstalledVersionIds(): Set<String> {
        val files = storage.versionsDir.listFiles() ?: return emptySet()
        return files.filter {
            it.isDirectory && File(it, "${it.name}.json").exists()
        }.map { it.name }.toSet()
    }

    fun readLocalVersionJson(versionId: String): JSONObject? {
        val file = storage.getVersionJson(versionId)
        if (!file.exists()) return null
        return try {
            JSONObject(file.readText())
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getVersionPackage(versionUrl: String, expectedSha1: String? = null): Result<JSONObject> =
        withContext(Dispatchers.IO) {
            if (expectedSha1.isNullOrBlank()) {
                ApiClient.fetchJson(versionUrl)
            } else {
                ApiClient.fetchText(versionUrl).mapCatching { rawText ->
                    val actualSha1 = ApiClient.computeSha1(rawText.toByteArray(Charsets.UTF_8))
                    if (!actualSha1.equals(expectedSha1, ignoreCase = true)) {
                        throw Exception("Version metadata SHA-1 mismatch: expected $expectedSha1, got $actualSha1")
                    }
                    JSONObject(rawText)
                }
            }
        }
}
