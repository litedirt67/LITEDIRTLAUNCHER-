package com.litedirts.launcher.runtime

import android.content.Context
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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
        val versionJson = versionManager.readLocalVersionJson(profile.minecraftVersion)

        val requiredJava = if (settings.autoSelectJava) {
            JavaRuntimeManager.getRequiredJavaVersion(profile.minecraftVersion)
        } else {
            profile.javaVersion
        }
        val jre = javaRuntimeManager.findBestRuntime(requiredJava)
        val nativeStatus = nativeLibraryManager.inspectNativeBackend(settings.renderer)
        val rendererConfig = rendererManager.buildRendererConfig(
            backend = settings.renderer,
            resolutionScalePercent = profile.resolutionScalePercent.takeIf { it > 0 } ?: settings.resolutionScale,
            enableVsync = settings.enableVsync
        )

        val blocking = mutableListOf<String>()
        if (!clientJar.exists() || versionJson == null) {
            blocking.add("Minecraft ${profile.minecraftVersion} client JAR/JSON is not installed. Download it from Versions.")
        }
        if (jre == null || !jre.isExecutable) {
            blocking.add("OpenJDK $requiredJava executable binary for ${nativeStatus.abi} is not installed in runtimes/java-$requiredJava/.")
        }
        if (!nativeStatus.isRenderCapable) {
            blocking.add(nativeStatus.missingSummary)
        }

        val classpath = mutableListOf<String>()
        if (versionJson != null) {
            libraryManager.collectClasspathFiles(versionJson).forEach { classpath.add(it.absolutePath) }
        }
        if (clientJar.exists()) {
            classpath.add(clientJar.absolutePath)
        }

        val mainClass = versionJson?.optString("mainClass")?.takeIf { it.isNotBlank() } ?: when (profile.modLoader) {
            ModLoaderType.VANILLA -> "net.minecraft.client.main.Main"
            ModLoaderType.FABRIC -> "net.fabricmc.loader.impl.launch.knot.KnotClient"
            ModLoaderType.QUILT -> "org.quiltmc.loader.impl.launch.knot.KnotClient"
            ModLoaderType.FORGE -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
            ModLoaderType.NEOFORGE -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
        }

        val jvmArgs = mutableListOf<String>().apply {
            add("-Xms${settings.minRamMb.coerceAtMost(profile.allocatedRamMb)}M")
            add("-Xmx${profile.allocatedRamMb.coerceAtMost(settings.maxRamMb)}M")
            add("-Djava.library.path=${nativeLibraryManager.getLibrarySearchPath(nativesDir)}")
            add("-Dminecraft.applet.TargetDirectory=${gameDir.absolutePath}")
            add("-Duser.home=${context.filesDir.absolutePath}")
            addAll(rendererConfig.jvmProperties)
            val combinedFlags = "${settings.customJvmFlags} ${profile.customJvmArgs}".trim()
            if (combinedFlags.isNotBlank()) {
                addAll(combinedFlags.split("\\s+".toRegex()).distinct())
            }
        }

        val gameArgs = listOf(
            "--username", account.username,
            "--version", profile.minecraftVersion,
            "--gameDir", gameDir.absolutePath,
            "--assetsDir", storage.assetsDir.absolutePath,
            "--assetIndex", versionJson?.optJSONObject("assetIndex")?.optString("id") ?: profile.minecraftVersion,
            "--uuid", account.uuid.replace("-", ""),
            "--accessToken", account.accessToken ?: "0",
            "--userType", if (account.type == AccountType.MICROSOFT) "msa" else "legacy",
            "--versionType", profile.modLoader.displayName
        )

        LaunchPlan(
            profile = profile,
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
        console.info("LaunchSupervisor", "Account: ${account.username} (${account.type})")
        console.info("LaunchSupervisor", "Renderer: ${plan.rendererConfig.backend.displayName}")
        console.info("LaunchSupervisor", "Main Class: ${plan.mainClass}")
        console.info("LaunchSupervisor", "Classpath entries: ${plan.classpath.size}")

        if (!plan.canSpawnProcess) {
            _lifecycleState.value = ProcessLifecycleState.BLOCKED_MISSING_RUNTIME
            plan.blockingReasons.forEach { reason ->
                console.error("LaunchBlocked", reason)
            }
            return@withContext Result.failure(IllegalStateException(plan.blockingReasons.joinToString("\n")))
        }

        // Real JVM process spawn when both OpenJDK binary and Android native rendering libraries exist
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
            pb.environment()["JAVA_HOME"] = plan.javaRuntime.installDirectory.absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = nativeLibraryManager.getLibrarySearchPath(
                storage.getVersionNativesDirectory(profile.minecraftVersion)
            )

            _lifecycleState.value = ProcessLifecycleState.RUNNING
            val process = pb.start()
            activeProcess = process

            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    console.info("MinecraftJVM", line)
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
}
