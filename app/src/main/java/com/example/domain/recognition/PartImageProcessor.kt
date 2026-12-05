package com.example.domain.recognition

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

interface NetworkConnectivityChecker {
    fun isConnected(): Boolean
}

class AndroidNetworkConnectivityChecker(
    private val context: Context
) : NetworkConnectivityChecker {
    override fun isConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

object PartImageProcessor {
    private const val TEMP_DIR_NAME = "part_photos"
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 84
    private const val MAX_IMAGE_BYTES = 3_500_000 // keeps even multi-image payloads well under 20MB limit

    /**
     * Creates a transient camera capture URI inside cacheDir/part_photos/.
     * Files stay strictly temporary inside app cache and are cleared when discarded or closed.
     */
    fun createTempCameraUri(context: Context): Pair<Uri, String> {
        val dir = File(context.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file.absolutePath
    }

    /**
     * Decodes, downsamples, EXIF-rotates, and compresses a user-selected image URI
     * without retaining permanent copies on storage.
     */
    suspend fun processImageUri(
        context: Context,
        uri: Uri,
        sourceType: PhotoSourceType,
        tempFilePath: String? = null
    ): Result<SelectedPartPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: throw IllegalArgumentException("Fotoğraf okunamadı. Lütfen geçerli bir görsel seçin.")

            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                throw IllegalArgumentException("Seçilen dosya geçerli bir görüntü içermiyor.")
            }

            val sampleSize = calculateInSampleSize(
                width = boundsOpts.outWidth,
                height = boundsOpts.outHeight,
                maxSide = MAX_DIMENSION_PX
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("Fotoğraf çözümlenemedi.")

            val rotated = applyExifOrientation(context, uri, decoded)
            val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)
            if (scaled !== rotated && !rotated.isRecycled) {
                rotated.recycle()
            }

            val compressedBytes = compressBitmapToJpegBytes(scaled)
            val finalBitmap = BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)
                ?: scaled

            SelectedPartPhoto(
                id = UUID.randomUUID().toString(),
                uri = uri,
                bitmap = finalBitmap,
                compressedBytesCount = compressedBytes.size,
                sourceType = sourceType,
                tempFilePath = tempFilePath
            )
        }
    }

    fun compressBitmapToJpegBytes(bitmap: Bitmap): ByteArray {
        var quality = JPEG_QUALITY
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > MAX_IMAGE_BYTES && quality > 45) {
            baos.reset()
            quality -= 10
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        return baos.toByteArray()
    }

    fun deleteTemporaryPhoto(photo: SelectedPartPhoto) {
        val path = photo.tempFilePath ?: return
        runCatching { File(path).delete() }
    }

    fun clearTemporaryPartPhotos(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, TEMP_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    internal fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while (largest / inSampleSize > maxSide * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    internal fun scaleDownIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = max(w, h)
        if (largest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / largest.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) {
                bitmap
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (rotated !== bitmap) bitmap.recycle()
                rotated
            }
        } catch (_: Throwable) {
            bitmap
        }
    }
}
