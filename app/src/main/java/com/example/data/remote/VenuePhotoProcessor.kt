package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.example.model.VenuePhotoLimits
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Processed image payload ready for Firebase Storage upload.
 * All EXIF/GPS metadata is stripped because bitmaps are re-encoded cleanly into WebP.
 */
data class ProcessedVenuePhoto(
    val fullBytes: ByteArray,
    val thumbnailBytes: ByteArray,
    val widthPx: Int,
    val heightPx: Int,
    val contentHashSha256: String,
    val mimeType: String = "image/webp"
)

sealed class PhotoValidationException(message: String) : Exception(message) {
    class UnsupportedFormat : PhotoValidationException("Only JPG, JPEG, PNG, WebP, or HEIC images are supported.")
    class FileTooLarge : PhotoValidationException("Image exceeds the 10 MB limit. Please choose a smaller photo.")
    class CorruptedImage : PhotoValidationException("Could not read this image. The file may be corrupted or empty.")
}

/**
 * Validates, EXIF-orients, downscales, strips EXIF/GPS metadata, and compresses
 * venue photos to WebP format (full + thumbnail) without requiring extra third-party libraries.
 */
class VenuePhotoProcessor(private val context: Context) {

    private val allowedMimeTypes = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/heic",
        "image/heif"
    )

    private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")

    fun processForUpload(uri: Uri): Result<ProcessedVenuePhoto> = runCatching {
        val resolver = context.contentResolver
        val reportedMime = resolver.getType(uri)?.lowercase()
        val pathExt = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()

        val formatOk = when {
            reportedMime != null && reportedMime in allowedMimeTypes -> true
            reportedMime == null && pathExt in allowedExtensions -> true
            reportedMime == "application/octet-stream" && pathExt in allowedExtensions -> true
            else -> false
        }
        if (!formatOk) {
            throw PhotoValidationException.UnsupportedFormat()
        }

        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > VenuePhotoLimits.MAX_FILE_SIZE_BYTES) {
                    throw PhotoValidationException.FileTooLarge()
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: throw PhotoValidationException.CorruptedImage()

        if (rawBytes.isEmpty()) {
            throw PhotoValidationException.CorruptedImage()
        }

        val contentHash = sha256Hex(rawBytes)

        // Read bounds first to avoid OOM on large camera shots
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw PhotoValidationException.CorruptedImage()
        }

        val maxRawDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxRawDim / sampleSize > VenuePhotoLimits.FULL_IMAGE_MAX_DIM_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw PhotoValidationException.CorruptedImage()

        val rotationDegrees = readExifRotationDegrees(rawBytes)
        val oriented = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } else {
            decoded
        }

        val fullBitmap = scaleDownIfNeeded(oriented, VenuePhotoLimits.FULL_IMAGE_MAX_DIM_PX)
        if (fullBitmap !== oriented) oriented.recycle()

        val thumbBitmap = scaleDownIfNeeded(fullBitmap, VenuePhotoLimits.THUMB_IMAGE_MAX_DIM_PX)

        val fullBytes = compressToWebp(fullBitmap, VenuePhotoLimits.FULL_WEBP_QUALITY)
        val thumbBytes = compressToWebp(thumbBitmap, VenuePhotoLimits.THUMB_WEBP_QUALITY)

        val finalW = fullBitmap.width
        val finalH = fullBitmap.height
        if (thumbBitmap !== fullBitmap) thumbBitmap.recycle()
        fullBitmap.recycle()

        ProcessedVenuePhoto(
            fullBytes = fullBytes,
            thumbnailBytes = thumbBytes,
            widthPx = finalW,
            heightPx = finalH,
            contentHashSha256 = contentHash
        )
    }

    private fun readExifRotationDegrees(bytes: ByteArray): Int {
        return try {
            val exif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                ExifInterface(ByteArrayInputStream(bytes))
            } else {
                return 0
            }
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    @Suppress("DEPRECATION")
    private fun compressToWebp(bitmap: Bitmap, quality: Int): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(format, quality, out)
            out.toByteArray()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
