package com.ardimension.ar

import android.content.Context
import com.ardimension.util.AppLogger
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException

/**
 * Manages ARCore session lifecycle and provides access to AR features.
 * Handles device compatibility checking, session creation, and plane tracking.
 *
 * @property context Android application context
 */
class ARCoreManager(private val context: Context) {

    companion object {
        private const val TAG = "ARCoreManager"
    }

    private var session: Session? = null
    private var isSessionInitialized = false
    private var lastFrame: com.google.ar.core.Frame? = null

    /**
     * Checks if the device supports ARCore and initializes the session.
     *
     * @return true if session was initialized successfully, false otherwise
     */
    fun initializeSession(): Boolean {
        if (isSessionInitialized) {
            AppLogger.debug(TAG, "ARCore session already initialized")
            return true
        }

        return try {
            // Check ARCore availability
            when (ArCoreApk.getInstance().checkAvailability(context)) {
                ArCoreApk.Availability.SUPPORTED_INSTALLED -> {
                    AppLogger.debug(TAG, "ARCore is supported and installed")
                }
                ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
                ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> {
                    AppLogger.error(TAG, "ARCore needs to be installed or updated")
                    return false
                }
                ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> {
                    AppLogger.error(TAG, "Device does not support ARCore")
                    return false
                }
                else -> {
                    AppLogger.debug(TAG, "ARCore availability unknown, attempting to create session")
                }
            }

            // Create ARCore session
            session = Session(context).apply {
                // Configure session for plane detection
                val config = Config(this).apply {
                    // Enable plane detection for all types (horizontal and vertical)
                    planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL

                    // Enable depth mode if supported (for better measurements)
                    if (isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                        depthMode = Config.DepthMode.AUTOMATIC
                    }

                    // Set light estimation mode for better understanding of the scene
                    lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY

                    // Enable instant placement for faster user interaction
                    instantPlacementMode = Config.InstantPlacementMode.DISABLED

                    // Update mode: let ARCore update when new data is available
                    updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                }

                configure(config)
            }

            isSessionInitialized = true
            AppLogger.debug(TAG, "ARCore session initialized successfully")
            true

        } catch (e: UnavailableArcoreNotInstalledException) {
            AppLogger.error(TAG, "ARCore not installed", e)
            false
        } catch (e: UnavailableApkTooOldException) {
            AppLogger.error(TAG, "ARCore APK too old", e)
            false
        } catch (e: UnavailableSdkTooOldException) {
            AppLogger.error(TAG, "SDK too old for ARCore", e)
            false
        } catch (e: UnavailableDeviceNotCompatibleException) {
            AppLogger.error(TAG, "Device not compatible with ARCore", e)
            false
        } catch (e: UnavailableUserDeclinedInstallationException) {
            AppLogger.error(TAG, "User declined ARCore installation", e)
            false
        } catch (e: Exception) {
            AppLogger.error(TAG, "Unexpected error initializing ARCore", e)
            false
        }
    }

    /**
     * Resumes the ARCore session.
     * Should be called in Activity/Fragment onResume().
     *
     * @return true if resumed successfully, false otherwise
     */
    fun resume(): Boolean {
        return try {
            session?.resume()
            AppLogger.debug(TAG, "ARCore session resumed")
            true
        } catch (e: CameraNotAvailableException) {
            AppLogger.error(TAG, "Camera not available for ARCore", e)
            false
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error resuming ARCore session", e)
            false
        }
    }

    /**
     * Pauses the ARCore session.
     * Should be called in Activity/Fragment onPause().
     */
    fun pause() {
        try {
            session?.pause()
            AppLogger.debug(TAG, "ARCore session paused")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error pausing ARCore session", e)
        }
    }

    /**
     * Closes the ARCore session and releases resources.
     * Should be called when the AR functionality is no longer needed.
     */
    fun close() {
        try {
            session?.close()
            session = null
            isSessionInitialized = false
            AppLogger.debug(TAG, "ARCore session closed")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error closing ARCore session", e)
        }
    }

    /**
     * Gets all currently detected planes that are actively tracking.
     *
     * @return List of detected Plane objects
     */
    fun getDetectedPlanes(): List<Plane> {
        val currentSession = session ?: return emptyList()

        return try {
            currentSession.getAllTrackables(Plane::class.java)
                .filter { it.trackingState == TrackingState.TRACKING }
                .toList()
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error getting detected planes", e)
            emptyList()
        }
    }

    /**
     * Gets the current ARCore session.
     *
     * @return Current Session instance, or null if not initialized
     */
    fun getSession(): Session? = session

    /**
     * Checks if the ARCore session is initialized and ready.
     *
     * @return true if session is initialized, false otherwise
     */
    fun isSessionReady(): Boolean = isSessionInitialized && session != null

    /**
     * Gets the tracking state of the current AR session.
     *
     * @return TrackingState enum value, or null if session is not initialized
     */
    fun getTrackingState(): TrackingState? {
        return try {
            // Tracking state lives on the camera of the most recent frame from update().
            lastFrame?.camera?.trackingState
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error getting tracking state", e)
            null
        }
    }

    /**
     * Checks if the AR session is actively tracking the environment.
     *
     * @return true if tracking, false otherwise
     */
    fun isTracking(): Boolean {
        return getTrackingState() == TrackingState.TRACKING
    }

    /**
     * Updates the ARCore session and returns the current frame.
     * Should be called in the render loop.
     *
     * @return Updated Frame, or null if session is not initialized or update fails
     */
    fun update(): com.google.ar.core.Frame? {
        return try {
            session?.update().also { lastFrame = it }
        } catch (e: CameraNotAvailableException) {
            AppLogger.error(TAG, "Camera not available during update", e)
            null
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error updating ARCore session", e)
            null
        }
    }
}
