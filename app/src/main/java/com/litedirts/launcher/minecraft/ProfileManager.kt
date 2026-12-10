package com.litedirts.launcher.minecraft

import android.content.Context
import com.litedirts.launcher.core.database.LauncherDatabase
import com.litedirts.launcher.core.database.ProfileEntity
import com.litedirts.launcher.core.model.GameProfile
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.runtime.JavaRuntimeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class ProfileManager(context: Context) {
    private val dao = LauncherDatabase.getDatabase(context).launcherDao()

    private val _profiles = MutableStateFlow<List<GameProfile>>(emptyList())
    val profiles: StateFlow<List<GameProfile>> = _profiles.asStateFlow()

    suspend fun loadProfiles(): List<GameProfile> = withContext(Dispatchers.IO) {
        val entities = dao.getAllProfiles()
        val list = if (entities.isEmpty()) {
            val defaults = listOf(
                GameProfile(
                    id = "p-1.20.4-fabric",
                    name = "1.20.4 Fabric",
                    minecraftVersion = "1.20.4",
                    modLoader = ModLoaderType.FABRIC,
                    modLoaderVersion = "0.15.11",
                    allocatedRamMb = 3072,
                    javaVersion = 17
                ),
                GameProfile(
                    id = "p-1.20.1-forge",
                    name = "1.20.1 Forge",
                    minecraftVersion = "1.20.1",
                    modLoader = ModLoaderType.FORGE,
                    modLoaderVersion = "47.2.20",
                    allocatedRamMb = 4096,
                    javaVersion = 17
                ),
                GameProfile(
                    id = "p-1.16.5-vanilla",
                    name = "1.16.5 Vanilla",
                    minecraftVersion = "1.16.5",
                    modLoader = ModLoaderType.VANILLA,
                    allocatedRamMb = 2048,
                    javaVersion = 8
                )
            )
            defaults.forEach { dao.insertProfile(it.toEntity()) }
            defaults
        } else {
            entities.map { it.toDomain() }
        }
        _profiles.value = list
        list
    }

    suspend fun createOrUpdateProfile(profile: GameProfile): GameProfile = withContext(Dispatchers.IO) {
        val resolvedJava = if (profile.javaVersion <= 0) {
            JavaRuntimeManager.getRequiredJavaVersion(profile.minecraftVersion)
        } else {
            profile.javaVersion
        }
        val finalized = profile.copy(javaVersion = resolvedJava)
        dao.insertProfile(finalized.toEntity())
        loadProfiles()
        finalized
    }

    suspend fun markPlayed(profileId: String) = withContext(Dispatchers.IO) {
        val current = _profiles.value.firstOrNull { it.id == profileId } ?: return@withContext
        dao.insertProfile(current.copy(lastPlayedTimestamp = System.currentTimeMillis()).toEntity())
        loadProfiles()
    }

    suspend fun deleteProfile(profile: GameProfile) = withContext(Dispatchers.IO) {
        dao.deleteProfile(profile.toEntity())
        loadProfiles()
    }

    private fun GameProfile.toEntity() = ProfileEntity(
        id = id,
        name = name,
        minecraftVersion = minecraftVersion,
        modLoader = modLoader.name,
        modLoaderVersion = modLoaderVersion,
        allocatedRamMb = allocatedRamMb,
        customJvmArgs = customJvmArgs,
        javaVersion = javaVersion,
        resolutionScalePercent = resolutionScalePercent,
        gameDirectory = gameDirectory,
        lastPlayedTimestamp = lastPlayedTimestamp
    )

    private fun ProfileEntity.toDomain() = GameProfile(
        id = id,
        name = name,
        minecraftVersion = minecraftVersion,
        modLoader = ModLoaderType.entries.firstOrNull { it.name == modLoader } ?: ModLoaderType.VANILLA,
        modLoaderVersion = modLoaderVersion,
        allocatedRamMb = allocatedRamMb,
        customJvmArgs = customJvmArgs,
        javaVersion = javaVersion,
        resolutionScalePercent = resolutionScalePercent,
        gameDirectory = gameDirectory,
        lastPlayedTimestamp = lastPlayedTimestamp
    )
}
