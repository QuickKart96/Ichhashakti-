package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class EncodedImageResult(
    val mimeType: String,
    val base64Body: String,
    val dataUrl: String,
    val byteSize: Int
)

object ImageUtils {

    private const val MAX_DIMENSION_PX = 640
    private const val MAX_BASE64_CHARS = 240_000

    suspend fun compressUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = MAX_DIMENSION_PX
    ): Result<EncodedImageResult> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to open image"))
            compressBytesToBase64(rawBytes, maxDimension)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun compressBytesToBase64(
        rawBytes: ByteArray,
        maxDimension: Int = MAX_DIMENSION_PX
    ): Result<EncodedImageResult> {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            if (longest > maxDimension * 2) {
                while (longest / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return Result.failure(IllegalArgumentException("Unsupported image format"))

            val scaled = scaleBitmap(decoded, maxDimension)
            if (scaled !== decoded) decoded.recycle()

            val result = compressBitmapToBase64(scaled)
            scaled.recycle()
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun compressBitmapToBase64(bitmap: Bitmap): Result<EncodedImageResult> {
        return try {
            var quality = 80
            var outputBytes: ByteArray
            var base64: String
            do {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                outputBytes = baos.toByteArray()
                base64 = Base64.encodeToString(outputBytes, Base64.NO_WRAP)
                quality -= 12
            } while (base64.length > MAX_BASE64_CHARS && quality >= 28)

            if (base64.length > MAX_BASE64_CHARS) {
                return Result.failure(IllegalStateException("Image is too large even after compression"))
            }
            Result.success(
                EncodedImageResult(
                    mimeType = "image/jpeg",
                    base64Body = base64,
                    dataUrl = "data:image/jpeg;base64,$base64",
                    byteSize = outputBytes.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxDimension || longest <= 0) return source
        val scale = maxDimension.toFloat() / longest.toFloat()
        val newW = (w * scale).roundToInt().coerceAtLeast(1)
        val newH = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    fun decodeBase64OrDataUrl(input: String?): Bitmap? {
        if (input.isNullOrBlank()) return null
        return try {
            val pureBase64 = if (input.contains(",")) input.substringAfter(",") else input
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
