package com.litedirts.launcher.core.di

import android.content.Context
import com.litedirts.launcher.auth.AccountManager
import com.litedirts.launcher.controls.ControlLayoutStore
import com.litedirts.launcher.core.storage.DownloadQueueManager
import com.litedirts.launcher.core.storage.SettingsRepository
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.diagnostics.CrashReporter
import com.litedirts.launcher.minecraft.AssetManager
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.MinecraftInstaller
import com.litedirts.launcher.minecraft.ProfileManager
import com.litedirts.launcher.minecraft.VersionManager
import com.litedirts.launcher.modloader.FabricManager
import com.litedirts.launcher.modloader.ForgeManager
import com.litedirts.launcher.modloader.NeoForgeManager
import com.litedirts.launcher.modloader.QuiltManager
import com.litedirts.launcher.mods.ModManager
import com.litedirts.launcher.mods.ResourcePackManager
import com.litedirts.launcher.mods.ShaderManager
import com.litedirts.launcher.runtime.GameLaunchSupervisor
import com.litedirts.launcher.runtime.JavaRuntimeManager
import com.litedirts.launcher.runtime.NativeLibraryManager
import com.litedirts.launcher.runtime.RendererManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val storageManager = StorageManager(appContext)
    val downloadQueueManager = DownloadQueueManager()
    val settingsRepository = SettingsRepository(appContext)
    val consoleManager = ConsoleManager(storageManager)
    val crashReporter = CrashReporter(storageManager)

    val accountManager = AccountManager(appContext)
    val versionManager = VersionManager(storageManager)
    val libraryManager = LibraryManager(storageManager)
    val assetManager = AssetManager(storageManager)
    val minecraftInstaller = MinecraftInstaller(
        storage = storageManager,
        versionManager = versionManager,
        libraryManager = libraryManager,
        assetManager = assetManager,
        console = consoleManager
    )
    val profileManager = ProfileManager(appContext)

    val javaRuntimeManager = JavaRuntimeManager(storageManager, consoleManager)
    val fabricManager = FabricManager(storageManager, libraryManager, consoleManager)
    val quiltManager = QuiltManager(storageManager, libraryManager, consoleManager)
    val forgeManager = ForgeManager(storageManager, libraryManager, javaRuntimeManager, consoleManager)
    val neoForgeManager = NeoForgeManager(storageManager, libraryManager, javaRuntimeManager, consoleManager)

    val nativeLibraryManager = NativeLibraryManager(appContext, storageManager)
    val rendererManager = RendererManager()
    val launchSupervisor = GameLaunchSupervisor(
        context = appContext,
        storage = storageManager,
        versionManager = versionManager,
        libraryManager = libraryManager,
        javaRuntimeManager = javaRuntimeManager,
        nativeLibraryManager = nativeLibraryManager,
        rendererManager = rendererManager,
        console = consoleManager,
        crashReporter = crashReporter
    )

    val controlLayoutStore = ControlLayoutStore(storageManager)
    val modManager = ModManager(appContext, storageManager)
    val shaderManager = ShaderManager(appContext, storageManager)
    val resourcePackManager = ResourcePackManager(appContext, storageManager)
}
