package com.litedirts.launcher.minecraft

import android.os.Build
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

data class RuntimePlatform(
    val osName: String = "linux",
    val abi: String = detectDeviceAbi(),
    val isAndroid: Boolean = true
) {
    val mojangArch: String
        get() = when (abi.lowercase()) {
            "arm64-v8a", "aarch64", "arm64" -> "arm64"
            "armeabi-v7a", "armeabi", "arm", "arm32" -> "arm"
            "x86_64", "amd64" -> "x86_64"
            "x86", "i386", "i686" -> "x86"
            else -> "arm64"
        }

    val archBits: String
        get() = if (mojangArch == "x86" || mojangArch == "arm") "32" else "64"

    val classifierCandidates: List<String>
        get() = when (osName.lowercase()) {
            "linux" -> when {
                isAndroid && mojangArch == "arm64" ->
                    listOf("natives-android-arm64", "natives-linux-arm64", "natives-linux-aarch64")
                isAndroid && mojangArch == "x86_64" ->
                    listOf("natives-android-x86_64", "natives-linux-x86_64", "natives-linux-amd64", "natives-linux")
                isAndroid && mojangArch == "arm" ->
                    listOf("natives-android-armeabi-v7a", "natives-linux-arm32", "natives-linux-arm")
                isAndroid && mojangArch == "x86" ->
                    listOf("natives-android-x86", "natives-linux-x86")
                mojangArch == "arm64" ->
                    listOf("natives-linux-arm64", "natives-linux-aarch64")
                mojangArch == "x86" ->
                    listOf("natives-linux-x86")
                else ->
                    listOf("natives-linux-x86_64", "natives-linux-amd64", "natives-linux")
            }
            "windows" -> when (mojangArch) {
                "arm64" -> listOf("natives-windows-arm64", "natives-windows")
                "x86" -> listOf("natives-windows-x86", "natives-windows")
                else -> listOf("natives-windows-x86_64", "natives-windows")
            }
            "osx", "macos" -> when (mojangArch) {
                "arm64" -> listOf("natives-macos-arm64", "natives-osx", "natives-macos")
                else -> listOf("natives-osx", "natives-macos")
            }
            else -> emptyList()
        }

    companion object {
        fun detectDeviceAbi(): String {
            return try {
                val abis = Build.SUPPORTED_ABIS
                if (abis != null && abis.isNotEmpty() && !abis[0].isNullOrBlank()) {
                    abis[0]
                } else {
                    mapJvmArchToAbi(System.getProperty("os.arch"))
                }
            } catch (_: Throwable) {
                mapJvmArchToAbi(System.getProperty("os.arch"))
            }
        }

        private fun mapJvmArchToAbi(osArch: String?): String = when (osArch?.lowercase()) {
            "aarch64", "arm64" -> "arm64-v8a"
            "arm", "armv7l", "armeabi-v7a" -> "armeabi-v7a"
            "x86_64", "amd64" -> "x86_64"
            "x86", "i386", "i686" -> "x86"
            else -> "arm64-v8a"
        }

        fun currentAndroid(): RuntimePlatform = RuntimePlatform(
            osName = "linux",
            abi = detectDeviceAbi(),
            isAndroid = true
        )
    }
}

data class LibraryArtifact(
    val name: String,
    val relativePath: String,
    val url: String,
    val sha1: String?,
    val size: Long? = null,
    val isNativeClassifier: Boolean = false,
    val isOptional: Boolean = false,
    val classifier: String? = null
)

data class SkippedLibraryEntry(
    val name: String,
    val reason: String
)

data class LibraryResolutionResult(
    val artifacts: List<LibraryArtifact>,
    val skippedEntries: List<SkippedLibraryEntry>,
    val errors: List<String>
) {
    val hasErrors: Boolean get() = errors.isNotEmpty()
}

data class LibraryValidationResult(
    val totalExpected: Int,
    val validCount: Int,
    val missingOrCorrupt: List<String>
) {
    val isComplete: Boolean get() = missingOrCorrupt.isEmpty()
}

class LibraryManager(
    private val storage: StorageManager,
    private val platformProvider: () -> RuntimePlatform = { RuntimePlatform.currentAndroid() }
) {

    suspend fun downloadLibraries(
        versionJson: JSONObject,
        verifyChecksums: Boolean = true,
        extractNativesDir: File? = null,
        allowUnresolvedLocalArtifacts: Boolean = false,
        isPaused: () -> Boolean = { false },
        onLog: (String) -> Unit = {},
        onProgress: (InstallProgress) -> Unit = {}
    ): Result<List<File>> = withContext(Dispatchers.IO) {
        val libsArray = versionJson.optJSONArray("libraries") ?: return@withContext Result.success(emptyList())
        val resolution = resolveLibrariesDetailed(libsArray)

        if (resolution.hasErrors) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Invalid library metadata: ${resolution.errors.joinToString("; ")}"
                )
            )
        }

        resolution.skippedEntries.forEach { skipped ->
            onLog("Skipped '${skipped.name}': ${skipped.reason}")
        }

        val artifacts = resolution.artifacts
        val total = artifacts.size
        val localFiles = mutableListOf<File>()

        artifacts.forEachIndexed { index, artifact ->
            val target = File(storage.librariesDir, artifact.relativePath)
            val sizeMismatch = verifyChecksums &&
                artifact.size != null &&
                artifact.size > 0L &&
                target.length() != artifact.size
            val sha1Mismatch = verifyChecksums &&
                !artifact.sha1.isNullOrBlank() &&
                !ApiClient.computeSha1(target).equals(artifact.sha1, ignoreCase = true)
            val needsDownload = !target.exists() || target.length() == 0L || sizeMismatch || sha1Mismatch

            if (needsDownload) {
                if (artifact.url.isNotBlank()) {
                    val res = ApiClient.downloadFile(
                        urlStr = artifact.url,
                        targetFile = target,
                        expectedSha1 = if (verifyChecksums) artifact.sha1 else null,
                        expectedSize = if (verifyChecksums) artifact.size else null,
                        isPaused = isPaused
                    )
                    if (res.isFailure) {
                        val cause = res.exceptionOrNull() ?: Exception("Download failed")
                        if (artifact.isOptional) {
                            onLog("Optional artifact '${artifact.name}' unavailable (${cause.message}); continuing.")
                            onProgress(InstallProgress("Downloading Libraries", index + 1, total, artifact.name))
                            return@forEachIndexed
                        }
                        return@withContext Result.failure(
                            Exception("Required library '${artifact.name}' failed: ${cause.message}", cause)
                        )
                    }
                } else if (!artifact.isOptional && !allowUnresolvedLocalArtifacts) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Required library '${artifact.name}' (${artifact.relativePath}) is missing locally and has no download URL."
                        )
                    )
                } else if (artifact.isOptional) {
                    onLog("Skipped optional library '${artifact.name}' without download URL.")
                }
            }

            if (target.exists() && target.length() > 0L) {
                if (artifact.isNativeClassifier && extractNativesDir != null) {
                    extractNativeEntries(target, extractNativesDir)
                } else {
                    localFiles.add(target)
                }
            } else if (!artifact.isOptional && !allowUnresolvedLocalArtifacts) {
                return@withContext Result.failure(
                    IllegalStateException("Required library '${artifact.name}' is missing after download step.")
                )
            }

            onProgress(InstallProgress("Downloading Libraries", index + 1, total, artifact.name))
        }

        Result.success(localFiles)
    }

    fun resolveLibrariesDetailed(
        librariesArray: JSONArray,
        platform: RuntimePlatform = platformProvider()
    ): LibraryResolutionResult = Companion.resolveLibraries(librariesArray, platform)

    fun resolveLibraries(
        librariesArray: JSONArray,
        currentOs: String = "linux"
    ): List<LibraryArtifact> = Companion.resolveLibraries(librariesArray, platformForOs(currentOs)).artifacts

    fun evaluateRules(rules: JSONArray, currentOs: String = "linux"): Boolean =
        Companion.evaluateRules(rules, platformForOs(currentOs))

    fun mavenCoordsToPath(coords: String): String = Companion.mavenCoordsToPath(coords)

    fun collectClasspathFiles(versionJson: JSONObject): List<File> {
        val libsArray = versionJson.optJSONArray("libraries") ?: return emptyList()
        return resolveLibrariesDetailed(libsArray).artifacts
            .filterNot { it.isNativeClassifier }
            .map { File(storage.librariesDir, it.relativePath) }
            .filter { it.exists() && it.length() > 0L }
    }

    fun validateLibraries(versionJson: JSONObject, verifyChecksums: Boolean = false): LibraryValidationResult {
        val libsArray = versionJson.optJSONArray("libraries") ?: return LibraryValidationResult(0, 0, emptyList())
        val resolution = resolveLibrariesDetailed(libsArray)
        val requiredArtifacts = resolution.artifacts.filterNot { it.isOptional }
        val missing = mutableListOf<String>()
        missing.addAll(resolution.errors)

        var valid = 0
        requiredArtifacts.forEach { artifact ->
            val file = File(storage.librariesDir, artifact.relativePath)
            val existsAndNonEmpty = file.exists() && file.length() > 0L
            val sizeOk = !verifyChecksums || artifact.size == null || artifact.size <= 0L || file.length() == artifact.size
            val shaOk = !verifyChecksums || artifact.sha1.isNullOrBlank() ||
                ApiClient.computeSha1(file).equals(artifact.sha1, ignoreCase = true)

            if (existsAndNonEmpty && sizeOk && shaOk) {
                valid++
            } else {
                missing.add(artifact.name.ifBlank { artifact.relativePath })
            }
        }
        return LibraryValidationResult(requiredArtifacts.size + resolution.errors.size, valid, missing)
    }

    private fun platformForOs(osName: String): RuntimePlatform {
        val base = platformProvider()
        return if (osName.equals(base.osName, ignoreCase = true)) {
            base
        } else {
            RuntimePlatform(
                osName = osName.lowercase(),
                abi = base.abi,
                isAndroid = osName.equals("linux", ignoreCase = true) && base.isAndroid
            )
        }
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
            // Non-fatal if native archive contains no extractable Android .so libraries
        }
    }

    companion object {
        private val ANDROID_BACKEND_REPLACED_PREFIXES = listOf(
            "org.lwjgl:",
            "org.lwjgl.lwjgl:",
            "net.java.jinput:jinput-platform:",
            "tv.twitch:twitch-platform:",
            "tv.twitch:twitch-external-platform:",
            "com.mojang:text2speech:"
        )

        fun resolveLibraries(
            librariesArray: JSONArray,
            platform: RuntimePlatform = RuntimePlatform.currentAndroid()
        ): LibraryResolutionResult {
            val artifacts = mutableListOf<LibraryArtifact>()
            val skipped = mutableListOf<SkippedLibraryEntry>()
            val errors = mutableListOf<String>()
            val seenArtifacts = mutableSetOf<Pair<String, String>>()

            fun addArtifact(artifact: LibraryArtifact) {
                val key = artifact.relativePath to artifact.url
                if (seenArtifacts.add(key)) {
                    artifacts.add(artifact)
                }
            }

            for (i in 0 until librariesArray.length()) {
                val lib = librariesArray.optJSONObject(i) ?: continue
                val name = lib.optString("name", "").trim()
                val label = name.ifBlank { "libraries[$i]" }
                val rules = lib.optJSONArray("rules")
                if (rules != null && !evaluateRules(rules, platform)) {
                    skipped.add(SkippedLibraryEntry(label, "Excluded by Mojang rules for ${platform.osName}/${platform.abi}"))
                    continue
                }

                val isEntryOptional = lib.optBoolean("optional", false)
                val downloads = lib.optJSONObject("downloads")
                val nativesObj = lib.optJSONObject("natives")

                if (downloads != null) {
                    val artifactObj = downloads.optJSONObject("artifact")
                    val classifiersObj = downloads.optJSONObject("classifiers")

                    if (artifactObj != null) {
                        val path = artifactObj.optString("path").ifBlank { mavenCoordsToPath(name) }
                        val url = artifactObj.optString("url")
                        val sha1 = artifactObj.optString("sha1").takeIf { it.isNotBlank() }
                        val size = artifactObj.optLong("size", -1L).takeIf { it >= 0L }
                        val isOptional = isEntryOptional || artifactObj.optBoolean("optional", false)
                        val inlineClassifier = extractNativeClassifier(name, path)

                        if (inlineClassifier != null) {
                            val skipReason = checkNativeCompatibility(name, inlineClassifier, platform)
                            if (skipReason != null) {
                                skipped.add(SkippedLibraryEntry(label, skipReason))
                            } else if (path.isBlank() || url.isBlank()) {
                                if (isOptional) {
                                    skipped.add(SkippedLibraryEntry(label, "Optional native artifact '$inlineClassifier' missing path or URL"))
                                } else {
                                    errors.add("Required native library '$label' is missing path or download URL")
                                }
                            } else {
                                addArtifact(
                                    LibraryArtifact(
                                        name = name.ifBlank { path },
                                        relativePath = path,
                                        url = url,
                                        sha1 = sha1,
                                        size = size,
                                        isNativeClassifier = true,
                                        isOptional = isOptional,
                                        classifier = inlineClassifier
                                    )
                                )
                            }
                        } else {
                            if (path.isBlank()) {
                                if (isOptional) {
                                    skipped.add(SkippedLibraryEntry(label, "Optional artifact missing path"))
                                } else {
                                    errors.add("Required library '$label' has downloads.artifact without a valid path")
                                }
                            } else {
                                addArtifact(
                                    LibraryArtifact(
                                        name = name.ifBlank { path },
                                        relativePath = path,
                                        url = url,
                                        sha1 = sha1,
                                        size = size,
                                        isNativeClassifier = false,
                                        isOptional = isOptional
                                    )
                                )
                            }
                        }
                    }

                    if (classifiersObj != null) {
                        resolveClassifierEntry(
                            libName = label,
                            rawLibName = name,
                            classifiersObj = classifiersObj,
                            nativesObj = nativesObj,
                            isEntryOptional = isEntryOptional,
                            platform = platform,
                            onResolved = ::addArtifact,
                            onSkipped = { reason -> skipped.add(SkippedLibraryEntry(label, reason)) },
                            onError = { err -> errors.add(err) }
                        )
                    } else if (artifactObj == null) {
                        if (isEntryOptional || nativesObj != null) {
                            skipped.add(SkippedLibraryEntry(label, "No artifact or native classifier metadata present for ${platform.osName}"))
                        } else {
                            errors.add("Library '$label' has a downloads block with neither artifact nor classifiers")
                        }
                    }
                } else {
                    // Non-Mojang Maven metadata (e.g., Fabric, Quilt, Forge, NeoForge)
                    if (nativesObj != null) {
                        // Legacy native-only wrapper without `downloads`: never fabricate a bare main JAR
                        val rawKey = nativesObj.optString(platform.osName, "")
                        if (rawKey.isBlank()) {
                            skipped.add(SkippedLibraryEntry(label, "No '${platform.osName}' native classifier declared"))
                        } else {
                            val classifierKey = rawKey.replace("\${arch}", platform.archBits)
                            val skipReason = checkNativeCompatibility(name, classifierKey, platform)
                            if (skipReason != null) {
                                skipped.add(SkippedLibraryEntry(label, skipReason))
                            } else if (name.isNotBlank()) {
                                val baseRepo = lib.optString("url", "https://libraries.minecraft.net/")
                                    .ifBlank { "https://libraries.minecraft.net/" }
                                    .trimEnd('/') + "/"
                                val coordWithClassifier = if (name.split(":").size >= 4) name else "$name:$classifierKey"
                                val path = mavenCoordsToPath(coordWithClassifier)
                                if (path.isNotBlank()) {
                                    addArtifact(
                                        LibraryArtifact(
                                            name = "$label ($classifierKey)",
                                            relativePath = path,
                                            url = "$baseRepo$path",
                                            sha1 = lib.optString("sha1").takeIf { it.isNotBlank() },
                                            size = lib.optLong("size", -1L).takeIf { it >= 0L },
                                            isNativeClassifier = true,
                                            isOptional = isEntryOptional,
                                            classifier = classifierKey
                                        )
                                    )
                                }
                            }
                        }
                    } else if (name.isNotBlank()) {
                        val inlineClassifier = extractNativeClassifier(name, null)
                        if (inlineClassifier != null) {
                            val skipReason = checkNativeCompatibility(name, inlineClassifier, platform)
                            if (skipReason != null) {
                                skipped.add(SkippedLibraryEntry(label, skipReason))
                                continue
                            }
                        }
                        val baseRepo = lib.optString("url", "https://libraries.minecraft.net/")
                            .ifBlank { "https://libraries.minecraft.net/" }
                            .trimEnd('/') + "/"
                        val path = mavenCoordsToPath(name)
                        if (path.isBlank()) {
                            errors.add("Invalid Maven coordinates for library '$name'")
                        } else {
                            addArtifact(
                                LibraryArtifact(
                                    name = name,
                                    relativePath = path,
                                    url = "$baseRepo$path",
                                    sha1 = lib.optString("sha1").takeIf { it.isNotBlank() },
                                    size = lib.optLong("size", -1L).takeIf { it >= 0L },
                                    isNativeClassifier = inlineClassifier != null,
                                    isOptional = isEntryOptional,
                                    classifier = inlineClassifier
                                )
                            )
                        }
                    } else {
                        errors.add("Malformed library entry at index $i: missing both 'downloads' and 'name'")
                    }
                }
            }

            return LibraryResolutionResult(
                artifacts = artifacts,
                skippedEntries = skipped,
                errors = errors
            )
        }

        private fun resolveClassifierEntry(
            libName: String,
            rawLibName: String,
            classifiersObj: JSONObject,
            nativesObj: JSONObject?,
            isEntryOptional: Boolean,
            platform: RuntimePlatform,
            onResolved: (LibraryArtifact) -> Unit,
            onSkipped: (String) -> Unit,
            onError: (String) -> Unit
        ) {
            val candidateKeys: List<String> = if (nativesObj != null) {
                val mapped = nativesObj.optString(platform.osName, "")
                    .ifBlank {
                        if (platform.osName.equals("osx", ignoreCase = true)) nativesObj.optString("macos", "") else ""
                    }
                    .replace("\${arch}", platform.archBits)
                if (mapped.isBlank()) {
                    onSkipped("No native classifier mapped for OS '${platform.osName}'")
                    return
                }
                if (platform.isAndroid && platform.osName.equals("linux", ignoreCase = true)) {
                    (platform.classifierCandidates + mapped).distinct()
                } else {
                    listOf(mapped)
                }
            } else {
                platform.classifierCandidates
            }

            val matchedKey = candidateKeys.firstOrNull { classifiersObj.has(it) }
            if (matchedKey == null) {
                onSkipped("No compatible '${platform.osName}' native classifier found in metadata (${candidateKeys.joinToString()})")
                return
            }

            val skipReason = checkNativeCompatibility(rawLibName, matchedKey, platform)
            if (skipReason != null) {
                onSkipped(skipReason)
                return
            }

            val nativeObj = classifiersObj.optJSONObject(matchedKey)
            if (nativeObj == null) {
                onSkipped("Native classifier '$matchedKey' entry is null")
                return
            }

            val nPath = nativeObj.optString("path").ifBlank {
                if (rawLibName.isNotBlank()) mavenCoordsToPath("$rawLibName:$matchedKey") else ""
            }
            val nUrl = nativeObj.optString("url")
            val nSha1 = nativeObj.optString("sha1").takeIf { it.isNotBlank() }
            val nSize = nativeObj.optLong("size", -1L).takeIf { it >= 0L }
            val isOptional = isEntryOptional || nativeObj.optBoolean("optional", false)

            if (nPath.isBlank() || nUrl.isBlank()) {
                if (isOptional) {
                    onSkipped("Optional native classifier '$matchedKey' is missing path or download URL")
                } else {
                    onError("Required native classifier '$matchedKey' for '$libName' is missing path or download URL")
                }
                return
            }

            onResolved(
                LibraryArtifact(
                    name = "$libName ($matchedKey)",
                    relativePath = nPath,
                    url = nUrl,
                    sha1 = nSha1,
                    size = nSize,
                    isNativeClassifier = true,
                    isOptional = isOptional,
                    classifier = matchedKey
                )
            )
        }

        private fun checkNativeCompatibility(
            libName: String,
            classifier: String,
            platform: RuntimePlatform
        ): String? {
            val lowerClassifier = classifier.lowercase()
            val targetOs = platform.osName.lowercase()

            if (targetOs != "windows" && lowerClassifier.contains("windows")) {
                return "Windows native '$classifier' skipped on ${platform.osName}"
            }
            if (targetOs != "osx" && targetOs != "macos" &&
                (lowerClassifier.contains("osx") || lowerClassifier.contains("macos"))
            ) {
                return "macOS native '$classifier' skipped on ${platform.osName}"
            }
            if (targetOs != "linux" && lowerClassifier.contains("linux")) {
                return "Linux native '$classifier' skipped on ${platform.osName}"
            }

            if (platform.isAndroid && targetOs == "linux") {
                if (isReplacedByAndroidBackend(libName, lowerClassifier)) {
                    return "Desktop native '$classifier' replaced by Android native backend (NativeLibraryManager)"
                }
                if (lowerClassifier.startsWith("natives-linux") && !isLinuxClassifierCompatibleWithAbi(lowerClassifier, platform.mojangArch)) {
                    return "Desktop Linux native '$classifier' is incompatible with Android ABI '${platform.abi}'"
                }
            }

            return null
        }

        private fun isReplacedByAndroidBackend(libName: String, lowerClassifier: String): Boolean {
            if (!lowerClassifier.startsWith("natives-linux")) return false
            val lowerName = libName.lowercase()
            return ANDROID_BACKEND_REPLACED_PREFIXES.any { lowerName.startsWith(it) }
        }

        private fun isLinuxClassifierCompatibleWithAbi(lowerClassifier: String, mojangArch: String): Boolean {
            return when (mojangArch) {
                "arm64" -> lowerClassifier.contains("arm64") || lowerClassifier.contains("aarch64")
                "arm" -> (lowerClassifier.contains("arm32") || lowerClassifier.endsWith("-arm") || lowerClassifier.contains("armeabi")) &&
                    !lowerClassifier.contains("arm64")
                "x86_64" -> lowerClassifier == "natives-linux" ||
                    lowerClassifier.contains("x86_64") ||
                    lowerClassifier.contains("amd64")
                "x86" -> lowerClassifier.contains("x86") && !lowerClassifier.contains("x86_64")
                else -> false
            }
        }

        private fun extractNativeClassifier(name: String, path: String?): String? {
            val parts = name.split(":")
            if (parts.size >= 4) {
                val cls = parts[3].substringBefore("@").trim()
                if (cls.startsWith("natives-", ignoreCase = true)) return cls
            }
            if (!path.isNullOrBlank()) {
                val fileName = path.substringAfterLast('/')
                val idx = fileName.indexOf("-natives-", ignoreCase = true)
                if (idx >= 0) {
                    return fileName.substring(idx + 1).substringBeforeLast('.')
                }
            }
            return null
        }

        fun evaluateRules(rules: JSONArray, platform: RuntimePlatform = RuntimePlatform.currentAndroid()): Boolean {
            var allowed = false
            for (i in 0 until rules.length()) {
                val rule = rules.optJSONObject(i) ?: continue
                if (rule.has("features")) continue

                val action = rule.optString("action", "allow")
                val osObj = rule.optJSONObject("os")
                val matchesOs = if (osObj == null) {
                    true
                } else {
                    val ruleOs = osObj.optString("name", "")
                    val osMatches = ruleOs.isBlank() ||
                        ruleOs.equals(platform.osName, ignoreCase = true) ||
                        (ruleOs.equals("macos", ignoreCase = true) && platform.osName.equals("osx", ignoreCase = true))

                    val ruleArch = osObj.optString("arch", "")
                    val archMatches = ruleArch.isBlank() || when (ruleArch.lowercase()) {
                        "x86" -> platform.mojangArch == "x86"
                        "x86_64", "amd64" -> platform.mojangArch == "x86_64"
                        "arm64", "aarch64" -> platform.mojangArch == "arm64"
                        "arm", "arm32" -> platform.mojangArch == "arm"
                        else -> ruleArch.equals(platform.mojangArch, ignoreCase = true)
                    }
                    osMatches && archMatches
                }

                if (matchesOs) {
                    allowed = action == "allow"
                }
            }
            return allowed
        }

        fun mavenCoordsToPath(coords: String): String {
            val parts = coords.trim().split(":")
            if (parts.size < 3) return ""
            val group = parts[0].replace('.', '/')
            val artifact = parts[1]
            val versionAndExt = parts[2].split("@")
            val version = versionAndExt[0]
            val ext = if (parts.size >= 4 && parts[3].contains("@")) {
                parts[3].substringAfter("@")
            } else if (versionAndExt.size > 1) {
                versionAndExt[1]
            } else {
                "jar"
            }
            val classifier = if (parts.size >= 4) "-${parts[3].substringBefore("@")}" else ""
            if (group.isBlank() || artifact.isBlank() || version.isBlank()) return ""
            return "$group/$artifact/$version/$artifact-$version$classifier.$ext"
        }
    }
}
