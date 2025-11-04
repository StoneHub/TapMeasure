package com.ardimension.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for data models in DimensionModels.kt.
 * Tests validation, calculations, and edge cases.
 */
class DimensionModelsTest {

    @Test
    fun testRoomDimensionsValidation() {
        // Valid room dimensions should not throw
        val room = RoomDimensions(
            lengthMeters = 5.0f,
            widthMeters = 4.0f,
            heightMeters = 2.5f,
            confidence = 0.8f
        )

        assertEquals(5.0f, room.lengthMeters, 0.01f)
        assertEquals(4.0f, room.widthMeters, 0.01f)
        assertEquals(2.5f, room.heightMeters, 0.01f)
        assertEquals(0.8f, room.confidence, 0.01f)
    }

    @Test
    fun testRoomDimensionsInvalidLength() {
        assertThrows(IllegalArgumentException::class.java) {
            RoomDimensions(
                lengthMeters = -5.0f,
                widthMeters = 4.0f,
                heightMeters = 2.5f,
                confidence = 0.8f
            )
        }
    }

    @Test
    fun testRoomDimensionsInvalidConfidence() {
        assertThrows(IllegalArgumentException::class.java) {
            RoomDimensions(
                lengthMeters = 5.0f,
                widthMeters = 4.0f,
                heightMeters = 2.5f,
                confidence = 1.5f // Greater than 1.0
            )
        }
    }

    @Test
    fun testRoomDimensionsIsReliable() {
        val reliableRoom = RoomDimensions(
            lengthMeters = 5.0f,
            widthMeters = 4.0f,
            heightMeters = 2.5f,
            confidence = 0.7f
        )
        assertTrue("Room with 0.7 confidence should be reliable", reliableRoom.isReliable())

        val unreliableRoom = RoomDimensions(
            lengthMeters = 5.0f,
            widthMeters = 4.0f,
            heightMeters = 2.5f,
            confidence = 0.5f
        )
        assertFalse("Room with 0.5 confidence should not be reliable", unreliableRoom.isReliable())
    }

    @Test
    fun testRoomDimensionsCalculations() {
        val room = RoomDimensions(
            lengthMeters = 5.0f,
            widthMeters = 4.0f,
            heightMeters = 2.5f,
            confidence = 0.8f
        )

        assertEquals("Floor area should be 20.0 m²", 20.0f, room.getFloorArea(), 0.01f)
        assertEquals("Volume should be 50.0 m³", 50.0f, room.getVolume(), 0.01f)
    }

    @Test
    fun testDetectedObjectValidation() {
        val obj = DetectedObject(
            name = "table",
            approximateLocation = "center",
            estimatedLength = 1.5f,
            estimatedWidth = 0.8f,
            estimatedHeight = 0.75f,
            confidence = 0.85f
        )

        assertEquals("table", obj.name)
        assertEquals("center", obj.approximateLocation)
        assertTrue("Object should have dimensions", obj.hasDimensions())
    }

    @Test
    fun testDetectedObjectBlankName() {
        assertThrows(IllegalArgumentException::class.java) {
            DetectedObject(
                name = "",
                approximateLocation = "center",
                confidence = 0.5f
            )
        }
    }

    @Test
    fun testDetectedObjectInvalidConfidence() {
        assertThrows(IllegalArgumentException::class.java) {
            DetectedObject(
                name = "table",
                approximateLocation = "center",
                confidence = -0.1f
            )
        }
    }

    @Test
    fun testDetectedObjectNoDimensions() {
        val obj = DetectedObject(
            name = "table",
            approximateLocation = "center",
            confidence = 0.5f
        )

        assertFalse("Object should not have dimensions", obj.hasDimensions())
        assertTrue("Primary dimension should be null", obj.getPrimaryDimension() == null)
    }

    @Test
    fun testDetectedObjectPrimaryDimension() {
        val obj = DetectedObject(
            name = "table",
            approximateLocation = "center",
            estimatedLength = 1.5f,
            estimatedWidth = 2.0f,
            estimatedHeight = 0.75f,
            confidence = 0.85f
        )

        assertEquals("Primary dimension should be 2.0 (largest)", 2.0f, obj.getPrimaryDimension()!!, 0.01f)
    }

    @Test
    fun testMeasurementSnapshotValidation() {
        val room = RoomDimensions(5.0f, 4.0f, 2.5f, 0.8f)
        val objects = listOf(
            DetectedObject("table", "center", 1.5f, 0.8f, 0.75f, 0.85f)
        )

        val snapshot = MeasurementSnapshot(
            id = "test-id",
            timestamp = System.currentTimeMillis(),
            sceneType = "indoor_room",
            room = room,
            objectsMeasured = objects,
            overallConfidence = 0.8f
        )

        assertEquals("test-id", snapshot.id)
        assertEquals("indoor_room", snapshot.sceneType)
        assertTrue("Snapshot should be reliable", snapshot.isReliable())
        assertEquals("Should have 1 object", 1, snapshot.getObjectCount())
    }

    @Test
    fun testMeasurementSnapshotInvalidId() {
        assertThrows(IllegalArgumentException::class.java) {
            MeasurementSnapshot(
                id = "",
                timestamp = System.currentTimeMillis(),
                sceneType = "indoor_room",
                room = null,
                objectsMeasured = emptyList(),
                overallConfidence = 0.5f
            )
        }
    }

    @Test
    fun testMeasurementSnapshotInvalidTimestamp() {
        assertThrows(IllegalArgumentException::class.java) {
            MeasurementSnapshot(
                id = "test-id",
                timestamp = -1,
                sceneType = "indoor_room",
                room = null,
                objectsMeasured = emptyList(),
                overallConfidence = 0.5f
            )
        }
    }

    @Test
    fun testMeasurementSnapshotObjectsWithDimensions() {
        val objects = listOf(
            DetectedObject("table", "center", 1.5f, 0.8f, 0.75f, 0.85f),
            DetectedObject("chair", "corner", null, null, null, 0.6f),
            DetectedObject("lamp", "desk", 0.45f, null, null, 0.7f)
        )

        val snapshot = MeasurementSnapshot(
            id = "test-id",
            timestamp = System.currentTimeMillis(),
            sceneType = "indoor_room",
            room = null,
            objectsMeasured = objects,
            overallConfidence = 0.7f
        )

        val withDimensions = snapshot.getObjectsWithDimensions()
        assertEquals("Should have 2 objects with dimensions", 2, withDimensions.size)
        assertEquals("First should be table", "table", withDimensions[0].name)
        assertEquals("Second should be lamp", "lamp", withDimensions[1].name)
    }

    @Test
    fun testMeasurementSnapshotReliability() {
        val reliableSnapshot = MeasurementSnapshot(
            id = "test-id",
            timestamp = System.currentTimeMillis(),
            sceneType = "indoor_room",
            room = null,
            objectsMeasured = emptyList(),
            overallConfidence = 0.7f
        )
        assertTrue("Snapshot with 0.7 confidence should be reliable", reliableSnapshot.isReliable())

        val unreliableSnapshot = MeasurementSnapshot(
            id = "test-id",
            timestamp = System.currentTimeMillis(),
            sceneType = "indoor_room",
            room = null,
            objectsMeasured = emptyList(),
            overallConfidence = 0.5f
        )
        assertFalse("Snapshot with 0.5 confidence should not be reliable", unreliableSnapshot.isReliable())
    }
}
