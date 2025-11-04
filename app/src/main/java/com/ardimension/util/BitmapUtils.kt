package com.ardimension.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import java.io.ByteArrayOutputStream
import java.util.Base64

/**
 * Utility functions for bitmap operations including encoding, decoding, and transformations.
 */
object BitmapUtils {

    private const val TAG = "BitmapUtils"

    /**
     * Converts a Bitmap to Base64-encoded string for API transmission.
     *
     * @param bitmap The bitmap to encode
     * @param quality JPEG compression quality (0-100), default 85
     * @return Base64-encoded string, or empty string on failure
     */
    fun bitmapToBase64(bitmap: Bitmap, quality: Int = 85): String {
        return try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            val byteArray = stream.toByteArray()
            stream.close()

            Base64.getEncoder().encodeToString(byteArray)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to encode bitmap to Base64", e)
            ""
        }
    }

    /**
     * Converts a Base64-encoded string back to a Bitmap.
     *
     * @param base64String The Base64-encoded image string
     * @return Decoded Bitmap, or null on failure
     */
    fun base64ToBitmap(base64String: String): Bitmap? {
        return try {
            val decodedBytes = Base64.getDecoder().decode(base64String)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to decode Base64 to bitmap", e)
            null
        }
    }

    /**
     * Crops a bitmap to a specific region.
     *
     * @param bitmap The source bitmap
     * @param x X-coordinate of top-left corner
     * @param y Y-coordinate of top-left corner
     * @param width Width of the crop region
     * @param height Height of the crop region
     * @return Cropped bitmap, or null if parameters are invalid
     */
    fun cropBitmap(bitmap: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap? {
        return try {
            // Validate bounds
            if (x < 0 || y < 0 || width <= 0 || height <= 0) {
                AppLogger.error(TAG, "Invalid crop parameters: x=$x, y=$y, w=$width, h=$height")
                return null
            }

            if (x + width > bitmap.width || y + height > bitmap.height) {
                AppLogger.error(TAG, "Crop region exceeds bitmap bounds")
                return null
            }

            Bitmap.createBitmap(bitmap, x, y, width, height)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to crop bitmap", e)
            null
        }
    }

    /**
     * Resizes a bitmap to a target size while maintaining aspect ratio.
     *
     * @param bitmap The source bitmap
     * @param maxWidth Maximum width
     * @param maxHeight Maximum height
     * @return Resized bitmap
     */
    fun resizeBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        return try {
            val width = bitmap.width
            val height = bitmap.height

            val ratioBitmap = width.toFloat() / height.toFloat()
            val ratioMax = maxWidth.toFloat() / maxHeight.toFloat()

            var finalWidth = maxWidth
            var finalHeight = maxHeight

            if (ratioMax > ratioBitmap) {
                finalWidth = (maxHeight.toFloat() * ratioBitmap).toInt()
            } else {
                finalHeight = (maxWidth.toFloat() / ratioBitmap).toInt()
            }

            Bitmap.createScaledBitmap(bitmap, finalWidth, finalHeight, true)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to resize bitmap", e)
            bitmap
        }
    }

    /**
     * Rotates a bitmap by a specified angle.
     *
     * @param bitmap The source bitmap
     * @param degrees Rotation angle in degrees
     * @return Rotated bitmap
     */
    fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        return try {
            if (degrees == 0f) return bitmap

            val matrix = Matrix()
            matrix.postRotate(degrees)

            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to rotate bitmap", e)
            bitmap
        }
    }

    /**
     * Converts an Android Camera2 Image to a Bitmap.
     *
     * @param image The Image from Camera2 API
     * @return Converted Bitmap, or a blank bitmap on failure
     */
    fun imageToBitmap(image: Image): Bitmap {
        return try {
            when (image.format) {
                ImageFormat.JPEG -> {
                    val buffer = image.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                ImageFormat.YUV_420_888 -> {
                    yuvToBitmap(image)
                }
                else -> {
                    AppLogger.error(TAG, "Unsupported image format: ${image.format}")
                    createBlankBitmap(640, 480)
                }
            }
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to convert Image to Bitmap", e)
            createBlankBitmap(640, 480)
        }
    }

    /**
     * Converts YUV_420_888 image format to Bitmap.
     *
     * @param image The YUV image
     * @return Converted Bitmap
     */
    private fun yuvToBitmap(image: Image): Bitmap {
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 85, out)

        val imageBytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
    }

    /**
     * Creates a blank bitmap of specified dimensions.
     *
     * @param width Bitmap width
     * @param height Bitmap height
     * @return Blank (black) bitmap
     */
    fun createBlankBitmap(width: Int, height: Int): Bitmap {
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    /**
     * Compresses a bitmap to reduce memory usage.
     *
     * @param bitmap The source bitmap
     * @param quality JPEG quality (0-100)
     * @return Compressed bitmap
     */
    fun compressBitmap(bitmap: Bitmap, quality: Int = 75): Bitmap {
        return try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            val byteArray = stream.toByteArray()
            stream.close()

            BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to compress bitmap", e)
            bitmap
        }
    }

    /**
     * Gets the size of a bitmap in bytes.
     *
     * @param bitmap The bitmap to measure
     * @return Size in bytes
     */
    fun getBitmapSize(bitmap: Bitmap): Long {
        return (bitmap.byteCount).toLong()
    }

    /**
     * Checks if a bitmap is valid and not recycled.
     *
     * @param bitmap The bitmap to check
     * @return true if bitmap is valid, false otherwise
     */
    fun isBitmapValid(bitmap: Bitmap?): Boolean {
        return bitmap != null && !bitmap.isRecycled
    }
}
