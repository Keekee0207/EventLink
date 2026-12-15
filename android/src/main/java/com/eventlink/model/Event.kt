package com.eventlink.model

import java.util.UUID

/**
 * Data model representing an event/conference.
 */
data class Event(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: String,
    val location: String = "",
    val description: String = "",
    val peopleCount: Int = 0
)
