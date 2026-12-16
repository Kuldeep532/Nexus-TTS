package com.nexus.nivara

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.nivara.data.UserProfile
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class PregnancyGuideTopic(
    val question: String,
    val answer: String,
    val reminder: String = ""
)

private val pregnancyGuideTopics = listOf(
    PregnancyGuideTopic(
        "When should antenatal care begin?",
        "Contact a qualified maternity health professional as soon as pregnancy is confirmed. Regular visits help the care team review health, discuss tests and answer questions. The timing and number of visits should follow the local health programme and the clinician's advice.",
        "Keep the Mother and Child Protection (MCP) card and bring it to appointments."
    ),
    PregnancyGuideTopic(
        "What should I discuss about food and supplements?",
        "A varied, balanced diet and safe drinking water are important. Ask the maternity health professional which supplements are appropriate and how to take them. Needs can differ between people and pregnancies.",
        "Do not start, stop or change medicines, vitamins, iron, folic acid, calcium or herbal products based on this app."
    ),
    PregnancyGuideTopic(
        "Are medicines and herbal products always safe in pregnancy?",
        "No. Some medicines and herbal products may not be suitable during pregnancy, while stopping a prescribed medicine can also be harmful. Ask a doctor or pharmacist who knows about the pregnancy before starting or stopping any medicine or supplement.",
        "Take your current medicine list and supplement packages to an antenatal visit."
    ),
    PregnancyGuideTopic(
        "What should I prepare for an antenatal appointment?",
        "Bring the MCP card, previous reports and a list of medicines or supplements. Note questions and any changes that concern you. Ask the clinician which tests, scans and vaccinations are appropriate and when to return.",
        "You can ask for explanations in a language and format that you understand."
    ),
    PregnancyGuideTopic(
        "How can I prepare for birth?",
        "Discuss the place of birth with your maternity team. Know whom to contact day and night, how to reach the facility, and what transport is available. Keep important records and emergency contacts accessible.",
        "Your clinician can help make a plan suited to your health and local services."
    ),
    PregnancyGuideTopic(
        "What if I feel worried, low or overwhelmed?",
        "Emotional changes can happen during pregnancy. Talk with a trusted person and tell your maternity health professional how you are feeling. Support is available and you do not need to manage distress alone.",
        "If you may harm yourself or feel in immediate danger, seek urgent help. In India, Tele-MANAS is available at 14416."
    ),
    PregnancyGuideTopic(
        "Can Nivara tell whether my pregnancy is healthy?",
        "No. Nivara only calculates an approximate date from the date you enter. It cannot confirm pregnancy, check fetal growth or heartbeat, identify complications, or tell whether a pregnancy is progressing normally.",
        "Only a qualified health professional can assess your individual pregnancy."
    )
)

private val appointmentPreparationItems = listOf(
    "Confirm the date of your next antenatal visit with your care team.",
    "Bring your MCP card, previous reports and current medicine list.",
    "Ask which tests, scans or vaccinations are recommended for you.",
    "Ask which symptoms need urgent assessment and where to go.",
    "Save the maternity facility and emergency contact details."
)

@Composable
fun PregnancyScreen(profile: UserProfile?) {
    var expandedTopic by remember { mutableIntStateOf(-1) }
    var checkedItems by remember { mutableStateOf(setOf<Int>()) }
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
        Text(
            "Pregnancy support",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
        Text("Private information is saved in your encrypted on-device profile. This guide works offline.")

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pregnancy overview", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() })
                if (validDate && dueDate != null && weeks != null && days != null) {
                    Text("Estimated progress: $weeks weeks and $days days")
                    Text(trimester)
                    Text("Estimated due date: $dueDate")
                    Text("This is a calendar estimate based on the date entered, not a medical assessment. A clinician may revise the date after examination or ultrasound.")
                    if (today.isAfter(dueDate)) {
                        Text("The estimated date has passed. Contact your maternity care team for individual guidance; the app cannot assess whether labour has started.")
                        Text("Pregnancy Mode stays active until you end it manually. Period reminders will not restart automatically.")
                    }
                } else {
                    Text("Pregnancy progress is not available. Open Settings and enter the first day of your last menstrual period to calculate an approximate timeline.")
                }
            }
        }

        Text("Prepare for your next antenatal visit", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() })
        Text("A simple checklist. Your clinician's advice and your MCP card take priority.")
        appointmentPreparationItems.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(
                    checked = index in checkedItems,
                    onCheckedChange = { checked ->
                        checkedItems = if (checked) checkedItems + index else checkedItems - index
                    },
                    modifier = Modifier.semantics { contentDescription = item }
                )
                Text(item, modifier = Modifier.weight(1f).padding(top = 12.dp))
            }
        }
        Text("${checkedItems.size} of ${appointmentPreparationItems.size} items checked in this visit.")

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Warning signs: seek urgent medical help",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() })
                Text("Do not wait for an app reminder if you have vaginal bleeding, fluid leaking, severe or persistent abdominal pain, severe headache or blurred vision, sudden swelling of the face or hands, fever, difficulty breathing, fainting, or a change or reduction in your baby's usual movements once movements have become established.")
                Text("Contact your maternity team or go to the nearest appropriate health facility promptly. For an immediate emergency in India, call 112.")
            }
        }

        Text("Pregnancy health questions", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() })
        pregnancyGuideTopics.forEachIndexed { index, topic ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(topic.question, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() })
                    TextButton(onClick = { expandedTopic = if (expandedTopic == index) -1 else index },
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (expandedTopic == index) "Hide answer" else "Read answer")
                    }
                    if (expandedTopic == index) {
                        Text(topic.answer)
                        if (topic.reminder.isNotBlank()) {
                            Text(topic.reminder, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        Text("About this information", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() })
        Text("Reference sources: WHO Recommendations on Antenatal Care; India's National Health Mission Revised Mother and Child Protection Card; NHS Pregnancy Due Date Calculator and Pregnancy Symptoms You Need to Get Help For; India's Ministry of Health and Family Welfare Tele-MANAS; and the Ministry of Home Affairs Emergency Response Support System. This original offline summary uses its own wording and does not reproduce articles.")
        Text("Nivara does not diagnose, prescribe, predict pregnancy outcomes or replace antenatal care. Guidance may change; follow your local clinician and current government health guidance.")
    }
}
