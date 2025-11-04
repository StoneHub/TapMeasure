package com.ardimension.data.model

/**
 * Represents the dimensions of a room detected through AR and AI analysis.
 *
 * @property lengthMeters Length of the room in meters
 * @property widthMeters Width of the room in meters
 * @property heightMeters Height of the room in meters
 * @property confidence Confidence score (0.0 to 1.0) of the measurement accuracy
 * @throws IllegalArgumentException if dimensions are not positive or confidence is out of range
 */
data class RoomDimensions(
    val lengthMeters: Float,
    val widthMeters: Float,
    val heightMeters: Float,
    val confidence: Float = 0.5f
) {
    init {
        require(lengthMeters > 0 && widthMeters > 0 && heightMeters > 0) {
            "All room dimensions must be positive. Got: length=$lengthMeters, width=$widthMeters, height=$heightMeters"
        }
        require(confidence in 0f..1f) {
            "Confidence must be between 0.0 and 1.0. Got: $confidence"
        }
    }

    /**
     * Determines if the room measurement is reliable enough for accurate calculations.
     * @return true if confidence exceeds 65%
     */
    fun isReliable(): Boolean = confidence > 0.65f

    /**
     * Calculates the floor area of the room.
     * @return Area in square meters
     */
    fun getFloorArea(): Float = lengthMeters * widthMeters

    /**
     * Calculates the volume of the room.
     * @return Volume in cubic meters
     */
    fun getVolume(): Float = lengthMeters * widthMeters * heightMeters
}

/**
 * Represents a detected object in the scene with estimated dimensions.
 *
 * @property name Name/description of the detected object
 * @property approximateLocation Location description relative to the scene
 * @property estimatedLength Estimated length in meters (nullable)
 * @property estimatedWidth Estimated width in meters (nullable)
 * @property estimatedHeight Estimated height in meters (nullable)
 * @property confidence Confidence score (0.0 to 1.0) of the detection
 * @throws IllegalArgumentException if confidence is out of range
 */
data class DetectedObject(
    val name: String,
    val approximateLocation: String,
    val estimatedLength: Float? = null,
    val estimatedWidth: Float? = null,
    val estimatedHeight: Float? = null,
    val confidence: Float = 0.5f
) {
    init {
        require(confidence in 0f..1f) {
            "Confidence must be between 0.0 and 1.0. Got: $confidence"
        }
        require(name.isNotBlank()) {
            "Object name cannot be blank"
        }
    }

    /**
     * Checks if the object has at least one dimension estimated.
     * @return true if any dimension is available
     */
    fun hasDimensions(): Boolean {
        return estimatedLength != null || estimatedWidth != null || estimatedHeight != null
    }

    /**
     * Gets the primary (largest) dimension of the object.
     * @return The largest dimension in meters, or null if no dimensions available
     */
    fun getPrimaryDimension(): Float? {
        return listOfNotNull(estimatedLength, estimatedWidth, estimatedHeight).maxOrNull()
    }
}

/**
 * Represents a complete measurement snapshot including room and objects.
 *
 * @property id Unique identifier for this measurement
 * @property timestamp Unix timestamp in milliseconds when measurement was taken
 * @property sceneType Type of scene (e.g., "indoor_room", "outdoor", "object_focus")
 * @property room Detected room dimensions (nullable)
 * @property objectsMeasured List of detected objects with measurements
 * @property overallConfidence Overall confidence of the entire measurement
 * @throws IllegalArgumentException if confidence is out of range
 */
data class MeasurementSnapshot(
    val id: String,
    val timestamp: Long,
    val sceneType: String,
    val room: RoomDimensions?,
    val objectsMeasured: List<DetectedObject> = emptyList(),
    val overallConfidence: Float
) {
    init {
        require(overallConfidence in 0f..1f) {
            "Overall confidence must be between 0.0 and 1.0. Got: $overallConfidence"
        }
        require(id.isNotBlank()) {
            "Measurement ID cannot be blank"
        }
        require(timestamp > 0) {
            "Timestamp must be positive"
        }
    }

    /**
     * Determines if this measurement is reliable for practical use.
     * @return true if overall confidence exceeds 60%
     */
    fun isReliable(): Boolean = overallConfidence > 0.6f

    /**
     * Gets the total number of objects detected in this snapshot.
     * @return Count of detected objects
     */
    fun getObjectCount(): Int = objectsMeasured.size

    /**
     * Gets all objects that have dimension estimates.
     * @return List of objects with at least one dimension
     */
    fun getObjectsWithDimensions(): List<DetectedObject> {
        return objectsMeasured.filter { it.hasDimensions() }
    }
}
