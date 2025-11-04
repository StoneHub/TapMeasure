package com.ardimension.gemini

import com.ardimension.data.model.RoomDimensions

/**
 * Generates structured prompts for Gemini Vision API to ensure consistent,
 * parseable JSON responses for scene and object analysis.
 */
object PromptGenerator {

    /**
     * Generates a prompt for analyzing a complete scene/room.
     * This prompt instructs the AI to identify the room type, estimate dimensions,
     * and detect visible objects.
     *
     * @return Formatted prompt string for scene analysis
     */
    fun generateSceneAnalysisPrompt(): String = """
        You are an expert at analyzing indoor and outdoor spaces for accurate spatial measurement.

        Analyze this image and determine:
        1. The type of scene (indoor room, outdoor space, or focused on a specific object)
        2. If it's a room, estimate the dimensions in meters
        3. Identify visible objects and their approximate locations

        Return ONLY valid JSON in this exact format (no markdown, no code blocks, no extra text):
        {
          "scene_type": "indoor_room" | "outdoor" | "object_focus" | "unclear",
          "room": {
            "length_m": <float>,
            "width_m": <float>,
            "height_m": <float>,
            "confidence": <float 0.0-1.0>,
            "features": ["<feature1>", "<feature2>"]
          },
          "objects_visible": [
            {
              "name": "<object name>",
              "approximate_location": "<location description>"
            }
          ],
          "analysis_notes": "<brief explanation of estimates>"
        }

        Guidelines:
        - For room dimensions, consider visible architectural features (doors, windows, furniture)
        - Standard door height is ~2.0-2.1m, use this for scale reference
        - Standard ceiling height is ~2.4-3.0m in residential, ~3.0-4.5m in commercial
        - If you cannot determine room dimensions, set room to null
        - Confidence should reflect certainty: 0.9+ = very confident, 0.7-0.9 = confident, 0.5-0.7 = moderate, <0.5 = uncertain
        - For outdoor scenes or unclear views, set room to null and explain in notes

        CRITICAL: Return ONLY the JSON object, nothing else. No explanatory text before or after.
    """.trimIndent()

    /**
     * Generates a prompt for analyzing a specific object to estimate its dimensions.
     * Optionally includes room context to help with scale estimation.
     *
     * @param roomContext Optional room dimensions to provide scale reference
     * @return Formatted prompt string for object analysis
     */
    fun generateObjectAnalysisPrompt(roomContext: RoomDimensions?): String {
        val contextSection = if (roomContext != null) {
            """
            |CONTEXT: This object is in a room with these dimensions:
            |- Length: ${String.format("%.2f", roomContext.lengthMeters)}m
            |- Width: ${String.format("%.2f", roomContext.widthMeters)}m
            |- Height: ${String.format("%.2f", roomContext.heightMeters)}m
            |Use these room dimensions to better estimate the object's scale.
            |
            """.trimMargin()
        } else {
            """
            |CONTEXT: No room dimensions available. Use common object sizes and visual cues for estimation.
            |Reference: Standard door height ~2.0m, chair seat height ~0.45m, table height ~0.75m.
            |
            """.trimMargin()
        }

        return """
            You are an expert at estimating object dimensions from images.

            $contextSection
            Analyze the main object in this image and estimate its physical dimensions in meters.

            Return ONLY valid JSON in this exact format (no markdown, no code blocks, no extra text):
            {
              "object_name": "<clear object description>",
              "dimensions": {
                "primary_dimension_m": <float, the longest/most prominent dimension>,
                "secondary_dimension_m": <float or null, second dimension if visible>,
                "tertiary_dimension_m": <float or null, third dimension if visible>
              },
              "confidence": <float 0.0-1.0>,
              "notes": "<brief explanation of how you estimated dimensions>"
            }

            Guidelines:
            - primary_dimension_m is REQUIRED and should be the most prominent dimension
            - secondary and tertiary dimensions can be null if not clearly visible
            - Use reference objects in the scene for scale (furniture, doors, people, etc.)
            - Confidence should reflect certainty based on available visual cues
            - Common object sizes for reference:
              * Coffee mug: ~0.10m tall, ~0.08m diameter
              * Standard door: ~2.0m tall, ~0.8m wide
              * Laptop: ~0.35m wide, ~0.25m deep
              * Chair: ~0.85m tall, ~0.45m seat height
              * Dining table: ~0.75m tall, ~1.5m long
              * Bed: ~0.50m tall, ~2.0m long

            CRITICAL: Return ONLY the JSON object, nothing else. No explanatory text before or after.
        """.trimIndent()
    }

    /**
     * Generates a simplified prompt for quick object identification without detailed measurements.
     * Useful for initial scene understanding.
     *
     * @return Formatted prompt string for object identification
     */
    fun generateObjectIdentificationPrompt(): String = """
        Identify the main objects visible in this image.

        Return ONLY valid JSON in this exact format:
        {
          "objects": [
            {
              "name": "<object name>",
              "category": "<furniture|appliance|fixture|decoration|other>",
              "location": "<location in scene>"
            }
          ]
        }

        CRITICAL: Return ONLY the JSON object, nothing else.
    """.trimIndent()

    /**
     * Generates a prompt for room feature detection (doors, windows, outlets, etc.).
     * Useful for detailed room mapping.
     *
     * @return Formatted prompt string for feature detection
     */
    fun generateFeatureDetectionPrompt(): String = """
        Analyze this room and identify architectural features.

        Return ONLY valid JSON in this exact format:
        {
          "features": {
            "doors": <count>,
            "windows": <count>,
            "electrical_outlets": <count or "unknown">,
            "light_fixtures": <count or "unknown">,
            "other_features": ["<feature1>", "<feature2>"]
          },
          "notes": "<additional observations>"
        }

        CRITICAL: Return ONLY the JSON object, nothing else.
    """.trimIndent()
}
