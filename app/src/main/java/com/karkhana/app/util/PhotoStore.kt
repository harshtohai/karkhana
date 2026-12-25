package com.karkhana.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * Compresses picked/captured photos down to max 1024px JPEG (~100-180 KB) in internal app storage
 * and serves downsampled bitmaps from a tiny LRU cache.
 *
 * Content URIs are copied once to a local cache temp file before bounds/EXIF/decode so providers
 * that only allow a single stream open (common on OEM galleries & Android Photo Picker) always succeed.
 */
object PhotoStore {
    private const val PHOTOS_DIR = "photos"
    private const val CAMERA_CACHE_DIR = "camera"
    private const val MAX_DIM = 1024
    private const val JPEG_QUALITY = 82

    private val memoryCache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun photosDir(context: Context): File = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, "cap_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    /** Copies content URI once to a temp file, then compresses reliably without reopening the stream. */
    suspend fun importAndCompress(context: Context, sourceUri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
            val tempFile = File(cacheDir, "import_${UUID.randomUUID()}.tmp")
            try {
                val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output) > 0L
                    }
                } ?: false
                if (!copied || !tempFile.exists() || tempFile.length() == 0L) {
                    return@withContext null
                }
                importAndCompressFromFile(context, tempFile, prefix)
            } catch (_: Throwable) {
                null
            } finally {
                tempFile.delete()
            }
        }

    /** Decodes, EXIF-orients, scales down, and writes a compressed JPEG from a local file. */
    suspend fun importAndCompressFromFile(context: Context, sourceFile: File, prefix: String): String? =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOpts)
                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

                val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                var sampleSize = 1
                while (longest / (sampleSize * 2) >= MAX_DIM) {
                    sampleSize *= 2
                }

                var raw: Bitmap? = null
                var attempt = sampleSize
                while (raw == null && attempt <= 32) {
                    raw = try {
                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = attempt }
                        BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts)
                    } catch (_: OutOfMemoryError) {
                        attempt *= 2
                        null
                    }
                    if (raw == null && attempt <= 32) attempt *= 2
                }
                val decoded = raw ?: return@withContext null

                var oriented: Bitmap? = null
                var finalBmp: Bitmap? = null
                val fileName = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
                val outFile = File(photosDir(context), fileName)
                try {
                    val matrix = readExifMatrix(sourceFile)
                    oriented = if (matrix != null) {
                        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    } else {
                        decoded
                    }
                    finalBmp = scaleDownIfNeeded(oriented, MAX_DIM)

                    val ok = FileOutputStream(outFile).use { fos ->
                        finalBmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                    }
                    if (!ok || outFile.length() == 0L) {
                        outFile.delete()
                        return@withContext null
                    }
                    fileName
                } catch (e: Throwable) {
                    outFile.delete()
                    throw e
                } finally {
                    if (finalBmp != null && finalBmp !== oriented) finalBmp.recycle()
                    if (oriented != null && oriented !== decoded) oriented.recycle()
                    decoded.recycle()
                }
            }.getOrNull()
        }

    fun resolveFile(context: Context, relativeName: String?): File? {
        if (relativeName.isNullOrBlank()) return null
        if (relativeName.contains('/') || relativeName.contains('\\') || relativeName.contains("..")) return null
        val dir = photosDir(context)
        val f = File(dir, relativeName)
        return runCatching {
            val canonicalDir = dir.canonicalFile
            val canonicalFile = f.canonicalFile
            if (canonicalFile.parentFile == canonicalDir && canonicalFile.exists()) canonicalFile else null
        }.getOrNull()
    }

    suspend fun loadThumbnail(context: Context, relativeName: String?, reqSizePx: Int = 256): Bitmap? {
        if (relativeName.isNullOrBlank()) return null
        val key = "${relativeName}_$reqSizePx"
        memoryCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val file = resolveFile(context, relativeName) ?: return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= reqSizePx) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
                memoryCache.put(key, bmp)
                bmp
            }.getOrNull()
        }
    }

    fun loadBitmapSync(context: Context, relativeName: String?, maxPx: Int = 320): Bitmap? {
        val file = resolveFile(context, relativeName) ?: return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    fun deletePhoto(context: Context, relativeName: String?) {
        if (relativeName.isNullOrBlank()) return
        resolveFile(context, relativeName)?.delete()
        val prefix = "${relativeName}_"
        memoryCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { memoryCache.remove(it) }
    }

    fun clearCameraCache(context: Context) {
        runCatching {
            File(context.cacheDir, CAMERA_CACHE_DIR).listFiles()?.forEach { it.delete() }
        }
    }

    fun totalPhotoBytes(context: Context): Long {
        return photosDir(context).listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearCache() {
        memoryCache.evictAll()
    }

    private fun readExifMatrix(file: File): Matrix? {
        return runCatching {
            FileInputStream(file).use { stream ->
                val exif = ExifInterface(stream)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                val m = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> {
                        m.postRotate(90f); m.postScale(-1f, 1f)
                    }
                    ExifInterface.ORIENTATION_TRANSVERSE -> {
                        m.postRotate(-90f); m.postScale(-1f, 1f)
                    }
                    else -> return@runCatching null
                }
                m
            }
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
