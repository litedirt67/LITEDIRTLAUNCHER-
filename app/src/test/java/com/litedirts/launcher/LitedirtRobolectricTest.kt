package com.litedirts.launcher

import android.content.Context
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.litedirts.launcher.auth.AccountManager
import com.litedirts.launcher.controls.AndroidInputMapper
import com.litedirts.launcher.controls.ControlButtonSpec
import com.litedirts.launcher.controls.ControlLayout
import com.litedirts.launcher.core.database.LauncherDatabase
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.network.ApiClient
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.diagnostics.CrashReporter
import com.litedirts.launcher.minecraft.AssetManager
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.MinecraftInstaller
import com.litedirts.launcher.minecraft.RuntimePlatform
import com.litedirts.launcher.minecraft.VersionManager
import com.litedirts.launcher.runtime.GameLaunchSupervisor
import com.litedirts.launcher.runtime.JavaRuntimeManager
import com.litedirts.launcher.runtime.NativeLibraryManager
import com.litedirts.launcher.runtime.RendererManager
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LitedirtRobolectricTest {

    @Before
    fun setUp() {
        LauncherDatabase.resetForTesting()
    }

    @After
    fun tearDown() {
        LauncherDatabase.resetForTesting()
    }

    @Test
    fun `app name matches Litedirt Launcher`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Litedirt Launcher", context.getString(R.string.app_name))
    }

    @Test
    fun `control layout serializes to json and restores cleanly`() {
        val defaultLayout = ControlLayout.defaultLayout()
        val added = defaultLayout
            .moveButton("w", -0.5f, 1.5f)
            .addOrUpdateButton(ControlButtonSpec("custom_f", "F", 70, false, 0.5f, 0.5f))
            .removeButton("custom_f")

        val restored = ControlLayout.fromJson(added.toJson())
        assertEquals(defaultLayout.name, restored.name)
        assertEquals(defaultLayout.buttons.size, restored.buttons.size)
        assertEquals(defaultLayout.buttons.first().keyCode, restored.buttons.first().keyCode)
    }

    @Test
    fun `library rules exclude windows libraries and include linux libraries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val libManager = LibraryManager(StorageManager(context))

        val windowsOnly = JSONArray().put(
            JSONObject().put("action", "allow").put("os", JSONObject().put("name", "windows"))
        )
        assertFalse(libManager.evaluateRules(windowsOnly, "linux"))

        val linuxAllow = JSONArray().put(
            JSONObject().put("action", "allow").put("os", JSONObject().put("name", "linux"))
        )
        assertTrue(libManager.evaluateRules(linuxAllow, "linux"))
    }

    @Test
    fun `version manifest parser reads latest and version entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val versionManager = VersionManager(StorageManager(context))
        val sample = JSONObject(
            """
            {
              "latest": { "release": "1.21.1", "snapshot": "24w33a" },
              "versions": [
                {
                  "id": "1.21.1",
                  "type": "release",
                  "url": "https://piston-meta.mojang.com/v1/packages/sample.json",
                  "time": "2024-08-08T00:00:00+00:00",
                  "releaseTime": "2024-08-08T00:00:00+00:00",
                  "sha1": "abc123"
                }
              ]
            }
            """.trimIndent()
        )
        val parsed = versionManager.parseManifestJson(sample)
        assertEquals("1.21.1", parsed.latestRelease)
        assertEquals(1, parsed.versions.size)
        assertTrue(parsed.versions.first().isRelease)
    }

    @Test
    fun `crash reporter writes and lists crash reports`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val reporter = CrashReporter(storage)

        val profile = GameProfile(
            id = "test-profile",
            name = "Test 1.20.4",
            minecraftVersion = "1.20.4",
            modLoader = ModLoaderType.FABRIC
        )
        val created = reporter.recordLauncherCrash(profile, 1, "Missing native runtime", "sample log line")
        val listed = reporter.listCrashReports()

        assertTrue(listed.any { it.fileName == created.fileName })
        assertTrue(created.fullContent.contains("Test 1.20.4"))
    }

    @Test
    fun `android keyevent maps accurately to glfw keycodes`() {
        assertEquals(87, AndroidInputMapper.mapAndroidKeyToGlfw(KeyEvent.KEYCODE_W))
        assertEquals(256, AndroidInputMapper.mapAndroidKeyToGlfw(KeyEvent.KEYCODE_ESCAPE))
        assertEquals(32, AndroidInputMapper.mapAndroidKeyToGlfw(KeyEvent.KEYCODE_SPACE))
        assertEquals(292, AndroidInputMapper.mapAndroidKeyToGlfw(KeyEvent.KEYCODE_F3))
    }

    @Test
    fun `storage manager computes breakdown and prunes part files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val partFile = File(storage.versionsDir, "1.20.4/1.20.4.jar.part").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(2048))
        }
        val breakdown = storage.computeStorageBreakdown()
        assertTrue(breakdown.versionsBytes >= 2048L)

        val pruned = storage.pruneTempPartFiles()
        assertTrue(pruned >= 1)
        assertFalse(partFile.exists())
    }

    @Test
    fun `java runtime manager extracts tar gz archive cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val console = ConsoleManager(storage)
        val jreManager = JavaRuntimeManager(storage, console)

        val archiveFile = File(context.cacheDir, "sample-jre.tar.gz")
        val payload = "echo java-binary-stub".toByteArray(Charsets.UTF_8)
        writeMinimalTarGz(archiveFile, "bin/java", payload)

        val extractDir = File(storage.runtimesDir, "java-test-extract").apply {
            deleteRecursively()
            mkdirs()
        }
        val ok = jreManager.extractTarGz(archiveFile, extractDir)
        assertTrue(ok)
        val extractedBin = File(extractDir, "bin/java")
        assertTrue(extractedBin.exists())
        assertEquals("echo java-binary-stub", extractedBin.readText())
    }

    @Test
    fun `launch supervisor merges modloader and base libraries and redacts command`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val versionManager = VersionManager(storage)
        val libManager = LibraryManager(storage)
        val console = ConsoleManager(storage)
        val supervisor = GameLaunchSupervisor(
            context = context,
            storage = storage,
            versionManager = versionManager,
            libraryManager = libManager,
            javaRuntimeManager = JavaRuntimeManager(storage, console),
            nativeLibraryManager = NativeLibraryManager(context, storage),
            rendererManager = RendererManager(),
            console = console,
            crashReporter = CrashReporter(storage)
        )

        val asmNew = File(storage.librariesDir, "org/ow2/asm/asm/9.7/asm-9.7.jar").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }
        val asmOld = File(storage.librariesDir, "org/ow2/asm/asm/9.5/asm-9.5.jar").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }
        val clientJar = storage.getClientJar("1.20.4").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }

        val loaderJson = JSONObject().put(
            "libraries",
            JSONArray().put(JSONObject().put("name", "org.ow2.asm:asm:9.7"))
        )
        val baseJson = JSONObject().put(
            "libraries",
            JSONArray().put(JSONObject().put("name", "org.ow2.asm:asm:9.5"))
        )

        val cp = supervisor.buildMergedClasspath(loaderJson, baseJson, clientJar)
        assertTrue(cp.contains(asmNew.absolutePath))
        assertFalse(cp.contains(asmOld.absolutePath))
        assertTrue(cp.contains(clientJar.absolutePath))

        val profile = GameProfile(
            id = "p-test",
            name = "Fabric Test",
            minecraftVersion = "1.20.4",
            modLoader = ModLoaderType.FABRIC,
            modLoaderVersion = "0.16.10"
        )
        val account = Account(
            id = "acc-test",
            username = "Tester",
            uuid = "11111111-2222-3333-4444-555555555555",
            type = AccountType.MICROSOFT,
            accessToken = "super_secret_mc_token"
        )
        val plan = supervisor.prepareLaunchPlan(profile, account, LauncherSettings())
        val summary = supervisor.buildRedactedCommandSummary(plan)
        assertFalse(summary.contains("super_secret_mc_token"))
        assertTrue(summary.contains("[REDACTED]"))
    }

    @Test
    fun `account manager creates unique offline ids and logout selects remaining account`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AccountManager(context)
        val first = manager.createOfflineAccount("PlayerOne")
        val second = manager.createOfflineAccount("PlayerTwo")

        assertNotEquals(first.id, second.id)

        manager.logoutAndRemove(second)
        val loaded = manager.loadAccounts()
        assertEquals(1, loaded.size)
        assertTrue(loaded.any { it.id == first.id && it.isSelected })
    }

    @Test
    fun `minecraft installer validateInstallation flags incomplete files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val installer = MinecraftInstaller(
            storage = storage,
            versionManager = VersionManager(storage),
            libraryManager = LibraryManager(storage),
            assetManager = AssetManager(storage),
            console = ConsoleManager(storage)
        )
        val report = installer.validateInstallation("9.99.9-missing", verifyChecksums = false)
        assertFalse(report.isValid)
        assertFalse(report.hasClientJar)
    }

    @Test
    fun `minecraft 1_0 legacy metadata never fabricates 404 lwjgl-platform jar URL`() {
        val legacyLibs = JSONArray(
            """
            [
              {
                "name": "net.minecraft:launchwrapper:1.5",
                "downloads": {
                  "artifact": {
                    "path": "net/minecraft/launchwrapper/1.5/launchwrapper-1.5.jar",
                    "sha1": "5150b9c2951f0fde987ce9c33496e26add1de224",
                    "size": 27787,
                    "url": "https://libraries.minecraft.net/net/minecraft/launchwrapper/1.5/launchwrapper-1.5.jar"
                  }
                }
              },
              {
                "name": "org.lwjgl.lwjgl:lwjgl:2.9.0",
                "downloads": {
                  "artifact": {
                    "path": "org/lwjgl/lwjgl/lwjgl/2.9.0/lwjgl-2.9.0.jar",
                    "sha1": "5654d06e61a1bba7ae1e7f5233e1106be64c91cd",
                    "size": 994633,
                    "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl/2.9.0/lwjgl-2.9.0.jar"
                  }
                },
                "rules": [
                  { "action": "allow" },
                  { "action": "disallow", "os": { "name": "osx", "version": "^10\\.5\\.\\d$" } }
                ]
              },
              {
                "name": "org.lwjgl.lwjgl:lwjgl-platform:2.9.0",
                "downloads": {
                  "classifiers": {
                    "natives-linux": {
                      "path": "org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-linux.jar",
                      "sha1": "2ba5dcb11048147f1a74eff2deb192c001321f77",
                      "size": 569061,
                      "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-linux.jar"
                    },
                    "natives-osx": {
                      "path": "org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-osx.jar",
                      "sha1": "6621b382cb14cc409b041d8d72829156a87c31aa",
                      "size": 518924,
                      "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-osx.jar"
                    },
                    "natives-windows": {
                      "path": "org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-windows.jar",
                      "sha1": "3f11873dc8e84c854ec7c5a8fd2e869f8aaef764",
                      "size": 609967,
                      "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-windows.jar"
                    }
                  }
                },
                "natives": {
                  "linux": "natives-linux",
                  "osx": "natives-osx",
                  "windows": "natives-windows"
                },
                "rules": [
                  { "action": "allow" },
                  { "action": "disallow", "os": { "name": "osx", "version": "^10\\.5\\.\\d$" } }
                ]
              },
              {
                "name": "org.lwjgl.lwjgl:lwjgl-platform:2.9.1-nightly-20130708-debug3",
                "downloads": {
                  "classifiers": {
                    "natives-osx": {
                      "path": "org/lwjgl/lwjgl/lwjgl-platform/2.9.1-nightly-20130708-debug3/lwjgl-platform-2.9.1-nightly-20130708-debug3-natives-osx.jar",
                      "sha1": "a9b83ad85742cad09c3574a91b0423bac3f7a0f5",
                      "size": 458181,
                      "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.1-nightly-20130708-debug3/lwjgl-platform-2.9.1-nightly-20130708-debug3-natives-osx.jar"
                    }
                  }
                },
                "natives": { "linux": "natives-linux", "osx": "natives-osx", "windows": "natives-windows" },
                "rules": [ { "action": "allow", "os": { "name": "osx", "version": "^10\\.5\\.\\d$" } } ]
              },
              {
                "name": "net.java.jinput:jinput-platform:2.0.5",
                "downloads": {
                  "classifiers": {
                    "natives-linux": {
                      "path": "net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-linux.jar",
                      "sha1": "7ff832a6eb9ab6a767f1ade2b548092d0fa64795",
                      "size": 10362,
                      "url": "https://libraries.minecraft.net/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-linux.jar"
                    },
                    "natives-windows": {
                      "path": "net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-windows.jar",
                      "sha1": "385ee093e01f587f30ee1c8a2ee7d408fd732e16",
                      "size": 155179,
                      "url": "https://libraries.minecraft.net/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-windows.jar"
                    }
                  }
                },
                "natives": { "linux": "natives-linux", "osx": "natives-osx", "windows": "natives-windows" }
              }
            ]
            """.trimIndent()
        )

        val androidArm64 = RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        val result = LibraryManager.resolveLibraries(legacyLibs, androidArm64)

        assertFalse(result.hasErrors)
        assertEquals(2, result.artifacts.size)
        assertTrue(result.artifacts.any { it.name == "net.minecraft:launchwrapper:1.5" && it.size == 27787L })
        assertTrue(result.artifacts.any { it.name == "org.lwjgl.lwjgl:lwjgl:2.9.0" && it.size == 994633L })
        assertFalse(result.artifacts.any { it.url.endsWith("lwjgl-platform-2.9.0.jar") })
        assertFalse(result.artifacts.any { it.url.endsWith("jinput-platform-2.0.5.jar") })
        assertFalse(result.artifacts.any { it.url.contains("natives-windows") || it.url.contains("natives-osx") })
        assertTrue(result.skippedEntries.any { it.name.contains("lwjgl-platform:2.9.0") })
    }

    @Test
    fun `modern minecraft metadata keeps java jars and filters incompatible natives`() {
        val modernLibs = JSONArray(
            """
            [
              {
                "name": "com.mojang:brigadier:1.2.9",
                "downloads": {
                  "artifact": {
                    "path": "com/mojang/brigadier/1.2.9/brigadier-1.2.9.jar",
                    "sha1": "abc123",
                    "size": 78234,
                    "url": "https://libraries.minecraft.net/com/mojang/brigadier/1.2.9/brigadier-1.2.9.jar"
                  }
                }
              },
              {
                "name": "ca.weblite:java-objc-bridge:1.1",
                "downloads": {
                  "artifact": {
                    "path": "ca/weblite/java-objc-bridge/1.1/java-objc-bridge-1.1.jar",
                    "sha1": "def456",
                    "size": 1330045,
                    "url": "https://libraries.minecraft.net/ca/weblite/java-objc-bridge/1.1/java-objc-bridge-1.1.jar"
                  }
                },
                "rules": [ { "action": "allow", "os": { "name": "osx" } } ]
              },
              {
                "name": "org.lwjgl:lwjgl-glfw:3.3.3:natives-linux",
                "downloads": {
                  "artifact": {
                    "path": "org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3-natives-linux.jar",
                    "sha1": "111222",
                    "size": 120000,
                    "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3-natives-linux.jar"
                  }
                },
                "rules": [ { "action": "allow", "os": { "name": "linux" } } ]
              },
              {
                "name": "org.lwjgl:lwjgl-glfw:3.3.3:natives-windows",
                "downloads": {
                  "artifact": {
                    "path": "org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3-natives-windows.jar",
                    "sha1": "333444",
                    "size": 140000,
                    "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3-natives-windows.jar"
                  }
                },
                "rules": [ { "action": "allow", "os": { "name": "windows" } } ]
              }
            ]
            """.trimIndent()
        )

        val androidArm64 = RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        val result = LibraryManager.resolveLibraries(modernLibs, androidArm64)

        assertFalse(result.hasErrors)
        assertEquals(1, result.artifacts.size)
        assertEquals("com.mojang:brigadier:1.2.9", result.artifacts.first().name)
        assertTrue(result.skippedEntries.any { it.name.contains("lwjgl-glfw:3.3.3:natives-linux") })
        assertTrue(result.skippedEntries.any { it.name.contains("java-objc-bridge") })
    }

    @Test
    fun `libraries with artifact only classifiers only and both resolve accurately`() {
        val mixedLibs = JSONArray(
            """
            [
              {
                "name": "com.example:artifact-only:1.0.0",
                "downloads": {
                  "artifact": {
                    "path": "com/example/artifact-only/1.0.0/artifact-only-1.0.0.jar",
                    "sha1": "aaaa",
                    "size": 1000,
                    "url": "https://example.org/artifact-only-1.0.0.jar"
                  }
                }
              },
              {
                "name": "com.example:classifiers-only:2.0.0",
                "downloads": {
                  "classifiers": {
                    "natives-linux-arm64": {
                      "path": "com/example/classifiers-only/2.0.0/classifiers-only-2.0.0-natives-linux-arm64.jar",
                      "sha1": "bbbb",
                      "size": 2000,
                      "url": "https://example.org/classifiers-only-2.0.0-natives-linux-arm64.jar"
                    },
                    "natives-windows": {
                      "path": "com/example/classifiers-only/2.0.0/classifiers-only-2.0.0-natives-windows.jar",
                      "sha1": "cccc",
                      "size": 2100,
                      "url": "https://example.org/classifiers-only-2.0.0-natives-windows.jar"
                    }
                  }
                },
                "natives": { "linux": "natives-linux", "windows": "natives-windows" }
              },
              {
                "name": "com.mojang:text2speech:1.11.3",
                "downloads": {
                  "artifact": {
                    "path": "com/mojang/text2speech/1.11.3/text2speech-1.11.3.jar",
                    "sha1": "dddd",
                    "size": 3000,
                    "url": "https://libraries.minecraft.net/com/mojang/text2speech/1.11.3/text2speech-1.11.3.jar"
                  },
                  "classifiers": {
                    "natives-linux": {
                      "path": "com/mojang/text2speech/1.11.3/text2speech-1.11.3-natives-linux.jar",
                      "sha1": "eeee",
                      "size": 4000,
                      "url": "https://libraries.minecraft.net/com/mojang/text2speech/1.11.3/text2speech-1.11.3-natives-linux.jar"
                    }
                  }
                },
                "natives": { "linux": "natives-linux", "windows": "natives-windows" }
              }
            ]
            """.trimIndent()
        )

        val androidArm64 = RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        val androidRes = LibraryManager.resolveLibraries(mixedLibs, androidArm64)
        assertFalse(androidRes.hasErrors)
        assertEquals(3, androidRes.artifacts.size)
        assertFalse(androidRes.artifacts.any { it.url.endsWith("classifiers-only-2.0.0.jar") })
        assertTrue(androidRes.artifacts.any { it.isNativeClassifier && it.classifier == "natives-linux-arm64" })
        assertTrue(androidRes.artifacts.any { it.name == "com.mojang:text2speech:1.11.3" && !it.isNativeClassifier })
        assertFalse(androidRes.artifacts.any { it.url.contains("text2speech-1.11.3-natives-linux.jar") })

        val desktopLinux = RuntimePlatform(osName = "linux", abi = "x86_64", isAndroid = false)
        val desktopRes = LibraryManager.resolveLibraries(mixedLibs, desktopLinux)
        assertFalse(desktopRes.hasErrors)
        assertTrue(desktopRes.artifacts.any { it.name == "com.mojang:text2speech:1.11.3" && !it.isNativeClassifier })
        assertTrue(desktopRes.artifacts.any { it.isNativeClassifier && it.url.contains("text2speech-1.11.3-natives-linux.jar") })
    }

    @Test
    fun `missing optional artifact is skipped cleanly while invalid required metadata reports errors`() {
        val libs = JSONArray(
            """
            [
              {
                "name": "com.example:optional-empty:1.0.0",
                "optional": true,
                "downloads": {}
              },
              {
                "name": "com.example:broken-required:1.0.0",
                "downloads": {}
              }
            ]
            """.trimIndent()
        )

        val res = LibraryManager.resolveLibraries(libs, RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true))
        assertTrue(res.skippedEntries.any { it.name == "com.example:optional-empty:1.0.0" })
        assertTrue(res.hasErrors)
        assertTrue(res.errors.any { it.contains("com.example:broken-required:1.0.0") })
    }

    @Test
    fun `library manager skips missing optional artifact and rejects size or sha1 corruption`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val libManager = LibraryManager(storage) {
            RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        }

        val validBytes = "valid-jar-bytes".toByteArray()
        val validSha1 = ApiClient.computeSha1(validBytes)
        val validFile = File(storage.librariesDir, "com/example/valid/1.0/valid-1.0.jar").apply {
            parentFile?.mkdirs()
            writeBytes(validBytes)
        }

        val versionJson = JSONObject(
            """
            {
              "libraries": [
                {
                  "name": "com.example:valid:1.0",
                  "downloads": {
                    "artifact": {
                      "path": "com/example/valid/1.0/valid-1.0.jar",
                      "sha1": "$validSha1",
                      "size": ${validBytes.size},
                      "url": "https://libraries.minecraft.net/com/example/valid/1.0/valid-1.0.jar"
                    }
                  }
                },
                {
                  "name": "com.example:optional-missing:1.0",
                  "optional": true,
                  "downloads": {
                    "artifact": {
                      "path": "com/example/optional-missing/1.0/optional-missing-1.0.jar",
                      "url": ""
                    }
                  }
                },
                {
                  "name": "org.lwjgl.lwjgl:lwjgl-platform:2.9.0",
                  "downloads": {
                    "classifiers": {
                      "natives-linux": {
                        "path": "org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-linux.jar",
                        "sha1": "2ba5dcb11048147f1a74eff2deb192c001321f77",
                        "size": 569061,
                        "url": "https://libraries.minecraft.net/org/lwjgl/lwjgl/lwjgl-platform/2.9.0/lwjgl-platform-2.9.0-natives-linux.jar"
                      }
                    }
                  },
                  "natives": { "linux": "natives-linux", "windows": "natives-windows" }
                }
              ]
            }
            """.trimIndent()
        )

        val dlRes = libManager.downloadLibraries(versionJson, verifyChecksums = true)
        assertTrue(dlRes.isSuccess)
        assertEquals(1, dlRes.getOrThrow().size)
        assertTrue(libManager.validateLibraries(versionJson, verifyChecksums = true).isComplete)

        validFile.writeBytes("corrupt".toByteArray())
        val corruptValidation = libManager.validateLibraries(versionJson, verifyChecksums = true)
        assertFalse(corruptValidation.isComplete)
        assertTrue(corruptValidation.missingOrCorrupt.contains("com.example:valid:1.0"))
    }

    @Test
    fun `asset manager materializes legacy virtual and resources assets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val assetManager = AssetManager(storage)
        val objFile = File(storage.assetObjectsDir, "ab/abcdef123456").apply {
            parentFile?.mkdirs()
            writeText("sound-data")
        }

        assetManager.materializeLegacyAsset(
            objectFile = objFile,
            assetKey = "sound/random/click.ogg",
            isVirtual = true,
            mapToResources = true
        )

        val virtualOut = File(storage.assetsDir, "virtual/legacy/sound/random/click.ogg")
        val resourcesOut = File(storage.defaultRootDir, "resources/sound/random/click.ogg")
        assertTrue(virtualOut.exists())
        assertTrue(resourcesOut.exists())
        assertEquals("sound-data", virtualOut.readText())
        assertEquals("sound-data", resourcesOut.readText())
    }

    private fun writeMinimalTarGz(destFile: File, entryPath: String, content: ByteArray) {
        val tarBuffer = ByteArrayOutputStream()
        val header = ByteArray(512)
        val pathBytes = entryPath.toByteArray(Charsets.UTF_8)
        System.arraycopy(pathBytes, 0, header, 0, pathBytes.size)
        "0000755\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 100)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 108)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 116)
        val sizeOctal = String.format("%011o\u0000", content.size).toByteArray(Charsets.US_ASCII)
        sizeOctal.copyInto(header, 124)
        "00000000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 136)
        for (i in 148 until 156) header[i] = ' '.code.toByte()
        header[156] = '0'.code.toByte()
        "ustar\u000000".toByteArray(Charsets.US_ASCII).copyInto(header, 257)
        val chksum = header.sumOf { it.toInt() and 0xFF }
        String.format("%06o\u0000 ", chksum).toByteArray(Charsets.US_ASCII).copyInto(header, 148)

        tarBuffer.write(header)
        tarBuffer.write(content)
        val rem = (512 - (content.size % 512)) % 512
        if (rem > 0) tarBuffer.write(ByteArray(rem))
        tarBuffer.write(ByteArray(1024))

        GZIPOutputStream(FileOutputStream(destFile)).use { gzos ->
            gzos.write(tarBuffer.toByteArray())
        }
    }
}
