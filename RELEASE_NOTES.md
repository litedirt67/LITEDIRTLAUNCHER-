# Litedirt Launcher v1.0.4

Release preparation for **Litedirt Launcher** (`com.litedirts.launcher`) by **@litedirts** — a native Android Minecraft: Java Edition launcher built with Kotlin and Jetpack Compose in a **Liquid Glass Neumorphism** visual design.

## What's New in v1.0.4

- **Legacy Minecraft LWJGL Library Fix:** Fixed `HTTP 404` installation failures on legacy versions (`1.0` through `1.12.2`, plus Alpha/Beta) caused by attempting to construct main `.jar` URLs for `classifiers`-only libraries such as `org.lwjgl.lwjgl:lwjgl-platform:2.9.0` and `net.java.jinput:jinput-platform:2.0.5`.
- **Android Platform & Native Handling:** Evaluates `os.name` and `os.arch` rules, prevents Windows/macOS and incompatible desktop `natives-linux` downloads on `arm64-v8a`, and skips desktop native packages replaced by Litedirt Launcher's Android backend (`NativeLibraryManager`).
- **SHA-1 + Size Verification & Legacy Assets:** Verifies both SHA-1 and byte size when provided, handles optional artifacts cleanly without hiding required dependency failures, and materializes `virtual` / `map_to_resources` legacy assets plus `game_assets` / `auth_session` launch placeholders.
- **Unit & Robolectric Test Suite Fixes:** Fixed offline account ID collisions in `AccountManager`, Room DB test isolation (`LauncherDatabase.resetForTesting()`), null `nativeLibraryDir` handling in `NativeLibraryManager`, and `org.json` test execution under Robolectric.
- **Dynamic CI Release Packaging:** Updated `.github/workflows/build-apk.yml` so tagged builds produce `LitedirtLauncher-v1.0.4-release.apk` and `LitedirtLauncher-v1.0.4-release.aab` without altering `v1.0.3`.

## Build Information

- **Application ID:** `com.litedirts.launcher`
- **Version:** `1.0.4` (`versionCode: 10004`)
- **Minimum Android:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 16 (API 36.1)
- **Supported Architectures:** `arm64-v8a`, `x86_64`
- **License:** Apache License 2.0

## Installation Instructions

1. Download `LitedirtLauncher-v1.0.4-release.apk` from the release assets (built via GitHub Actions CI or Android Studio with signing credentials).
2. Enable installation from unknown sources on your Android 7.0+ (`arm64-v8a` or `x86_64`) device.
3. Install and launch **Litedirt Launcher**.

## Known Limitations

- **External Native Runtime Libraries Required for Gameplay:** Precompiled `arm64-v8a` / `x86_64` native `.so` binaries (`libgl4es_114.so`, `libgl4es_115.so`, `libzink.so`, `libvirgl.so`, `liblwjgl.so`, `libopenal.so`, `libpojavexec.so`) are not bundled in `app/src/main/jniLibs/`. Launching real Minecraft Java gameplay requires supplying those native binaries and an executable Android OpenJDK (`bin/java`); otherwise `GameLaunchSupervisor` blocks launch cleanly and reports the missing runtime dependencies in Console.
- **Release Optimization:** `isMinifyEnabled` remains `false` pending R8 runtime verification on physical Android hardware.
- **Minecraft Gameplay Status:** Real Minecraft gameplay has **not** been executed on Android hardware in this authoring environment; compilation of the APK/AAB and `:app:testDebugUnitTest` runs in GitHub Actions or Android Studio (JDK 21, Android SDK 36).
