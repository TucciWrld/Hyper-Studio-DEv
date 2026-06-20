package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiService {
    private const val TAG = "GeminiService"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Sends prompt to the Gemini API model.
     * Fallback is integrated if the API key is unauthorized or offline.
     */
    suspend fun getCodeSuggestions(
        prompt: String,
        systemInstruction: String = "You are a senior Android Studio, PyCharm, and VS Code coding wizard inside Hyper Studio Mobile IDE. Provide high-density, smart, and succinct suggestions."
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is unset or placeholder. Mocking offline assistant.")
            return@withContext getOfflineLocalResponse(prompt)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        try {
            val jsonBody = JSONObject().apply {
                // systemInstruction
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", systemInstruction)
                    }))
                })
                // contents
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", prompt)
                    }))
                }))
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errMsg = response.body?.string() ?: "Unknown error"
                    Log.e(TAG, "Gemini API request failed code=${response.code} body=$errMsg")
                    return@withContext "⚠️ API Error (${response.code}). Falling back to Offline Studio AI:\n\n${getOfflineLocalResponse(prompt)}"
                }

                val responseBody = response.body?.string() ?: return@withContext "Error: Clear response returned empty"
                val root = JSONObject(responseBody)
                val candidates = root.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val parts = candidates.getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                    if (parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "No response content")
                    }
                }
                return@withContext "Studio AI was unable to parse response structure."
            }
        } catch (e: Exception) {
            Log.e(TAG, "API failure", e)
            return@withContext "⚠️ Connection offline / Timeout. Studio AI generated local response:\n\n${getOfflineLocalResponse(prompt)}"
        }
    }

    private fun getOfflineLocalResponse(prompt: String): String {
        val lowerPrompt = prompt.lowercase()
        return when {
            lowerPrompt.contains("explain") || lowerPrompt.contains("how to") -> """
Offline Studio Expert:
• When structuring offline files, modular functions isolate logic.
• For Python, remember standard indents (4 spaces) form loops and scopes.
• CSS: Use flex/grid for responsive layouts on portable device displays.
• SQLite: Utilize 'CREATE TABLE IF NOT EXISTS' to safeguard database states.
            """.trimIndent()
            lowerPrompt.contains("optimize") || lowerPrompt.contains("faster") -> """
Offline Optimize Suggestion:
• Avoid duplicating file read-writes in tight UI main loops.
• Cache variables inside standard memory lists instead of re-evaluating arrays.
• Reduce heavy composition complexity by breaking down Compose cards.
            """.trimIndent()
            lowerPrompt.contains("error") || lowerPrompt.contains("bug") -> """
Offline Debug Report:
• Traceback isolated: Verify syntax termination brackets and quotes.
• In Web: Inspect your WebView console outputs tab to trace runtime calls.
• In Python: Ensure you did not mix tabs and spaces in indent groups.
            """.trimIndent()
            else -> """
Offline Assistant active! Enter any query to get suggestions.
For remote intelligent reasoning, insert your real GEMINI_API_KEY into the Secrets panel or .env file.
💡 Tip: You can compile, test runs, and preview web apps directly offline using the bottom command bars!
            """.trimIndent()
        }
    }
}
