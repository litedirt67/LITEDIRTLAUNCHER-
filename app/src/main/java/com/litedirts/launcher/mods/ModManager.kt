package com.litedirts.launcher.mods

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

class ModManager(
    private val context: Context,
    private val storage: StorageManager
) {
    suspend fun listMods(gameDir: File = storage.defaultRootDir): List<ModItem> = withContext(Dispatchers.IO) {
        val dir = storage.getModsDirectory(gameDir)
        val files = dir.listFiles { file ->
            file.isFile && (file.name.endsWith(".jar", true) || file.name.endsWith(".jar.disabled", true))
        } ?: return@withContext emptyList()

        files.map { file ->
            val enabled = !file.name.endsWith(".disabled", ignoreCase = true)
            val meta = inspectModJar(file)
            val fallbackName = file.name.removeSuffix(".disabled").removeSuffix(".jar")
            ModItem(
                id = file.name,
                fileName = file.name,
                name = meta.first ?: fallbackName,
                type = ModType.MOD,
                sizeBytes = file.length(),
                isEnabled = enabled,
                version = meta.second,
                description = meta.third ?: "mods/${file.name}"
            )
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun importMod(uri: Uri, gameDir: File = storage.defaultRootDir): Result<ModItem> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveDisplayName(uri) ?: "imported_mod_${System.currentTimeMillis()}.jar"
            val targetName = if (fileName.endsWith(".jar", true)) fileName else "$fileName.jar"
            val target = File(storage.getModsDirectory(gameDir), targetName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(Exception("Cannot read selected file URI"))

            val meta = inspectModJar(target)
            Result.success(
                ModItem(
                    id = target.name,
                    fileName = target.name,
                    name = meta.first ?: target.name.removeSuffix(".jar"),
                    type = ModType.MOD,
                    sizeBytes = target.length(),
                    isEnabled = true,
                    version = meta.second,
                    description = meta.third
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleMod(item: ModItem, gameDir: File = storage.defaultRootDir): Boolean = withContext(Dispatchers.IO) {
        val dir = storage.getModsDirectory(gameDir)
        val file = File(dir, item.fileName)
        if (!file.exists()) return@withContext false
        val newName = if (item.isEnabled) "${file.name}.disabled" else file.name.removeSuffix(".disabled")
        file.renameTo(File(dir, newName))
    }

    suspend fun deleteMod(item: ModItem, gameDir: File = storage.defaultRootDir): Boolean = withContext(Dispatchers.IO) {
        File(storage.getModsDirectory(gameDir), item.fileName).delete()
    }

    private fun inspectModJar(file: File): Triple<String?, String?, String?> {
        return try {
            ZipFile(file).use { zip ->
                // 1. Fabric metadata
                zip.getEntry("fabric.mod.json")?.let { entry ->
                    val json = JSONObject(zip.getInputStream(entry).bufferedReader().use { it.readText() })
                    val name = json.optString("name").takeIf { it.isNotBlank() }
                    val version = json.optString("version").takeIf { it.isNotBlank() }
                    val desc = json.optString("description").takeIf { it.isNotBlank() }
                    return Triple(name, version, desc)
                }

                // 2. Quilt metadata
                zip.getEntry("quilt.mod.json")?.let { entry ->
                    val root = JSONObject(zip.getInputStream(entry).bufferedReader().use { it.readText() })
                    val loader = root.optJSONObject("quilt_loader")
                    val meta = loader?.optJSONObject("metadata")
                    val name = meta?.optString("name")?.takeIf { it.isNotBlank() }
                    val version = loader?.optString("version")?.takeIf { it.isNotBlank() }
                    val desc = meta?.optString("description")?.takeIf { it.isNotBlank() }
                    return Triple(name, version, desc)
                }

                // 3. Forge / NeoForge TOML metadata
                val tomlEntry = zip.getEntry("META-INF/neoforge.mods.toml") ?: zip.getEntry("META-INF/mods.toml")
                if (tomlEntry != null) {
                    val text = zip.getInputStream(tomlEntry).bufferedReader().use { it.readText() }
                    val name = extractTomlValue(text, "displayName")
                    val version = extractTomlValue(text, "version")?.takeUnless { it.contains("file.jarVersion") }
                    val desc = extractTomlValue(text, "description")
                    return Triple(name, version, desc)
                }

                Triple(null, null, null)
            }
        } catch (_: Exception) {
            Triple(null, null, null)
        }
    }

    private fun extractTomlValue(toml: String, key: String): String? {
        val regex = Regex("""^\s*$key\s*=\s*"([^"]+)"""", setOf(RegexOption.MULTILINE))
        return regex.find(toml)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}
