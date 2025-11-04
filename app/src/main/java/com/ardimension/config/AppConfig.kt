package com.ardimension.config

import com.ardimension.BuildConfig
import com.ardimension.util.AppLogger

/**
 * Central configuration object for the AR Dimension app.
 * Provides access to API keys, build configuration, and app settings.
 */
object AppConfig {

    private const val TAG = "AppConfig"

    /**
     * Gets the Gemini API key from BuildConfig.
     * The key should be stored in local.properties file.
     *
     * @return The Gemini API key, or empty string if not configured
     */
    fun getApiKey(): String {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get API key from BuildConfig", e)
            ""
        }

        if (apiKey.isEmpty() || apiKey == "\"\"") {
            AppLogger.warn(TAG, "API key is not configured. Please set GEMINI_API_KEY in local.properties")
        }

        return apiKey
    }

    /**
     * Checks if the API key is properly configured.
     *
     * @return true if API key is available and valid, false otherwise
     */
    fun isApiKeyConfigured(): Boolean {
        val apiKey = getApiKey()
        return apiKey.isNotEmpty() && apiKey != "\"\""
    }

    /**
     * Gets the application version name.
     *
     * @return Version name string (e.g., "1.0")
     */
    fun getVersionName(): String {
        return try {
            BuildConfig.VERSION_NAME
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get version name", e)
            "unknown"
        }
    }

    /**
     * Gets the application version code.
     *
     * @return Version code integer
     */
    fun getVersionCode(): Int {
        return try {
            BuildConfig.VERSION_CODE
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get version code", e)
            0
        }
    }

    /**
     * Checks if the app is running in debug mode.
     *
     * @return true if debug build, false if release build
     */
    fun isDebugBuild(): Boolean {
        return try {
            BuildConfig.DEBUG
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Gets the application ID.
     *
     * @return Application ID string (e.g., "com.ardimension")
     */
    fun getApplicationId(): String {
        return try {
            BuildConfig.APPLICATION_ID
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get application ID", e)
            "com.ardimension"
        }
    }

    /**
     * Gets the build type (debug or release).
     *
     * @return Build type string
     */
    fun getBuildType(): String {
        return try {
            BuildConfig.BUILD_TYPE
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to get build type", e)
            "unknown"
        }
    }

    /**
     * Validates the app configuration and logs any issues.
     * Should be called during app initialization.
     *
     * @return true if configuration is valid, false if there are issues
     */
    fun validateConfiguration(): Boolean {
        var isValid = true

        // Check API key
        if (!isApiKeyConfigured()) {
            AppLogger.error(TAG, "Configuration Error: Gemini API key is not set")
            isValid = false
        }

        // Log configuration info in debug builds
        if (isDebugBuild()) {
            AppLogger.debug(TAG, "Configuration validated:")
            AppLogger.debug(TAG, "  - Version: ${getVersionName()} (${getVersionCode()})")
            AppLogger.debug(TAG, "  - Build Type: ${getBuildType()}")
            AppLogger.debug(TAG, "  - Application ID: ${getApplicationId()}")
            AppLogger.debug(TAG, "  - API Key Configured: ${isApiKeyConfigured()}")
        }

        return isValid
    }

    /**
     * Configuration settings that can be toggled.
     */
    object Features {
        /**
         * Enable experimental features (only in debug builds).
         */
        val ENABLE_EXPERIMENTAL_FEATURES: Boolean
            get() = isDebugBuild()

        /**
         * Enable detailed logging.
         */
        val ENABLE_DETAILED_LOGGING: Boolean
            get() = isDebugBuild()

        /**
         * Enable performance monitoring.
         */
        const val ENABLE_PERFORMANCE_MONITORING = true

        /**
         * Enable crash reporting (should be true in production).
         */
        val ENABLE_CRASH_REPORTING: Boolean
            get() = !isDebugBuild()

        /**
         * Enable analytics (should be true in production).
         */
        val ENABLE_ANALYTICS: Boolean
            get() = !isDebugBuild()
    }

    /**
     * Network configuration settings.
     */
    object Network {
        /**
         * Connection timeout in milliseconds.
         */
        const val CONNECT_TIMEOUT_MS = 5000L

        /**
         * Read timeout in milliseconds.
         */
        const val READ_TIMEOUT_MS = 5000L

        /**
         * Write timeout in milliseconds.
         */
        const val WRITE_TIMEOUT_MS = 5000L

        /**
         * Maximum number of retry attempts.
         */
        const val MAX_RETRIES = 2

        /**
         * Enable request logging in debug builds.
         */
        val ENABLE_REQUEST_LOGGING: Boolean
            get() = isDebugBuild()
    }

    /**
     * AR configuration settings.
     */
    object AR {
        /**
         * Minimum confidence for accepting AR measurements.
         */
        const val MIN_TRACKING_CONFIDENCE = 0.6f

        /**
         * Enable plane visualization (useful for debugging).
         */
        val ENABLE_PLANE_VISUALIZATION: Boolean
            get() = isDebugBuild()

        /**
         * Enable anchor visualization.
         */
        const val ENABLE_ANCHOR_VISUALIZATION = true

        /**
         * Maximum number of anchors to maintain.
         */
        const val MAX_ANCHORS = 50
    }
}
