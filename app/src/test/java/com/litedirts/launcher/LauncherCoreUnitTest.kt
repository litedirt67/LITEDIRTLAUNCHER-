package com.litedirts.launcher

import com.litedirts.launcher.auth.MicrosoftAuth
import com.litedirts.launcher.controls.AndroidInputMapper
import com.litedirts.launcher.controls.ControlButtonSpec
import com.litedirts.launcher.controls.ControlLayout
import com.litedirts.launcher.core.storage.DownloadQueueManager
import com.litedirts.launcher.core.storage.DownloadTaskStatus
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.RuntimePlatform
import com.litedirts.launcher.runtime.JavaRuntimeManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherCoreUnitTest {

    @Test
    fun `java version mapping selects expected openjdk major version`() {
        assertEquals(8, JavaRuntimeManager.getRequiredJavaVersion("1.12.2"))
        assertEquals(8, JavaRuntimeManager.getRequiredJavaVersion("1.16.5"))
        assertEquals(17, JavaRuntimeManager.getRequiredJavaVersion("1.18.2"))
        assertEquals(17, JavaRuntimeManager.getRequiredJavaVersion("1.20.4"))
        assertEquals(21, JavaRuntimeManager.getRequiredJavaVersion("1.20.6"))
        assertEquals(21, JavaRuntimeManager.getRequiredJavaVersion("1.21.1"))
    }

    @Test
    fun `java compatibility check enforces minimum major version`() {
        val failCheck = JavaRuntimeManager.validateJavaCompatibility("1.21.1", 17)
        assertFalse(failCheck.isCompatible)
        assertEquals(21, failCheck.requiredMajor)

        val passCheck = JavaRuntimeManager.validateJavaCompatibility("1.21.1", 21)
        assertTrue(passCheck.isCompatible)
    }

    @Test
    fun `maven coordinates convert to standard repository path`() {
        val coords = "com.mojang:brigadier:1.2.9"
        val parts = coords.split(":")
        val path = "${parts[0].replace('.', '/')}/${parts[1]}/${parts[2]}/${parts[1]}-${parts[2]}.jar"
        assertEquals("com/mojang/brigadier/1.2.9/brigadier-1.2.9.jar", path)
    }

    @Test
    fun `control layout serializes moves adds and removes cleanly`() {
        val defaultLayout = ControlLayout.defaultLayout()
        val moved = defaultLayout.moveButton("w", -0.5f, 1.5f)
        val wBtn = moved.buttons.first { it.id == "w" }
        assertEquals(0f, wBtn.xPercent, 0.001f)
        assertEquals(0.88f, wBtn.yPercent, 0.001f)

        val added = moved.addOrUpdateButton(
            ControlButtonSpec("custom_f", "F", 70, false, 0.5f, 0.5f)
        )
        assertTrue(added.buttons.any { it.id == "custom_f" })
        val removed = added.removeButton("custom_f")
        assertFalse(removed.buttons.any { it.id == "custom_f" })

        val restored = ControlLayout.fromJson(removed.toJson())
        assertEquals(defaultLayout.name, restored.name)
        assertEquals(defaultLayout.buttons.size, restored.buttons.size)
        assertEquals(defaultLayout.buttons.first().keyCode, restored.buttons.first().keyCode)
    }

    @Test
    fun `token redaction masks access tokens and jwts`() {
        val raw = "java --username Steve --accessToken secret_token_123 eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjMifQ.sig456"
        val redacted = MicrosoftAuth.redactTokens(raw)
        assertFalse(redacted.contains("secret_token_123"))
        assertFalse(redacted.contains("sig456"))
        assertTrue(redacted.contains("[REDACTED]"))
        assertTrue(redacted.contains("[JWT_REDACTED]"))
    }

    @Test
    fun `glfw key name formatter prints readable keyboard and mouse names`() {
        assertEquals("ESC", AndroidInputMapper.formatGlfwKeyName(256, false))
        assertEquals("W", AndroidInputMapper.formatGlfwKeyName(87, false))
        assertEquals("MOUSE_LEFT", AndroidInputMapper.formatGlfwKeyName(0, true))
        assertEquals("MOUSE_RIGHT", AndroidInputMapper.formatGlfwKeyName(1, true))
    }

    @Test
    fun `download queue supports enqueue pause resume retry and clear`() = runBlocking {
        val queue = DownloadQueueManager()
        var attempts = 0

        queue.enqueue("task-1", "Test Task", "Version") { isPaused, _ ->
            attempts++
            while (isPaused()) {
                delay(15)
            }
            if (attempts == 1) Result.failure<Unit>(Exception("Transient network error"))
            else Result.success(Unit)
        }

        // Wait for first attempt to finish with failure
        val deadline1 = System.currentTimeMillis() + 2000L
        while (System.currentTimeMillis() < deadline1) {
            val t = queue.tasks.value.firstOrNull { it.id == "task-1" }
            if (t?.status == DownloadTaskStatus.FAILED) break
            delay(15)
        }
        assertEquals(DownloadTaskStatus.FAILED, queue.tasks.value.first { it.id == "task-1" }.status)

        queue.retryTask("task-1")
        val deadline2 = System.currentTimeMillis() + 2000L
        while (System.currentTimeMillis() < deadline2) {
            val t = queue.tasks.value.firstOrNull { it.id == "task-1" }
            if (t?.status == DownloadTaskStatus.COMPLETED) break
            delay(15)
        }
        assertEquals(DownloadTaskStatus.COMPLETED, queue.tasks.value.first { it.id == "task-1" }.status)

        queue.clearFinished()
        assertTrue(queue.tasks.value.isEmpty())
    }

    @Test
    fun `neoforge prefix maps minecraft version accurately`() {
        assertEquals("20.4.", mcPrefix("1.20.4"))
        assertEquals("21.1.", mcPrefix("1.21.1"))
    }

    private fun mcPrefix(mc: String): String? {
        val parts = mc.split(".")
        if (parts.size < 2 || parts[0] != "1") return null
        val minor = parts[1]
        val patch = if (parts.size >= 3) parts[2] else "0"
        return "$minor.$patch."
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
        // Expected: artifact-only, classifiers-only arm64 native, text2speech main jar (desktop text2speech native skipped)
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
}
