# Litedirt Launcher

**Litedirt Launcher** is an Android Minecraft: Java Edition launcher created by **@litedirts**, inspired by MojoLauncher and built in Kotlin with Jetpack Compose, Room, and DataStore.

## Identity

- **App Name:** Litedirt Launcher
- **Creator:** `@litedirts`
- **Package Namespace:** `com.litedirts.launcher`

---

## Project Architecture

```text
LitedirtLauncher/
├── .github/workflows/build-apk.yml        # Automated APK CI/CD workflow
├── app/
│   ├── build.gradle.kts                   # Android SDK 36, Jetpack Compose, Room, DataStore
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/litedirts/launcher/
│       │   │   ├── MainActivity.kt
│       │   │   ├── core/
│       │   │   │   ├── database/          # Room DB (profiles & accounts)
│       │   │   │   ├── di/                # AppContainer dependency graph
│       │   │   │   ├── model/             # Domain models (versions, profiles, settings, logs)
│       │   │   │   ├── network/           # ApiClient (HTTP, SHA-1 downloader, JSON/form POST)
│       │   │   │   └── storage/           # StorageManager & SettingsRepository (DataStore)
│       │   │   ├── auth/                  # MicrosoftAuth (MSA -> XBL -> XSTS -> MC) & AccountManager
│       │   │   ├── minecraft/             # VersionManager, MinecraftInstaller, AssetManager, LibraryManager, ProfileManager
│       │   │   ├── modloader/             # FabricManager, ForgeManager, QuiltManager, NeoForgeManager
│       │   │   ├── runtime/               # JavaRuntimeManager, NativeLibraryManager, RendererManager, GameLaunchSupervisor
│       │   │   ├── controls/              # TouchController & ControlLayout JSON store
│       │   │   ├── mods/                  # ModManager, ShaderManager, ResourcePackManager
│       │   │   ├── diagnostics/           # ConsoleManager & CrashReporter
│       │   │   └── ui/
│       │   │       ├── LauncherViewModel.kt
│       │   │       ├── screens/           # HomeScreen, VersionsScreen, AccountsScreen, ModsScreen, SettingsScreen, ConsoleScreen
│       │   │       └── theme/             # Purple Nebula dark Material 3 theme
│       │   └── res/
│       ├── test/java/com/litedirts/launcher/
│       └── androidTest/java/com/litedirts/launcher/
├── engine/
│   ├── integration/RuntimeContract.json
│   ├── java-runtime/jre-manifest.json
│   ├── graphics/renderer-profiles.json
│   └── native/native-libraries.json
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── README.md
└── LICENSE
```

---

## Build Instructions

### Android APK
1. Open in Android Studio (JDK 21, Android SDK 36) or use Gradle 9.3.1:
   ```bash
   gradle :app:assembleDebug
   ```
2. Run unit tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```

### Runtime Integration Requirements
To execute desktop Minecraft Java Edition frames in-process on Android ARM64/x86_64 devices, precompiled native binaries must be bundled under `app/src/main/jniLibs/<abi>/` or installed into `filesDir/native_libs/<abi>/` alongside an extracted Android OpenJDK runtime (`runtimes/java-{8,17,21}/bin/java`):
- `libgl4es_114.so` / `libgl4es_115.so` / `libzink.so` (Desktop OpenGL -> GLES/Vulkan translation)
- `liblwjgl.so` (LWJGL Android surface & input bindings)
- `libopenal.so` (OpenAL Soft audio output)

`GameLaunchSupervisor` verifies all runtime binaries, libraries, assets, and client JARs before spawning the JVM process, and blocks launch with clear diagnostics when native binaries are absent.
