package com.litedirts.launcher.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.litedirts.launcher.core.model.LauncherSettings
import com.litedirts.launcher.core.model.RendererBackend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "litedirt_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MAX_RAM_MB = intPreferencesKey("max_ram_mb")
        val MIN_RAM_MB = intPreferencesKey("min_ram_mb")
        val RENDERER = stringPreferencesKey("renderer")
        val RESOLUTION_SCALE = intPreferencesKey("resolution_scale")
        val CUSTOM_JVM_FLAGS = stringPreferencesKey("custom_jvm_flags")
        val CHECK_GAME_HASH = booleanPreferencesKey("check_game_hash")
        val ENABLE_VSYNC = booleanPreferencesKey("enable_vsync")
        val TOUCH_OPACITY = floatPreferencesKey("touch_controls_opacity")
        val MOUSE_SENSITIVITY = floatPreferencesKey("mouse_sensitivity")
        val AUTO_SELECT_JAVA = booleanPreferencesKey("auto_select_java")
        val CUSTOM_GAME_DIR = stringPreferencesKey("custom_game_dir")
    }

    val settingsFlow: Flow<LauncherSettings> = context.settingsDataStore.data.map { prefs ->
        val rendererId = prefs[Keys.RENDERER] ?: RendererBackend.GL4ES_114.id
        val renderer = RendererBackend.entries.firstOrNull { it.id == rendererId } ?: RendererBackend.GL4ES_114
        LauncherSettings(
            maxRamMb = prefs[Keys.MAX_RAM_MB] ?: 3072,
            minRamMb = prefs[Keys.MIN_RAM_MB] ?: 1024,
            renderer = renderer,
            resolutionScale = prefs[Keys.RESOLUTION_SCALE] ?: 100,
            customJvmFlags = prefs[Keys.CUSTOM_JVM_FLAGS] ?: "-XX:+UseG1GC -XX:+ParallelRefProcEnabled",
            checkGameHash = prefs[Keys.CHECK_GAME_HASH] ?: true,
            enableVsync = prefs[Keys.ENABLE_VSYNC] ?: true,
            touchControlsOpacity = prefs[Keys.TOUCH_OPACITY] ?: 0.85f,
            mouseSensitivity = prefs[Keys.MOUSE_SENSITIVITY] ?: 1.0f,
            autoSelectJava = prefs[Keys.AUTO_SELECT_JAVA] ?: true,
            customGameDirectory = prefs[Keys.CUSTOM_GAME_DIR] ?: ""
        )
    }

    suspend fun saveSettings(settings: LauncherSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MAX_RAM_MB] = settings.maxRamMb
            prefs[Keys.MIN_RAM_MB] = settings.minRamMb
            prefs[Keys.RENDERER] = settings.renderer.id
            prefs[Keys.RESOLUTION_SCALE] = settings.resolutionScale
            prefs[Keys.CUSTOM_JVM_FLAGS] = settings.customJvmFlags
            prefs[Keys.CHECK_GAME_HASH] = settings.checkGameHash
            prefs[Keys.ENABLE_VSYNC] = settings.enableVsync
            prefs[Keys.TOUCH_OPACITY] = settings.touchControlsOpacity
            prefs[Keys.MOUSE_SENSITIVITY] = settings.mouseSensitivity
            prefs[Keys.AUTO_SELECT_JAVA] = settings.autoSelectJava
            prefs[Keys.CUSTOM_GAME_DIR] = settings.customGameDirectory
        }
    }
}
