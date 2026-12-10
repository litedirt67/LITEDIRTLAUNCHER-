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
                val fabricEntry = zip.getEntry("fabric.mod.json")
                if (fabricEntry != null) {
                    val json = JSONObject(zip.getInputStream(fabricEntry).bufferedReader().use { it.readText() })
                    val name = json.optString("name").takeIf { it.isNotBlank() }
                    val version = json.optString("version").takeIf { it.isNotBlank() }
                    val desc = json.optString("description").takeIf { it.isNotBlank() }
                    return Triple(name, version, desc)
                }
                Triple(null, null, null)
            }
        } catch (_: Exception) {
            Triple(null, null, null)
        }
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
