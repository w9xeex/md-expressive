package ru.bars33.diary.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/** Локальное хранение аватарки: выбор из галереи → квадрат → файл во внутренней памяти. */
object AvatarStore {

    const val FILE_NAME = "avatar.png"
    private const val TARGET_SIZE = 512

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun save(context: Context, uri: Uri): File? {
        val resolver = context.contentResolver
        val rotation = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val minSide = minOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (minSide / (sample * 2) >= TARGET_SIZE) sample *= 2

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val oriented = rotate(decoded, rotation)
        val side = minOf(oriented.width, oriented.height)
        val square = Bitmap.createBitmap(
            oriented,
            (oriented.width - side) / 2,
            (oriented.height - side) / 2,
            side,
            side
        )
        val scaled = if (side > TARGET_SIZE) {
            Bitmap.createScaledBitmap(square, TARGET_SIZE, TARGET_SIZE, true)
        } else {
            square
        }
        val dest = file(context)
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return dest
    }

    fun remove(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun rotate(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
