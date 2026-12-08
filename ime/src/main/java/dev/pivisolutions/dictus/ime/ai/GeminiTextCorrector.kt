package dev.pivisolutions.dictus.ime.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.net.HttpURLConnection
import java.net.URL

/**
 * The Gemini text actions the keyboard's toolbar offers, and the client that runs them.
 *
 * The request is a plain HTTPS call to the `generateContent` endpoint, so the keyboard module
 * needs no HTTP dependency. Only the text the user already typed leaves the device, and only
 * when they tap one of the two actions; the API key lives in DataStore, set in the app.
 */
object GeminiTextCorrector {

    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"

    /** The two actions a toolbar button maps to. */
    enum class Action(val instruction: (String) -> String) {
        FIX({ language ->
            "Correct the spelling, grammar and punctuation of the following $language text. " +
                "Reply with the corrected text only, preserving the original wording, line breaks " +
                "and the language. Do not add explanations.\n\n"
        }),
        IMPROVE({ language ->
            "Rewrite the following $language text so it is clear, concise and well styled. " +
                "Reply with the rewritten text only, in the same language, preserving line breaks. " +
                "Do not add explanations.\n\n"
        }),
    }

    /**
     * Runs [action] over [text], or null on any failure: the toolbar keeps the editor untouched,
     * and the service tells the user the request failed.
     */
    suspend fun run(apiKey: String, action: Action, text: String, languageCode: String): String? =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank() || text.isBlank()) return@withContext null
            try {
                val language = languageName(languageCode)
                val body = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", action.instruction(language) + text)),
                            ),
                        ),
                    )
                    put(
                        "generationConfig",
                        JSONObject().put("temperature", 0.2),
                    )
                }
                val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 10_000
                    connection.readTimeout = 30_000
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setRequestProperty("x-goog-api-key", apiKey)
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val stream = if (connection.responseCode in 200..299) {
                        connection.inputStream
                    } else {
                        Timber.w("Gemini request failed: HTTP %d", connection.responseCode)
                        null
                    } ?: return@withContext null
                    val response = stream.bufferedReader().use { it.readText() }
                    extractText(response)
                } finally {
                    connection.disconnect()
                }
            } catch (error: Exception) {
                Timber.w(error, "Gemini request error")
                null
            }
        }

    /** The first candidate's concatenated text parts, or null when the response has none. */
    internal fun extractText(response: String): String? = try {
        val candidates = JSONObject(response).optJSONArray("candidates") ?: return null
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        buildString {
            for (index in 0 until parts.length()) {
                append(parts.optJSONObject(index)?.optString("text").orEmpty())
            }
        }.trim().takeIf { it.isNotEmpty() }
    } catch (error: Exception) {
        Timber.w(error, "Gemini response unreadable")
        null
    }

    private fun languageName(code: String): String = when (code) {
        "uk" -> "Ukrainian"
        "ru" -> "Russian"
        else -> "English"
    }
}
