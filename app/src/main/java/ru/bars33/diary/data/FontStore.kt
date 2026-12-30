package ru.bars33.diary.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** Сохраняет пользовательский шрифт (TTF/OTF) в приватную папку приложения. */
object FontStore {

    data class SavedFont(val file: File, val displayName: String)

    private const val MAX_FONT_BYTES = 32L * 1024 * 1024

    fun save(context: Context, uri: Uri): SavedFont? {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri) ?: "Свой шрифт"
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val temp = File(dir, "custom_tmp_${System.currentTimeMillis()}")
        try {
            resolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (temp.length() <= 0L || temp.length() > MAX_FONT_BYTES) {
                temp.delete()
                return null
            }
            val header = ByteArray(4)
            temp.inputStream().use { stream ->
                if (stream.read(header) != 4) {
                    temp.delete()
                    return null
                }
            }
            val isOtf = header.contentEquals(byteArrayOf(0x4F, 0x54, 0x54, 0x4F)) // "OTTO"
            val isTtf = header.contentEquals(byteArrayOf(0x00, 0x01, 0x00, 0x00)) ||
                header.contentEquals(byteArrayOf(0x74, 0x72, 0x75, 0x65)) || // "true"
                header.contentEquals(byteArrayOf(0x74, 0x74, 0x63, 0x66))    // "ttcf"
            if (!isOtf && !isTtf) {
                temp.delete()
                return null
            }
            val dest = File(dir, if (isOtf) "custom_font.otf" else "custom_font.ttf")
            dir.listFiles()?.forEach { file ->
                if (file.absolutePath != temp.absolutePath) file.delete()
            }
            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
            if (!dest.exists() || dest.length() <= 0L) return null
            return SavedFont(dest, displayName)
        } catch (_: Exception) {
            runCatching { temp.delete() }
            return null
        }
    }

    fun remove(context: Context) {
        File(context.filesDir, "fonts").listFiles()?.forEach { it.delete() }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) cursor.getString(index) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
