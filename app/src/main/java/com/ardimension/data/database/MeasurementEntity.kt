package com.ardimension.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ardimension.data.model.DetectedObject
import com.ardimension.data.model.MeasurementSnapshot
import com.ardimension.data.model.RoomDimensions
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Room database entity for storing measurement snapshots.
 * Stores measurement data including room dimensions and detected objects as JSON.
 *
 * @property id Unique identifier for this measurement
 * @property timestamp Unix timestamp in milliseconds when measurement was taken
 * @property sceneType Type of scene measured
 * @property roomDimensionsJson JSON string representing RoomDimensions
 * @property objectsMeasuredJson JSON string representing list of DetectedObject
 * @property overallConfidence Overall confidence score (0.0 to 1.0)
 * @property userNotes Optional user notes about this measurement
 */
@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    val timestamp: Long = System.currentTimeMillis(),

    val sceneType: String,

    @ColumnInfo(name = "room_dimensions_json")
    val roomDimensionsJson: String,

    @ColumnInfo(name = "objects_measured_json")
    val objectsMeasuredJson: String,

    val overallConfidence: Float,

    val userNotes: String = ""
) {
    /**
     * Converts this entity to a domain model MeasurementSnapshot.
     *
     * @return MeasurementSnapshot instance
     */
    fun toDomainModel(): MeasurementSnapshot {
        val room = parseRoomDimensions(roomDimensionsJson)
        val objects = parseDetectedObjects(objectsMeasuredJson)

        return MeasurementSnapshot(
            id = id,
            timestamp = timestamp,
            sceneType = sceneType,
            room = room,
            objectsMeasured = objects,
            overallConfidence = overallConfidence
        )
    }

    companion object {
        /**
         * Creates a MeasurementEntity from a domain model MeasurementSnapshot.
         *
         * @param snapshot The measurement snapshot to convert
         * @param userNotes Optional user notes
         * @return MeasurementEntity instance
         */
        fun fromDomainModel(snapshot: MeasurementSnapshot, userNotes: String = ""): MeasurementEntity {
            val roomJson = snapshot.room?.let { serializeRoomDimensions(it) } ?: "null"
            val objectsJson = serializeDetectedObjects(snapshot.objectsMeasured)

            return MeasurementEntity(
                id = snapshot.id,
                timestamp = snapshot.timestamp,
                sceneType = snapshot.sceneType,
                roomDimensionsJson = roomJson,
                objectsMeasuredJson = objectsJson,
                overallConfidence = snapshot.overallConfidence,
                userNotes = userNotes
            )
        }

        /**
         * Serializes RoomDimensions to JSON string.
         */
        private fun serializeRoomDimensions(room: RoomDimensions): String {
            val json = JSONObject().apply {
                put("lengthMeters", room.lengthMeters)
                put("widthMeters", room.widthMeters)
                put("heightMeters", room.heightMeters)
                put("confidence", room.confidence)
            }
            return json.toString()
        }

        /**
         * Serializes list of DetectedObject to JSON string.
         */
        private fun serializeDetectedObjects(objects: List<DetectedObject>): String {
            val array = JSONArray()
            objects.forEach { obj ->
                val json = JSONObject().apply {
                    put("name", obj.name)
                    put("approximateLocation", obj.approximateLocation)
                    obj.estimatedLength?.let { put("estimatedLength", it) }
                    obj.estimatedWidth?.let { put("estimatedWidth", it) }
                    obj.estimatedHeight?.let { put("estimatedHeight", it) }
                    put("confidence", obj.confidence)
                }
                array.put(json)
            }
            return array.toString()
        }

        /**
         * Parses RoomDimensions from JSON string.
         */
        private fun parseRoomDimensions(json: String): RoomDimensions? {
            if (json == "null" || json.isEmpty()) return null

            return try {
                val obj = JSONObject(json)
                RoomDimensions(
                    lengthMeters = obj.getDouble("lengthMeters").toFloat(),
                    widthMeters = obj.getDouble("widthMeters").toFloat(),
                    heightMeters = obj.getDouble("heightMeters").toFloat(),
                    confidence = obj.getDouble("confidence").toFloat()
                )
            } catch (e: Exception) {
                null
            }
        }

        /**
         * Parses list of DetectedObject from JSON string.
         */
        private fun parseDetectedObjects(json: String): List<DetectedObject> {
            if (json.isEmpty() || json == "[]") return emptyList()

            return try {
                val array = JSONArray(json)
                val objects = mutableListOf<DetectedObject>()

                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    objects.add(
                        DetectedObject(
                            name = obj.getString("name"),
                            approximateLocation = obj.getString("approximateLocation"),
                            estimatedLength = if (obj.has("estimatedLength")) obj.getDouble("estimatedLength").toFloat() else null,
                            estimatedWidth = if (obj.has("estimatedWidth")) obj.getDouble("estimatedWidth").toFloat() else null,
                            estimatedHeight = if (obj.has("estimatedHeight")) obj.getDouble("estimatedHeight").toFloat() else null,
                            confidence = obj.getDouble("confidence").toFloat()
                        )
                    )
                }

                objects
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}
