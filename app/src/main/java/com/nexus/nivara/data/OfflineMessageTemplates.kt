package com.nexus.nivara.data

/**
 * Built-in record descriptions. This library is bundled with the app and works
 * without a network connection. User-entered notes always take priority.
 */
object OfflineMessageTemplates {

    /** More than 100 short, neutral messages bundled for fully offline use. */
    val notificationMessages: List<String> = listOf(
        "Take a gentle moment for yourself. You do not need to do everything at once.",
        "Your pace is valid. One small step is enough for today.",
        "How are you feeling right now? A quick check-in can help you notice what you need.",
        "Rest is part of caring for yourself, not something you have to earn.",
        "Give yourself room to change your mind and adjust your plans.",
        "Small acts of care can make an ordinary day feel kinder.",
        "You are allowed to pause before taking the next step.",
        "Notice what is going well, even if it is something very small.",
        "Your wellbeing matters on busy days too.",
        "Be patient with yourself. Progress does not have to be perfect.",
        "A quiet moment can help you return to the day with a clearer mind.",
        "You can take today one decision at a time.",
        "Have you had a little water recently? Take care of your basic needs.",
        "Your feelings are worth noticing, without judging them.",
        "Make space for something that helps you feel settled.",
        "You do not have to compare your day with anyone else's.",
        "Let today be manageable rather than perfect.",
        "Taking a break is a useful choice when you need one.",
        "Check in with your energy and choose a pace that feels comfortable.",
        "Even a brief moment of calm belongs in your day.",
        "Your needs deserve the same attention as your responsibilities.",
        "Try to make your next step a kind one.",
        "Some days call for doing less. That is okay.",
        "Notice whether you need movement, rest, food, water, or a quiet moment.",
        "You can begin again whenever you are ready.",
        "Give yourself credit for the things you have handled today.",
        "A little breathing space can make room for better choices.",
        "Your day does not need to follow a perfect plan.",
        "Take a moment to notice how your body and mind are doing.",
        "Be gentle with yourself when plans change.",
        "One thoughtful choice is still meaningful progress.",
        "Make a little time for the things that help you feel at ease.",
        "You are more than what you get done today.",
        "Pause and ask yourself what would be most helpful right now.",
        "Keep your expectations kind and realistic today.",
        "Your wellbeing is built through small moments of care.",
        "Allow yourself to move at a steady, comfortable pace.",
        "Today is a good day to listen to what you need.",
        "Take a moment away from the rush if you can.",
        "You can leave some things for later.",
        "Notice one thing that made today a little easier.",
        "Your comfort matters. Adjust your routine when you need to.",
        "Checking in with yourself is worthwhile, even when everything seems fine.",
        "Choose a gentle next step instead of rushing through everything.",
        "You do not need to solve every problem today.",
        "Give yourself permission to have an ordinary day.",
        "Take a short pause and return when you feel ready.",
        "Your effort counts, including the quiet effort nobody sees.",
        "Make room for rest alongside your plans.",
        "How has your energy been today? A quick note may help you understand it.",
        "Small routines can support you without needing to be perfect.",
        "Treat yourself with patience while you work things out.",
        "Let your next few minutes be a little calmer.",
        "Notice what you need rather than what you think you should need.",
        "Your pace can change from day to day.",
        "Take care of the basics before asking more of yourself.",
        "You deserve kindness on difficult days and easy ones.",
        "A little pause can be enough. It does not need to be long.",
        "Today does not have to look like yesterday.",
        "Check whether your plans still feel right for you.",
        "Make one small choice that supports your comfort.",
        "You can be proud of steady progress, however quiet it is.",
        "Give yourself time to think before saying yes to more.",
        "Your feelings can be acknowledged without needing an immediate answer.",
        "Try to make your surroundings a little more comfortable.",
        "An unfinished task does not cancel the things you have completed.",
        "Take a moment to notice whether you need a break.",
        "You are allowed to protect a little time for yourself.",
        "Let go of the pressure to do everything at once.",
        "Your day can improve through one small, practical adjustment.",
        "How are you doing today? You can record a few words if it helps.",
        "Remember to make room for meals, water, and rest in a busy day.",
        "Be understanding with yourself when your energy is different.",
        "Give yourself a moment before moving on to the next task.",
        "Your wellbeing deserves attention before you feel overwhelmed.",
        "Take the next step that feels reasonable, not the biggest one.",
        "Notice the small things that help you feel comfortable.",
        "You can slow down without giving up.",
        "Make today a little easier wherever you can.",
        "Your routine should support you, not become another pressure.",
        "Take a moment to recognise what you need right now.",
        "Not every moment needs to be productive.",
        "Give yourself a fresh start for the next part of the day.",
        "Listen to your limits and respond with care.",
        "Your health notes are here to help you notice patterns, not judge yourself.",
        "Small observations can be useful over time. Record only what feels helpful.",
        "You can keep your check-in simple. A few words are enough.",
        "Today is yours to approach at a pace that works for you.",
        "Remember that rest and recovery are meaningful parts of a routine.",
        "Try to make one thing easier for yourself today.",
        "Your needs may change. It is okay to adjust.",
        "Take a breath and choose what matters most in this moment.",
        "Give yourself the same patience you would offer a friend.",
        "A gentle routine is more useful than a perfect routine you cannot keep.",
        "Make time for a moment that feels peaceful.",
        "Your progress is not measured by how busy you are.",
        "Check in with your mood without needing to explain it.",
        "You can ask for support when you need it.",
        "Some things can wait while you take care of yourself.",
        "Notice what gives you comfort and make room for a little more of it.",
        "Your day is allowed to have both effort and rest.",
        "Be kind to yourself as you make decisions.",
        "One moment at a time is a perfectly good way to move forward.",
        "Take a moment to reflect on how you are feeling, if it is useful.",
        "Let your plans be flexible enough to support real life.",
        "Your wellbeing matters even when other things need attention.",
        "Give yourself a calm start to whatever comes next.",
        "Pause, notice, and choose your next step with care.",
        "Remember: Nivara is here to support your records, not to pressure you.",
        "Your check-in is optional. Share only what you feel comfortable recording.",
        "Look after yourself in a way that feels realistic today.",
        "Your comfort and privacy both matter.",
        "Make a little room for a slower moment.",
        "Take today as it comes, one manageable step at a time.",
        "Notice whether you have had enough rest for the day.",
        "Your small choices can add up to a caring routine.",
        "Be gentle with yourself while your plans take shape.",
        "How are you feeling at this point in the day? You can check in when ready.",
        "Take a moment to reset. There is no need to rush.",
        "Your day has value beyond the tasks on your list.",
        "Choose care over criticism when reflecting on your day.",
        "Make the next step simple and manageable."
    )

    fun withDescription(description: String, personalNotes: String): String {
        val notes = personalNotes.trim()
        return when {
            notes.isBlank() -> description
            notes.startsWith(description) -> notes
            else -> "$description\n\n$notes"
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
