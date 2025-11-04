package com.ardimension.util

/**
 * Application-wide constants for the AR Dimension app.
 * Centralizes configuration values used across multiple components.
 */
object Constants {

    // API Configuration
    /**
     * Timeout for API requests in seconds.
     */
    const val API_TIMEOUT_SECONDS = 5

    /**
     * Maximum number of retry attempts for failed API requests.
     */
    const val MAX_API_RETRIES = 2

    /**
     * Base delay for exponential backoff in milliseconds.
     */
    const val RETRY_BASE_DELAY_MS = 1000L

    // Camera Configuration
    /**
     * Target frame rate for camera capture (frames per second).
     * Lower rate reduces API calls and improves performance.
     */
    const val FRAME_RATE_FPS = 2

    /**
     * Camera image width in pixels.
     */
    const val CAMERA_IMAGE_WIDTH = 1280

    /**
     * Camera image height in pixels.
     */
    const val CAMERA_IMAGE_HEIGHT = 720

    /**
     * JPEG compression quality (0-100).
     * Higher values = better quality but larger file size.
     */
    const val JPEG_QUALITY = 85

    // Confidence Thresholds
    /**
     * Minimum confidence threshold for accepting measurements.
     * Values below this are considered unreliable.
     */
    const val MIN_CONFIDENCE = 0.5f

    /**
     * Confidence threshold for "reliable" measurements.
     * Values above this are considered highly trustworthy.
     */
    const val RELIABLE_CONFIDENCE = 0.65f

    /**
     * Confidence threshold for "high quality" measurements.
     */
    const val HIGH_CONFIDENCE = 0.8f

    // Dimension Constraints
    /**
     * Minimum valid room dimension in meters.
     * Dimensions below this are likely errors.
     */
    const val ROOM_DIMENSION_MIN = 2.0f

    /**
     * Maximum valid room dimension in meters.
     * Dimensions above this are likely errors.
     */
    const val ROOM_DIMENSION_MAX = 20.0f

    /**
     * Minimum valid object dimension in meters.
     */
    const val OBJECT_DIMENSION_MIN = 0.01f

    /**
     * Maximum valid object dimension in meters.
     */
    const val OBJECT_DIMENSION_MAX = 10.0f

    // ARCore Configuration
    /**
     * Minimum plane area in square meters to be considered valid.
     */
    const val MIN_PLANE_AREA = 0.1f

    /**
     * Maximum distance for plane detection in meters.
     */
    const val MAX_PLANE_DETECTION_DISTANCE = 10.0f

    /**
     * Minimum number of detected planes to attempt room measurement.
     */
    const val MIN_PLANES_FOR_ROOM_MEASUREMENT = 2

    // Measurement Constants
    /**
     * Standard door height in meters (used as reference scale).
     */
    const val STANDARD_DOOR_HEIGHT = 2.0f

    /**
     * Standard door width in meters.
     */
    const val STANDARD_DOOR_WIDTH = 0.8f

    /**
     * Average ceiling height for residential spaces in meters.
     */
    const val AVERAGE_CEILING_HEIGHT_RESIDENTIAL = 2.4f

    /**
     * Average ceiling height for commercial spaces in meters.
     */
    const val AVERAGE_CEILING_HEIGHT_COMMERCIAL = 3.0f

    // UI Configuration
    /**
     * Debounce delay for user interactions in milliseconds.
     */
    const val UI_DEBOUNCE_DELAY_MS = 300L

    /**
     * Toast message duration in milliseconds.
     */
    const val TOAST_DURATION_MS = 2000L

    /**
     * Animation duration for UI transitions in milliseconds.
     */
    const val ANIMATION_DURATION_MS = 300L

    // Database Configuration
    /**
     * Maximum number of measurements to keep in the database.
     * Older measurements may be deleted to maintain performance.
     */
    const val MAX_STORED_MEASUREMENTS = 1000

    /**
     * Number of days after which old measurements can be auto-deleted.
     */
    const val MEASUREMENT_RETENTION_DAYS = 90

    // Scene Types
    /**
     * Scene type constant for indoor rooms.
     */
    const val SCENE_TYPE_INDOOR_ROOM = "indoor_room"

    /**
     * Scene type constant for outdoor spaces.
     */
    const val SCENE_TYPE_OUTDOOR = "outdoor"

    /**
     * Scene type constant for focused object measurement.
     */
    const val SCENE_TYPE_OBJECT_FOCUS = "object_focus"

    /**
     * Scene type constant for unclear/unknown scenes.
     */
    const val SCENE_TYPE_UNCLEAR = "unclear"

    // Error Codes
    /**
     * Error code for network connectivity issues.
     */
    const val ERROR_CODE_NETWORK = -1

    /**
     * Error code for timeout errors.
     */
    const val ERROR_CODE_TIMEOUT = -2

    /**
     * Error code for camera errors.
     */
    const val ERROR_CODE_CAMERA = -3

    /**
     * Error code for ARCore errors.
     */
    const val ERROR_CODE_ARCORE = -4

    /**
     * Error code for permission denied.
     */
    const val ERROR_CODE_PERMISSION_DENIED = -5

    // Shared Preferences Keys
    /**
     * SharedPreferences key for storing user settings.
     */
    const val PREFS_NAME = "ar_dimension_prefs"

    /**
     * Key for first launch flag.
     */
    const val PREF_KEY_FIRST_LAUNCH = "first_launch"

    /**
     * Key for last calibration timestamp.
     */
    const val PREF_KEY_LAST_CALIBRATION = "last_calibration"

    /**
     * Key for user's preferred unit system (metric/imperial).
     */
    const val PREF_KEY_UNIT_SYSTEM = "unit_system"

    // Unit Conversion
    /**
     * Meters to feet conversion factor.
     */
    const val METERS_TO_FEET = 3.28084f

    /**
     * Meters to inches conversion factor.
     */
    const val METERS_TO_INCHES = 39.3701f

    /**
     * Square meters to square feet conversion factor.
     */
    const val SQM_TO_SQFT = 10.7639f

    // Format Strings
    /**
     * Format string for displaying dimensions in meters.
     */
    const val FORMAT_DIMENSION_METERS = "%.2f m"

    /**
     * Format string for displaying dimensions in feet.
     */
    const val FORMAT_DIMENSION_FEET = "%.2f ft"

    /**
     * Format string for displaying confidence as percentage.
     */
    const val FORMAT_CONFIDENCE = "%.0f%%"

    /**
     * Format string for displaying areas in square meters.
     */
    const val FORMAT_AREA = "%.2f m²"

    // Logging
    /**
     * Enable verbose logging for debugging.
     * Should be false in production.
     */
    const val ENABLE_VERBOSE_LOGGING = true

    /**
     * Enable performance logging.
     */
    const val ENABLE_PERFORMANCE_LOGGING = true
}
