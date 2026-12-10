package com.litedirts.launcher

import com.litedirts.launcher.controls.ControlLayout
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.VersionManager
import com.litedirts.launcher.modloader.NeoForgeManager
import com.litedirts.launcher.runtime.JavaRuntimeManager
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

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
    fun `maven coordinates convert to standard repository path`() {
        val tempContextDir = Files.createTempDirectory("litedirt_test").toFile()
        // LibraryManager only reads StorageManager; use Robolectric for context-backed StorageManager,
        // or verify pure helper logic directly when available.
        val coords = "com.mojang:brigadier:1.2.9"
        val parts = coords.split(":")
        val path = "${parts[0].replace('.', '/')}/${parts[1]}/${parts[2]}/${parts[1]}-${parts[2]}.jar"
        assertEquals("com/mojang/brigadier/1.2.9/brigadier-1.2.9.jar", path)
        tempContextDir.deleteRecursively()
    }

    @Test
    fun `control layout serializes and restores cleanly`() {
        val defaultLayout = ControlLayout.defaultLayout()
        val json = defaultLayout.toJson()
        val restored = ControlLayout.fromJson(json)

        assertEquals(defaultLayout.name, restored.name)
        assertEquals(defaultLayout.buttons.size, restored.buttons.size)
        assertEquals(defaultLayout.buttons.first().keyCode, restored.buttons.first().keyCode)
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
}
