package ru.bars33.diary.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** Сохраняет выбранные обои в приватную папку приложения (файл не покидает устройство). */
object WallpaperStore {

    private const val MAX_SIDE = 2200

    fun save(context: Context, uri: Uri): File? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > MAX_SIDE || bounds.outHeight / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val dest = File(dir, "wallpaper_${System.currentTimeMillis()}.jpg")
        try {
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } finally {
            bitmap.recycle()
        }
        // Старые обои больше не нужны.
        dir.listFiles()?.forEach { file -> if (file.absolutePath != dest.absolutePath) file.delete() }
        return dest.takeIf { it.exists() && it.length() > 0 }
    }

    fun remove(context: Context) {
        File(context.filesDir, "wallpapers").listFiles()?.forEach { it.delete() }
    }
}
