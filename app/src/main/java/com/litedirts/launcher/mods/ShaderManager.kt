package com.litedirts.launcher.mods

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.litedirts.launcher.core.model.ModItem
import com.litedirts.launcher.core.model.ModType
import com.litedirts.launcher.core.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ShaderManager(
    private val context: Context,
    private val storage: StorageManager
) {
    suspend fun listShaders(gameDir: File = storage.defaultRootDir): List<ModItem> = withContext(Dispatchers.IO) {
        val dir = storage.getShaderpacksDirectory(gameDir)
        val files = dir.listFiles { file ->
            file.isFile && (file.name.endsWith(".zip", true) || file.name.endsWith(".zip.disabled", true))
        } ?: return@withContext emptyList()

        files.map { file ->
            val enabled = !file.name.endsWith(".disabled", ignoreCase = true)
            ModItem(
                id = file.name,
                fileName = file.name,
                name = file.name.removeSuffix(".disabled").removeSuffix(".zip"),
                type = ModType.SHADER,
                sizeBytes = file.length(),
                isEnabled = enabled,
                description = "shaderpacks/${file.name}"
            )
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun importShader(uri: Uri, gameDir: File = storage.defaultRootDir): Result<ModItem> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveDisplayName(uri) ?: "shader_${System.currentTimeMillis()}.zip"
            val targetName = if (fileName.endsWith(".zip", true)) fileName else "$fileName.zip"
            val target = File(storage.getShaderpacksDirectory(gameDir), targetName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(Exception("Cannot read shader file URI"))

            Result.success(
                ModItem(
                    id = target.name,
                    fileName = target.name,
                    name = target.name.removeSuffix(".zip"),
                    type = ModType.SHADER,
                    sizeBytes = target.length(),
                    isEnabled = true,
                    description = "shaderpacks/${target.name}"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleShader(item: ModItem, gameDir: File = storage.defaultRootDir): Boolean = withContext(Dispatchers.IO) {
        val dir = storage.getShaderpacksDirectory(gameDir)
        val file = File(dir, item.fileName)
        if (!file.exists()) return@withContext false
        val newName = if (item.isEnabled) "${file.name}.disabled" else file.name.removeSuffix(".disabled")
        file.renameTo(File(dir, newName))
    }

    suspend fun deleteShader(item: ModItem, gameDir: File = storage.defaultRootDir): Boolean = withContext(Dispatchers.IO) {
        File(storage.getShaderpacksDirectory(gameDir), item.fileName).delete()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }
}
