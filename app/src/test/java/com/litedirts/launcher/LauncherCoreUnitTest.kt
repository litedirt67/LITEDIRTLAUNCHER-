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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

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
        assertEquals(
            "com/mojang/brigadier/1.2.9/brigadier-1.2.9.jar",
            LibraryManager.mavenCoordsToPath("com.mojang:brigadier:1.2.9")
        )
        assertEquals(
            "org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-linux.jar",
            LibraryManager.mavenCoordsToPath("org.lwjgl:lwjgl:3.3.3:natives-linux")
        )
    }

    @Test
    fun `control layout moves adds and removes buttons cleanly`() {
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
        assertEquals(defaultLayout.buttons.size, removed.buttons.size)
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
        val attempts = AtomicInteger(0)

        queue.enqueue("task-1", "Test Task", "Version") { isPaused, _ ->
            val attempt = attempts.incrementAndGet()
            while (isPaused()) {
                delay(15)
            }
            if (attempt == 1) Result.failure<Unit>(Exception("Transient network error"))
            else Result.success(Unit)
        }

        val deadline1 = System.currentTimeMillis() + 5000L
        while (System.currentTimeMillis() < deadline1) {
            val t = queue.tasks.value.firstOrNull { it.id == "task-1" }
            if (t?.status == DownloadTaskStatus.FAILED) break
            delay(15)
        }
        assertEquals(DownloadTaskStatus.FAILED, queue.tasks.value.first { it.id == "task-1" }.status)

        queue.retryTask("task-1")
        val deadline2 = System.currentTimeMillis() + 5000L
        while (System.currentTimeMillis() < deadline2) {
            val t = queue.tasks.value.firstOrNull { it.id == "task-1" }
            if (t?.status == DownloadTaskStatus.COMPLETED) break
            delay(15)
        }
        assertEquals(DownloadTaskStatus.COMPLETED, queue.tasks.value.first { it.id == "task-1" }.status)
        assertEquals(2, attempts.get())

        queue.clearFinished()
        assertTrue(queue.tasks.value.isEmpty())
    }

    @Test
    fun `neoforge prefix maps minecraft version accurately`() {
        assertEquals("20.4.", mcPrefix("1.20.4"))
        assertEquals("21.1.", mcPrefix("1.21.1"))
    }

    @Test
    fun `runtime platform resolves abi arch bits and android classifiers`() {
        val arm64 = RuntimePlatform(osName = "linux", abi = "arm64-v8a", isAndroid = true)
        assertEquals("arm64", arm64.mojangArch)
        assertEquals("64", arm64.archBits)
        assertTrue(arm64.classifierCandidates.contains("natives-linux-arm64"))
        assertFalse(arm64.classifierCandidates.contains("natives-linux"))

        val x86 = RuntimePlatform(osName = "linux", abi = "x86", isAndroid = true)
        assertEquals("x86", x86.mojangArch)
        assertEquals("32", x86.archBits)
    }

    private fun mcPrefix(mc: String): String? {
        val parts = mc.split(".")
        if (parts.size < 2 || parts[0] != "1") return null
        val minor = parts[1]
        val patch = if (parts.size >= 3) parts[2] else "0"
        return "$minor.$patch."
    }
}
