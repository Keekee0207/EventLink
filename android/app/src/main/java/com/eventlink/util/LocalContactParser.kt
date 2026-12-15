package com.eventlink.util

import com.eventlink.model.ParsedContact
import java.util.Locale

/**
 * High-speed offline Natural Language Processing (NLP) entity extraction engine.
 * Parses spoken voice notes directly on the Android device without any external API keys or network latency.
 */
object LocalContactParser {

    private val PHONE_REGEX = Regex("""(?:\+?91[\-\s]?)?[6-9]\d{9}""")

    private val KNOWN_ROLES = listOf(
        "AI Engineer", "Artificial Intelligence Engineer", "GenAI Engineer", "Machine Learning Engineer",
        "ML Engineer", "Data Scientist", "Data Analyst", "Data Engineer", "Deep Learning Engineer",
        "Full Stack Developer", "Full Stack Engineer", "Backend Developer", "Backend Engineer",
        "Frontend Developer", "Frontend Engineer", "Web Developer", "Software Engineer",
        "Software Developer", "Android Developer", "iOS Developer", "Mobile Developer",
        "Flutter Developer", "React Native Developer", "UI/UX Designer", "UI UX Designer",
        "Product Designer", "Graphic Designer", "DevOps Engineer", "Cloud Engineer",
        "Cloud Architect", "Solutions Architect", "Cybersecurity Engineer", "Blockchain Developer",
        "Web3 Developer", "Tech Lead", "Team Lead", "Engineering Manager", "Product Manager",
        "Project Manager", "Founder", "Co-Founder", "CEO", "CTO", "COO", "Student", "Researcher", "Intern"
    )

    private val KNOWN_SKILLS = listOf(
        "AI", "Machine Learning", "Deep Learning", "LLM", "NLP", "Computer Vision", "Generative AI",
        "Python", "Kotlin", "Java", "C++", "Rust", "Go", "Golang", "JavaScript", "TypeScript",
        "React", "React Native", "Next.js", "Angular", "Vue", "Node.js", "Express", "Django",
        "FastAPI", "Spring Boot", "Flutter", "Swift", "SQL", "PostgreSQL", "MySQL", "MongoDB",
        "Firebase", "Supabase", "Redis", "Docker", "Kubernetes", "AWS", "GCP", "Azure",
        "Figma", "UI/UX", "Git", "GraphQL", "Cybersecurity", "Blockchain", "Solidity", "Web3"
    )

    private val NAME_INTRO_REGEXES = listOf(
        // "I met Hari...", "Met Hari...", "Spoke to Hari...", "Talking with Hari...", "This is Hari..."
        Regex("""(?i)\b(?:i\s+met|met|spoke\s+(?:to|with)|talking\s+(?:to|with)|this\s+is|connected\s+with|chatted\s+with)\s+([A-Za-z]+(?:\s+[A-Za-z]+)?)\b"""),
        // "Hari who is...", "Hari is an...", "Hari works as..."
        Regex("""(?i)^([A-Za-z]+(?:\s+[A-Za-z]+)?)\s+(?:who\s+is|is\s+(?:an?|the)|works\s+as|from)\b"""),
        // "Hari, AI Engineer..."
        Regex("""(?i)^([A-Za-z]+(?:\s+[A-Za-z]+)?)\s*,""")
    )

    private val ROLE_INDICATOR_REGEX = Regex(
        """(?i)(?:who\s+is\s+(?:an?|the)?|is\s+(?:an?|the)?|works\s+as\s+(?:an?|the)?|working\s+as\s+(?:an?|the)?|role\s+is)\s+([A-Za-z0-9\s/&-]+?)(?:(?=\s+(?:at|in|from|who|and|phone|number|with|,|\.|$)))"""
    )

    private val COMPANY_INDICATOR_REGEX = Regex(
        """(?i)\b(?:at|in|from|works\s+at|working\s+at)\s+([A-Z][A-Za-z0-9\s&]+?)(?:(?=,|\.|\s+and|\s+who|\s+he|\s+she|\s+phone|\s+contact|$))"""
    )

    /**
     * Parses a raw voice note transcript into structured contact fields (Name, Designation, Skills, Description, Phone).
     * Zero API key dependency, sub-millisecond execution, 100% offline privacy.
     */
    fun parseVoiceTranscript(rawTranscript: String): ParsedContact {
        val transcript = rawTranscript.trim()
        if (transcript.isEmpty()) {
            return ParsedContact()
        }

        var extractedName = ""
        var extractedRole = ""
        var extractedCompany = ""
        var extractedPhone = ""
        val extractedSkills = mutableListOf<String>()

        // 1. Phone Number Extraction
        val phoneMatch = PHONE_REGEX.find(transcript)
        if (phoneMatch != null) {
            extractedPhone = phoneMatch.value.trim()
        }

        // 2. Name Extraction
        for (regex in NAME_INTRO_REGEXES) {
            val match = regex.find(transcript)
            if (match != null && match.groupValues.size > 1) {
                val candidate = match.groupValues[1].trim()
                if (isValidName(candidate)) {
                    extractedName = formatTitleCase(candidate)
                    break
                }
            }
        }

        // Fallback: If no intro pattern matched, check the first 1-2 words of the sentence
        if (extractedName.isEmpty()) {
            val words = transcript.split(Regex("""[\s,]+""")).filter { it.isNotBlank() }
            if (words.isNotEmpty()) {
                val candidate1 = words[0]
                if (isValidName(candidate1) && candidate1.length > 2) {
                    if (words.size > 1 && isValidName(words[1]) && !isCommonFillerWord(words[1])) {
                        extractedName = formatTitleCase("$candidate1 ${words[1]}")
                    } else {
                        extractedName = formatTitleCase(candidate1)
                    }
                }
            }
        }

        // 3. Designation / Role Extraction
        // Check pattern: "who is an AI engineer", "is a backend developer", etc.
        val roleMatch = ROLE_INDICATOR_REGEX.find(transcript)
        if (roleMatch != null && roleMatch.groupValues.size > 1) {
            val candidate = roleMatch.groupValues[1].trim()
            if (candidate.isNotEmpty() && !candidate.equals(extractedName, ignoreCase = true)) {
                extractedRole = formatTitleCase(candidate)
            }
        }

        // If no regex match, search for known professional roles in the transcript
        if (extractedRole.isEmpty()) {
            val lowerTranscript = transcript.lowercase(Locale.ROOT)
            for (role in KNOWN_ROLES) {
                if (lowerTranscript.contains(role.lowercase(Locale.ROOT))) {
                    extractedRole = role
                    break
                }
            }
        }

        // 4. Company Extraction
        val companyMatch = COMPANY_INDICATOR_REGEX.find(transcript)
        if (companyMatch != null && companyMatch.groupValues.size > 1) {
            val candidate = companyMatch.groupValues[1].trim()
            if (candidate.isNotEmpty() && !candidate.equals(extractedName, ignoreCase = true) && !candidate.equals(extractedRole, ignoreCase = true)) {
                extractedCompany = formatTitleCase(candidate)
            }
        }

        // Assemble Full Designation
        var finalDesignation = extractedRole
        if (extractedCompany.isNotEmpty()) {
            if (finalDesignation.isNotEmpty()) {
                if (!finalDesignation.contains(extractedCompany, ignoreCase = true)) {
                    finalDesignation = "$finalDesignation at $extractedCompany"
                }
            } else {
                finalDesignation = extractedCompany
            }
        }

        // 5. Skills Extraction
        for (skill in KNOWN_SKILLS) {
            // Word boundary matching
            val pattern = Regex("""(?i)\b${Regex.escape(skill)}\b""")
            if (pattern.containsMatchIn(transcript)) {
                if (!extractedSkills.contains(skill)) {
                    extractedSkills.add(skill)
                }
            }
        }

        // Also if role is "AI Engineer", ensure "AI" or related tag is in skills
        if (extractedRole.contains("AI", ignoreCase = true) && !extractedSkills.contains("AI")) {
            extractedSkills.add(0, "AI")
        }

        // 6. Description / Context Generation
        val descriptionBuilder = StringBuilder()
        // If there's extra info like "interested in...", "working on...", "needs..."
        val contextPatterns = listOf(
            Regex("""(?i)\b(?:interested\s+in|working\s+on|building|needs|wants|looking\s+for|specializing\s+in)\s+([^,\.\n]+)""")
        )
        for (cp in contextPatterns) {
            val m = cp.find(transcript)
            if (m != null) {
                descriptionBuilder.append(formatSentenceCase(m.value.trim())).append(". ")
            }
        }

        if (descriptionBuilder.isEmpty()) {
            if (extractedName.isNotEmpty() && finalDesignation.isNotEmpty()) {
                descriptionBuilder.append("Met $extractedName, $finalDesignation.")
            } else {
                descriptionBuilder.append(transcript)
            }
        }

        return ParsedContact(
            name = extractedName,
            designation = finalDesignation,
            skills = extractedSkills.joinToString(", "),
            description = descriptionBuilder.toString().trim(),
            phone = extractedPhone
        )
    }

    private fun isValidName(candidate: String): Boolean {
        if (candidate.length < 2) return false
        val lower = candidate.lowercase(Locale.ROOT)
        val nonNames = setOf(
            "i", "me", "my", "we", "he", "she", "it", "they", "this", "that", "there", "a", "an", "the",
            "met", "spoke", "talked", "talking", "who", "what", "where", "when", "how", "is", "was",
            "are", "were", "and", "or", "but", "so", "with", "from", "at", "to", "in", "on", "for",
            "yesterday", "today", "tomorrow", "hackathon", "conference", "event", "summit", "person"
        )
        return !nonNames.contains(lower) && candidate.matches(Regex("""^[A-Za-z\s]+$"""))
    }

    private fun isCommonFillerWord(word: String): Boolean {
        val lower = word.lowercase(Locale.ROOT)
        return setOf("is", "who", "was", "works", "at", "from", "the", "a", "an", "and").contains(lower)
    }

    private fun formatTitleCase(input: String): String {
        return input.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.equals("ai", ignoreCase = true)) "AI"
                else if (word.equals("ml", ignoreCase = true)) "ML"
                else if (word.equals("ui/ux", ignoreCase = true) || word.equals("ui", ignoreCase = true)) "UI/UX"
                else word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
    }

    private fun formatSentenceCase(input: String): String {
        return input.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }
}
