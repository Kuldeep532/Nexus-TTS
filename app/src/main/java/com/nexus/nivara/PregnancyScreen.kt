
package com.nexus.nivara

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.nexus.nivara.logic.OfflineIntelligence
import com.nexus.nivara.data.UserProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class PregnancyGuideTopic(
    val question: String,
    val answer: String,
    val reminder: String = ""
)

private val pregnancyGuideTopics = listOf(
    PregnancyGuideTopic("When should antenatal care begin?",
        "Contact a qualified maternity health professional as soon as pregnancy is confirmed. Regular visits help the care team review health, discuss tests and answer questions. Follow the local health programme and your clinician's advice.",
        "Keep the Mother and Child Protection (MCP) card and bring it to appointments."),
    PregnancyGuideTopic("What should I discuss about food and supplements?",
        "A varied, balanced diet and safe drinking water are important. Ask your maternity health professional which supplements are appropriate for you.",
        "Do not start, stop or change medicines, vitamins or herbal products based on this app."),
    PregnancyGuideTopic("Are medicines and herbal products always safe in pregnancy?",
        "Some medicines and herbal products may not be suitable during pregnancy, while stopping a prescribed medicine can also be harmful. Ask a doctor or pharmacist who knows about the pregnancy before starting or stopping anything."),
    PregnancyGuideTopic("What should I prepare for an antenatal appointment?",
        "Bring the MCP card, previous reports and a list of medicines or supplements. Note questions and changes that concern you. Ask which tests, scans and vaccinations are appropriate."),
    PregnancyGuideTopic("How can I prepare for birth?",
        "Discuss the place of birth with your maternity team. Know whom to contact day and night, how to reach the facility, and what transport is available."),
    PregnancyGuideTopic("What if I feel worried, low or overwhelmed?",
        "Talk with someone you trust and tell your maternity health professional how you are feeling. Support is available. In India, Tele-MANAS is available at 14416."),
    PregnancyGuideTopic("Can Nivara tell whether my pregnancy is healthy?",
        "No. Nivara calculates an approximate calendar timeline only. It cannot confirm pregnancy, check fetal growth or heartbeat, identify complications, or assess whether a pregnancy is progressing normally.",
        "Only a qualified health professional can assess your individual pregnancy.")
)

private val appointmentPreparationItems = listOf(
    "Confirm your next antenatal visit date with your care team.",
    "Bring your MCP card, previous reports and current medicine list.",
    "Ask which tests, scans or vaccinations are recommended for you.",
    "Ask which symptoms need urgent assessment and where to go.",
    "Keep maternity facility and emergency contact details accessible."
)

private val birthPreparationItems = listOf(
    "Discuss your preferred place of birth with your care team.",
    "Plan how you will reach the maternity facility, including at night.",
    "Choose a trusted person who can support you during the journey.",
    "Keep your MCP card, reports and essential documents together.",
    "Save the maternity facility and emergency contact numbers."
)

@Composable
fun PregnancyScreen(profile: UserProfile?, onSaveQuestions: (String) -> Unit = {}) {
    var expandedTopic by remember { mutableIntStateOf(-1) }
    var checkedItems by remember { mutableStateOf(setOf<Int>()) }
    var checkedBirthItems by remember { mutableStateOf(setOf<Int>()) }
    var visitQuestions by remember { mutableStateOf("") }
    val context = LocalContext.current
    val offlineKnowledge = remember(context) { runCatching { OfflineIntelligence.load(context) }.getOrNull() }
    val startDate = remember(profile?.pregnancyStartDate) {
        runCatching { LocalDate.parse(profile?.pregnancyStartDate.orEmpty()) }.getOrNull()
    }
    val today = LocalDate.now()
    val daysElapsed = startDate?.let { ChronoUnit.DAYS.between(it, today) }
    val validDate = daysElapsed != null && daysElapsed in 0..300L
    val dueDate = if (validDate) startDate!!.plusDays(280) else null
    val weeks = if (validDate) (daysElapsed!! / 7).toInt() else null
    val days = if (validDate) (daysElapsed!! % 7).toInt() else null
    val trimester = when {
        weeks == null -> ""
        weeks < 14 -> "First trimester"
        weeks < 28 -> "Second trimester"
        else -> "Third trimester"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pregnancy support", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() })
        Text("Helpful pregnancy tools and information. Your dates and notes stay on this phone.")

        Card(modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pregnancy overview",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                if (validDate && dueDate != null && weeks != null && days != null) {
                    Text("Estimated progress: $weeks weeks and $days days")
                    Text(trimester)
                    Text("Estimated due date: $dueDate")
                    Text("This is a calendar estimate based on the date entered, not a medical assessment. Your clinician may revise it.")
                    val pregnancyWeek = weeks + 1
                    val weeklyGuidance = offlineKnowledge?.let {
                        OfflineIntelligence.pregnancyGuides(it, pregnancyWeek)
                    }.orEmpty()
                    if (weeklyGuidance.isNotEmpty()) {
                        Text("Offline guidance for this stage", style = MaterialTheme.typography.titleMedium)
                        weeklyGuidance.forEach { guide ->
                            Text(guide.title, style = MaterialTheme.typography.titleSmall)
                            Text(guide.message)
                        }
                    } else if (offlineKnowledge == null) {
                        Text("The built-in pregnancy guide is temporarily unavailable. Your saved information is unchanged.")
                    }
                    if (today.isAfter(dueDate)) {
                        Text("The estimated date has passed. Contact your maternity care team for individual guidance.")
                        Text("Pregnancy Mode stays active until you end it manually. Period reminders will not restart automatically.")
                    }
                } else {
                    Text("Pregnancy progress is not available. Open Settings and enter the first day of your last menstrual period to calculate an approximate timeline.")
                }
            }
        }

        SectionHeading("Prepare for your next antenatal visit")
        Text("Use this checklist to prepare for your next appointment. Your clinician's advice and your MCP card take priority.")
        appointmentPreparationItems.forEachIndexed { index, item ->
            ChecklistRow(item, index in checkedItems) { checked ->
                checkedItems = if (checked) checkedItems + index else checkedItems - index
            }
        }
        Text("${checkedItems.size} of ${appointmentPreparationItems.size} items completed.")

        SectionHeading("Birth preparation plan")
        Text("A simple plan to discuss with your maternity care team. Your needs and preferred arrangements may change.")
        birthPreparationItems.forEachIndexed { index, item ->
            ChecklistRow(item, index in checkedBirthItems) { checked ->
                checkedBirthItems = if (checked) checkedBirthItems + index else checkedBirthItems - index
            }
        }
        Text("${checkedBirthItems.size} of ${birthPreparationItems.size} items completed.")

        Card(modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Warning signs: seek urgent medical help",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Text("Do not wait for an app reminder if you have vaginal bleeding, fluid leaking, severe or persistent abdominal pain, severe headache or blurred vision, sudden swelling of the face or hands, fever, difficulty breathing, fainting, or a change or reduction in your baby's usual movements once movements have become established.")
                Text("Contact your maternity team or go to the nearest appropriate health facility promptly. For an immediate emergency in India, call 112.")
            }
        }

        SectionHeading("Pregnancy health questions")
        pregnancyGuideTopics.forEachIndexed { index, topic ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        topic.question,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                    TextButton(onClick = { expandedTopic = if (expandedTopic == index) -1 else index },
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (expandedTopic == index) "Hide answer" else "Read answer")
                    }
                    if (expandedTopic == index) {
                        Text(topic.answer)
                        if (topic.reminder.isNotBlank()) Text(topic.reminder, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        SectionHeading("About this information")
        Text("Nivara does not diagnose, prescribe, predict pregnancy outcomes or replace antenatal care. Guidance may change; follow your local clinician and current government health guidance.")

        SectionHeading("Questions for your next visit")
        Text("Write down anything you would like to ask your maternity care team. Save it to your private journal when ready.")
        OutlinedTextField(
            value = visitQuestions,
            onValueChange = { if (it.length <= 2000) visitQuestions = it },
            label = { Text("Your questions or notes") },
            placeholder = { Text("For example: Which tests should I discuss at my next visit?") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )
        Button(onClick = { onSaveQuestions(visitQuestions.trim()) },
            enabled = visitQuestions.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Save questions to private journal")
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() })
}

@Composable
private fun ChecklistRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = text })
        Text(text, modifier = Modifier.weight(1f).padding(top = 12.dp))
    }
}
