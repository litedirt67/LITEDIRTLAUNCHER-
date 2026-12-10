# Litedirt Launcher v1.0.0

Official V1.0.0 public release preparation of **Litedirt Launcher** (`com.litedirts.launcher`) by **@litedirts** — a native Android Minecraft: Java Edition launcher crafted in Kotlin and Jetpack Compose with a **Liquid Glass Neumorphism** interface.

## Highlights

- **Liquid Glass Neumorphism UI:** Cool blue-gray gradient canvas, frosted translucent panels, silver-white 3D beveled borders, circular glass controls, concave terminal/input wells, and pill-shaped switches across Home, Versions, Mods, Accounts, Settings, and Console screens.
- **Version & ModLoader Management:** Fetches official Mojang manifests, validates SHA-1 checksums, supports resumable `.part` downloads with pause/resume/retry/cancel, and integrates Fabric, Quilt, Forge, and NeoForge (`inheritsFrom` classpath & argument resolution).
- **Microsoft OAuth & Account Management:** Full MSA -> Xbox Live -> XSTS -> Minecraft Services authentication with session refresh, offline profile support, and token redaction in logs/diagnostics.
- **Runtime, Controls & Storage Management:** OpenJDK 8/17/21 compatibility checks, `.zip`/`.tar.gz` JRE import, interactive Touch Control layout editor, Android-to-GLFW keyboard mapping, storage breakdown/cleanup, crash report viewer, and diagnostic bundle export.

## Build Information

- **Application ID:** `com.litedirts.launcher`
- **Version:** `1.0.0` (`versionCode: 10000`)
- **Minimum Android:** Android 7.0 (API 24)
- **Target SDK:** Android 16 (API 36)
- **Supported Architectures:** `arm64-v8a`, `x86_64`
- **License:** Apache License 2.0

## Installation Instructions

1. Download `LitedirtLauncher-v1.0.0-release.apk` from the release assets (built via CI or locally with signing environment variables).
2. Enable installation from unknown sources on your Android 7.0+ (`arm64-v8a` or `x86_64`) device.
3. Install and launch **Litedirt Launcher**.

## Known Limitations

- **External Native Runtime Libraries Required for Gameplay:** This repository does not bundle precompiled `arm64-v8a`/`x86_64` native `.so` binaries (`libgl4es_114.so`, `libgl4es_115.so`, `libzink.so`, `libvirgl.so`, `liblwjgl.so`, `libopenal.so`, `libpojavexec.so`) under `app/src/main/jniLibs/`. Launching Minecraft Java gameplay requires bundling those native binaries and an executable Android OpenJDK (`bin/java`); otherwise `GameLaunchSupervisor` cleanly blocks launch and lists missing libraries in the Console.
- **Release Optimization:** R8 minification (`isMinifyEnabled`) remains `false` in `v1.0.0` pending on-device verification with full ProGuard rules.
- **Cloud/Local Build Notice:** Release APK/AAB artifacts must be compiled in Android Studio or GitHub Actions CI with JDK 21, Android SDK 36, and release keystore secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`).
