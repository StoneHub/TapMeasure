package com.ardimension.gemini

import com.ardimension.data.model.DetectedObject
import com.ardimension.data.model.RoomDimensions
import com.ardimension.util.AppLogger
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Parser for Gemini Vision API responses.
 * Converts JSON strings into type-safe GeminiResponse objects with robust error handling.
 */
object ResponseParser {

    private const val TAG = "ResponseParser"

    /**
     * Parses a scene analysis response from JSON.
     *
     * @param jsonString Raw JSON string from Gemini API
     * @return GeminiResponse.SceneAnalysis on success, or GeminiResponse.Error on parsing failure
     */
    fun parseSceneAnalysis(jsonString: String): GeminiResponse {
        return try {
            AppLogger.debug(TAG, "Parsing scene analysis response")

            // Clean the JSON string (remove markdown code blocks if present)
            val cleanedJson = cleanJsonString(jsonString)
            val json = JSONObject(cleanedJson)

            val sceneType = json.optString("scene_type", "unclear")

            // Parse room dimensions if present
            val room = if (json.has("room") && !json.isNull("room")) {
                parseRoomDimensions(json.getJSONObject("room"))
            } else {
                null
            }

            // Parse visible objects
            val objectsVisible = parseObjectsList(json.optJSONArray("objects_visible"))

            // Get analysis notes
            val analysisNotes = json.optString("analysis_notes", "")

            AppLogger.debug(TAG, "Scene analysis parsed successfully: type=$sceneType, room=${room != null}, objects=${objectsVisible.size}")

            GeminiResponse.SceneAnalysis(
                sceneType = sceneType,
                room = room,
                objectsVisible = objectsVisible,
                analysisNotes = analysisNotes
            )
        } catch (e: JSONException) {
            AppLogger.error(TAG, "JSON parsing failed", e)
            GeminiResponse.Error("Parse failed: Invalid JSON format - ${e.message}", 400)
        } catch (e: IllegalArgumentException) {
            AppLogger.error(TAG, "Data validation failed", e)
            GeminiResponse.Error("Parse failed: Invalid data - ${e.message}", 400)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Unexpected parsing error", e)
            GeminiResponse.Error("Parse failed: ${e.message}", 400)
        }
    }

    /**
     * Parses an object analysis response from JSON.
     *
     * @param jsonString Raw JSON string from Gemini API
     * @return GeminiResponse.ObjectAnalysis on success, or GeminiResponse.Error on parsing failure
     */
    fun parseObjectAnalysis(jsonString: String): GeminiResponse {
        return try {
            AppLogger.debug(TAG, "Parsing object analysis response")

            // Clean the JSON string
            val cleanedJson = cleanJsonString(jsonString)
            val json = JSONObject(cleanedJson)

            val objectName = json.optString("object_name", "Unknown object")

            // Parse dimensions object
            val dimensionsJson = json.optJSONObject("dimensions")
            if (dimensionsJson == null) {
                return GeminiResponse.Error("No dimensions found in response", 400)
            }

            val primaryDimension = dimensionsJson.optDouble("primary_dimension_m", -1.0).toFloat()
            if (primaryDimension <= 0) {
                return GeminiResponse.Error("Invalid primary dimension: $primaryDimension", 400)
            }

            val secondaryDimension = dimensionsJson.optDouble("secondary_dimension_m", Double.NaN).let {
                if (it.isNaN() || it <= 0) null else it.toFloat()
            }

            val tertiaryDimension = dimensionsJson.optDouble("tertiary_dimension_m", Double.NaN).let {
                if (it.isNaN() || it <= 0) null else it.toFloat()
            }

            val confidence = json.optDouble("confidence", 0.5).toFloat().coerceIn(0f, 1f)

            AppLogger.debug(TAG, "Object analysis parsed successfully: name=$objectName, primary=${primaryDimension}m, confidence=$confidence")

            GeminiResponse.ObjectAnalysis(
                objectName = objectName,
                estimatedLength = primaryDimension,
                estimatedWidth = secondaryDimension,
                estimatedHeight = tertiaryDimension,
                confidence = confidence
            )
        } catch (e: JSONException) {
            AppLogger.error(TAG, "JSON parsing failed for object analysis", e)
            GeminiResponse.Error("Parse failed: Invalid JSON format - ${e.message}", 400)
        } catch (e: IllegalArgumentException) {
            AppLogger.error(TAG, "Data validation failed for object analysis", e)
            GeminiResponse.Error("Parse failed: Invalid data - ${e.message}", 400)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Unexpected parsing error for object analysis", e)
            GeminiResponse.Error("Parse failed: ${e.message}", 400)
        }
    }

    /**
     * Parses room dimensions from a JSON object.
     *
     * @param roomJson JSONObject containing room dimension data
     * @return RoomDimensions instance, or null if required fields are missing/invalid
     */
    private fun parseRoomDimensions(roomJson: JSONObject): RoomDimensions? {
        return try {
            val length = roomJson.optDouble("length_m", -1.0).toFloat()
            val width = roomJson.optDouble("width_m", -1.0).toFloat()
            val height = roomJson.optDouble("height_m", -1.0).toFloat()
            val confidence = roomJson.optDouble("confidence", 0.5).toFloat().coerceIn(0f, 1f)

            // Validate dimensions are positive
            if (length <= 0 || width <= 0 || height <= 0) {
                AppLogger.debug(TAG, "Room dimensions invalid: length=$length, width=$width, height=$height")
                return null
            }

            // Additional sanity check: room dimensions should be reasonable
            if (length > 100 || width > 100 || height > 50) {
                AppLogger.debug(TAG, "Room dimensions unreasonably large, ignoring")
                return null
            }

            RoomDimensions(
                lengthMeters = length,
                widthMeters = width,
                heightMeters = height,
                confidence = confidence
            )
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to parse room dimensions", e)
            null
        }
    }

    /**
     * Parses an array of detected objects from JSON.
     *
     * @param array JSONArray containing detected object data
     * @return List of DetectedObject instances (empty list if array is null or empty)
     */
    private fun parseObjectsList(array: JSONArray?): List<DetectedObject> {
        if (array == null || array.length() == 0) {
            return emptyList()
        }

        val objects = mutableListOf<DetectedObject>()

        for (i in 0 until array.length()) {
            try {
                val objJson = array.getJSONObject(i)
                val name = objJson.optString("name", "Unknown")
                val location = objJson.optString("approximate_location", "unknown")

                // Check if name is blank
                if (name.isBlank()) {
                    AppLogger.debug(TAG, "Skipping object with blank name at index $i")
                    continue
                }

                val obj = DetectedObject(
                    name = name,
                    approximateLocation = location,
                    estimatedLength = null, // Scene analysis doesn't provide dimensions
                    estimatedWidth = null,
                    estimatedHeight = null,
                    confidence = 0.5f
                )

                objects.add(obj)
            } catch (e: Exception) {
                // Skip malformed entries but continue parsing others
                AppLogger.debug(TAG, "Skipping malformed object at index $i: ${e.message}")
            }
        }

        return objects
    }

    /**
     * Cleans a JSON string by removing markdown code blocks and extra whitespace.
     *
     * @param jsonString Raw JSON string that might contain markdown formatting
     * @return Cleaned JSON string
     */
    private fun cleanJsonString(jsonString: String): String {
        var cleaned = jsonString.trim()

        // Remove markdown code blocks
        if (cleaned.startsWith("```")) {
            // Remove opening ```json or ```
            cleaned = cleaned.replaceFirst(Regex("^```(?:json)?\\s*"), "")
            // Remove closing ```
            cleaned = cleaned.replaceLast(Regex("\\s*```$"), "")
        }

        return cleaned.trim()
    }

    /**
     * Extension function to replace the last occurrence of a regex pattern.
     */
    private fun String.replaceLast(regex: Regex, replacement: String): String {
        val lastMatch = regex.findAll(this).lastOrNull()
        return if (lastMatch != null) {
            this.substring(0, lastMatch.range.first) +
                    replacement +
                    this.substring(lastMatch.range.last + 1)
        } else {
            this
        }
    }
}
