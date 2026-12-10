# Litedirt Launcher

**Litedirt Launcher** is a native Android **Minecraft: Java Edition** launcher created by **@litedirts**, inspired by MojoLauncher, and built with Kotlin, Jetpack Compose, Room, and DataStore in a **Liquid Glass Neumorphism** visual design.

---

## Release & Identity

- **App Name:** Litedirt Launcher
- **Version:** `1.0.4` (`versionCode: 10004`)
- **Creator:** `@litedirts`
- **Package Name:** `com.litedirts.launcher`
- **License:** Apache License 2.0 (see `LICENSE`)

---

## Requirements

- **Minimum Android Version:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 16 (API 36.1)
- **Supported Architectures:** `arm64-v8a` (primary mobile devices), `x86_64` (emulators / x86_64 Android)
- **Build Toolchain:** JDK 21, Gradle 9.3.1, Android Gradle Plugin 9.1.1

---

## Features

- **Liquid Glass Neumorphism Interface:** Custom Jetpack Compose frogs/bevels/highlights, cool blue-gray gradients, frosted floating dock/rail navigation, 3D pill switches, and circular glass controls.
- **Minecraft Version & Asset Management:** Live Mojang Piston v2 manifest sync, client JAR, Maven library, native classifier extraction, and asset downloading with `.part` staging, HTTP `Range` byte-resume, retry backoff, queue pause/resume/cancel/retry, and SHA-1 verification.
- **ModLoader Support:** Fabric, Quilt, Forge, and NeoForge version queries, profile JSON installation (`inheritsFrom` merging & library deduplication), and headless Forge/NeoForge installer execution when an executable OpenJDK is available.
- **Microsoft & Offline Authentication:** Official Microsoft Device Code OAuth (`MSA -> Xbox Live -> XSTS -> Minecraft Services` + entitlement check + session refresh + logout) and local offline accounts.
- **Java Runtime Manager:** Compatibility checks for Java 8 / 17 / 21, remote OpenJDK package fetch, and SAF import of `.zip` / POSIX `.tar.gz` Android JRE bundles.
- **Mods, Shaders & Resource Packs:** Profile-scoped SAF import, enable/disable toggling, deletion, and metadata inspection for `fabric.mod.json`, `quilt.mod.json`, `META-INF/mods.toml`, and `META-INF/neoforge.mods.toml`.
- **Touch Controls & Keyboard Mapping:** Interactive drag-to-reposition touch overlay editor, custom key binding, and Android `KeyEvent` to GLFW keycode mapping.
- **Settings, Storage & Diagnostics:** RAM (`-Xmx`/`-Xms`), resolution scaling, GL4ES 1.1.4 / 1.1.5 / Mesa Zink / VirGL selection, VSync, mouse sensitivity, storage breakdown & cleanup, crash report viewer, token-redacted console logs, and `FileProvider` diagnostic bundle export.

---

## Installation & Building

### Installing Prebuilt APK
1. Download `LitedirtLauncher-v1.0.4-release.apk` (or debug APK) onto an `arm64-v8a` / `x86_64` Android 7.0+ device.
2. Enable **Install unknown apps** for your file manager/browser if prompted.
3. Install the APK and open **Litedirt Launcher**.

### Building from Source
1. Open the project in Android Studio (JDK 21, Android SDK 36) or use Gradle 9.3.1:
   ```bash
   gradle :app:testDebugUnitTest
   gradle :app:assembleDebug
   ```
2. For a **Release APK** and **Android App Bundle (AAB)**, supply signing credentials strictly via environment variables (never commit keystores or passwords):
   ```bash
   export KEYSTORE_PATH=/path/to/my-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password
   gradle :app:assembleRelease :app:bundleRelease
   ```
   Outputs:
   - `app/build/outputs/apk/release/app-release.apk`
   - `app/build/outputs/bundle/release/app-release.aab`

---

## Known Issues & Runtime Requirements

- **External Native `.so` Binaries Not Bundled in Source Repo:** `app/src/main/jniLibs/` does not ship compiled native binaries (`libgl4es_114.so` / `libgl4es_115.so` / `libzink.so` / `libvirgl.so`, `liblwjgl.so`, `libopenal.so`, `libpojavexec.so`). Without these native Android libraries and an executable Android OpenJDK (`bin/java`), `GameLaunchSupervisor` blocks game launch and reports the missing runtime dependencies in the Console screen.
- **JRE `.tar.xz` Extraction:** Pure-Kotlin runtime extraction supports `.zip` and `.tar.gz` Android JRE archives; `.tar.xz` archives depend on device `tar` support if not pre-extracted.
- **R8 Minification Disabled by Default (`isMinifyEnabled = false`):** Kept disabled in `v1.0.4` until full R8 runtime testing on Android hardware can be verified.

---

## Project Structure

```text
LitedirtLauncher/
├── .github/workflows/build-apk.yml        # CI/CD test, APK/AAB build, & release workflow
├── app/
│   ├── build.gradle.kts                   # Android SDK 36, Compose, Room, DataStore, v1.0.4
│   ├── proguard-rules.pro                 # R8 keep rules
│   └── src/main/java/com/litedirts/launcher/
│       ├── MainActivity.kt                # Liquid Glass navigation & hardware key dispatch
│       ├── auth/                          # MicrosoftAuth & AccountManager
│       ├── controls/                      # TouchController, ControlLayout, AndroidInputMapper
│       ├── core/                          # Room DB, DI container, Models, ApiClient, Storage & Queue
│       ├── diagnostics/                   # ConsoleManager & CrashReporter
│       ├── minecraft/                     # VersionManager, MinecraftInstaller, Assets, Libraries, Profiles
│       ├── modloader/                     # FabricManager, ForgeManager, QuiltManager, NeoForgeManager
│       ├── mods/                          # ModManager, ShaderManager, ResourcePackManager
│       ├── runtime/                       # JavaRuntimeManager, NativeLibraryManager, RendererManager, GameLaunchSupervisor
│       └── ui/                            # ViewModel, Liquid Glass theme & components, 6 screens
├── engine/                                # Runtime, JRE, renderer, & native contracts
├── CHANGELOG.md
├── RELEASE_NOTES.md
└── LICENSE
```
