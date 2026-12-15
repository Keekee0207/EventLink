package com.eventlink.network

import android.content.Context
import com.eventlink.model.ParsedContact
import com.eventlink.model.Person
import com.eventlink.util.LocalContactParser
import com.eventlink.util.LocalExpertSearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Play Store-safe AI Service.
 * No API keys are embedded in the APK. All AI requests (voice parsing and semantic search)
 * are routed through the EventLink Groq backend proxy, which handles key rotation across
 * free-tier Groq keys, with instant on-device fallback if offline.
 */
object GeminiService {

    private const val PREFS_NAME = "eventlink_prefs"
    private const val KEY_API_KEY = "gemini_api_key"
    private const val KEY_BACKEND_URL = "eventlink_backend_url"

    // Default Android Emulator host -> local Node.js Groq backend (port 5000).
    // Update this in SharedPreferences or here to your deployed HTTPS backend URL for Play Store release.
    private const val DEFAULT_BACKEND_URL = "http://10.0.2.2:5000"

    fun getApiKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_API_KEY, "") ?: ""
    }

    fun saveApiKey(context: Context, apiKey: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_API_KEY, apiKey.trim()).apply()
    }

    fun getBackendUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_BACKEND_URL, "") ?: ""
        return if (saved.isNotBlank()) saved.trimEnd('/') else DEFAULT_BACKEND_URL
    }

    /**
     * Parses a raw voice note transcript via the Groq backend into structured ParsedContact fields.
     * Falls back to LocalContactParser if the backend is unreachable.
     */
    suspend fun parseVoiceNote(context: Context, transcript: String): Result<ParsedContact> = withContext(Dispatchers.IO) {
        try {
            val backendUrl = getBackendUrl(context)
            val payload = JSONObject().apply {
                put("transcript", transcript)
            }
            val response = postJson("$backendUrl/api/ai/parse", payload)
            val json = JSONObject(response)
            val parsedObj = json.optJSONObject("parsed")
            if (parsedObj != null) {
                return@withContext Result.success(
                    ParsedContact(
                        name = parsedObj.optString("name", ""),
                        designation = parsedObj.optString("designation", ""),
                        skills = parsedObj.optString("skills", ""),
                        description = parsedObj.optString("description", transcript),
                        phone = parsedObj.optString("phone", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Graceful on-device fallback
        val local = LocalContactParser.parseVoiceTranscript(transcript)
        Result.success(local)
    }

    /**
     * Searches through event contacts via the Groq backend to find conceptual matches.
     * Falls back to LocalExpertSearchEngine if the backend is unreachable.
     */
    suspend fun searchExperts(context: Context, query: String, people: List<Person>): Result<String> = withContext(Dispatchers.IO) {
        if (people.isNotEmpty()) {
            try {
                val backendUrl = getBackendUrl(context)
                val peopleArray = JSONArray()
                people.forEach { person ->
                    peopleArray.put(JSONObject().apply {
                        put("name", person.name)
                        put("designation", person.designation)
                        put("description", person.description)
                        put("linkedinUrl", person.linkedinUrl)
                        put("contactNumber", person.contactNumber)
                        put("tags", JSONArray())
                    })
                }
                val payload = JSONObject().apply {
                    put("query", query)
                    put("people", peopleArray)
                }
                val response = postJson("$backendUrl/api/ai/search", payload)
                val json = JSONObject(response)
                val resultText = json.optString("result", "")
                if (resultText.isNotBlank()) {
                    return@withContext Result.success(resultText)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Graceful on-device fallback
        LocalExpertSearchEngine.search(query, people)
    }

    /**
     * Generates a human, storytelling-style LinkedIn post for an event and lists people to tag.
     */
    suspend fun generateLinkedInPost(
        context: Context,
        eventTitle: String,
        eventDate: String,
        eventLocation: String,
        eventDescription: String,
        people: List<Person>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val backendUrl = getBackendUrl(context)
            val peopleArray = JSONArray()
            people.forEach { person ->
                peopleArray.put(JSONObject().apply {
                    put("name", person.name)
                    put("designation", person.designation)
                    put("description", person.description)
                    put("linkedinUrl", person.linkedinUrl)
                })
            }
            val payload = JSONObject().apply {
                put("eventTitle", eventTitle)
                put("eventDate", eventDate)
                put("eventLocation", eventLocation)
                put("eventDescription", eventDescription)
                put("people", peopleArray)
            }
            val response = postJson("$backendUrl/api/ai/linkedin-post", payload)
            val json = JSONObject(response)
            val postText = json.optString("post", "")
            if (postText.isNotBlank()) {
                return@withContext Result.success(postText)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Graceful on-device storytelling fallback
        val fallback = buildString {
            append("Just wrapped up an inspiring time at $eventTitle")
            if (eventLocation.isNotBlank()) append(" in $eventLocation")
            append(".\n\n")
            if (eventDescription.isNotBlank()) {
                append("$eventDescription\n\n")
            }
            if (people.isNotEmpty()) {
                append("What made the event truly memorable were the conversations. Great connecting with ${people.joinToString(", ") { it.name }} and exchanging ideas on what we are building next.\n\n")
                append("People to Tag:\n")
                people.forEach { p ->
                    append("- ${p.name}")
                    if (p.designation.isNotBlank()) append(" (${p.designation})")
                    if (p.linkedinUrl.isNotBlank()) append(" - ${p.linkedinUrl}")
                    append("\n")
                }
            } else {
                append("Grateful for the energy, ideas, and new connections made along the way.")
            }
        }.trim()
        Result.success(fallback)
    }

    private fun postJson(endpoint: String, body: JSONObject): String {
        val url = URL(endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.doOutput = true

        OutputStreamWriter(conn.outputStream).use { writer ->
            writer.write(body.toString())
            writer.flush()
        }

        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val reader = BufferedReader(InputStreamReader(stream))
        val response = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            response.append(line)
        }
        reader.close()

        if (status !in 200..299) {
            throw Exception("Backend HTTP $status: $response")
        }
        return response.toString()
    }
}
