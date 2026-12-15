package com.eventlink.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

data class OcrCardResult(
    val name: String = "",
    val designation: String = "",
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val rawText: String = ""
)

object BusinessCardOcrHelper {

    fun extractFromUri(
        context: Context,
        imageUri: Uri,
        onSuccess: (OcrCardResult) -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    onSuccess(parseCardText(visionText.text))
                }
                .addOnFailureListener { e ->
                    onError(e)
                }
        } catch (e: Exception) {
            onError(e)
        }
    }

    fun parseCardText(rawText: String): OcrCardResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
        val phoneRegex = Regex("(\\+?\\d[\\d\\s-]{7,15}\\d)")

        val email = emailRegex.find(rawText)?.value ?: ""
        val phone = phoneRegex.find(rawText)?.value?.trim() ?: ""

        val roleKeywords = listOf(
            "engineer", "developer", "founder", "ceo", "cto", "manager",
            "director", "designer", "lead", "architect", "analyst", "consultant"
        )
        val companyKeywords = listOf("inc", "llc", "ltd", "labs", "tech", "studio", "corp", "solutions", "ai")

        var name = ""
        var designation = ""
        var company = ""

        for (line in lines) {
            val lower = line.lowercase()
            if (line.contains("@") || phoneRegex.matches(line) || lower.startsWith("http") || lower.startsWith("www")) {
                continue
            }
            if (designation.isBlank() && roleKeywords.any { lower.contains(it) }) {
                designation = line
            } else if (company.isBlank() && companyKeywords.any { lower.contains(it) }) {
                company = line
            } else if (name.isBlank() && line.split(" ").size in 1..4) {
                name = line
            }
        }

        return OcrCardResult(
            name = name,
            designation = designation,
            company = company,
            email = email,
            phone = phone,
            rawText = rawText
        )
    }
}
