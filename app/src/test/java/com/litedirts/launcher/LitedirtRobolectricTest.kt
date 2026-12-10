package com.litedirts.launcher

import android.content.Context
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.litedirts.launcher.auth.AccountManager
import com.litedirts.launcher.controls.AndroidInputMapper
import com.litedirts.launcher.core.model.Account
import com.litedirts.launcher.core.model.AccountType
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.ConsoleManager
import com.litedirts.launcher.diagnostics.CrashReporter
import com.litedirts.launcher.minecraft.AssetManager
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.MinecraftInstaller
import com.litedirts.launcher.minecraft.VersionManager
import com.litedirts.launcher.runtime.GameLaunchSupervisor
import com.litedirts.launcher.runtime.JavaRuntimeManager
import com.litedirts.launcher.runtime.NativeLibraryManager
import com.litedirts.launcher.runtime.RendererManager
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `app name matches Litedirt Launcher`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Litedirt Launcher", context.getString(R.string.app_name))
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

        // Create minimal local library JARs to test classpath deduplication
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
    fun `account manager logout selects remaining account`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = AccountManager(context)
        val first = manager.createOfflineAccount("PlayerOne")
        val second = manager.createOfflineAccount("PlayerTwo")

        manager.logoutAndRemove(second)
        val loaded = manager.loadAccounts()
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
    fun `library manager skips missing optional artifact and rejects size or sha1 corruption`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = StorageManager(context)
        val libManager = LibraryManager(storage) {
            com.litedirts.launcher.minecraft.RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        }

        val validBytes = "valid-jar-bytes".toByteArray()
        val validSha1 = com.litedirts.launcher.core.network.ApiClient.computeSha1(validBytes)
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

        // Corrupt size and verify validation detects corruption
        validFile.writeBytes("corrupt".toByteArray())
        val corruptValidation = libManager.validateLibraries(versionJson, verifyChecksums = true)
        assertFalse(corruptValidation.isComplete)
        assertTrue(corruptValidation.missingOrCorrupt.contains("com.example:valid:1.0"))
    }

    private fun writeMinimalTarGz(destFile: File, entryPath: String, content: ByteArray) {
        val tarBuffer = ByteArrayOutputStream()
        val header = ByteArray(512)
        val pathBytes = entryPath.toByteArray(Charsets.UTF_8)
        System.arraycopy(pathBytes, 0, header, 0, pathBytes.size)
        // file mode "0000755\u0000" at 100
        "0000755\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 100)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 108)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 116)
        val sizeOctal = String.format("%011o\u0000", content.size).toByteArray(Charsets.US_ASCII)
        sizeOctal.copyInto(header, 124)
        "00000000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 136)
        // checksum field spaces during sum calculation
        for (i in 148 until 156) header[i] = ' '.code.toByte()
        header[156] = '0'.code.toByte()
        "ustar\u000000".toByteArray(Charsets.US_ASCII).copyInto(header, 257)
        val chksum = header.sumOf { it.toInt() and 0xFF }
        String.format("%06o\u0000 ", chksum).toByteArray(Charsets.US_ASCII).copyInto(header, 148)

        tarBuffer.write(header)
        tarBuffer.write(content)
        val rem = (512 - (content.size % 512)) % 512
        if (rem > 0) tarBuffer.write(ByteArray(rem))
        tarBuffer.write(ByteArray(1024)) // end-of-archive blocks

        GZIPOutputStream(FileOutputStream(destFile)).use { gzos ->
            gzos.write(tarBuffer.toByteArray())
        }
    }
}
