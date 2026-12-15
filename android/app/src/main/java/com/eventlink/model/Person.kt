package com.eventlink.model

import java.util.UUID

/**
 * Data model representing a person met at an event.
 */
data class Person(
    val id: String = UUID.randomUUID().toString(),
    val eventId: String,
    val name: String,
    val designation: String = "",
    val linkedinUrl: String = "",
    val description: String = "",
    val contactNumber: String = "",
    val photoUri: String? = null,
    val voiceTranscript: String? = null,
    val tags: List<String> = emptyList()
)

/**
 * Structured contact object extracted from Gemini AI voice parsing.
 */
data class ParsedContact(
    val name: String = "",
    val designation: String = "",
    val skills: String = "",
    val description: String = "",
    val phone: String = ""
)
