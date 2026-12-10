package com.litedirts.launcher.core.model

data class MinecraftVersion(
    val id: String,
    val type: String, // "release", "snapshot", "old_beta", "old_alpha"
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String,
    val complianceLevel: Int = 1,
    val isInstalled: Boolean = false
) {
    val isRelease: Boolean get() = type.equals("release", ignoreCase = true)
    val isSnapshot: Boolean get() = type.equals("snapshot", ignoreCase = true)
}

data class VersionManifest(
    val latestRelease: String,
    val latestSnapshot: String,
    val versions: List<MinecraftVersion>
)

enum class ModLoaderType(val displayName: String) {
    VANILLA("Vanilla"),
    FABRIC("Fabric"),
    FORGE("Forge"),
    QUILT("Quilt"),
    NEOFORGE("NeoForge")
}

data class ModLoaderVersion(
    val loaderType: ModLoaderType,
    val version: String,
    val isStable: Boolean = true,
    val downloadUrl: String? = null
)

data class GameProfile(
    val id: String,
    val name: String,
    val minecraftVersion: String,
    val modLoader: ModLoaderType = ModLoaderType.VANILLA,
    val modLoaderVersion: String? = null,
    val allocatedRamMb: Int = 2048,
    val customJvmArgs: String = "-XX:+UseG1GC -XX:+ParallelRefProcEnabled",
    val javaVersion: Int = 17,
    val resolutionScalePercent: Int = 100,
    val gameDirectory: String = "",
    val lastPlayedTimestamp: Long = 0L
)

enum class AccountType {
    MICROSOFT,
    OFFLINE
}

data class Account(
    val id: String,
    val username: String,
    val uuid: String,
    val type: AccountType,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val skinUrl: String? = null,
    val isSelected: Boolean = false
)

enum class RendererBackend(
    val id: String,
    val displayName: String,
    val description: String,
    val requiredLibrary: String
) {
    GL4ES_114(
        "gl4es_114",
        "GL4ES 1.1.4 (Stable)",
        "OpenGL 2.1 wrapper over mobile GLES 2.0 (Best for 1.16.5 and older)",
        "libgl4es_114.so"
    ),
    GL4ES_115(
        "gl4es_115",
        "GL4ES 1.1.5 (Modern)",
        "OpenGL 3.2 core profile emulation for 1.17+",
        "libgl4es_115.so"
    ),
    ZINK_VULKAN(
        "zink_vulkan",
        "Mesa Zink (Vulkan)",
        "Translates Desktop OpenGL 4.6 to Vulkan (Requires Vulkan 1.2+ GPU)",
        "libzink.so"
    ),
    VIRGL(
        "virgl",
        "VirGL (Hardware Accelerated)",
        "Virtual GPU pipe to Android host driver",
        "libvirgl.so"
    )
}

data class LauncherSettings(
    val maxRamMb: Int = 3072,
    val minRamMb: Int = 1024,
    val renderer: RendererBackend = RendererBackend.GL4ES_114,
    val resolutionScale: Int = 100,
    val customJvmFlags: String = "-XX:+UseG1GC -XX:+ParallelRefProcEnabled",
    val checkGameHash: Boolean = true,
    val enableVsync: Boolean = true,
    val touchControlsOpacity: Float = 0.85f,
    val mouseSensitivity: Float = 1.0f,
    val autoSelectJava: Boolean = true,
    val customGameDirectory: String = ""
)

enum class ModType {
    MOD,
    SHADER,
    RESOURCE_PACK
}

data class ModItem(
    val id: String,
    val fileName: String,
    val name: String,
    val type: ModType,
    val sizeBytes: Long,
    val isEnabled: Boolean,
    val version: String? = null,
    val description: String? = null
)

enum class LogLevel {
    INFO,
    WARN,
    ERROR,
    DEBUG,
    FATAL
}

data class LaunchLogEntry(
    val timestamp: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
)

data class InstallProgress(
    val stage: String,
    val completedItems: Int,
    val totalItems: Int,
    val currentFile: String
) {
    val fraction: Float
        get() = if (totalItems <= 0) 0f else (completedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
}
