package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object ImageUtils {
    private const val TARGET_SIZE = 800

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    fun createTempVideoNoteUri(context: Context): Uri {
        val dir = File(context.cacheDir, "video_notes").apply { mkdirs() }
        val videoFile = File(dir, "note_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile
        )
    }

    suspend fun saveVideoNoteFromUri(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "video_notes").apply { mkdirs() }
                val destFile = File(dir, "vnote_${System.currentTimeMillis()}.mp4")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            }.getOrNull()
        }

    suspend fun decodeAndResizeTo800(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val rawW = boundsOpts.outWidth
            val rawH = boundsOpts.outHeight
            if (rawW <= 0 || rawH <= 0) return@withContext null

            var sampleSize = 1
            while (rawW / sampleSize > TARGET_SIZE * 2 && rawH / sampleSize > TARGET_SIZE * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val rotated = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                val r = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (r != decoded) decoded.recycle()
                r
            } else {
                decoded
            }

            // Center-crop and scale cleanly to exactly 800x800px
            val minSide = min(rotated.width, rotated.height)
            val cropX = max(0, (rotated.width - minSide) / 2)
            val cropY = max(0, (rotated.height - minSide) / 2)
            val square = Bitmap.createBitmap(rotated, cropX, cropY, minSide, minSide)
            if (square != rotated) rotated.recycle()

            val scaled = Bitmap.createBitmap(TARGET_SIZE, TARGET_SIZE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(scaled)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val scale = TARGET_SIZE.toFloat() / square.width.toFloat()
            val matrix = Matrix().apply { setScale(scale, scale) }
            canvas.drawBitmap(square, matrix, paint)
            if (square != scaled) square.recycle()
            scaled
        }.getOrNull()
    }

    suspend fun saveThumbnail(context: Context, bitmap: Bitmap, prefix: String = "batch"): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "batch_photos").apply { mkdirs() }
                val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    val thumb = Bitmap.createScaledBitmap(bitmap, 280, 280, true)
                    thumb.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    if (thumb != bitmap) thumb.recycle()
                }
                file.absolutePath
            }.getOrNull()
        }

    suspend fun saveOfflinePhoto800(context: Context, bitmap: Bitmap, prefix: String = "queue"): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "offline_queue").apply { mkdirs() }
                val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                file.absolutePath
            }.getOrNull()
        }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }
}
