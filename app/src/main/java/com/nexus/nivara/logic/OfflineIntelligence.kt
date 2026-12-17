package com.nexus.nivara.logic

import android.content.Context
import com.nexus.nivara.data.CycleRecord
import com.nexus.nivara.data.SymptomRecord
import java.time.LocalDate

/**
 * Loads the bundled knowledge tables and creates cautious, offline summaries.
 * All content is read from app assets; this class makes no network requests.
 */
data class OfflineKnowledgeEntry(
    val values: Map<String, String>
) {
    operator fun get(key: String): String = values[key].orEmpty()
}

data class OfflineIntelligenceData(
    val health: List<OfflineKnowledgeEntry>,
    val symptoms: List<OfflineKnowledgeEntry>,
    val cycleRules: List<OfflineKnowledgeEntry>,
    val pregnancy: List<OfflineKnowledgeEntry>
)

data class OfflineInsight(
    val title: String,
    val message: String,
    val isUrgent: Boolean = false
)

object OfflineIntelligence {
    private const val ASSET_FOLDER = "intelligence"

    fun load(context: Context): OfflineIntelligenceData {
        val assets = context.applicationContext.assets
        return OfflineIntelligenceData(
            health = readCsv(assets.open("$ASSET_FOLDER/health_knowledge.csv")),
            symptoms = readCsv(assets.open("$ASSET_FOLDER/symptom_intelligence.csv")),
            cycleRules = readCsv(assets.open("$ASSET_FOLDER/cycle_insights.csv")),
            pregnancy = readCsv(assets.open("$ASSET_FOLDER/pregnancy_knowledge.csv"))
        )
    }

    fun healthGuides(data: OfflineIntelligenceData, language: String = "en"): List<OfflineInsight> =
        data.health.mapNotNull { row ->
            val title = row[if (language == "hi") "title_hi" else "title_en"]
            val message = row[if (language == "hi") "guidance_hi" else "guidance_en"]
            if (title.isBlank() || message.isBlank()) null else OfflineInsight(title, message)
        }

    fun pregnancyGuides(
        data: OfflineIntelligenceData,
        pregnancyWeek: Int,
        language: String = "en"
    ): List<OfflineInsight> {
        if (pregnancyWeek !in 1..42) return emptyList()
        val stage = when (pregnancyWeek) {
            in 1..12 -> "first_trimester"
            in 13..27 -> "mid_pregnancy"
            else -> "late_pregnancy"
        }
        return data.pregnancy.filter { row ->
            val range = row["stage"].split("-").mapNotNull { it.toIntOrNull() }
            row["stage"] == "all" ||
                row["stage"] == stage ||
                (range.size == 2 && pregnancyWeek in range[0]..range[1]) ||
                row["stage"] == "0-12" && stage == "first_trimester" ||
                row["stage"] == "13-27" && stage == "mid_pregnancy" ||
                row["stage"] == "28-40" && stage == "late_pregnancy"
        }.mapNotNull { row ->
            val title = row[if (language == "hi") "title_hi" else "title_en"]
            val message = row[if (language == "hi") "guidance_hi" else "guidance_en"]
            if (title.isBlank() || message.isBlank()) null else OfflineInsight(title, message, row["warning_level"] == "emergency")
        }
    }

    fun symptomGuidance(
        data: OfflineIntelligenceData,
        recordedSymptoms: List<String>,
        severity: String,
        language: String = "en"
    ): List<OfflineInsight> {
        val normalized = recordedSymptoms.map { it.trim().lowercase() }.toSet()
        val matched = data.symptoms.filter { row ->
            val key = row["symptom_key"].lowercase()
            when (key) {
                "cramps" -> normalized.any { it.contains("cramp") }
                "pain" -> normalized.any { it == "pelvic pain" || it == "pain" }
                "heavy_bleeding" -> normalized.any { it.contains("heavy bleeding") }
                "irregular_periods" -> normalized.any { it.contains("irregular") }
                "between_period_bleeding" -> normalized.any { it.contains("bleeding between") }
                "missed_period" -> normalized.any { it.contains("missed period") }
                "fever_with_pelvic_pain" -> normalized.any { it.contains("fever") } && normalized.any { it.contains("pelvic pain") }
                "blood_loss_warning" -> normalized.any { it.contains("faint") } ||
                    (normalized.any { it.contains("heavy bleeding") } && normalized.any { it.contains("dizziness") })
                "headache" -> normalized.any { it.contains("headache") }
                "bloating" -> normalized.any { it.contains("bloating") }
                "back_pain" -> normalized.any { it.contains("back pain") }
                "breast_tenderness" -> normalized.any { it.contains("breast tenderness") }
                "acne" -> normalized.any { it == "acne" || it.contains("acne") }
                "fatigue" -> normalized.any { it.contains("fatigue") || it.contains("tired") }
                "nausea" -> normalized.any { it.contains("nausea") }
                "mood_changes" -> normalized.any { it.contains("mood") }
                "cravings" -> normalized.any { it.contains("craving") }
                "dizziness" -> normalized.any { it.contains("dizziness") }
                "constipation" -> normalized.any { it.contains("constipation") }
                "diarrhea" -> normalized.any { it.contains("diarrhea") }
                "spotting" -> normalized.any { it.contains("spotting") }
                "period_clots" -> normalized.any { it.contains("clot") }
                "vaginal_itching" -> normalized.any { it.contains("itch") }
                "unusual_discharge" -> normalized.any { it.contains("discharge") }
                "painful_urination" -> normalized.any { it.contains("urination") || it.contains("urinating") || it.contains("urine burning") }
                "frequent_urination" -> normalized.any { it.contains("frequent urination") || it.contains("urinating often") }
                "pelvic_pressure" -> normalized.any { it.contains("pelvic pressure") || it.contains("pelvic heaviness") }
                "painful_bowel_movement" -> normalized.any { it.contains("painful bowel") || it.contains("painful bowel movement") }
                "pain_during_sex" -> normalized.any { it.contains("pain during sex") || it.contains("painful sex") }
                "hot_flushes" -> normalized.any { it.contains("hot flush") || it.contains("hot flash") }
                "night_sweats" -> normalized.any { it.contains("night sweat") }
                "low_libido" -> normalized.any { it.contains("low libido") || it.contains("low sex drive") }
                "swollen_legs" -> normalized.any { it.contains("swollen legs") || it.contains("leg swelling") || it.contains("ankle swelling") }
                "vision_changes" -> normalized.any { it.contains("vision change") || it.contains("blurred vision") }
                "fever" -> normalized.any { it == "fever" || it.contains("fever") }
                "vomiting" -> normalized.any { it.contains("vomit") }
                else -> false
            }
        }
        val entries = matched.mapNotNull { row ->
            val title = row["symptom_key"].replace('_', ' ').replaceFirstChar { it.uppercase() }
            val message = row[if (language == "hi") "guidance_hi" else "guidance_en"]
            if (message.isBlank()) null else OfflineInsight(title, message, row["urgency"] == "emergency")
        }.toMutableList()

        if (severity.equals("Severe", ignoreCase = true) &&
            entries.none { it.isUrgent }
        ) {
            entries.add(
                OfflineInsight(
                    if (language == "hi") "तेज लक्षण" else "Severe symptoms",
                    if (language == "hi")
                        "लक्षण बहुत तेज हैं। सुरक्षित रहने के लिए जल्द स्वास्थ्यकर्मी से संपर्क करें। यदि सांस लेने में कठिनाई, बेहोशी या असहनीय दर्द हो तो आपातकालीन सहायता लें।"
                    else
                        "Your symptoms are marked as severe. Contact a health professional promptly. Seek emergency help for breathing difficulty, fainting or unbearable pain.",
                    true
                )
            )
        }
        return entries.distinctBy { it.title }
    }

    fun cycleInsights(
        data: OfflineIntelligenceData,
        cycleRecords: List<CycleRecord>,
        language: String = "en"
    ): List<OfflineInsight> {
        val starts = cycleRecords.asSequence()
            .filter { it.event.equals("start", ignoreCase = true) }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .distinct()
            .sorted()
            .toList()
        val intervals = CycleCalculator.cycleIntervals(starts)
        val median = CycleCalculator.medianOf(intervals.takeLast(6))
        val rule = when {
            intervals.size < 2 -> "insufficient_data"
            intervals.maxOrNull()!! - intervals.minOrNull()!! >= 8 -> "variation"
            else -> "history_summary"
        }
        val selected = data.cycleRules.firstOrNull { it["rule_key"] == rule }
            ?: data.cycleRules.firstOrNull { it["rule_key"] == "insufficient_data" }
        val result = mutableListOf<OfflineInsight>()
        if (selected != null) {
            val message = if (language == "hi") selected["insight_hi"] else selected["insight_en"]
            result += OfflineInsight(
                if (language == "hi") "आपके चक्र का सारांश" else "Your cycle summary",
                listOfNotNull(message.takeIf { it.isNotBlank() }, selected["caution"].takeIf { it.isNotBlank() }).joinToString(" ")
            )
        }
        if (median != null) {
            result += OfflineInsight(
                if (language == "hi") "दर्ज चक्रों का मध्य मान" else "Median of recorded cycles",
                if (language == "hi") "आपके हाल के दर्ज चक्रों का मध्य मान $median दिन है। यह भविष्य की तारीख की गारंटी नहीं है।"
                else "The median of your recent recorded cycles is $median days. This does not guarantee a future date."
            )
        }
        return result
    }

    private fun readCsv(input: java.io.InputStream): List<OfflineKnowledgeEntry> =
        input.bufferedReader(Charsets.UTF_8).use { reader ->
            val rows = reader.readLines().filter { it.isNotBlank() }
            if (rows.isEmpty()) return@use emptyList()
            val headers = parseCsvLine(rows.first())
            rows.drop(1).mapNotNull { line ->
                val cells = parseCsvLine(line)
                if (cells.size != headers.size) null
                else OfflineKnowledgeEntry(headers.zip(cells).toMap())
            }
        }

    private fun parseCsvLine(line: String): List<String> {
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    cell.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    cells += cell.toString()
                    cell.setLength(0)
                }
                else -> cell.append(char)
            }
            index++
        }
        cells += cell.toString()
        return cells
    }
}
