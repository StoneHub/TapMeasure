package com.ardimension.gemini

import com.ardimension.data.model.DetectedObject
import com.ardimension.data.model.RoomDimensions

/**
 * Sealed class representing all possible responses from the Gemini Vision API.
 * This provides type-safe handling of API responses.
 */
sealed class GeminiResponse {

    /**
     * Response containing complete scene analysis including room dimensions and detected objects.
     *
     * @property sceneType The type of scene detected (e.g., "indoor_room", "outdoor", "object_focus")
     * @property room Detected room dimensions if available
     * @property objectsVisible List of objects detected in the scene
     * @property analysisNotes Additional notes or context from the AI analysis
     */
    data class SceneAnalysis(
        val sceneType: String,
        val room: RoomDimensions? = null,
        val objectsVisible: List<DetectedObject> = emptyList(),
        val analysisNotes: String = ""
    ) : GeminiResponse() {
        /**
         * Checks if the scene analysis includes valid room dimensions.
         * @return true if room dimensions are present and reliable
         */
        fun hasReliableRoomData(): Boolean {
            return room != null && room.isReliable()
        }

        /**
         * Gets the count of detected objects.
         * @return Number of objects detected in the scene
         */
        fun getObjectCount(): Int = objectsVisible.size

        /**
         * Checks if this is an indoor room scene.
         * @return true if scene type indicates indoor room
         */
        fun isIndoorRoom(): Boolean {
            return sceneType.contains("indoor", ignoreCase = true) ||
                   sceneType.contains("room", ignoreCase = true)
        }
    }

    /**
     * Response containing detailed analysis of a specific object.
     *
     * @property objectName Name or description of the detected object
     * @property estimatedLength Estimated length/primary dimension in meters
     * @property estimatedWidth Estimated width/secondary dimension in meters (nullable)
     * @property estimatedHeight Estimated height/tertiary dimension in meters (nullable)
     * @property confidence Confidence score (0.0 to 1.0) of the object analysis
     * @throws IllegalArgumentException if confidence is out of range or estimatedLength is invalid
     */
    data class ObjectAnalysis(
        val objectName: String,
        val estimatedLength: Float,
        val estimatedWidth: Float? = null,
        val estimatedHeight: Float? = null,
        val confidence: Float
    ) : GeminiResponse() {
        init {
            require(confidence in 0f..1f) {
                "Confidence must be between 0.0 and 1.0. Got: $confidence"
            }
            require(estimatedLength > 0) {
                "Estimated length must be positive. Got: $estimatedLength"
            }
            require(objectName.isNotBlank()) {
                "Object name cannot be blank"
            }
        }

        /**
         * Converts this object analysis to a DetectedObject model.
         * @param location The location description for the detected object
         * @return DetectedObject instance
         */
        fun toDetectedObject(location: String = "center"): DetectedObject {
            return DetectedObject(
                name = objectName,
                approximateLocation = location,
                estimatedLength = estimatedLength,
                estimatedWidth = estimatedWidth,
                estimatedHeight = estimatedHeight,
                confidence = confidence
            )
        }

        /**
         * Checks if this object has complete 3D dimensions.
         * @return true if all three dimensions are available
         */
        fun hasCompleteDimensions(): Boolean {
            return estimatedWidth != null && estimatedHeight != null
        }

        /**
         * Gets the volume of the object if all dimensions are available.
         * @return Volume in cubic meters, or null if dimensions are incomplete
         */
        fun getVolume(): Float? {
            return if (hasCompleteDimensions()) {
                estimatedLength * estimatedWidth!! * estimatedHeight!!
            } else null
        }
    }

    /**
     * Response indicating an error occurred during API communication or processing.
     *
     * @property message Human-readable error message
     * @property code Error code for programmatic handling
     */
    data class Error(
        val message: String,
        val code: Int
    ) : GeminiResponse() {
        /**
         * Checks if the error is due to network/connectivity issues.
         * @return true if error code indicates network problem
         */
        fun isNetworkError(): Boolean {
            return code in listOf(-1, 408, 503, 504)
        }

        /**
         * Checks if the error is due to invalid request/parsing.
         * @return true if error code indicates client error
         */
        fun isClientError(): Boolean {
            return code in 400..499
        }

        /**
         * Checks if the error is due to server issues.
         * @return true if error code indicates server error
         */
        fun isServerError(): Boolean {
            return code in 500..599
        }

        companion object {
            const val ERROR_NETWORK = -1
            const val ERROR_TIMEOUT = -2
            const val ERROR_PARSE = 400
            const val ERROR_AUTH = 401
            const val ERROR_RATE_LIMIT = 429
            const val ERROR_SERVER = 500

            /**
             * Creates a network error response.
             */
            fun networkError(message: String = "Network connection failed"): Error {
                return Error(message, ERROR_NETWORK)
            }

            /**
             * Creates a timeout error response.
             */
            fun timeoutError(message: String = "Request timed out"): Error {
                return Error(message, ERROR_TIMEOUT)
            }

            /**
             * Creates a parse error response.
             */
            fun parseError(message: String = "Failed to parse response"): Error {
                return Error(message, ERROR_PARSE)
            }
        }
    }
}
