# Changelog

All notable changes to **Litedirt Launcher** (`com.litedirts.launcher`, created by `@litedirts`) are documented in this file.

## [1.0.0] - 2026-12-10

### Added
- **Liquid Glass Neumorphism Design System:** Frosted translucent glass panels, cool blue-gray ambient canvas, silver-white beveled borders, concave glass wells, 3D pill buttons/switches, circular glass controls, floating dock, and wide-screen side rail.
- **Download Queue & Resumable Transfers:** `DownloadQueueManager` with `QUEUED`, `RUNNING`, `PAUSED`, `COMPLETED`, `FAILED`, and `CANCELLED` states; HTTP `Range` byte-resume with `.part` staging, automatic retry backoff, and SHA-1 verification.
- **Minecraft & ModLoader Installers:** Mojang Piston v2 manifest browser, version integrity verification and deletion, `inheritsFrom` JSON/classpath merging, and Fabric, Quilt, Forge, and NeoForge loader support (including headless Forge/NeoForge installer execution).
- **Microsoft & Offline Auth:** Microsoft Device Code OAuth (`MSA -> Xbox Live -> XSTS -> Minecraft Services`), entitlement validation, OAuth token refresh, offline profiles, and clean account removal fallback.
- **Java Runtime & Storage Tools:** Java 8/17/21 compatibility checks, pure-Kotlin `.zip` and POSIX `.tar.gz` JRE archive extraction via SAF, storage usage breakdown by directory, `.part` temp pruning, and log clearing.
- **Interactive Controls & Input Mapping:** Drag-to-reposition Touch Controls editor, custom key adding/removing, and Android `KeyEvent` to GLFW keycode mapper.
- **Diagnostics & Security:** Token/JWT redaction in console logs, crash report recording/viewer, `FileProvider`-backed diagnostic bundle sharing, backup exclusion of `litedirt_launcher.db`, and removal of unused screen-projection permissions.
- **Release Pipeline:** Configured `versionName = "1.0.0"`, `versionCode = 10000`, `arm64-v8a` / `x86_64` ABI filters, ProGuard keep rules, and GitHub Actions workflow for tests, APK, AAB, and tagged releases.

### Known Limitations
- Precompiled native Android rendering/audio `.so` libraries (`libgl4es_*.so`, `libzink.so`, `libvirgl.so`, `liblwjgl.so`, `libopenal.so`, `libpojavexec.so`) are external dependencies not bundled in `app/src/main/jniLibs/`.
- End-to-end Android Gradle build and on-device Minecraft gameplay require Android SDK / JDK and external native libraries not present in the authoring container.
