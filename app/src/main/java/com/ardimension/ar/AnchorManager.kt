package com.ardimension.ar

import com.ardimension.util.AppLogger
import com.google.ar.core.Anchor
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState

/**
 * Manages AR anchors for dimension measurements and object placement.
 * Anchors are used to pin virtual measurements to real-world locations.
 *
 * @property session The ARCore Session instance
 */
class AnchorManager(private val session: Session) {

    companion object {
        private const val TAG = "AnchorManager"
    }

    /**
     * Represents an anchor with dimension information.
     *
     * @property anchor The ARCore Anchor object
     * @property position Position in 3D space (x, y, z)
     * @property dimension Descriptive label for this measurement point
     * @property confidence Confidence score of the measurement (0.0 to 1.0)
     */
    data class DimensionAnchor(
        val anchor: Anchor,
        val position: Vector3,
        val dimension: String,
        val confidence: Float
    ) {
        /**
         * Checks if this anchor is currently being tracked by ARCore.
         *
         * @return true if anchor is tracking, false otherwise
         */
        fun isTracking(): Boolean {
            return anchor.trackingState == TrackingState.TRACKING
        }

        /**
         * Gets the current pose of the anchor.
         *
         * @return Current Pose, or null if not tracking
         */
        fun getPose(): Pose? {
            return if (isTracking()) anchor.pose else null
        }

        /**
         * Detaches this anchor from the session.
         */
        fun detach() {
            anchor.detach()
        }
    }

    /**
     * Simple 3D vector for position storage.
     */
    data class Vector3(val x: Float, val y: Float, val z: Float) {
        companion object {
            fun fromPose(pose: Pose): Vector3 {
                return Vector3(pose.tx(), pose.ty(), pose.tz())
            }
        }

        /**
         * Calculates distance to another position.
         *
         * @param other The other position
         * @return Distance in meters
         */
        fun distanceTo(other: Vector3): Float {
            val dx = x - other.x
            val dy = y - other.y
            val dz = z - other.z
            return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        }

        /**
         * Returns a formatted string representation of the position.
         */
        fun toFormattedString(): String {
            return String.format("(%.2f, %.2f, %.2f)", x, y, z)
        }
    }

    // Active anchors being tracked
    private val anchors = mutableListOf<DimensionAnchor>()

    /**
     * Creates a dimension anchor at a specific 3D position.
     *
     * @param position The 3D position where the anchor should be placed
     * @param dimension Descriptive label (e.g., "room_corner", "wall_height", "object_width")
     * @param confidence Confidence score of the measurement accuracy
     * @return Created DimensionAnchor, or null if creation failed
     */
    fun createDimensionAnchor(
        position: Vector3,
        dimension: String,
        confidence: Float = 0.8f
    ): DimensionAnchor? {
        return try {
            // Create a pose at the specified position
            val pose = Pose.makeTranslation(position.x, position.y, position.z)

            // Create anchor at the pose
            val anchor = session.createAnchor(pose)

            val dimensionAnchor = DimensionAnchor(
                anchor = anchor,
                position = position,
                dimension = dimension,
                confidence = confidence
            )

            anchors.add(dimensionAnchor)

            AppLogger.debug(TAG, "Created anchor: $dimension at ${position.toFormattedString()}")
            dimensionAnchor

        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to create anchor at $position", e)
            null
        }
    }

    /**
     * Creates a dimension anchor at a specific pose.
     *
     * @param pose The Pose where the anchor should be placed
     * @param dimension Descriptive label
     * @param confidence Confidence score
     * @return Created DimensionAnchor, or null if creation failed
     */
    fun createDimensionAnchorFromPose(
        pose: Pose,
        dimension: String,
        confidence: Float = 0.8f
    ): DimensionAnchor? {
        val position = Vector3.fromPose(pose)
        return try {
            val anchor = session.createAnchor(pose)

            val dimensionAnchor = DimensionAnchor(
                anchor = anchor,
                position = position,
                dimension = dimension,
                confidence = confidence
            )

            anchors.add(dimensionAnchor)

            AppLogger.debug(TAG, "Created anchor from pose: $dimension")
            dimensionAnchor

        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to create anchor from pose", e)
            null
        }
    }

    /**
     * Clears all anchors from the scene and detaches them from the session.
     */
    fun clearAllAnchors() {
        AppLogger.debug(TAG, "Clearing ${anchors.size} anchors")

        anchors.forEach { dimensionAnchor ->
            try {
                dimensionAnchor.detach()
            } catch (e: Exception) {
                AppLogger.error(TAG, "Error detaching anchor", e)
            }
        }

        anchors.clear()
    }

    /**
     * Removes a specific anchor.
     *
     * @param dimensionAnchor The anchor to remove
     */
    fun removeAnchor(dimensionAnchor: DimensionAnchor) {
        try {
            dimensionAnchor.detach()
            anchors.remove(dimensionAnchor)
            AppLogger.debug(TAG, "Removed anchor: ${dimensionAnchor.dimension}")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Error removing anchor", e)
        }
    }

    /**
     * Gets all currently active anchors.
     *
     * @return List of DimensionAnchor objects
     */
    fun getAllAnchors(): List<DimensionAnchor> = anchors.toList()

    /**
     * Gets all anchors that are currently being tracked.
     *
     * @return List of tracking DimensionAnchor objects
     */
    fun getTrackingAnchors(): List<DimensionAnchor> {
        return anchors.filter { it.isTracking() }
    }

    /**
     * Finds anchors by dimension label.
     *
     * @param dimension The dimension label to search for
     * @return List of matching DimensionAnchor objects
     */
    fun getAnchorsByDimension(dimension: String): List<DimensionAnchor> {
        return anchors.filter { it.dimension == dimension }
    }

    /**
     * Calculates the distance between two anchors.
     *
     * @param anchor1 First anchor
     * @param anchor2 Second anchor
     * @return Distance in meters, or null if either anchor is not tracking
     */
    fun calculateDistance(anchor1: DimensionAnchor, anchor2: DimensionAnchor): Float? {
        if (!anchor1.isTracking() || !anchor2.isTracking()) {
            return null
        }

        return anchor1.position.distanceTo(anchor2.position)
    }

    /**
     * Creates a pair of anchors to represent a measurement line.
     *
     * @param start Starting position
     * @param end Ending position
     * @param label Label for this measurement
     * @param confidence Confidence score
     * @return Pair of created anchors, or null if creation failed
     */
    fun createMeasurementLine(
        start: Vector3,
        end: Vector3,
        label: String,
        confidence: Float = 0.8f
    ): Pair<DimensionAnchor, DimensionAnchor>? {
        val startAnchor = createDimensionAnchor(start, "${label}_start", confidence)
        val endAnchor = createDimensionAnchor(end, "${label}_end", confidence)

        return if (startAnchor != null && endAnchor != null) {
            val distance = startAnchor.position.distanceTo(endAnchor.position)
            AppLogger.debug(TAG, "Created measurement line '$label': ${String.format("%.2f", distance)}m")
            Pair(startAnchor, endAnchor)
        } else {
            startAnchor?.detach()
            endAnchor?.detach()
            null
        }
    }

    /**
     * Updates tracking state of all anchors and removes any that have stopped tracking.
     *
     * @return Number of anchors removed
     */
    fun cleanupStoppedAnchors(): Int {
        val stoppedAnchors = anchors.filter {
            it.anchor.trackingState == TrackingState.STOPPED
        }

        stoppedAnchors.forEach { anchor ->
            removeAnchor(anchor)
        }

        if (stoppedAnchors.isNotEmpty()) {
            AppLogger.debug(TAG, "Cleaned up ${stoppedAnchors.size} stopped anchors")
        }

        return stoppedAnchors.size
    }

    /**
     * Gets the count of currently active anchors.
     *
     * @return Number of anchors
     */
    fun getAnchorCount(): Int = anchors.size

    /**
     * Checks if any anchors are currently being tracked.
     *
     * @return true if at least one anchor is tracking
     */
    fun hasTrackingAnchors(): Boolean {
        return anchors.any { it.isTracking() }
    }
}
