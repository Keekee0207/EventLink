package com.eventlink.network

import com.eventlink.model.ParsedContact
import com.eventlink.model.Person
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiService {

    // Note: Recommended to load from buildConfig or securely via backend proxy
    private const val API_KEY = "YOUR_GEMINI_API_KEY"
    private const val GEMINI_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"

    /**
     * Parses a raw voice note transcript using Gemini into structured ParsedContact fields.
     */
    suspend fun parseVoiceNote(transcript: String): Result<ParsedContact> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
                You are an AI assistant for a networking app. 
                Extract structured contact information from the following user voice note transcript:
                
                Transcript: "$transcript"
                
                Respond ONLY with a valid JSON object matching this schema:
                {
                  "name": "Full Name of the person met (or empty string if not mentioned)",
                  "designation": "Job title, company, or role",
                  "skills": "Comma separated key skills or expertise mentioned",
                  "description": "Short summary of what they do, project details, or work background"
                }
            """.trimIndent()

            val jsonResponse = callGeminiApi(prompt)
            val jsonObject = JSONObject(jsonResponse)
            val candidates = jsonObject.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val content = candidates.getJSONObject(0).getJSONObject("content")
                val text = content.getJSONArray("parts").getJSONObject(0).getString("text")
                
                // Clean potential markdown code blocks in Gemini response
                val cleanJson = text.replace("```json", "").replace("```", "").trim()
                val parsed = JSONObject(cleanJson)

                val name = parsed.optString("name", "")
                val designation = parsed.optString("designation", "")
                val skills = parsed.optString("skills", "")
                val description = parsed.optString("description", "")

                Result.success(ParsedContact(name = name, designation = designation, skills = skills, description = description))
            } else {
                Result.failure(Exception("No response content from Gemini."))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Searches through event contacts using Gemini to find people matching an intent/query.
     */
    suspend fun searchExperts(query: String, people: List<Person>): Result<String> = withContext(Dispatchers.IO) {
        try {
            val peopleListString = people.joinToString("\n") { person ->
                "- Name: ${person.name}, Role: ${person.designation}, Details: ${person.description}, LinkedIn: ${person.linkedinUrl}, Phone: ${person.contactNumber}"
            }

            val prompt = """
                User query: "$query"
                
                List of people met at past events:
                $peopleListString
                
                Identify the best match(es) from the list above. Explain why they are a good match, what work they do, and provide their contact/LinkedIn details so the user can reach out.
            """.trimIndent()

            val jsonResponse = callGeminiApi(prompt)
            val jsonObject = JSONObject(jsonResponse)
            val candidates = jsonObject.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val text = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                Result.success(text)
            } else {
                Result.failure(Exception("No matches found."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun callGeminiApi(promptText: String): String {
        val url = URL("$GEMINI_URL?key=$API_KEY")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        val requestBody = JSONObject().apply {
            val contentsArr = org.json.JSONArray().apply {
                val contentObj = JSONObject().apply {
                    val partsArr = org.json.JSONArray().apply {
                        val partObj = JSONObject().apply {
                            put("text", promptText)
                        }
                        put(partObj)
                    }
                    put("parts", partsArr)
                }
                put(contentObj)
            }
            put("contents", contentsArr)
        }

        OutputStreamWriter(conn.outputStream).use { writer ->
            writer.write(requestBody.toString())
            writer.flush()
        }

        val responseCode = conn.responseCode
        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    response.append(line)
                }
                return response.toString()
            }
        } else {
            throw Exception("API call failed with HTTP status code: $responseCode")
        }
    }
}
