package com.litedirts.launcher.minecraft

import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

data class LibraryArtifact(
    val name: String,
    val relativePath: String,
    val url: String,
    val sha1: String?,
    val isNativeClassifier: Boolean = false
)

data class LibraryValidationResult(
    val totalExpected: Int,
    val validCount: Int,
    val missingOrCorrupt: List<String>
) {
    val isComplete: Boolean get() = missingOrCorrupt.isEmpty()
}

class LibraryManager(private val storage: StorageManager) {

    suspend fun downloadLibraries(
        versionJson: JSONObject,
        verifyChecksums: Boolean = true,
        extractNativesDir: File? = null,
        isPaused: () -> Boolean = { false },
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<List<File>> = withContext(Dispatchers.IO) {
        val libsArray = versionJson.optJSONArray("libraries") ?: return@withContext Result.success(emptyList())
        val artifacts = resolveLibraries(libsArray)
        val total = artifacts.size
        val localFiles = mutableListOf<File>()

        artifacts.forEachIndexed { index, artifact ->
            val target = File(storage.librariesDir, artifact.relativePath)
            val needsDownload = !target.exists() ||
                (verifyChecksums && !artifact.sha1.isNullOrBlank() && ApiClient.computeSha1(target) != artifact.sha1)

            if (needsDownload && artifact.url.isNotBlank()) {
                val res = ApiClient.downloadFile(
                    urlStr = artifact.url,
                    targetFile = target,
                    expectedSha1 = if (verifyChecksums) artifact.sha1 else null,
                    isPaused = isPaused
                )
                if (res.isFailure) {
                    return@withContext Result.failure(res.exceptionOrNull() ?: Exception("Failed library: ${artifact.name}"))
                }
            }
            if (target.exists()) {
                if (artifact.isNativeClassifier && extractNativesDir != null) {
                    extractNativeEntries(target, extractNativesDir)
                } else {
                    localFiles.add(target)
                }
            }
            onProgress(InstallProgress("Downloading Libraries", index + 1, total, artifact.name))
        }

        Result.success(localFiles)
    }

    fun resolveLibraries(librariesArray: JSONArray, currentOs: String = "linux"): List<LibraryArtifact> {
        val list = mutableListOf<LibraryArtifact>()
        for (i in 0 until librariesArray.length()) {
            val lib = librariesArray.getJSONObject(i)
            val rules = lib.optJSONArray("rules")
            if (rules != null && !evaluateRules(rules, currentOs)) {
                continue
            }

            val name = lib.optString("name", "")
            val downloads = lib.optJSONObject("downloads")
            val artifactObj = downloads?.optJSONObject("artifact")

            if (artifactObj != null) {
                val path = artifactObj.optString("path").ifBlank { mavenCoordsToPath(name) }
                val url = artifactObj.optString("url")
                val sha1 = artifactObj.optString("sha1").takeIf { it.isNotBlank() }
                if (path.isNotBlank()) {
                    list.add(LibraryArtifact(name = name, relativePath = path, url = url, sha1 = sha1))
                }
            } else if (name.isNotBlank()) {
                val baseRepo = lib.optString("url", "https://libraries.minecraft.net/").trimEnd('/') + "/"
                val path = mavenCoordsToPath(name)
                if (path.isNotBlank()) {
                    list.add(LibraryArtifact(name = name, relativePath = path, url = "$baseRepo$path", sha1 = null))
                }
            }

            // Also resolve Linux/Android native classifiers if declared
            val classifiers = downloads?.optJSONObject("classifiers")
            val nativesKey = lib.optJSONObject("natives")?.optString(currentOs)?.replace("\${arch}", "64")
            val nativeClassifierObj = if (!nativesKey.isNullOrBlank()) {
                classifiers?.optJSONObject(nativesKey)
            } else {
                classifiers?.optJSONObject("natives-linux") ?: classifiers?.optJSONObject("natives-linux-arm64")
            }
            if (nativeClassifierObj != null) {
                val nPath = nativeClassifierObj.optString("path")
                val nUrl = nativeClassifierObj.optString("url")
                val nSha1 = nativeClassifierObj.optString("sha1").takeIf { it.isNotBlank() }
                if (nPath.isNotBlank() && nUrl.isNotBlank()) {
                    list.add(
                        LibraryArtifact(
                            name = "$name (native)",
                            relativePath = nPath,
                            url = nUrl,
                            sha1 = nSha1,
                            isNativeClassifier = true
                        )
                    )
                }
            }
        }
        return list
    }

    fun evaluateRules(rules: JSONArray, currentOs: String = "linux"): Boolean {
        var allowed = false
        for (i in 0 until rules.length()) {
            val rule = rules.getJSONObject(i)
            val action = rule.optString("action", "allow")
            val osObj = rule.optJSONObject("os")
            val matchesOs = if (osObj == null) {
                true
            } else {
                val osName = osObj.optString("name", "")
                osName.isBlank() || osName.equals(currentOs, ignoreCase = true)
            }

            if (rule.has("features")) continue

            if (matchesOs) {
                allowed = action == "allow"
            }
        }
        return allowed
    }

    fun mavenCoordsToPath(coords: String): String {
        val parts = coords.split(":")
        if (parts.size < 3) return ""
        val group = parts[0].replace('.', '/')
        val artifact = parts[1]
        val versionAndExt = parts[2].split("@")
        val version = versionAndExt[0]
        val ext = if (versionAndExt.size > 1) versionAndExt[1] else "jar"
        val classifier = if (parts.size >= 4) "-${parts[3].substringBefore("@")}" else ""
        return "$group/$artifact/$version/$artifact-$version$classifier.$ext"
    }

    fun collectClasspathFiles(versionJson: JSONObject): List<File> {
        val libsArray = versionJson.optJSONArray("libraries") ?: return emptyList()
        return resolveLibraries(libsArray)
            .filterNot { it.isNativeClassifier }
            .map { File(storage.librariesDir, it.relativePath) }
            .filter { it.exists() }
    }

    fun validateLibraries(versionJson: JSONObject, verifyChecksums: Boolean = false): LibraryValidationResult {
        val libsArray = versionJson.optJSONArray("libraries") ?: return LibraryValidationResult(0, 0, emptyList())
        val artifacts = resolveLibraries(libsArray)
        val missing = mutableListOf<String>()
        var valid = 0
        artifacts.forEach { artifact ->
            val file = File(storage.librariesDir, artifact.relativePath)
            val ok = file.exists() && file.length() > 0 &&
                (!verifyChecksums || artifact.sha1.isNullOrBlank() || ApiClient.computeSha1(file).equals(artifact.sha1, true))
            if (ok) valid++ else missing.add(artifact.name)
        }
        return LibraryValidationResult(artifacts.size, valid, missing)
    }

    private fun extractNativeEntries(jarFile: File, destDir: File) {
        try {
            destDir.mkdirs()
            ZipFile(jarFile).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (!entry.isDirectory && (entry.name.endsWith(".so") || entry.name.endsWith(".so.1"))) {
                        val outName = File(entry.name).name
                        val outFile = File(destDir, outName)
                        zip.getInputStream(entry).use { input ->
                            FileOutputStream(outFile).use { output -> input.copyTo(output) }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Non-fatal if desktop native JAR cannot be extracted
        }
    }
}
