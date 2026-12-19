package com.nexus.nivara.reminders

import java.time.LocalDate

/**
 * Small offline reminder-message library.
 *
 * It contains no personal or medical advice and never reads user records.
 * Messages are selected locally and template combinations provide additional
 * variety without downloading content or adding a visible in-app library.
 */
internal object OfflineReminderMessageLibrary {
    private val messages = listOf(
        "Take a gentle pause and check in with yourself.",
        "A small moment of care can make a difference. How are you feeling?",
        "When you have a moment, remember to complete your daily check-in.",
        "Pause for a breath and notice what you need today.",
        "Your well-being matters. Take a moment for yourself.",
        "A quick check-in can help you keep track of how you feel.",
        "Make a little space for rest in your day.",
        "Whenever it suits you, take a moment to record how today is going.",
        "Be kind to yourself today. One small step is enough.",
        "A gentle reminder to look after your own well-being.",
        "Take a comfortable pause before moving on with your day.",
        "How has your day been so far? You can record it when ready.",
        "Remember to make time for yourself, even on a busy day.",
        "A moment of reflection can help you understand your day.",
        "Check in with yourself when it feels convenient.",
        "You do not need to do everything at once. Take one moment at a time.",
        "Give yourself permission to slow down for a little while.",
        "Your daily check-in is ready whenever you are.",
        "Take a breath, get comfortable, and notice how you feel.",
        "A little time for yourself belongs in every day.",
        "If you have a moment, add today's check-in.",
        "Let today include a little care for yourself.",
        "Remember to listen to your body and take a comfortable break.",
        "A calm moment can be a good place to begin.",
        "Take a moment to reflect on how you are doing today.",
        "Your check-in can wait until you have a quiet moment.",
        "Make room for a short pause in your routine.",
        "You deserve the same care and attention you give others.",
        "When convenient, note how you are feeling today.",
        "A gentle pause: breathe comfortably and check in with yourself.",
        "There is no rush. Your daily check-in is here when you need it.",
        "Take a moment to notice what has felt good today.",
        "Give yourself a little time to recharge.",
        "A reminder to keep your well-being on your daily list.",
        "Check in at a time that feels right for you.",
        "A few quiet moments can help you reset.",
        "Remember, small acts of self-care count too.",
        "Take a moment away from the rush and focus on yourself.",
        "Whenever you are ready, record a quick update about today.",
        "Be patient with yourself and take the day one step at a time.",
        "A gentle nudge to pause and notice how you feel.",
        "Your well-being is worth a few moments of attention.",
        "If today has been busy, make a little time for yourself now.",
        "Take a comfortable break and return when you feel ready.",
        "A daily check-in can help you notice your own patterns.",
        "Give yourself a moment without pressure or hurry.",
        "Remember to care for yourself through the small moments.",
        "Take a pause and choose one kind thing to do for yourself.",
        "When you have time, let Nivara know how your day is going.",
        "A quiet moment for yourself can be a good next step."
    )

    private val openings = listOf(
        "A gentle reminder: ",
        "When you have a moment, ",
        "For your well-being today: ",
        "A little pause for you: ",
        "Whenever it feels right, "
    )

    private val prompts = listOf(
        "take a moment to check in with yourself.",
        "notice how you are feeling today.",
        "make a little space for your own care.",
        "pause and take a comfortable breath.",
        "record a quick update about your day."
    )

    fun nextMessage(date: LocalDate, sequence: Int): String {
        val index = Math.floorMod(date.toEpochDay().toInt() + sequence, messages.size)
        // Alternate the curated messages with locally assembled template messages.
        if (sequence % 2 == 0) return messages[index]
        val templateIndex = Math.floorMod(date.dayOfYear + sequence, openings.size)
        val promptIndex = Math.floorMod(date.dayOfMonth + sequence * 3, prompts.size)
        return openings[templateIndex] + prompts[promptIndex]
    }
}
