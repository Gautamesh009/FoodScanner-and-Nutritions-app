package com.regionalfoodscanner.app.data.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/**
 * Target bitmap dimensions after aspect-ratio-preserving downscale.
 */
data class ScaledDimensions(
    val width: Int,
    val height: Int,
)

/**
 * Compresses camera photos locally before uploading to Gemini Flash (Step 1):
 * max width 1024px, ~80% JPEG quality, preserving EXIF orientation.
 */
object ImageCompressor {
    const val DEFAULT_MAX_WIDTH_PX = 1024
    const val DEFAULT_JPEG_QUALITY = 80

    /**
     * Pure calculation so dimension constraints can be unit-tested on the JVM.
     */
    fun calculateTargetDimensions(
        sourceWidth: Int,
        sourceHeight: Int,
        maxWidthPx: Int = DEFAULT_MAX_WIDTH_PX,
    ): ScaledDimensions {
        require(sourceWidth > 0 && sourceHeight > 0) { "Image dimensions must be positive." }
        require(maxWidthPx > 0) { "maxWidthPx must be positive." }

        if (sourceWidth <= maxWidthPx) {
            return ScaledDimensions(width = sourceWidth, height = sourceHeight)
        }
        val scale = maxWidthPx.toFloat() / sourceWidth.toFloat()
        val targetHeight = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
        return ScaledDimensions(width = maxWidthPx, height = targetHeight)
    }

    suspend fun compressFromUri(
        context: Context,
        imageUri: Uri,
        maxWidthPx: Int = DEFAULT_MAX_WIDTH_PX,
        jpegQuality: Int = DEFAULT_JPEG_QUALITY,
    ): ByteArray = withContext(Dispatchers.IO) {
        val rawBitmap = decodeSampledBitmap(context, imageUri, maxWidthPx)
            ?: error("Unable to decode image at $imageUri")
        val orientation = readExifOrientation(context, imageUri)
        val rotatedBitmap = applyOrientationIfNeeded(rawBitmap, orientation)
        try {
            compressBitmapToJpeg(rotatedBitmap, maxWidthPx, jpegQuality)
        } finally {
            if (rotatedBitmap !== rawBitmap) rotatedBitmap.recycle()
            rawBitmap.recycle()
        }
    }

    fun compressBitmapToJpeg(
        source: Bitmap,
        maxWidthPx: Int = DEFAULT_MAX_WIDTH_PX,
        jpegQuality: Int = DEFAULT_JPEG_QUALITY,
    ): ByteArray {
        val target = calculateTargetDimensions(source.width, source.height, maxWidthPx)
        val scaled = if (target.width == source.width && target.height == source.height) {
            source
        } else {
            Bitmap.createScaledBitmap(source, target.width, target.height, true)
        }

        return try {
            ByteArrayOutputStream().use { stream ->
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(1, 100), stream)
                stream.toByteArray()
            }
        } finally {
            if (scaled !== source) scaled.recycle()
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxWidthPx: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOptions)
        }
        val sampleSize = computeInSampleSize(boundsOptions.outWidth, maxWidthPx)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        }
    }

    fun computeInSampleSize(rawWidth: Int, targetWidth: Int): Int {
        if (rawWidth <= 0 || targetWidth <= 0) return 1
        var inSampleSize = 1
        while (rawWidth / (inSampleSize * 2) >= targetWidth) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyOrientationIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val rotationDegrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
