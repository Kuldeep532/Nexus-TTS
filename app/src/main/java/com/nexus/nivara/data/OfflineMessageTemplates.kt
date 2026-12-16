package com.nexus.nivara.data

/**
 * Built-in record descriptions. This library is bundled with the app and works
 * without a network connection. User-entered notes always take priority.
 */
object OfflineMessageTemplates {
    fun withDescription(description: String, personalNotes: String): String {
        val notes = personalNotes.trim()
        return when {
            notes.isBlank() -> description
            notes.startsWith(description) -> notes
            else -> "$description\\n\\n$notes"
        }
    }

    fun cycle(event: String): String = when (event) {
        "start" -> "Period start recorded. This is a personal date entry, not a medical assessment."
        "end" -> "Period end recorded. This is a personal date entry, not a medical assessment."
        "spotting" -> "Spotting recorded separately from period flow."
        else -> "Cycle information recorded."
    }

    fun symptoms(names: List<String>, severity: String): String {
        val selected = names.filter { it.isNotBlank() }
        val details = if (selected.isEmpty()) "A personal symptom note was saved."
        else "Recorded symptoms: ${selected.joinToString(", ")}. Reported level: $severity."
        return "$details This entry describes what you recorded and does not identify a cause or diagnosis."
    }

    fun dailyCheckIn(mood: String, energy: Int, sleep: String): String =
        "Daily check-in saved. Mood: $mood. Energy: $energy out of 5. Sleep: ${sleep.ifBlank { "not recorded" }} hours. This is your personal wellbeing note."
}
