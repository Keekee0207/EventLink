package com.eventlink.repository

import android.content.Context
import com.eventlink.model.Event
import com.eventlink.model.Person
import com.eventlink.util.LocationFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

object EventLinkRepository {
    private const val PREFS_NAME = "eventlink_user_storage"
    private const val KEY_EVENTS_JSON = "saved_events_json"
    private const val KEY_PEOPLE_JSON = "saved_people_json"

    private val _events = MutableStateFlow<List<Event>>(emptyList())
    val events: StateFlow<List<Event>> = _events

    private val _people = MutableStateFlow<List<Person>>(emptyList())
    val people: StateFlow<List<Person>> = _people

    private var isInitialized = false

    /**
     * Initializes repository and loads events and contacts saved in device private storage.
     */
    fun init(context: Context) {
        if (isInitialized) return
        isInitialized = true

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. Load Events
        val eventsJsonStr = prefs.getString(KEY_EVENTS_JSON, null)
        if (!eventsJsonStr.isNullOrBlank()) {
            try {
                val jsonArr = JSONArray(eventsJsonStr)
                val loadedEvents = mutableListOf<Event>()
                var hasCleanedAny = false
                for (i in 0 until jsonArr.length()) {
                    val obj = jsonArr.getJSONObject(i)
                    val rawLocation = obj.optString("location", "")
                    val cleanedLocation = LocationFormatter.formatCleanLocation(rawLocation).ifEmpty { rawLocation }
                    if (cleanedLocation != rawLocation) {
                        hasCleanedAny = true
                    }
                    loadedEvents.add(
                        Event(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            date = obj.optString("date", "Today"),
                            location = cleanedLocation,
                            description = obj.optString("description", ""),
                            peopleCount = obj.optInt("peopleCount", 0)
                        )
                    )
                }
                _events.value = loadedEvents
                if (hasCleanedAny) {
                    saveEvents(context, loadedEvents)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Load People Contacts
        val peopleJsonStr = prefs.getString(KEY_PEOPLE_JSON, null)
        if (!peopleJsonStr.isNullOrBlank()) {
            try {
                val jsonArr = JSONArray(peopleJsonStr)
                val loadedPeople = mutableListOf<Person>()
                for (i in 0 until jsonArr.length()) {
                    val obj = jsonArr.getJSONObject(i)
                    val tagsArr = obj.optJSONArray("tags")
                    val tagsList = mutableListOf<String>()
                    if (tagsArr != null) {
                        for (j in 0 until tagsArr.length()) {
                            tagsList.add(tagsArr.getString(j))
                        }
                    }

                    fun sanitizeStr(key: String): String? {
                        val str = obj.optString(key, "")
                        return if (str.isBlank() || str.equals("null", ignoreCase = true)) null else str
                    }

                    loadedPeople.add(
                        Person(
                            id = obj.getString("id"),
                            eventId = obj.getString("eventId"),
                            name = obj.getString("name"),
                            designation = obj.optString("designation", ""),
                            linkedinUrl = obj.optString("linkedinUrl", ""),
                            description = obj.optString("description", ""),
                            contactNumber = obj.optString("contactNumber", ""),
                            photoUri = sanitizeStr("photoUri"),
                            voiceTranscript = sanitizeStr("voiceTranscript"),
                            tags = tagsList
                        )
                    )
                }
                _people.value = loadedPeople
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun addEvent(context: Context, event: Event) {
        val cleanedEvent = event.copy(
            location = LocationFormatter.formatCleanLocation(event.location).ifEmpty { event.location }
        )
        val updated = _events.value + cleanedEvent
        _events.value = updated
        saveEvents(context, updated)
    }

    fun deleteEvent(context: Context, eventId: String) {
        val updatedEvents = _events.value.filter { it.id != eventId }
        val updatedPeople = _people.value.filter { it.eventId != eventId }
        _events.value = updatedEvents
        _people.value = updatedPeople
        saveEvents(context, updatedEvents)
        savePeople(context, updatedPeople)
    }

    fun addPerson(context: Context, person: Person) {
        val updatedPeople = _people.value + person
        _people.value = updatedPeople
        savePeople(context, updatedPeople)

        // Update event people count
        val updatedEvents = _events.value.map { event ->
            if (event.id == person.eventId) {
                event.copy(peopleCount = event.peopleCount + 1)
            } else {
                event
            }
        }
        _events.value = updatedEvents
        saveEvents(context, updatedEvents)
    }

    fun deletePerson(context: Context, personId: String) {
        val targetPerson = _people.value.find { it.id == personId } ?: return
        val updatedPeople = _people.value.filter { it.id != personId }
        _people.value = updatedPeople
        savePeople(context, updatedPeople)

        // Decrement event people count
        val updatedEvents = _events.value.map { event ->
            if (event.id == targetPerson.eventId && event.peopleCount > 0) {
                event.copy(peopleCount = event.peopleCount - 1)
            } else {
                event
            }
        }
        _events.value = updatedEvents
        saveEvents(context, updatedEvents)
    }

    fun getPeopleForEvent(eventId: String): List<Person> {
        return _people.value.filter { it.eventId == eventId }
    }

    private fun saveEvents(context: Context, list: List<Event>) {
        try {
            val jsonArr = JSONArray()
            list.forEach { event ->
                val obj = JSONObject().apply {
                    put("id", event.id)
                    put("title", event.title)
                    put("date", event.date)
                    put("location", event.location)
                    put("description", event.description)
                    put("peopleCount", event.peopleCount)
                }
                jsonArr.put(obj)
            }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_EVENTS_JSON, jsonArr.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun savePeople(context: Context, list: List<Person>) {
        try {
            val jsonArr = JSONArray()
            list.forEach { person ->
                val obj = JSONObject().apply {
                    put("id", person.id)
                    put("eventId", person.eventId)
                    put("name", person.name)
                    put("designation", person.designation)
                    put("linkedinUrl", person.linkedinUrl)
                    put("description", person.description)
                    put("contactNumber", person.contactNumber)
                    put("photoUri", person.photoUri ?: "")
                    put("voiceTranscript", person.voiceTranscript ?: "")
                    val tagsArr = JSONArray()
                    person.tags.forEach { tagsArr.put(it) }
                    put("tags", tagsArr)
                }
                jsonArr.put(obj)
            }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_PEOPLE_JSON, jsonArr.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
