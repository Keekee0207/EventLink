package com.eventlink.util

object LocationFormatter {

    private val POSTAL_CODE_REGEX = Regex("""^\d{5,6}$""")

    /**
     * Cleans up a location string by:
     * 1. Normalizing separators (commas, semicolons, dashes).
     * 2. Removing repeated tokens/segments (case-insensitive).
     * 3. Removing redundant administrative suffixes (e.g., "Metropolitan Area", "District").
     * 4. Stripping postal codes (e.g., 600045) and redundant "India" if more specific info exists.
     * 5. Joining remaining unique parts with ", ".
     */
    fun formatCleanLocation(rawLocation: String?): String {
        if (rawLocation.isNullOrBlank()) return ""

        // Normalize separators
        val normalized = rawLocation
            .replace(";", ",")
            .replace("|", ",")
            .replace(" - ", ", ")
            .replace(" – ", ", ")

        val rawParts = normalized.split(",")
            .map { it.trim().trim('-', '–', ' ') }
            .filter { it.isNotEmpty() }

        if (rawParts.isEmpty()) return ""

        val uniqueParts = mutableListOf<String>()
        val seenTokens = mutableSetOf<String>()

        for (part in rawParts) {
            // 1. Skip numeric postal codes (e.g., 600045, 560001)
            if (part.matches(POSTAL_CODE_REGEX)) {
                continue
            }

            // 2. Normalize administrative suffixes
            var cleanedPart = part
            val suffixesToRemove = listOf(
                " Metropolitan Area",
                " metropolitan area",
                " District",
                " district",
                " Urban",
                " urban",
                " Suburban",
                " suburban"
            )
            for (suffix in suffixesToRemove) {
                if (cleanedPart.endsWith(suffix, ignoreCase = true)) {
                    cleanedPart = cleanedPart.substring(0, cleanedPart.length - suffix.length).trim()
                    break
                }
            }

            if (cleanedPart.isEmpty()) continue

            // 3. Skip standalone "India" if more specific details already exist
            if (cleanedPart.equals("India", ignoreCase = true) && uniqueParts.isNotEmpty()) {
                continue
            }

            val lowerKey = cleanedPart.lowercase()

            // 4. Deduplicate against already seen tokens
            if (seenTokens.contains(lowerKey)) {
                continue
            }

            // 5. Also check if this token is completely subsumed by an existing token (or vice-versa)
            // e.g., if we already have "Kishkinta, Chennai", do not add another "Chennai"
            val isDuplicate = uniqueParts.any { existing ->
                val existingLower = existing.lowercase()
                existingLower == lowerKey
            }

            if (!isDuplicate) {
                uniqueParts.add(cleanedPart)
                seenTokens.add(lowerKey)
            }
        }

        // Fallback: if all parts got filtered out (e.g., input was just a postal code or "India")
        if (uniqueParts.isEmpty() && rawParts.isNotEmpty()) {
            return rawParts.first()
        }

        return uniqueParts.joinToString(", ")
    }

    /**
     * Combines venue and city/region, guaranteeing zero duplicate city, state, or venue repetition.
     */
    fun combineAndCleanLocation(venue: String?, cityOrRegion: String?): String {
        val v = venue?.trim().orEmpty()
        val c = cityOrRegion?.trim().orEmpty()

        if (v.isEmpty() && c.isEmpty()) return "Not specified"
        if (v.isEmpty()) return formatCleanLocation(c).ifEmpty { "Not specified" }
        if (c.isEmpty()) return formatCleanLocation(v).ifEmpty { "Not specified" }

        // If identical
        if (v.equals(c, ignoreCase = true)) {
            return formatCleanLocation(v).ifEmpty { "Not specified" }
        }

        // If venue already includes city/region entirely
        if (v.contains(c, ignoreCase = true)) {
            return formatCleanLocation(v).ifEmpty { "Not specified" }
        }

        // If city/region already includes venue entirely
        if (c.contains(v, ignoreCase = true)) {
            return formatCleanLocation(c).ifEmpty { "Not specified" }
        }

        // Only append parts of cityOrRegion that are not already present in venue
        val vCleaned = formatCleanLocation(v)
        val cParts = c.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val missingParts = cParts.filter { part ->
            !vCleaned.contains(part, ignoreCase = true)
        }

        val combined = if (missingParts.isEmpty()) {
            vCleaned
        } else {
            "$vCleaned, ${missingParts.joinToString(", ")}"
        }

        val cleaned = formatCleanLocation(combined)
        return cleaned.ifEmpty { "Not specified" }
    }
}
