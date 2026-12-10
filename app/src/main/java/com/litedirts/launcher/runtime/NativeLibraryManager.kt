package com.litedirts.launcher.runtime

import android.content.Context
import android.os.Build
import com.litedirts.launcher.core.model.RendererBackend
import com.litedirts.launcher.core.storage.StorageManager
import java.io.File

data class NativeLibraryCheck(
    val libraryName: String,
    val purpose: String,
    val foundPath: String?,
    val isPresent: Boolean,
    val isRequired: Boolean
)

data class NativeBackendStatus(
    val abi: String,
    val checks: List<NativeLibraryCheck>,
    val isRenderCapable: Boolean,
    val isAudioCapable: Boolean,
    val isJniExecBridgePresent: Boolean,
    val missingSummary: String
) {
    val isFullyReady: Boolean get() = isRenderCapable && isAudioCapable
}

class NativeLibraryManager(
    private val context: Context,
    private val storage: StorageManager
) {
    fun inspectNativeBackend(selectedRenderer: RendererBackend): NativeBackendStatus {
        val abi = Build.SUPPORTED_ABIS?.firstOrNull() ?: "arm64-v8a"
        val searchDirs = listOfNotNull(
            context.applicationInfo.nativeLibraryDir?.takeIf { it.isNotBlank() }?.let { File(it) },
            File(storage.nativeLibrariesDir, abi),
            storage.nativeLibrariesDir
        )

        val requiredSpecs = listOf(
            Triple(selectedRenderer.requiredLibrary, "Desktop OpenGL -> Mobile GLES/Vulkan translation (${selectedRenderer.displayName})", true),
            Triple("liblwjgl.so", "LWJGL Android surface & input event native bindings", true),
            Triple("libopenal.so", "OpenAL Soft audio output via OpenSL ES / AAudio", true),
            Triple("libpojavexec.so", "Mojo/Pojav-compatible JNI JVM invocation & surface bridge", false)
        )

        val checks = requiredSpecs.map { (libName, purpose, required) ->
            val found = searchDirs.firstNotNullOfOrNull { dir ->
                val candidate = File(dir, libName)
                if (candidate.exists() && candidate.length() > 0) candidate else null
            }
            NativeLibraryCheck(
                libraryName = libName,
                purpose = purpose,
                foundPath = found?.absolutePath,
                isPresent = found != null,
                isRequired = required
            )
        }

        val hasRenderer = checks.first { it.libraryName == selectedRenderer.requiredLibrary }.isPresent
        val hasLwjgl = checks.first { it.libraryName == "liblwjgl.so" }.isPresent
        val hasOpenAl = checks.first { it.libraryName == "libopenal.so" }.isPresent
        val hasBridge = checks.first { it.libraryName == "libpojavexec.so" }.isPresent

        val missing = checks.filter { it.isRequired && !it.isPresent }.map { it.libraryName }
        val summary = if (missing.isEmpty()) {
            "All required Android ARM64/x86_64 native runtime libraries are present."
        } else {
            "Missing native .so libraries (${missing.joinToString(", ")}). Native NDK artifacts must be bundled under app/src/main/jniLibs/$abi/ or downloaded into native_libs/$abi/."
        }

        return NativeBackendStatus(
            abi = abi,
            checks = checks,
            isRenderCapable = hasRenderer && hasLwjgl,
            isAudioCapable = hasOpenAl,
            isJniExecBridgePresent = hasBridge,
            missingSummary = summary
        )
    }

    fun getLibrarySearchPath(nativesDir: File): String {
        val abi = Build.SUPPORTED_ABIS?.firstOrNull() ?: "arm64-v8a"
        return listOfNotNull(
            nativesDir.absolutePath,
            context.applicationInfo.nativeLibraryDir?.takeIf { it.isNotBlank() },
            File(storage.nativeLibrariesDir, abi).absolutePath
        ).distinct().joinToString(":")
    }
}
