package com.ardimension.gemini

import android.graphics.Bitmap
import com.ardimension.data.model.RoomDimensions
import com.ardimension.util.AppLogger
import com.ardimension.util.BitmapUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Client for interacting with Google Gemini Vision API.
 * Handles image analysis for scene understanding and object measurement.
 *
 * @property apiKey The Gemini API key for authentication
 */
class GeminiClient(private val apiKey: String) {

    companion object {
        private const val TAG = "GeminiClient"
        private const val TIMEOUT_SECONDS = 5L
        private const val MAX_RETRIES = 2
        private const val GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"
        private const val RETRY_DELAY_MS = 1000L
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    /**
     * Analyzes a full scene image to detect room dimensions and visible objects.
     *
     * @param imageBitmap The camera frame to analyze
     * @return GeminiResponse containing scene analysis or error
     */
    suspend fun analyzeScene(imageBitmap: Bitmap): GeminiResponse {
        return try {
            AppLogger.debug(TAG, "Starting scene analysis")
            val base64Image = BitmapUtils.bitmapToBase64(imageBitmap)

            if (base64Image.isEmpty()) {
                return GeminiResponse.Error("Failed to encode image", -1)
            }

            val prompt = PromptGenerator.generateSceneAnalysisPrompt()
            val response = callGeminiApiWithRetry(base64Image, prompt, MAX_RETRIES)

            AppLogger.debug(TAG, "Scene analysis response received")
            ResponseParser.parseSceneAnalysis(response)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Scene analysis failed", e)
            GeminiResponse.Error("Analysis failed: ${e.message}", -1)
        }
    }

    /**
     * Analyzes a specific object region to estimate its dimensions.
     *
     * @param objectRegion Cropped image containing the object to measure
     * @param roomContext Optional room dimensions to provide scale context
     * @return GeminiResponse containing object analysis or error
     */
    suspend fun analyzeObject(
        objectRegion: Bitmap,
        roomContext: RoomDimensions? = null
    ): GeminiResponse {
        return try {
            AppLogger.debug(TAG, "Starting object analysis")
            val base64Image = BitmapUtils.bitmapToBase64(objectRegion)

            if (base64Image.isEmpty()) {
                return GeminiResponse.Error("Failed to encode object image", -2)
            }

            val prompt = PromptGenerator.generateObjectAnalysisPrompt(roomContext)
            val response = callGeminiApiWithRetry(base64Image, prompt, MAX_RETRIES)

            AppLogger.debug(TAG, "Object analysis response received")
            ResponseParser.parseObjectAnalysis(response)
        } catch (e: Exception) {
            AppLogger.error(TAG, "Object analysis failed", e)
            GeminiResponse.Error("Object analysis failed: ${e.message}", -2)
        }
    }

    /**
     * Calls the Gemini API with exponential backoff retry logic.
     *
     * @param base64Image Base64-encoded image data
     * @param prompt The analysis prompt
     * @param retriesLeft Number of retries remaining
     * @return JSON response string from the API
     * @throws Exception if all retries are exhausted or unrecoverable error occurs
     */
    private suspend fun callGeminiApiWithRetry(
        base64Image: String,
        prompt: String,
        retriesLeft: Int
    ): String {
        return try {
            callGeminiApi(base64Image, prompt)
        } catch (e: Exception) {
            if (retriesLeft > 0) {
                val delayMs = RETRY_DELAY_MS * (MAX_RETRIES - retriesLeft + 1)
                AppLogger.debug(TAG, "Retrying API call after ${delayMs}ms. Retries left: $retriesLeft")
                delay(delayMs)
                callGeminiApiWithRetry(base64Image, prompt, retriesLeft - 1)
            } else {
                AppLogger.error(TAG, "All retries exhausted", e)
                throw e
            }
        }
    }

    /**
     * Makes a single API call to Gemini Vision API with timeout enforcement.
     *
     * @param base64Image Base64-encoded image data
     * @param prompt The analysis prompt
     * @return JSON response string from the API
     * @throws Exception if network error, timeout, or API error occurs
     */
    private suspend fun callGeminiApi(base64Image: String, prompt: String): String {
        return withTimeout(TIMEOUT_SECONDS * 1000) {
            try {
                val requestBody = buildRequestBody(base64Image, prompt)
                val url = "$GEMINI_API_URL?key=$apiKey"

                val request = Request.Builder()
                    .url(url)
                    .post(requestBody)
                    .addHeader("Content-Type", "application/json")
                    .build()

                AppLogger.debug(TAG, "Sending request to Gemini API")

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string() ?: ""

                if (!response.isSuccessful) {
                    AppLogger.error(TAG, "API request failed: ${response.code} - $responseBody")
                    throw Exception("API Error: ${response.code} - $responseBody")
                }

                AppLogger.debug(TAG, "API request successful")
                extractTextFromResponse(responseBody)
            } catch (e: Exception) {
                AppLogger.error(TAG, "API call failed", e)
                throw e
            }
        }
    }

    /**
     * Builds the JSON request body for Gemini API.
     *
     * @param base64Image Base64-encoded image data
     * @param prompt The text prompt for analysis
     * @return RequestBody for OkHttp
     */
    private fun buildRequestBody(base64Image: String, prompt: String): okhttp3.RequestBody {
        val json = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64Image)
                            })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.4)
                put("topK", 32)
                put("topP", 1)
                put("maxOutputTokens", 2048)
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        return json.toString().toRequestBody(mediaType)
    }

    /**
     * Extracts the text content from Gemini API response.
     *
     * @param responseBody Raw JSON response from API
     * @return Extracted text content
     * @throws Exception if response format is unexpected
     */
    private fun extractTextFromResponse(responseBody: String): String {
        try {
            val json = JSONObject(responseBody)
            val candidates = json.getJSONArray("candidates")

            if (candidates.length() == 0) {
                throw Exception("No candidates in response")
            }

            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")

            if (parts.length() == 0) {
                throw Exception("No parts in response")
            }

            val textPart = parts.getJSONObject(0)
            return textPart.getString("text")
        } catch (e: Exception) {
            AppLogger.error(TAG, "Failed to extract text from response", e)
            throw Exception("Failed to parse API response: ${e.message}")
        }
    }
}
