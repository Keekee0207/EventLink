package com.eventlink.repository

import com.eventlink.model.Event
import com.eventlink.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object EventLinkRepository {
    private val _events = MutableStateFlow<List<Event>>(
        listOf(
            Event(id = "1", title = "AI Developer Summit 2026", date = "Sep 15, 2026", location = "Bangalore", description = "Global conference on Generative AI and LLM agents.", peopleCount = 2),
            Event(id = "2", title = "Tech Founders Meetup", date = "Aug 28, 2026", location = "Hyderabad", description = "Networking meetup for startup founders and investors.", peopleCount = 1)
        )
    )
    val events: StateFlow<List<Event>> = _events

    private val _people = MutableStateFlow<List<Person>>(
        listOf(
            Person(
                id = "p1",
                eventId = "1",
                name = "Ankit Sharma",
                designation = "Lead AI Engineer at TechCorp",
                linkedinUrl = "https://linkedin.com/in/ankit-ai",
                description = "Building RAG systems, multi-agent frameworks, and vector search engines. Looking for backend collaborators.",
                contactNumber = "+91 98765 43210",
                tags = listOf("AI Engineer", "RAG", "Python")
            ),
            Person(
                id = "p2",
                eventId = "1",
                name = "Priya Varma",
                designation = "Product Manager at CloudScale",
                linkedinUrl = "https://linkedin.com/in/priya-varma",
                description = "Focused on developer experience and API design for cloud platforms.",
                contactNumber = "+91 91234 56789",
                tags = listOf("Product Manager", "Cloud", "APIs")
            )
        )
    )
    val people: StateFlow<List<Person>> = _people

    fun addEvent(event: Event) {
        _events.value = _events.value + event
    }

    fun addPerson(person: Person) {
        _people.value = _people.value + person
        // Update event people count
        _events.value = _events.value.map { event ->
            if (event.id == person.eventId) {
                event.copy(peopleCount = event.peopleCount + 1)
            } else {
                event
            }
        }
    }

    fun getPeopleForEvent(eventId: String): List<Person> {
        return _people.value.filter { it.eventId == eventId }
    }
}
