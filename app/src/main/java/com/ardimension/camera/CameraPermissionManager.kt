package com.ardimension.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.ardimension.util.AppLogger

/**
 * Manages camera and related permissions for the AR measurement app.
 * Handles permission checking and requesting for required permissions.
 */
class CameraPermissionManager {

    companion object {
        private const val TAG = "CameraPermissionManager"
        const val CAMERA_PERMISSION_REQUEST_CODE = 100

        // Required permissions for the app
        val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.INTERNET
        )
    }

    /**
     * Checks if the camera permission is granted.
     *
     * @param context Android context
     * @return true if camera permission is granted, false otherwise
     */
    fun checkCameraPermission(context: Context): Boolean {
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        AppLogger.debug(TAG, "Camera permission granted: $cameraGranted")
        return cameraGranted
    }

    /**
     * Checks if all required permissions are granted.
     *
     * @param context Android context
     * @return true if all required permissions are granted, false otherwise
     */
    fun checkAllPermissions(context: Context): Boolean {
        val allGranted = REQUIRED_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }

        AppLogger.debug(TAG, "All permissions granted: $allGranted")
        return allGranted
    }

    /**
     * Requests camera and internet permissions from the user.
     *
     * @param activity The activity requesting permissions
     */
    fun requestCameraPermission(activity: Activity) {
        AppLogger.debug(TAG, "Requesting camera permissions")

        ActivityCompat.requestPermissions(
            activity,
            REQUIRED_PERMISSIONS,
            CAMERA_PERMISSION_REQUEST_CODE
        )
    }

    /**
     * Checks if the permission request result grants all required permissions.
     *
     * @param requestCode The request code from onRequestPermissionsResult
     * @param permissions The permissions array from onRequestPermissionsResult
     * @param grantResults The grant results array from onRequestPermissionsResult
     * @return true if all required permissions were granted, false otherwise
     */
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode != CAMERA_PERMISSION_REQUEST_CODE) {
            return false
        }

        val allGranted = grantResults.isNotEmpty() &&
                grantResults.all { it == PackageManager.PERMISSION_GRANTED }

        AppLogger.debug(TAG, "Permission result - all granted: $allGranted")

        if (!allGranted) {
            val deniedPermissions = permissions.filterIndexed { index, _ ->
                grantResults.getOrNull(index) != PackageManager.PERMISSION_GRANTED
            }
            AppLogger.debug(TAG, "Denied permissions: ${deniedPermissions.joinToString()}")
        }

        return allGranted
    }

    /**
     * Checks if the user should be shown a rationale for requesting camera permission.
     *
     * @param activity The activity requesting permissions
     * @return true if rationale should be shown, false otherwise
     */
    fun shouldShowRationale(activity: Activity): Boolean {
        val shouldShow = ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.CAMERA
        )

        AppLogger.debug(TAG, "Should show rationale: $shouldShow")
        return shouldShow
    }

    /**
     * Gets the list of permissions that are not yet granted.
     *
     * @param context Android context
     * @return List of permission strings that are not granted
     */
    fun getMissingPermissions(context: Context): List<String> {
        val missing = REQUIRED_PERMISSIONS.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            AppLogger.debug(TAG, "Missing permissions: ${missing.joinToString()}")
        }

        return missing
    }

    /**
     * Provides a user-friendly explanation for each permission.
     *
     * @param permission The permission constant
     * @return Human-readable explanation string
     */
    fun getPermissionExplanation(permission: String): String {
        return when (permission) {
            Manifest.permission.CAMERA -> "Camera access is required to capture room images for AR measurement."
            Manifest.permission.INTERNET -> "Internet access is required to analyze images using AI."
            else -> "This permission is required for the app to function properly."
        }
    }
}
