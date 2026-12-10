package com.litedirts.launcher.runtime

import android.content.Context
import com.litedirts.launcher.auth.MicrosoftAuth
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.diagnostics.CrashReporter
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.VersionManager
import com.litedirts.launcher.modloader.FabricManager
import com.litedirts.launcher.modloader.ForgeManager
import com.litedirts.launcher.modloader.NeoForgeManager
import com.litedirts.launcher.modloader.QuiltManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ProcessLifecycleState {
    IDLE,
    VALIDATING,
    BLOCKED_MISSING_RUNTIME,
    RUNNING,
    EXITED,
    CRASHED
}

data class LaunchPlan(
    val profile: GameProfile,
    val effectiveVersionId: String,
    val javaRuntime: JavaRuntimeInfo?,
    val nativeBackend: NativeBackendStatus,
    val rendererConfig: RendererConfig,
    val jvmArgs: List<String>,
    val mainClass: String,
    val gameArgs: List<String>,
    val classpath: List<String>,
    val gameDir: File,
    val clientJarPresent: Boolean,
    val blockingReasons: List<String>
) {
    val canSpawnProcess: Boolean get() = blockingReasons.isEmpty()
}

class GameLaunchSupervisor(
    private val context: Context,
    private val storage: StorageManager,
    private val versionManager: VersionManager,
    private val libraryManager: LibraryManager,
    private val javaRuntimeManager: JavaRuntimeManager,
    private val nativeLibraryManager: NativeLibraryManager,
    private val rendererManager: RendererManager,
    private val console: ConsoleManager,
    private val crashReporter: CrashReporter
) {
    private val _lifecycleState = MutableStateFlow(ProcessLifecycleState.IDLE)
    val lifecycleState: StateFlow<ProcessLifecycleState> = _lifecycleState.asStateFlow()

    private var activeProcess: Process? = null

    suspend fun prepareLaunchPlan(
        profile: GameProfile,
        account: Account,
        settings: LauncherSettings
    ): LaunchPlan = withContext(Dispatchers.IO) {
        _lifecycleState.value = ProcessLifecycleState.VALIDATING

        val gameDir = storage.resolveGameDirectory(
            profile.gameDirectory.ifBlank { settings.customGameDirectory }
        )
        val nativesDir = storage.getVersionNativesDirectory(profile.minecraftVersion)
        val clientJar = storage.getClientJar(profile.minecraftVersion)
        val baseVersionJson = versionManager.readLocalVersionJson(profile.minecraftVersion)

        val modLoaderVersionId = resolveModLoaderVersionId(profile)
        val modLoaderJson = modLoaderVersionId?.let { versionManager.readLocalVersionJson(it) }
        val effectiveVersionId = if (modLoaderJson != null && modLoaderVersionId != null) modLoaderVersionId else profile.minecraftVersion

        val requiredJava = if (settings.autoSelectJava) {
            JavaRuntimeManager.getRequiredJavaVersion(profile.minecraftVersion)
        } else {
            profile.javaVersion
        }
        val javaCompat = JavaRuntimeManager.validateJavaCompatibility(profile.minecraftVersion, requiredJava)
        val jre = javaRuntimeManager.findBestRuntime(requiredJava)
        val nativeStatus = nativeLibraryManager.inspectNativeBackend(settings.renderer)
        val scale = profile.resolutionScalePercent.takeIf { it > 0 } ?: settings.resolutionScale
        val rendererConfig = rendererManager.buildRendererConfig(
            backend = settings.renderer,
            resolutionScalePercent = scale,
            enableVsync = settings.enableVsync
        )

        val blocking = mutableListOf<String>()
        if (!clientJar.exists() || baseVersionJson == null) {
            blocking.add("Minecraft ${profile.minecraftVersion} client JAR/JSON is not installed. Download it from Versions.")
        }
        if (profile.modLoader != ModLoaderType.VANILLA && modLoaderJson == null) {
            val expectedName = modLoaderVersionId ?: "${profile.modLoader.displayName} for ${profile.minecraftVersion}"
            blocking.add("${profile.modLoader.displayName} profile ($expectedName) is not installed yet. Install it from Versions -> Loaders.")
        }
        if (!javaCompat.isCompatible) {
            blocking.add(javaCompat.message)
        }
        if (jre == null || !jre.isExecutable) {
            blocking.add("OpenJDK $requiredJava executable binary for ${nativeStatus.abi} is not installed in runtimes/java-$requiredJava/.")
        }
        if (!nativeStatus.isRenderCapable) {
            blocking.add(nativeStatus.missingSummary)
        }

        // Merge libraries: ModLoader libraries first, then base vanilla libraries (deduplicated)
        val classpath = buildMergedClasspath(modLoaderJson, baseVersionJson, clientJar)

        val mainClass = modLoaderJson?.optString("mainClass")?.takeIf { it.isNotBlank() }
            ?: baseVersionJson?.optString("mainClass")?.takeIf { it.isNotBlank() }
            ?: defaultMainClass(profile.modLoader)

        val assetIndexId = modLoaderJson?.optJSONObject("assetIndex")?.optString("id")?.takeIf { it.isNotBlank() }
            ?: baseVersionJson?.optJSONObject("assetIndex")?.optString("id")?.takeIf { it.isNotBlank() }
            ?: profile.minecraftVersion

        val placeholders = mapOf(
            "auth_player_name" to account.username,
            "version_name" to effectiveVersionId,
            "game_directory" to gameDir.absolutePath,
            "assets_root" to storage.assetsDir.absolutePath,
            "game_assets" to File(storage.assetsDir, "virtual/legacy").absolutePath,
            "assets_index_name" to assetIndexId,
            "auth_uuid" to account.uuid.replace("-", ""),
            "auth_access_token" to (account.accessToken ?: "0"),
            "auth_session" to (account.accessToken ?: "0"),
            "clientid" to "LitedirtLauncher",
            "auth_xuid" to "0",
            "user_type" to if (account.type == AccountType.MICROSOFT) "msa" else "legacy",
            "version_type" to profile.modLoader.displayName,
            "natives_directory" to nativesDir.absolutePath,
            "launcher_name" to "LitedirtLauncher",
            "launcher_version" to "1.0.0",
            "classpath_separator" to ":",
            "library_directory" to storage.librariesDir.absolutePath
        )

        val jvmArgs = mutableListOf<String>().apply {
            add("-Xms${settings.minRamMb.coerceAtMost(profile.allocatedRamMb)}M")
            add("-Xmx${profile.allocatedRamMb.coerceAtMost(settings.maxRamMb)}M")
            add("-Djava.library.path=${nativeLibraryManager.getLibrarySearchPath(nativesDir)}")
            add("-Dminecraft.applet.TargetDirectory=${gameDir.absolutePath}")
            add("-Duser.home=${context.filesDir.absolutePath}")
            addAll(rendererConfig.jvmProperties)

            // Include ModLoader JVM arguments (e.g. Forge/NeoForge --add-opens / -p module paths)
            extractArguments(modLoaderJson, "jvm", placeholders).forEach { arg ->
                if (!contains(arg)) add(arg)
            }

            val combinedFlags = "${settings.customJvmFlags} ${profile.customJvmArgs}".trim()
            if (combinedFlags.isNotBlank()) {
                combinedFlags.split("\\s+".toRegex()).forEach { flag ->
                    if (!contains(flag)) add(flag)
                }
            }
        }

        val width = (1280 * scale / 100).coerceIn(640, 2560)
        val height = (720 * scale / 100).coerceIn(360, 1440)
        val gameArgs = buildGameArguments(baseVersionJson, modLoaderJson, placeholders, width, height)

        LaunchPlan(
            profile = profile,
            effectiveVersionId = effectiveVersionId,
            javaRuntime = jre,
            nativeBackend = nativeStatus,
            rendererConfig = rendererConfig,
            jvmArgs = jvmArgs,
            mainClass = mainClass,
            gameArgs = gameArgs,
            classpath = classpath,
            gameDir = gameDir,
            clientJarPresent = clientJar.exists(),
            blockingReasons = blocking
        )
    }

    suspend fun launch(
        profile: GameProfile,
        account: Account,
        settings: LauncherSettings
    ): Result<LaunchPlan> = withContext(Dispatchers.IO) {
        val plan = prepareLaunchPlan(profile, account, settings)

        console.info("LaunchSupervisor", "Profile: ${profile.name} (MC ${profile.minecraftVersion}, ${profile.modLoader.displayName})")
        console.info("LaunchSupervisor", "Effective Version: ${plan.effectiveVersionId}")
        console.info("LaunchSupervisor", "Account: ${account.username} (${account.type})")
        console.info("LaunchSupervisor", "Renderer: ${plan.rendererConfig.backend.displayName}")
        console.info("LaunchSupervisor", "Main Class: ${plan.mainClass}")
        console.info("LaunchSupervisor", "Classpath entries: ${plan.classpath.size}")
        console.debug("LaunchSupervisor", "Command Preview: ${buildRedactedCommandSummary(plan)}")

        if (!plan.canSpawnProcess) {
            _lifecycleState.value = ProcessLifecycleState.BLOCKED_MISSING_RUNTIME
            plan.blockingReasons.forEach { reason ->
                console.error("LaunchBlocked", reason)
            }
            return@withContext Result.failure(IllegalStateException(plan.blockingReasons.joinToString("\n")))
        }

        val javaBin = plan.javaRuntime!!.javaBinary
        val command = mutableListOf<String>().apply {
            add(javaBin.absolutePath)
            addAll(plan.jvmArgs)
            add("-cp")
            add(plan.classpath.joinToString(":"))
            add(plan.mainClass)
            addAll(plan.gameArgs)
        }

        try {
            val pb = ProcessBuilder(command)
                .directory(plan.gameDir)
                .redirectErrorStream(true)

            pb.environment().putAll(plan.rendererConfig.environmentVariables)
            pb.environment()["LITEDIRT_MOUSE_SENSITIVITY"] = settings.mouseSensitivity.toString()
            pb.environment()["JAVA_HOME"] = plan.javaRuntime.installDirectory.absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = nativeLibraryManager.getLibrarySearchPath(
                storage.getVersionNativesDirectory(profile.minecraftVersion)
            )

            _lifecycleState.value = ProcessLifecycleState.RUNNING
            val process = pb.start()
            activeProcess = process

            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    console.info("MinecraftJVM", MicrosoftAuth.redactTokens(line))
                }
            }

            val exitCode = process.waitFor()
            activeProcess = null
            if (exitCode == 0) {
                _lifecycleState.value = ProcessLifecycleState.EXITED
                console.info("LaunchSupervisor", "Minecraft process exited cleanly (exit code 0).")
            } else {
                _lifecycleState.value = ProcessLifecycleState.CRASHED
                console.error("LaunchSupervisor", "Minecraft process terminated with exit code $exitCode.")
                crashReporter.recordLauncherCrash(
                    profile = profile,
                    exitCode = exitCode,
                    reason = "JVM exited with non-zero code $exitCode",
                    recentLogs = console.exportAsText(),
                    gameDir = plan.gameDir
                )
            }
            Result.success(plan)
        } catch (e: Exception) {
            _lifecycleState.value = ProcessLifecycleState.CRASHED
            console.error("LaunchSupervisor", "Process execution failed: ${e.message}")
            crashReporter.recordLauncherCrash(
                profile = profile,
                exitCode = -1,
                reason = e.message ?: "Process spawn failure",
                recentLogs = console.exportAsText(),
                gameDir = plan.gameDir
            )
            Result.failure(e)
        }
    }

    fun terminateActiveProcess() {
        activeProcess?.let {
            it.destroy()
            activeProcess = null
            _lifecycleState.value = ProcessLifecycleState.EXITED
            console.warn("LaunchSupervisor", "Terminated running Minecraft JVM process.")
        }
    }

    fun resolveModLoaderVersionId(profile: GameProfile): String? {
        val loaderVer = profile.modLoaderVersion?.takeIf { it.isNotBlank() } ?: return null
        return when (profile.modLoader) {
            ModLoaderType.VANILLA -> null
            ModLoaderType.FABRIC -> FabricManager.profileVersionId(profile.minecraftVersion, loaderVer)
            ModLoaderType.QUILT -> QuiltManager.profileVersionId(profile.minecraftVersion, loaderVer)
            ModLoaderType.FORGE -> ForgeManager.profileVersionId(profile.minecraftVersion, loaderVer)
            ModLoaderType.NEOFORGE -> NeoForgeManager.profileVersionId(loaderVer)
        }
    }

    fun buildMergedClasspath(
        modLoaderJson: JSONObject?,
        baseVersionJson: JSONObject?,
        clientJar: File
    ): List<String> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<String>()

        fun addJsonLibraries(json: JSONObject?) {
            if (json == null) return
            val libsArray = json.optJSONArray("libraries") ?: return
            libraryManager.resolveLibraries(libsArray)
                .filterNot { it.isNativeClassifier }
                .forEach { artifact ->
                    val groupArtifactKey = artifact.name.split(":").take(2).joinToString(":")
                    val file = File(storage.librariesDir, artifact.relativePath)
                    if (file.exists() && (groupArtifactKey.isBlank() || seenKeys.add(groupArtifactKey))) {
                        result.add(file.absolutePath)
                    }
                }
        }

        addJsonLibraries(modLoaderJson)
        addJsonLibraries(baseVersionJson)

        if (clientJar.exists()) {
            result.add(clientJar.absolutePath)
        }
        return result
    }

    fun buildGameArguments(
        baseVersionJson: JSONObject?,
        modLoaderJson: JSONObject?,
        placeholders: Map<String, String>,
        width: Int,
        height: Int
    ): List<String> {
        val args = mutableListOf<String>()
        val modernBase = extractArguments(baseVersionJson, "game", placeholders)
        val modernLoader = extractArguments(modLoaderJson, "game", placeholders)

        if (modernBase.isNotEmpty() || modernLoader.isNotEmpty()) {
            args.addAll(modernBase)
            args.addAll(modernLoader)
        } else {
            val legacyStr = modLoaderJson?.optString("minecraftArguments")?.takeIf { it.isNotBlank() }
                ?: baseVersionJson?.optString("minecraftArguments")?.takeIf { it.isNotBlank() }
            if (!legacyStr.isNullOrBlank()) {
                legacyStr.split("\\s+".toRegex()).forEach { token ->
                    args.add(applyPlaceholders(token, placeholders))
                }
            } else {
                args.addAll(
                    listOf(
                        "--username", placeholders["auth_player_name"] ?: "Player",
                        "--version", placeholders["version_name"] ?: "1.20.4",
                        "--gameDir", placeholders["game_directory"] ?: storage.defaultRootDir.absolutePath,
                        "--assetsDir", placeholders["assets_root"] ?: storage.assetsDir.absolutePath,
                        "--assetIndex", placeholders["assets_index_name"] ?: "1.20.4",
                        "--uuid", placeholders["auth_uuid"] ?: "0",
                        "--accessToken", placeholders["auth_access_token"] ?: "0",
                        "--userType", placeholders["user_type"] ?: "legacy",
                        "--versionType", placeholders["version_type"] ?: "Vanilla"
                    )
                )
            }
        }

        if (!args.contains("--width")) {
            args.addAll(listOf("--width", width.toString(), "--height", height.toString()))
        }
        return args
    }

    private fun extractArguments(
        versionJson: JSONObject?,
        section: String,
        placeholders: Map<String, String>
    ): List<String> {
        val arr: JSONArray = versionJson?.optJSONObject("arguments")?.optJSONArray(section) ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.get(i)
            when (item) {
                is String -> {
                    val resolved = applyPlaceholders(item, placeholders)
                    if (!resolved.contains("\${classpath}")) {
                        out.add(resolved)
                    }
                }
                is JSONObject -> {
                    val rules = item.optJSONArray("rules")
                    if (rules == null || libraryManager.evaluateRules(rules, "linux")) {
                        val value = item.opt("value")
                        if (value is String) {
                            out.add(applyPlaceholders(value, placeholders))
                        } else if (value is JSONArray) {
                            for (j in 0 until value.length()) {
                                out.add(applyPlaceholders(value.getString(j), placeholders))
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    private fun applyPlaceholders(input: String, placeholders: Map<String, String>): String {
        var result = input
        placeholders.forEach { (k, v) ->
            result = result.replace("\${$k}", v)
        }
        return result
    }

    private fun defaultMainClass(loader: ModLoaderType): String = when (loader) {
        ModLoaderType.VANILLA -> "net.minecraft.client.main.Main"
        ModLoaderType.FABRIC -> "net.fabricmc.loader.impl.launch.knot.KnotClient"
        ModLoaderType.QUILT -> "org.quiltmc.loader.impl.launch.knot.KnotClient"
        ModLoaderType.FORGE -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
        ModLoaderType.NEOFORGE -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
    }

    fun buildRedactedCommandSummary(plan: LaunchPlan): String {
        val raw = buildString {
            append(plan.javaRuntime?.javaBinary?.absolutePath ?: "<missing-java>")
            append(' ')
            append(plan.jvmArgs.joinToString(" "))
            append(" -cp <${plan.classpath.size} jars> ")
            append(plan.mainClass)
            append(' ')
            append(plan.gameArgs.joinToString(" "))
        }
        return MicrosoftAuth.redactTokens(raw)
    }
}
