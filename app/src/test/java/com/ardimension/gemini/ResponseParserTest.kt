package com.ardimension.gemini

import com.ardimension.data.model.RoomDimensions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for ResponseParser.
 * Tests JSON parsing for scene analysis and object analysis responses.
 */
class ResponseParserTest {

    @Test
    fun testParseValidSceneAnalysis() {
        val json = """
            {
              "scene_type": "indoor_room",
              "room": {
                "length_m": 5.0,
                "width_m": 4.0,
                "height_m": 2.5,
                "confidence": 0.8,
                "features": ["window", "door"]
              },
              "objects_visible": [
                {
                  "name": "table",
                  "approximate_location": "center"
                },
                {
                  "name": "chair",
                  "approximate_location": "corner"
                }
              ],
              "analysis_notes": "Well-lit room with clear features"
            }
        """.trimIndent()

        val result = ResponseParser.parseSceneAnalysis(json)

        assertTrue("Result should be SceneAnalysis", result is GeminiResponse.SceneAnalysis)

        val sceneAnalysis = result as GeminiResponse.SceneAnalysis
        assertEquals("Scene type should be indoor_room", "indoor_room", sceneAnalysis.sceneType)
        assertNotNull("Room should not be null", sceneAnalysis.room)

        val room = sceneAnalysis.room!!
        assertEquals("Length should be 5.0", 5.0f, room.lengthMeters, 0.01f)
        assertEquals("Width should be 4.0", 4.0f, room.widthMeters, 0.01f)
        assertEquals("Height should be 2.5", 2.5f, room.heightMeters, 0.01f)
        assertEquals("Confidence should be 0.8", 0.8f, room.confidence, 0.01f)

        assertEquals("Should have 2 objects", 2, sceneAnalysis.objectsVisible.size)
        assertEquals("First object should be table", "table", sceneAnalysis.objectsVisible[0].name)
    }

    @Test
    fun testParseSceneAnalysisWithoutRoom() {
        val json = """
            {
              "scene_type": "outdoor",
              "room": null,
              "objects_visible": [],
              "analysis_notes": "Outdoor scene"
            }
        """.trimIndent()

        val result = ResponseParser.parseSceneAnalysis(json)

        assertTrue("Result should be SceneAnalysis", result is GeminiResponse.SceneAnalysis)

        val sceneAnalysis = result as GeminiResponse.SceneAnalysis
        assertEquals("Scene type should be outdoor", "outdoor", sceneAnalysis.sceneType)
        assertTrue("Room should be null", sceneAnalysis.room == null)
        assertTrue("Objects list should be empty", sceneAnalysis.objectsVisible.isEmpty())
    }

    @Test
    fun testParseMalformedJson() {
        val invalidJson = "{ invalid json }"

        val result = ResponseParser.parseSceneAnalysis(invalidJson)

        assertTrue("Result should be Error", result is GeminiResponse.Error)

        val error = result as GeminiResponse.Error
        assertTrue("Error message should mention parsing", error.message.contains("Parse", ignoreCase = true))
        assertEquals("Error code should be 400", 400, error.code)
    }

    @Test
    fun testParseSceneAnalysisWithMarkdown() {
        val jsonWithMarkdown = """
            ```json
            {
              "scene_type": "indoor_room",
              "room": {
                "length_m": 3.5,
                "width_m": 3.0,
                "height_m": 2.4,
                "confidence": 0.7,
                "features": []
              },
              "objects_visible": [],
              "analysis_notes": ""
            }
            ```
        """.trimIndent()

        val result = ResponseParser.parseSceneAnalysis(jsonWithMarkdown)

        assertTrue("Result should be SceneAnalysis", result is GeminiResponse.SceneAnalysis)

        val sceneAnalysis = result as GeminiResponse.SceneAnalysis
        assertNotNull("Room should be parsed", sceneAnalysis.room)
        assertEquals("Length should be 3.5", 3.5f, sceneAnalysis.room!!.lengthMeters, 0.01f)
    }

    @Test
    fun testParseValidObjectAnalysis() {
        val json = """
            {
              "object_name": "table",
              "dimensions": {
                "primary_dimension_m": 1.5,
                "secondary_dimension_m": 0.8,
                "tertiary_dimension_m": 0.75
              },
              "confidence": 0.85,
              "notes": "Standard dining table"
            }
        """.trimIndent()

        val result = ResponseParser.parseObjectAnalysis(json)

        assertTrue("Result should be ObjectAnalysis", result is GeminiResponse.ObjectAnalysis)

        val objectAnalysis = result as GeminiResponse.ObjectAnalysis
        assertEquals("Object name should be table", "table", objectAnalysis.objectName)
        assertEquals("Primary dimension should be 1.5", 1.5f, objectAnalysis.estimatedLength, 0.01f)
        assertEquals("Secondary dimension should be 0.8", 0.8f, objectAnalysis.estimatedWidth!!, 0.01f)
        assertEquals("Tertiary dimension should be 0.75", 0.75f, objectAnalysis.estimatedHeight!!, 0.01f)
        assertEquals("Confidence should be 0.85", 0.85f, objectAnalysis.confidence, 0.01f)
    }

    @Test
    fun testParseObjectAnalysisWithNullDimensions() {
        val json = """
            {
              "object_name": "lamp",
              "dimensions": {
                "primary_dimension_m": 0.45,
                "secondary_dimension_m": null,
                "tertiary_dimension_m": null
              },
              "confidence": 0.6,
              "notes": "Only height visible"
            }
        """.trimIndent()

        val result = ResponseParser.parseObjectAnalysis(json)

        assertTrue("Result should be ObjectAnalysis", result is GeminiResponse.ObjectAnalysis)

        val objectAnalysis = result as GeminiResponse.ObjectAnalysis
        assertEquals("Object name should be lamp", "lamp", objectAnalysis.objectName)
        assertEquals("Primary dimension should be 0.45", 0.45f, objectAnalysis.estimatedLength, 0.01f)
        assertTrue("Secondary dimension should be null", objectAnalysis.estimatedWidth == null)
        assertTrue("Tertiary dimension should be null", objectAnalysis.estimatedHeight == null)
    }

    @Test
    fun testParseObjectAnalysisWithoutDimensions() {
        val json = """
            {
              "object_name": "unknown",
              "confidence": 0.3,
              "notes": "Object unclear"
            }
        """.trimIndent()

        val result = ResponseParser.parseObjectAnalysis(json)

        assertTrue("Result should be Error when dimensions missing", result is GeminiResponse.Error)
    }

    @Test
    fun testParseInvalidRoomDimensions() {
        val json = """
            {
              "scene_type": "indoor_room",
              "room": {
                "length_m": -5.0,
                "width_m": 4.0,
                "height_m": 2.5,
                "confidence": 0.8,
                "features": []
              },
              "objects_visible": [],
              "analysis_notes": "Invalid dimensions"
            }
        """.trimIndent()

        val result = ResponseParser.parseSceneAnalysis(json)

        assertTrue("Result should be SceneAnalysis", result is GeminiResponse.SceneAnalysis)

        val sceneAnalysis = result as GeminiResponse.SceneAnalysis
        // Room should be null because negative dimensions are invalid
        assertTrue("Room should be null with invalid dimensions", sceneAnalysis.room == null)
    }
}
