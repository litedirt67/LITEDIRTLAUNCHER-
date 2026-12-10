# Changelog

All notable changes to **Litedirt Launcher** (`com.litedirts.launcher`, created by `@litedirts`) are documented in this file.

## [1.0.4] - 2026-12-10

### Fixed
- **Legacy Minecraft LWJGL & Classifier-Only Library Resolution (`LibraryManager`):** Fixed `HTTP 404` failures on legacy versions (e.g., Minecraft `1.0` through `1.12.2`, `rd-132211`–`1.6.4`) where `lwjgl-platform` and `jinput-platform` declare `downloads.classifiers` without `downloads.artifact`. Mojang library entries with a `downloads` object no longer fabricate a bare Maven `.jar` URL when `downloads.artifact` is absent.
- **Android Platform & Native Filtering (`LibraryManager`, `RuntimePlatform`):** Added Android ABI and `os.arch` rule evaluation, blocked Windows and macOS native downloads on Android, rejected desktop x86/glibc `natives-linux` archives on `arm64-v8a`, and cleanly skipped desktop LWJGL / JInput / Twitch / Text2Speech native classifiers replaced by `NativeLibraryManager`.
- **Legacy Virtual & Resource Assets (`AssetManager`, `GameLaunchSupervisor`):** Materialized `virtual` (`assets/virtual/legacy/`) and `map_to_resources` (`resources/`) files for pre-1.7 Minecraft versions, and added `game_assets` and `auth_session` argument placeholders.
- **Integrity Verification (`ApiClient`, `MinecraftInstaller`, `VersionManager`, `AssetManager`):** Added expected byte-size verification alongside SHA-1 checks for client JARs, libraries, version metadata, and asset indexes/objects; distinguished optional artifacts from missing/corrupt required dependencies.
- **Unit & Robolectric Test Reliability (`AccountManager`, `LauncherDatabase`, `NativeLibraryManager`, `CrashReporter`, `LauncherCoreUnitTest`, `LitedirtRobolectricTest`):**
  - Replaced millisecond-based offline account IDs with `UUID.randomUUID()` to eliminate primary-key collisions.
  - Guarded null `applicationInfo.nativeLibraryDir` and `Build.SUPPORTED_ABIS` under Robolectric.
  - Added `LauncherDatabase.resetForTesting()` for clean database isolation between Robolectric test methods.
  - Separated pure-JVM tests (`LauncherCoreUnitTest`) from `org.json`-dependent tests (`LitedirtRobolectricTest`) so Android's unmocked `org.json` stub does not fail local JVM unit tests.

### Changed
- Bumped Android `versionName` to `1.0.4` and `versionCode` to `10004`.
- Updated `.github/workflows/build-apk.yml` to resolve release version/tag dynamically so `v1.0.4` APK/AAB artifacts and draft GitHub releases are named `LitedirtLauncher-v1.0.4-*` without affecting existing `v1.0.3` assets.

## [1.0.3] - Published Baseline

- Prior published GitHub release (`v1.0.3`); preserved intact.

## [1.0.0] - 2026-12-10

### Added
- **Liquid Glass Neumorphism Design System:** Frosted translucent glass panels, cool blue-gray ambient canvas, silver-white beveled borders, concave glass wells, 3D pill buttons/switches, circular glass controls, floating dock, and wide-screen side rail.
- **Download Queue & Resumable Transfers:** `DownloadQueueManager` with `QUEUED`, `RUNNING`, `PAUSED`, `COMPLETED`, `FAILED`, and `CANCELLED` states; HTTP `Range` byte-resume with `.part` staging, automatic retry backoff, and SHA-1 verification.
- **Minecraft & ModLoader Installers:** Mojang Piston v2 manifest browser, version integrity verification and deletion, `inheritsFrom` JSON/classpath merging, and Fabric, Quilt, Forge, and NeoForge loader support (including headless Forge/NeoForge installer execution).
- **Microsoft & Offline Auth:** Microsoft Device Code OAuth (`MSA -> Xbox Live -> XSTS -> Minecraft Services`), entitlement validation, OAuth token refresh, offline profiles, and clean account removal fallback.
- **Java Runtime & Storage Tools:** Java 8/17/21 compatibility checks, pure-Kotlin `.zip` and POSIX `.tar.gz` JRE archive extraction via SAF, storage usage breakdown by directory, `.part` temp pruning, and log clearing.
- **Interactive Controls & Input Mapping:** Drag-to-reposition Touch Controls editor, custom key adding/removing, and Android `KeyEvent` to GLFW keycode mapper.
- **Diagnostics & Security:** Token/JWT redaction in console logs, crash report recording/viewer, `FileProvider`-backed diagnostic bundle sharing, backup exclusion of `litedirt_launcher.db`, and removal of unused screen-projection permissions.
- **Release Pipeline:** Configured initial Android build, `arm64-v8a` / `x86_64` ABI filters, ProGuard keep rules, and GitHub Actions workflow.

### Known Limitations
- Precompiled native Android rendering/audio `.so` libraries (`libgl4es_*.so`, `libzink.so`, `libvirgl.so`, `liblwjgl.so`, `libopenal.so`, `libpojavexec.so`) are external dependencies not bundled in `app/src/main/jniLibs/`.
- End-to-end Android Gradle compilation and on-device Minecraft gameplay require Android SDK / JDK and external native libraries not present in the authoring container.
