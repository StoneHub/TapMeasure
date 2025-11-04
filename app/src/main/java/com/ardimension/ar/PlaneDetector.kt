package com.ardimension.ar

import com.ardimension.util.AppLogger
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Utility class for detecting and classifying AR planes.
 * Helps identify floor, wall, and ceiling planes for room dimension calculation.
 *
 * @property session The ARCore Session instance
 */
class PlaneDetector(private val session: Session) {

    companion object {
        private const val TAG = "PlaneDetector"

        // Threshold angles in degrees for plane classification
        private const val HORIZONTAL_THRESHOLD = 30f // Planes within 30° of horizontal are floor/ceiling
        private const val VERTICAL_THRESHOLD = 30f // Planes within 30° of vertical are walls

        // Minimum plane area to consider valid (in square meters)
        private const val MIN_PLANE_AREA = 0.1f
    }

    /**
     * Represents a 3D vector for calculations.
     */
    data class Vector3(val x: Float, val y: Float, val z: Float) {
        fun magnitude(): Float = sqrt(x * x + y * y + z * z)

        fun normalized(): Vector3 {
            val mag = magnitude()
            return if (mag > 0) Vector3(x / mag, y / mag, z / mag) else this
        }

        fun dot(other: Vector3): Float = x * other.x + y * other.y + z * other.z
    }

    /**
     * Detects the floor plane (largest horizontal plane below camera).
     *
     * @return The most likely floor Plane, or null if none found
     */
    fun detectFloorPlane(): Plane? {
        val horizontalPlanes = getHorizontalPlanes()

        // Filter for planes below camera (negative Y in AR coordinates)
        val floorCandidates = horizontalPlanes.filter { plane ->
            val centerY = plane.centerPose.ty()
            centerY < 0 // Below the starting position
        }

        // Return the largest floor plane
        return floorCandidates.maxByOrNull { it.extentX * it.extentZ }?.also {
            AppLogger.debug(TAG, "Floor plane detected: area=${it.extentX * it.extentZ}m²")
        }
    }

    /**
     * Detects vertical wall planes.
     *
     * @return List of Plane objects representing walls
     */
    fun detectWallPlanes(): List<Plane> {
        val verticalPlanes = getVerticalPlanes()

        AppLogger.debug(TAG, "Detected ${verticalPlanes.size} wall planes")
        return verticalPlanes.sortedByDescending { it.extentX * it.extentZ }
    }

    /**
     * Detects the ceiling plane (horizontal plane above camera).
     *
     * @return The most likely ceiling Plane, or null if none found
     */
    fun detectCeilingPlane(): Plane? {
        val horizontalPlanes = getHorizontalPlanes()

        // Filter for planes above camera (positive Y in AR coordinates)
        val ceilingCandidates = horizontalPlanes.filter { plane ->
            val centerY = plane.centerPose.ty()
            centerY > 1.5f // At least 1.5m above starting position
        }

        // Return the largest ceiling plane
        return ceilingCandidates.maxByOrNull { it.extentX * it.extentZ }?.also {
            AppLogger.debug(TAG, "Ceiling plane detected: area=${it.extentX * it.extentZ}m²")
        }
    }

    /**
     * Calculates intersection points where planes meet (e.g., wall corners).
     * This is useful for determining room dimensions.
     *
     * @return List of Vector3 representing intersection points
     */
    fun getPlaneIntersections(): List<Vector3> {
        val intersections = mutableListOf<Vector3>()

        val allPlanes = getAllValidPlanes()

        // Find intersections between floor and walls
        val floor = detectFloorPlane()
        val walls = detectWallPlanes()

        if (floor != null) {
            for (wall in walls) {
                val intersection = calculatePlaneIntersection(floor, wall)
                if (intersection != null) {
                    intersections.add(intersection)
                }
            }
        }

        AppLogger.debug(TAG, "Found ${intersections.size} plane intersections")
        return intersections
    }

    /**
     * Gets all horizontal planes (floor and ceiling candidates).
     *
     * @return List of horizontal Plane objects
     */
    private fun getHorizontalPlanes(): List<Plane> {
        return getAllValidPlanes().filter { plane ->
            plane.type == Plane.Type.HORIZONTAL_UPWARD_FACING ||
                    plane.type == Plane.Type.HORIZONTAL_DOWNWARD_FACING ||
                    isPlaneHorizontal(plane)
        }
    }

    /**
     * Gets all vertical planes (wall candidates).
     *
     * @return List of vertical Plane objects
     */
    private fun getVerticalPlanes(): List<Plane> {
        return getAllValidPlanes().filter { plane ->
            plane.type == Plane.Type.VERTICAL ||
                    isPlaneVertical(plane)
        }
    }

    /**
     * Gets all valid tracked planes with minimum area.
     *
     * @return List of valid Plane objects
     */
    private fun getAllValidPlanes(): List<Plane> {
        return session.getAllTrackables(Plane::class.java)
            .filter {
                it.trackingState == TrackingState.TRACKING &&
                        it.subsumedBy == null && // Not merged into another plane
                        (it.extentX * it.extentZ) >= MIN_PLANE_AREA
            }
    }

    /**
     * Checks if a plane is horizontal based on its normal vector.
     *
     * @param plane The Plane to check
     * @return true if the plane is horizontal within threshold
     */
    private fun isPlaneHorizontal(plane: Plane): Boolean {
        val normal = getPlaneNormal(plane)
        val upVector = Vector3(0f, 1f, 0f)

        // Calculate angle between normal and up vector
        val dotProduct = abs(normal.dot(upVector))
        val angle = Math.toDegrees(Math.acos(dotProduct.toDouble())).toFloat()

        return angle < HORIZONTAL_THRESHOLD
    }

    /**
     * Checks if a plane is vertical based on its normal vector.
     *
     * @param plane The Plane to check
     * @return true if the plane is vertical within threshold
     */
    private fun isPlaneVertical(plane: Plane): Boolean {
        val normal = getPlaneNormal(plane)
        val upVector = Vector3(0f, 1f, 0f)

        // Calculate angle between normal and up vector
        val dotProduct = abs(normal.dot(upVector))
        val angle = Math.toDegrees(Math.acos(dotProduct.toDouble())).toFloat()

        // Vertical planes should be ~90° from up vector
        return abs(angle - 90f) < VERTICAL_THRESHOLD
    }

    /**
     * Gets the normal vector of a plane.
     *
     * @param plane The Plane object
     * @return Normalized Vector3 representing the plane's normal
     */
    private fun getPlaneNormal(plane: Plane): Vector3 {
        val pose = plane.centerPose
        val normal = pose.getTransformedAxis(1, 1.0f) // Y-axis is normal

        return Vector3(normal[0], normal[1], normal[2]).normalized()
    }

    /**
     * Calculates the intersection line between two planes.
     * Returns a point on the intersection line.
     *
     * @param plane1 First plane
     * @param plane2 Second plane
     * @return Vector3 point on intersection, or null if planes are parallel
     */
    private fun calculatePlaneIntersection(plane1: Plane, plane2: Plane): Vector3? {
        try {
            val normal1 = getPlaneNormal(plane1)
            val normal2 = getPlaneNormal(plane2)

            // Cross product to get direction of intersection line
            val direction = Vector3(
                normal1.y * normal2.z - normal1.z * normal2.y,
                normal1.z * normal2.x - normal1.x * normal2.z,
                normal1.x * normal2.y - normal1.y * normal2.x
            )

            // Check if planes are parallel (cross product near zero)
            if (direction.magnitude() < 0.01f) {
                return null
            }

            // Use center of plane1 as approximate intersection point
            val center = plane1.centerPose
            return Vector3(center.tx(), center.ty(), center.tz())

        } catch (e: Exception) {
            AppLogger.error(TAG, "Error calculating plane intersection", e)
            return null
        }
    }

    /**
     * Estimates room height based on floor and ceiling planes.
     *
     * @return Estimated height in meters, or null if cannot be determined
     */
    fun estimateRoomHeight(): Float? {
        val floor = detectFloorPlane()
        val ceiling = detectCeilingPlane()

        if (floor != null && ceiling != null) {
            val height = abs(ceiling.centerPose.ty() - floor.centerPose.ty())
            AppLogger.debug(TAG, "Estimated room height: ${height}m")
            return height
        }

        return null
    }

    /**
     * Estimates room dimensions based on largest floor plane.
     *
     * @return Pair of (length, width) in meters, or null if no floor detected
     */
    fun estimateRoomDimensions(): Pair<Float, Float>? {
        val floor = detectFloorPlane() ?: return null

        val length = floor.extentX
        val width = floor.extentZ

        AppLogger.debug(TAG, "Estimated room dimensions: ${length}m x ${width}m")
        return Pair(length, width)
    }
}
