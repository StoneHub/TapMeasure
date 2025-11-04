# AR Dimension - Gemini API Integration Guide

## Overview

AR Dimension uses Google's Gemini Vision API to analyze camera frames and extract scene understanding data, including room dimensions and object measurements. This document explains how the integration works, the prompt engineering strategy, and how to work with API responses.

## Gemini Vision API Basics

### What is Gemini Vision?

Gemini Vision is Google's multimodal AI that can:
- Analyze images and understand scenes
- Identify objects and their spatial relationships
- Estimate dimensions using visual cues
- Provide context-aware responses

### API Endpoint

```
POST https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=YOUR_API_KEY
```

### Authentication

API key is loaded from `local.properties`:
```properties
GEMINI_API_KEY=your_key_here
```

Accessed via:
```kotlin
AppConfig.getApiKey()
```

## Request Format

### Request Structure

```json
{
  "contents": [
    {
      "parts": [
        {
          "text": "Your prompt here..."
        },
        {
          "inline_data": {
            "mime_type": "image/jpeg",
            "data": "base64_encoded_image_data"
          }
        }
      ]
    }
  ],
  "generationConfig": {
    "temperature": 0.4,
    "topK": 32,
    "topP": 1,
    "maxOutputTokens": 2048
  }
}
```

### Configuration Parameters

- **temperature:** `0.4` - Low temperature for more deterministic, factual responses
- **topK:** `32` - Limits vocabulary to top 32 probable tokens
- **topP:** `1` - Nucleus sampling threshold
- **maxOutputTokens:** `2048` - Maximum response length

## Scene Analysis Prompt

### Purpose

Analyze a full room/space to extract:
- Scene type (indoor room, outdoor, object focus)
- Room dimensions (length, width, height)
- Detected objects and locations
- Confidence scores

### Prompt Template

```
You are an expert at analyzing indoor and outdoor spaces for accurate spatial measurement.

Analyze this image and determine:
1. The type of scene (indoor room, outdoor space, or focused on a specific object)
2. If it's a room, estimate the dimensions in meters
3. Identify visible objects and their approximate locations

Return ONLY valid JSON in this exact format (no markdown, no code blocks):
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
  "analysis_notes": "<brief explanation>"
}

Guidelines:
- Standard door height is ~2.0-2.1m (use for scale reference)
- Standard ceiling height is ~2.4-3.0m residential, ~3.0-4.5m commercial
- If room dimensions cannot be determined, set room to null
- Confidence should reflect certainty
```

### Scale References Provided

The prompt includes common measurements to help Gemini estimate scale:
- **Door height:** ~2.0-2.1m
- **Residential ceiling:** ~2.4-3.0m
- **Commercial ceiling:** ~3.0-4.5m

### Example Response

```json
{
  "scene_type": "indoor_room",
  "room": {
    "length_m": 5.2,
    "width_m": 4.1,
    "height_m": 2.6,
    "confidence": 0.78,
    "features": ["window", "door", "ceiling_light"]
  },
  "objects_visible": [
    {
      "name": "dining table",
      "approximate_location": "center of room"
    },
    {
      "name": "chairs",
      "approximate_location": "around table"
    },
    {
      "name": "bookshelf",
      "approximate_location": "left wall"
    }
  ],
  "analysis_notes": "Well-lit room with clear architectural features. Door visible on right provides scale reference."
}
```

## Object Analysis Prompt

### Purpose

Analyze a specific object (cropped region) to estimate its dimensions.

### Prompt Template

```
You are an expert at estimating object dimensions from images.

CONTEXT: [Room dimensions if available, or standard reference measurements]

Analyze the main object in this image and estimate its dimensions in meters.

Return ONLY valid JSON:
{
  "object_name": "<clear description>",
  "dimensions": {
    "primary_dimension_m": <float, longest/most prominent>,
    "secondary_dimension_m": <float or null>,
    "tertiary_dimension_m": <float or null>
  },
  "confidence": <float 0.0-1.0>,
  "notes": "<brief explanation>"
}

Guidelines:
- primary_dimension_m is REQUIRED (most prominent dimension)
- secondary and tertiary can be null if not visible
- Use reference objects for scale
- Common object sizes:
  * Coffee mug: ~0.10m tall
  * Laptop: ~0.35m wide
  * Chair: ~0.85m tall, ~0.45m seat height
  * Dining table: ~0.75m tall, ~1.5m long
```

### Context-Aware Prompting

When room dimensions are known, they're included in the prompt:

```
CONTEXT: This object is in a room with these dimensions:
- Length: 5.20m
- Width: 4.10m
- Height: 2.60m
Use these room dimensions to better estimate the object's scale.
```

This helps Gemini:
- Understand relative size
- Improve accuracy
- Provide better confidence scores

### Example Response

```json
{
  "object_name": "dining table",
  "dimensions": {
    "primary_dimension_m": 1.6,
    "secondary_dimension_m": 0.9,
    "tertiary_dimension_m": 0.75
  },
  "confidence": 0.82,
  "notes": "Standard rectangular dining table. Height estimated from chair visibility, length and width from room proportions."
}
```

## Implementation Details

### GeminiClient Class

Located: `app/src/main/java/com/ardimension/gemini/GeminiClient.kt`

**Key Methods:**

```kotlin
suspend fun analyzeScene(imageBitmap: Bitmap): GeminiResponse
suspend fun analyzeObject(objectRegion: Bitmap, roomContext: RoomDimensions?): GeminiResponse
```

### Request Flow

1. **Image Encoding**
```kotlin
val base64Image = BitmapUtils.bitmapToBase64(imageBitmap)
```
- JPEG compression at 85% quality
- Reduces file size while maintaining detail

2. **Prompt Generation**
```kotlin
val prompt = PromptGenerator.generateSceneAnalysisPrompt()
```
- Structured prompts ensure consistent JSON output

3. **API Call with Retry**
```kotlin
val response = callGeminiApiWithRetry(base64Image, prompt, MAX_RETRIES)
```
- Exponential backoff: 1s, 2s, 3s delays
- Max 2 retries (3 total attempts)

4. **Response Parsing**
```kotlin
ResponseParser.parseSceneAnalysis(response)
```
- Validates JSON structure
- Checks data constraints
- Returns typed result

### Error Handling

```kotlin
sealed class GeminiResponse {
    data class SceneAnalysis(...) : GeminiResponse()
    data class ObjectAnalysis(...) : GeminiResponse()
    data class Error(val message: String, val code: Int) : GeminiResponse()
}
```

**Error Codes:**
- `-1`: Network error
- `-2`: Timeout
- `400`: Parse error (invalid JSON)
- `401`: Authentication error
- `429`: Rate limit exceeded
- `500+`: Server errors

### Response Parsing

Located: `app/src/main/java/com/ardimension/gemini/ResponseParser.kt`

**Parsing Steps:**

1. **Clean Markdown** (if present)
```kotlin
// Input: ```json\n{...}\n```
// Output: {...}
```

2. **Parse JSON**
```kotlin
val json = JSONObject(cleanedJson)
```

3. **Validate Data**
```kotlin
require(lengthMeters > 0) { "Length must be positive" }
require(confidence in 0f..1f) { "Confidence must be 0-1" }
```

4. **Convert to Domain Models**
```kotlin
RoomDimensions(lengthMeters, widthMeters, heightMeters, confidence)
```

## Confidence Scores

### Interpretation

| Score | Meaning | Usage |
|-------|---------|-------|
| 0.9 - 1.0 | Very High | Highly reliable, use directly |
| 0.7 - 0.9 | High | Reliable, use with minor caution |
| 0.5 - 0.7 | Moderate | Use for estimates, flag for user |
| 0.3 - 0.5 | Low | Not reliable, discard or ask for retry |
| 0.0 - 0.3 | Very Low | Discard, re-capture needed |

### Confidence Thresholds in Code

```kotlin
// From Constants.kt
const val MIN_CONFIDENCE = 0.5f
const val RELIABLE_CONFIDENCE = 0.65f
const val HIGH_CONFIDENCE = 0.8f

// In data models
fun isReliable(): Boolean = confidence > 0.65f
```

## Rate Limiting

### API Limits

**Free Tier:**
- 60 requests per minute
- 1,500 requests per day

### App Strategy

**Frame Rate Control:**
- Camera captures at 2 fps
- Each frame potentially triggers API call
- 2 fps = 120 requests/minute if continuous

**Recommendations:**
- Use intermittent scanning (not continuous)
- Cache recent results
- Debounce rapid captures

**Implementation:**
```kotlin
const val FRAME_RATE_FPS = 2
const val FRAME_DELAY_MS = 1000L / TARGET_FPS
```

## Prompt Engineering Best Practices

### 1. Be Specific

❌ Bad: "Analyze this image"
✅ Good: "Estimate room dimensions in meters using architectural features for scale"

### 2. Provide Context

❌ Bad: "Measure this object"
✅ Good: "Measure this object. Room is 5m × 4m × 2.5m for scale reference"

### 3. Request Structured Output

❌ Bad: "Tell me about this room"
✅ Good: "Return JSON with scene_type, room dimensions, and objects"

### 4. Include Reference Scales

✅ "Standard door height is ~2.0m - use for scale"
✅ "Typical chair seat height is ~0.45m"

### 5. Specify JSON Format

✅ "Return ONLY valid JSON, no markdown, no code blocks"

### 6. Set Confidence Guidelines

✅ "Confidence 0.9+ = very confident, 0.7-0.9 = confident, <0.5 = uncertain"

## Testing API Integration

### Manual Testing

```kotlin
// In MainActivity or test class
lifecycleScope.launch {
    val bitmap = loadTestImage()
    val response = geminiClient.analyzeScene(bitmap)

    when (response) {
        is GeminiResponse.SceneAnalysis -> {
            Log.d(TAG, "Scene: ${response.sceneType}")
            Log.d(TAG, "Room: ${response.room}")
        }
        is GeminiResponse.Error -> {
            Log.e(TAG, "Error: ${response.message}")
        }
        else -> {}
    }
}
```

### Unit Testing Response Parser

```kotlin
@Test
fun testParseValidSceneAnalysis() {
    val json = """{"scene_type":"indoor_room",...}"""
    val result = ResponseParser.parseSceneAnalysis(json)
    assertTrue(result is GeminiResponse.SceneAnalysis)
}
```

### Mock Responses

For testing without API calls:

```kotlin
class MockGeminiClient : GeminiClient {
    override suspend fun analyzeScene(imageBitmap: Bitmap): GeminiResponse {
        return GeminiResponse.SceneAnalysis(
            sceneType = "indoor_room",
            room = RoomDimensions(5.0f, 4.0f, 2.5f, 0.8f),
            objectsVisible = listOf(
                DetectedObject("table", "center", confidence = 0.85f)
            ),
            analysisNotes = "Mock response"
        )
    }
}
```

## Optimization Tips

### 1. Image Quality vs Size

Current: 85% JPEG quality

**Trade-offs:**
- Higher quality → larger file → slower upload
- Lower quality → smaller file → less detail

**Recommendation:** 80-85% is optimal

### 2. Image Resolution

Current: 1280×720

**Trade-offs:**
- Higher resolution → more detail → better accuracy
- Lower resolution → faster processing → cheaper API usage

**Recommendation:** Test with your specific use case

### 3. Prompt Length

- Shorter prompts = faster processing
- Longer prompts = more context
- Current prompts: ~300-400 tokens (good balance)

### 4. Batch Processing

For multiple objects:
- Option A: Multiple API calls (slower, more accurate)
- Option B: Single call with all objects (faster, less detailed)

Current implementation uses Option A for better accuracy.

## Debugging

### Enable Request Logging

```kotlin
// In GeminiClient
AppLogger.debug(TAG, "Request: $requestBody")
AppLogger.debug(TAG, "Response: $responseBody")
```

### View in Logcat

```bash
adb logcat -s ARDimension:GeminiClient
```

### Common Issues

**Issue:** "Parse failed: Invalid JSON"
**Solution:** API returned markdown. Parser now handles this automatically.

**Issue:** "API Error: 429"
**Solution:** Rate limit exceeded. Reduce frame rate or add delays.

**Issue:** "Room dimensions unreasonably large"
**Solution:** Add validation in `parseRoomDimensions()`:
```kotlin
if (length > 100 || width > 100 || height > 50) {
    return null // Reject unrealistic dimensions
}
```

## Future Enhancements

### 1. Streaming Responses

Gemini supports streaming for faster perceived performance:
```kotlin
suspend fun analyzeSceneStreaming(imageBitmap: Bitmap): Flow<GeminiResponse>
```

### 2. Multi-turn Conversations

For refinement:
```kotlin
// First turn: analyze scene
// Second turn: "Focus on the table and measure it"
```

### 3. Cached Responses

Avoid re-analyzing similar frames:
```kotlin
val cache = LruCache<String, GeminiResponse>(maxSize = 10)
```

### 4. Custom Models

Train custom Gemini models for specific room types or object categories.

## Resources

### Official Documentation

- Gemini API Docs: https://ai.google.dev/docs
- Vision API Guide: https://ai.google.dev/tutorials/vision_quickstart
- API Reference: https://ai.google.dev/api/rest/v1beta/models

### Example Projects

- Gemini Android Samples: https://github.com/google/generative-ai-android
- Vision AI Samples: https://github.com/google/generative-ai-docs

### Support

- Stack Overflow: Tag `gemini-api`
- Google AI Forum: https://discuss.ai.google.dev/

## Conclusion

The Gemini Vision API integration in AR Dimension provides:
- **Intelligent scene understanding** without manual calibration
- **Context-aware dimension estimation** using visual cues
- **Robust error handling** with retries and validation
- **Type-safe responses** via sealed classes

By combining Gemini's AI with ARCore's spatial tracking, we create accurate, user-friendly AR measurements.
