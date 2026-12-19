package com.nexus.nivara

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.nivara.logic.OfflineIntelligence

private data class HealthGuideTopic(
    val question: String,
    val answer: String,
    val whenToSeekHelp: String = ""
)

private val offlineHealthTopics = listOf(
    HealthGuideTopic(
        "What is a typical menstrual cycle?",
        "A cycle is counted from the first day of one period to the first day of the next. For many adults, cycles fall roughly between 21 and 35 days, and bleeding often lasts 2 to 7 days. Your own pattern may vary. A calendar estimate is not a diagnosis and cannot reliably predict ovulation or prevent pregnancy.",
        "Speak with a qualified health professional if your pattern changes significantly, periods stop unexpectedly, or bleeding happens between periods."
    ),
    HealthGuideTopic(
        "What can help with ordinary period cramps?",
        "Gentle movement, rest, a warm bath or a heat pad wrapped in a towel may help some people. Record when pain starts, how long it lasts and whether it affects everyday activities. Use medicines only according to their label and advice from a qualified professional who knows your health history.",
        "Seek medical advice if pain is severe, worse than usual, does not improve, or stops you from doing normal activities."
    ),
    HealthGuideTopic(
        "When might bleeding be unusually heavy?",
        "Possible warning signs include needing to change a pad or tampon every 1 to 2 hours, bleeding for more than 7 days, passing large clots, bleeding through clothes or bedding, or avoiding normal activities because of bleeding. These signs deserve assessment; tracking them can help a clinician understand the pattern.",
        "Get prompt medical advice if heavy bleeding is affecting daily life. If you feel faint, collapse, have severe weakness or difficulty breathing, seek emergency help."
    ),
    HealthGuideTopic(
        "Could tiredness be related to low iron or anaemia?",
        "Anaemia can have many causes. Possible symptoms include tiredness, dizziness, headache, pale skin, cold hands or feet, and shortness of breath. Heavy menstrual bleeding can contribute to iron deficiency. Symptoms alone cannot confirm anaemia; a clinician may recommend a blood test.",
        "Do not start high-dose iron tablets based only on an app or symptoms. Ask a health professional about testing and suitable treatment."
    ),
    HealthGuideTopic(
        "How can I keep menstrual hygiene safer?",
        "Use menstrual products that are clean, comfortable and suitable for you. Wash hands before and after changing products. Follow the product instructions for changing, washing, drying and storage. Reusable materials need to be washed and fully dried before reuse. Access to clean water, a private place and safe disposal matters.",
        "Seek care for fever, severe pelvic pain, unusual foul-smelling discharge, or symptoms that concern you."
    ),
    HealthGuideTopic(
        "When should I discuss cycle changes or pelvic pain?",
        "Repeatedly irregular periods, very painful periods, bleeding between periods, pain during sex, or pain when urinating or passing stool can have several possible causes. Conditions such as endometriosis, fibroids or PCOS need proper clinical assessment. A symptom log can help, but it cannot identify the cause.",
        "Arrange a medical appointment when symptoms persist, worsen, or interfere with work, study, sleep or daily life."
    ),
    HealthGuideTopic(
        "Can periods affect mood and emotional wellbeing?",
        "Some people notice changes in mood, sleep, energy or anxiety around their cycle. Note when changes happen and how strongly they affect you. Supportive routines, rest, movement and talking with someone you trust may help. Persistent or overwhelming distress deserves professional support.",
        "If you feel unsafe or may harm yourself, seek immediate help. In India, Tele-MANAS offers free 24-hour mental health support at 14416."
    ),
    HealthGuideTopic(
        "What should I note before a health appointment?",
        "You may find it useful to note the first and last day of bleeding, how often you change products, pain severity, clots, spotting, medicines or supplements, other symptoms, and how the symptoms affect daily life. Write down your questions. You can ask a trusted person to accompany you if that helps.",
        "You do not need to wait until you have a complete record before seeking care."
    ),
    HealthGuideTopic(
        "Can Nivara tell me whether I have PCOS, endometriosis or pregnancy?",
        "No. Nivara does not diagnose conditions, confirm pregnancy, assess fertility or recommend treatment. Cycle dates and fertile-window estimates are approximate and can be wrong, especially when cycles vary. Use a suitable pregnancy test and consult a qualified health professional for personal medical questions.",
        "Do not use calendar estimates as contraception or as a reason to delay medical care."
    )
)

@Composable
fun HealthGuideScreen() {
    var expandedTopic by remember { mutableIntStateOf(-1) }
    var guideQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val offlineKnowledge = remember(context) { runCatching { OfflineIntelligence.load(context) }.getOrNull() }
    val quickGuides = offlineKnowledge?.let { OfflineIntelligence.healthGuides(it) }.orEmpty()
    val filteredGuides = quickGuides.filter { guide ->
        guideQuery.isBlank() ||
            guide.title.contains(guideQuery, ignoreCase = true) ||
            guide.message.contains(guideQuery, ignoreCase = true)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Answers to common health questions.",
            style = MaterialTheme.typography.bodyLarge
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "When to get urgent help",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Text("For collapse, fainting with heavy bleeding, severe or sudden pain, difficulty breathing, or immediate danger, do not wait for an app response. Go to the nearest emergency department or call 112 in India.")
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open dialler for emergency number 112") }
                Text("For emotional crisis or thoughts of self-harm, call Tele-MANAS at 14416. It is a free, 24-hour Government of India mental health support service.")
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:14416")))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Open dialler for Tele-MANAS 14416") }
            }
        }

        Text(
            "Common questions",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
        offlineHealthTopics.forEachIndexed { index, topic ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        topic.question,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                    TextButton(
                        onClick = { expandedTopic = if (expandedTopic == index) -1 else index },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (expandedTopic == index) "Hide answer" else "Read answer")
                    }
                    if (expandedTopic == index) {
                        Text(topic.answer)
                        if (topic.whenToSeekHelp.isNotBlank()) {
                            Text(
                                "When to seek help",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(topic.whenToSeekHelp)
                        }
                    }
                }
            }
        }

        Text(
            "Offline health library: ${quickGuides.size} topics",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
        OutlinedTextField(
            value = guideQuery,
            onValueChange = { guideQuery = it },
            label = { Text("Search offline health topics") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        if (quickGuides.isEmpty()) {
            Text("The additional guide is not available right now. The common questions above are still available.")
        } else if (filteredGuides.isEmpty()) {
            Text("No matching topics. Try another word.")
        } else {
            filteredGuides.forEach { guide ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(guide.title, style = MaterialTheme.typography.titleMedium)
                        Text(guide.message)
                    }
                }
            }
        }

        Text(
            "About this guide",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() }
        )
        Text("This is general education, not personal medical advice. It cannot assess symptoms, diagnose a condition, or replace a clinician. The information is stored in the app itself and does not need an internet connection.")
        Text("Content references: World Health Organization menstrual health and anaemia information; NHS guidance on periods, period pain and heavy bleeding; India's Ministry of Health and Family Welfare Tele-MANAS; Ministry of Home Affairs Emergency Response Support System.")
        Text("")
    }
}
