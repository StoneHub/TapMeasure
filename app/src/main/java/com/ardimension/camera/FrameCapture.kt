package com.ardimension.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.util.Size
import com.ardimension.util.AppLogger
import com.ardimension.util.BitmapUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Handles camera frame capture for AR scene analysis.
 * Captures frames at a controlled rate to avoid overwhelming the Gemini API.
 *
 * @property context Android application context
 */
class FrameCapture(private val context: Context) {

    companion object {
        private const val TAG = "FrameCapture"
        private const val TARGET_FPS = 2 // Capture 2 frames per second
        private const val FRAME_DELAY_MS = 1000L / TARGET_FPS
        private const val IMAGE_WIDTH = 1280
        private const val IMAGE_HEIGHT = 720
        private const val MAX_IMAGES = 2
    }

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var captureCallback: ((Bitmap) -> Unit)? = null
    private var isCapturing = false

    /**
     * Starts continuous frame capture at the target frame rate.
     *
     * @param onFrameReady Callback invoked with each captured frame
     */
    suspend fun startCapture(onFrameReady: (Bitmap) -> Unit) {
        if (isCapturing) {
            AppLogger.debug(TAG, "Capture already in progress")
            return
        }

        try {
            AppLogger.debug(TAG, "Starting frame capture")
            captureCallback = onFrameReady
            isCapturing = true

            // Open camera
            openCamera()

            // Create capture session
            createCaptureSession()

            // Start repeating capture with controlled frame rate
            startRepeatingCapture()

            AppLogger.debug(TAG, "Frame capture started successfully")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to start capture", e)
            isCapturing = false
            throw e
        }
    }

    /**
     * Stops frame capture and releases camera resources.
     */
    suspend fun stopCapture() {
        AppLogger.debug(TAG, "Stopping frame capture")
        isCapturing = false
        captureCallback = null

        try {
            captureSession?.close()
            captureSession = null

            cameraDevice?.close()
            cameraDevice = null

            imageReader?.close()
            imageReader = null

            AppLogger.debug(TAG, "Frame capture stopped")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error stopping capture", e)
        }
    }

    /**
     * Captures a single snapshot from the camera.
     *
     * @return Bitmap of the current camera frame
     * @throws IllegalStateException if camera is not initialized
     */
    suspend fun captureSnapshot(): Bitmap {
        if (!isCapturing || cameraDevice == null) {
            throw IllegalStateException("Camera is not initialized. Call startCapture() first.")
        }

        return suspendCancellableCoroutine { continuation ->
            try {
                val reader = imageReader ?: throw IllegalStateException("ImageReader not initialized")

                reader.setOnImageAvailableListener({ readerCallback ->
                    try {
                        val image = readerCallback.acquireLatestImage()
                        if (image != null) {
                            val bitmap = BitmapUtils.imageToBitmap(image)
                            image.close()

                            if (continuation.isActive) {
                                continuation.resume(bitmap)
                            }
                        }
                    } catch (e: Exception) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(e)
                        }
                    }
                }, null)

            } catch (e: Exception) {
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    /**
     * Opens the back-facing camera device.
     */
    private suspend fun openCamera() = suspendCancellableCoroutine { continuation ->
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = getCameraId(cameraManager)

            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    AppLogger.debug(TAG, "Camera opened: $cameraId")
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    AppLogger.debug(TAG, "Camera disconnected")
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    AppLogger.error(TAG, "Camera error: $error")
                    camera.close()
                    cameraDevice = null
                    if (continuation.isActive) {
                        continuation.resumeWithException(Exception("Camera error: $error"))
                    }
                }
            }, null)

        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to open camera", e)
            if (continuation.isActive) {
                continuation.resumeWithException(e)
            }
        }
    }

    /**
     * Creates a capture session for the camera.
     */
    private suspend fun createCaptureSession() = suspendCancellableCoroutine { continuation ->
        try {
            val camera = cameraDevice ?: throw IllegalStateException("Camera device is null")

            // Create ImageReader for capturing frames
            imageReader = ImageReader.newInstance(
                IMAGE_WIDTH,
                IMAGE_HEIGHT,
                ImageFormat.JPEG,
                MAX_IMAGES
            )

            val surface = imageReader!!.surface

            camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        AppLogger.debug(TAG, "Capture session configured")
                        if (continuation.isActive) {
                            continuation.resume(Unit)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        AppLogger.error(TAG, "Capture session configuration failed")
                        if (continuation.isActive) {
                            continuation.resumeWithException(Exception("Session configuration failed"))
                        }
                    }
                },
                null
            )

        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to create capture session", e)
            if (continuation.isActive) {
                continuation.resumeWithException(e)
            }
        }
    }

    /**
     * Starts repeating frame capture with frame rate control.
     */
    private fun startRepeatingCapture() {
        try {
            val camera = cameraDevice ?: return
            val session = captureSession ?: return
            val reader = imageReader ?: return

            // Create capture request
            val captureRequestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            captureRequestBuilder.addTarget(reader.surface)

            // Set up image listener with frame rate control
            var lastCaptureTime = 0L

            reader.setOnImageAvailableListener({ imageReader ->
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastCaptureTime >= FRAME_DELAY_MS) {
                    try {
                        val image = imageReader.acquireLatestImage()
                        if (image != null) {
                            val bitmap = BitmapUtils.imageToBitmap(image)
                            image.close()

                            captureCallback?.invoke(bitmap)
                            lastCaptureTime = currentTime
                        }
                    } catch (e: Exception) {
                        AppLogger.error(TAG, "Error processing image", e)
                    }
                }
            }, null)

            // Start repeating request
            session.setRepeatingRequest(captureRequestBuilder.build(), null, null)

        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to start repeating capture", e)
        }
    }

    /**
     * Gets the back-facing camera ID.
     *
     * @param cameraManager The camera manager instance
     * @return Camera ID string
     * @throws IllegalStateException if no back-facing camera is found
     */
    private fun getCameraId(cameraManager: CameraManager): String {
        for (cameraId in cameraManager.cameraIdList) {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                return cameraId
            }
        }
        throw IllegalStateException("No back-facing camera found")
    }
}
