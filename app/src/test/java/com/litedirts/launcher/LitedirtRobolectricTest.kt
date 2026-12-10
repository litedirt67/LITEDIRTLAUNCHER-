package com.litedirts.launcher

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.core.storage.StorageManager
import com.litedirts.launcher.diagnostics.CrashReporter
import com.litedirts.launcher.minecraft.LibraryManager
import com.litedirts.launcher.minecraft.VersionManager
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
}
