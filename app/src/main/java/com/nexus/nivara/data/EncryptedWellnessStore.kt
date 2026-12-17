package com.nexus.nivara.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class WellnessEntry(
    val date: String,
    val mood: String,
    val energy: Int,
    val sleepHours: String,
    val notes: String,
    val waterServings: Int = 0
)

data class CycleRecord(
    val date: String,
    val event: String,
    val flow: String,
    val notes: String,
    val contraception: String = ""
)

data class SymptomRecord(
    val date: String,
    val symptoms: List<String>,
    val severity: String,
    val notes: String
)

data class UserProfile(
    val displayName: String,
    val usualCycleLength: Int = 28,
    val usualPeriodLength: Int = 5,
    val lastPeriodStart: String = "",
    val remindersEnabled: Boolean = false,
    val reminderDaysBefore: Int = 3,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val pregnancyModeEnabled: Boolean = false,
    val pregnancyStartDate: String = ""
)

object OfflineMessageTemplates {
    val notificationMessages = listOf(
        "Take a moment to check in with yourself. Your wellbeing matters.",
        "Your cycle is personal. There is no need to compare it with anyone else's.",
        "If your period arrives early or late, record what happened without judgement.",
        "Remember to keep your preferred period products within easy reach.",
        "Take a gentle pause and notice how you are feeling today.",
        "Your symptoms deserve attention, even when they are difficult to describe.",
        "A period prediction is only an estimate. Your body does not follow an app schedule.",
        "Drink fluids regularly and rest when your body asks for it.",
        "If pain is stopping your usual activities, you deserve support.",
        "Small notes today may help you explain a pattern at a health appointment.",
        "Your period is not something to feel ashamed of.",
        "Choose the menstrual product that feels comfortable and works for you.",
        "Remember to change or clean your period product according to its instructions.",
        "Be patient with yourself. Cycle patterns can naturally vary.",
        "You can update your cycle diary whenever you are ready.",
        "Your health information is personal. Share it only when you choose.",
        "Take a breath. You do not have to complete every task today.",
        "Notice changes in your mood without blaming yourself.",
        "If bleeding feels unusually heavy, do not ignore how your body feels.",
        "Keep a note of pain, bleeding and other changes that concern you.",
        "Rest is a valid part of caring for yourself.",
        "Your wellbeing matters on period days and every other day too.",
        "Do not use a calendar estimate as a way to prevent pregnancy.",
        "If you are unsure about a symptom, a qualified health worker can help.",
        "Your cycle history is a record, not a judgement.",
        "Make time for a comfortable meal and a little rest.",
        "Your body can change over time. It is okay to ask questions.",
        "If a symptom is severe or getting worse, seek medical help promptly.",
        "Keep your health notes simple and honest. You do not need to guess missing dates.",
        "You deserve respectful and private menstrual care.",
        "Take today at your own pace. Small steps are enough.",
        "Check that your period supplies are clean, dry and ready to use.",
        "Notice what helps you feel comfortable, and make a note if useful.",
        "Do not delay urgent care while waiting for an app reminder.",
        "Be kind to yourself when your plans need to change.",
        "A gentle check-in can help you notice what you need today.",
        "Your health choices should be informed and free from pressure.",
        "An app can support your diary, but it cannot replace medical care.",
        "Thank yourself for taking a moment to care for your wellbeing.",
        "Whenever you need support, reaching out is a strength."
    )
}

data class PrivateWellnessData(
    val wellness: List<WellnessEntry> = emptyList(),
    val cycles: List<CycleRecord> = emptyList(),
    val symptoms: List<SymptomRecord> = emptyList(),
    val profile: UserProfile? = null
)

class EncryptedWellnessStore(file: File) {
    private val baseFile = file
    private val storage = AtomicFile(baseFile)

    companion object {
        private const val KEY_ALIAS = "nivara_wellness_v1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val NONCE_LENGTH = 12
        private const val MAX_BACKUP_BYTES = 20 * 1024 * 1024
        private val BACKUP_MAGIC = "NIVARA1".toByteArray(Charsets.US_ASCII)
    }

    @Synchronized
    fun readAll(): List<WellnessEntry> = readData().wellness.sortedByDescending { it.date }

    @Synchronized
    fun readCycles(): List<CycleRecord> = readData().cycles.sortedByDescending { it.date }

    @Synchronized
    fun readSymptoms(): List<SymptomRecord> = readData().symptoms.sortedByDescending { it.date }

    @Synchronized
    fun readProfile(): UserProfile? = readData().profile

    @Synchronized
    fun saveProfile(profile: UserProfile, initialCycle: CycleRecord? = null) {
        require(profile.displayName.isNotBlank() && profile.displayName.length <= 60)
        require(profile.usualCycleLength in 15..60)
        require(profile.usualPeriodLength in 2..10)
        require(profile.reminderDaysBefore in 1..7)
        require(profile.reminderHour in 0..23 && profile.reminderMinute in 0..59)
        require(profile.lastPeriodStart.isBlank() || runCatching {
            java.time.LocalDate.parse(profile.lastPeriodStart)
        }.isSuccess)
        val data = readData()
        val updatedCycles = if (initialCycle == null ||
            data.cycles.any { it.event == "start" && it.date == initialCycle.date }) {
            data.cycles
        } else {
            data.cycles + initialCycle
        }
        // Save the profile and its optional first cycle date in one encrypted,
        // atomic write so first-run setup cannot leave half-saved information.
        writeData(data.copy(profile = profile, cycles = updatedCycles))
    }

    @Synchronized
    fun save(entry: WellnessEntry) {
        val data = readData()
        writeData(data.copy(wellness = data.wellness.filterNot { it.date == entry.date } + entry))
    }

    @Synchronized
    fun clearAll() {
        writeData(PrivateWellnessData())
    }

    @Synchronized
    fun delete(date: String) {
        val data = readData()
        writeData(data.copy(wellness = data.wellness.filterNot { it.date == date }))
    }

    @Synchronized
    fun deleteJournalNote(date: String) {
        val data = readData()
        val updated = data.wellness.map { entry ->
            if (entry.date == date) entry.copy(notes = "") else entry
        }
        writeData(data.copy(wellness = updated))
    }

    @Synchronized
    fun saveCycle(record: CycleRecord) {
        val data = readData()
        val updated = data.cycles.filterNot { it.date == record.date && it.event == record.event } + record
        writeData(data.copy(cycles = updated))
    }

    @Synchronized
    fun deleteCycle(date: String, event: String) {
        val data = readData()
        writeData(data.copy(cycles = data.cycles.filterNot { it.date == date && it.event == event }))
    }

    @Synchronized
    fun saveSymptoms(record: SymptomRecord) {
        val data = readData()
        writeData(data.copy(symptoms = data.symptoms.filterNot { it.date == record.date } + record))
    }

    @Synchronized
    fun deleteSymptoms(date: String) {
        val data = readData()
        writeData(data.copy(symptoms = data.symptoms.filterNot { it.date == date }))
    }

    private fun readData(): PrivateWellnessData {
        if (!baseFile.exists() && !File(baseFile.path + ".bak").exists()) return PrivateWellnessData()
        val bytes = storage.openRead().use { it.readBytes() }
        require(bytes.size > NONCE_LENGTH) { "Stored information could not be read." }
        val nonce = bytes.copyOfRange(0, NONCE_LENGTH)
        val encrypted = bytes.copyOfRange(NONCE_LENGTH, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, nonce))
        val json = String(cipher.doFinal(encrypted), Charsets.UTF_8).trim()
        if (json.startsWith("[")) {
            val legacy = JSONArray(json)
            val entries = (0 until legacy.length()).map { index ->
                val item = legacy.getJSONObject(index)
                WellnessEntry(
                    date = item.optString("date"),
                    mood = item.optString("mood"),
                    energy = item.optInt("energy", 3),
                    sleepHours = item.optString("sleepHours"),
                    notes = item.optString("notes"),
                    waterServings = item.optInt("waterServings", 0)
                )
            }
            return PrivateWellnessData(wellness = entries)
        }
        val root = JSONObject(json)
        return PrivateWellnessData(
            wellness = root.optJSONArray("wellness").toWellness(),
            cycles = root.optJSONArray("cycles").toCycles(),
            symptoms = root.optJSONArray("symptoms").toSymptoms(),
            profile = root.optJSONObject("profile")?.toProfile()
        )
    }

    private fun writeData(data: PrivateWellnessData) {
        val root = JSONObject().apply {
            put("version", 3)
            put("wellness", JSONArray().apply {
                data.wellness.forEach { entry ->
                    put(JSONObject().apply {
                        put("date", entry.date)
                        put("mood", entry.mood)
                        put("energy", entry.energy)
                        put("sleepHours", entry.sleepHours)
                        put("notes", entry.notes)
                        put("waterServings", entry.waterServings.coerceIn(0, 20))
                    })
                }
            })
            put("cycles", JSONArray().apply {
                data.cycles.forEach { record ->
                    put(JSONObject().apply {
                        put("date", record.date)
                        put("event", record.event)
                        put("flow", record.flow)
                        put("notes", record.notes)
                        put("contraception", record.contraception)
                    })
                }
            })
            put("symptoms", JSONArray().apply {
                data.symptoms.forEach { record ->
                    put(JSONObject().apply {
                        put("date", record.date)
                        put("symptoms", JSONArray(record.symptoms))
                        put("severity", record.severity)
                        put("notes", record.notes)
                    })
                }
            })
            data.profile?.let { put("profile", it.toJson()) }
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val output = cipher.iv + cipher.doFinal(root.toString().toByteArray(Charsets.UTF_8))
        val stream = storage.startWrite()
        try {
            stream.write(output)
            storage.finishWrite(stream)
        } catch (error: Exception) {
            storage.failWrite(stream)
            throw error
        }
    }

    private fun JSONObject.toProfile(): UserProfile = UserProfile(
        displayName = optString("displayName"),
        usualCycleLength = optInt("usualCycleLength", 28).coerceIn(15, 60),
        usualPeriodLength = optInt("usualPeriodLength", 5).coerceIn(2, 10),
        lastPeriodStart = optString("lastPeriodStart"),
        remindersEnabled = optBoolean("remindersEnabled", false),
        reminderDaysBefore = optInt("reminderDaysBefore", 3).coerceIn(1, 7),
        reminderHour = optInt("reminderHour", 9).coerceIn(0, 23),
        reminderMinute = optInt("reminderMinute", 0).coerceIn(0, 59),
        pregnancyModeEnabled = optBoolean("pregnancyModeEnabled", false),
        pregnancyStartDate = optString("pregnancyStartDate").takeIf {
            it.isBlank() || runCatching { java.time.LocalDate.parse(it) }.isSuccess
        } ?: ""
    )

    private fun UserProfile.toJson(): JSONObject = JSONObject().apply {
        put("displayName", displayName)
        put("usualCycleLength", usualCycleLength)
        put("usualPeriodLength", usualPeriodLength)
        put("lastPeriodStart", lastPeriodStart)
        put("remindersEnabled", remindersEnabled)
        put("reminderDaysBefore", reminderDaysBefore)
        put("reminderHour", reminderHour)
        put("reminderMinute", reminderMinute)
        put("pregnancyModeEnabled", pregnancyModeEnabled)
        put("pregnancyStartDate", pregnancyStartDate)
    }

    private fun JSONArray?.toWellness(): List<WellnessEntry> {
        if (this == null) return emptyList()
        return (0 until length()).map { index ->
            val item = getJSONObject(index)
            WellnessEntry(item.optString("date"), item.optString("mood"), item.optInt("energy", 3),
                item.optString("sleepHours"), item.optString("notes"), item.optInt("waterServings", 0))
        }
    }

    private fun JSONArray?.toCycles(): List<CycleRecord> {
        if (this == null) return emptyList()
        return (0 until length()).map { index ->
            val item = getJSONObject(index)
            CycleRecord(item.optString("date"), item.optString("event"), item.optString("flow"), item.optString("notes"), item.optString("contraception"))
        }
    }

    private fun JSONArray?.toSymptoms(): List<SymptomRecord> {
        if (this == null) return emptyList()
        return (0 until length()).map { index ->
            val item = getJSONObject(index)
            val values = item.optJSONArray("symptoms") ?: JSONArray()
            SymptomRecord(item.optString("date"),
                (0 until values.length()).map { values.optString(it) },
                item.optString("severity"), item.optString("notes"))
        }
    }

    /**
     * Creates a portable, password-protected backup. The backup key is derived from
     * the user's passphrase, so it can be restored on a different Android device.
     */
    @Synchronized
    fun exportEncryptedBackup(passphrase: CharArray): ByteArray {
        try {
            require(passphrase.size >= 8) { "Use a backup password with at least 8 characters." }
            val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
            val key = deriveBackupKey(passphrase, salt)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encrypted = cipher.doFinal(backupJson(readData()).toByteArray(Charsets.UTF_8))
            val backup = BACKUP_MAGIC + salt + cipher.iv + encrypted
            require(backup.size <= MAX_BACKUP_BYTES) { "Your backup is too large to export as one file." }
            return backup
        } finally {
            passphrase.fill('\u0000')
        }
    }

    /**
     * Validates and decrypts the complete backup before replacing any local records.
     * A wrong password or damaged file leaves existing records untouched.
     */
    @Synchronized
    fun importEncryptedBackup(backup: ByteArray, passphrase: CharArray) {
        try {
            require(passphrase.size >= 8) { "Enter the password used when this backup was created." }
            val headerSize = BACKUP_MAGIC.size + 16 + NONCE_LENGTH
            require(backup.size in (headerSize + 1)..MAX_BACKUP_BYTES &&
                backup.copyOfRange(0, BACKUP_MAGIC.size).contentEquals(BACKUP_MAGIC)) {
                "This file is not a supported Nivara backup."
            }
            val saltStart = BACKUP_MAGIC.size
            val salt = backup.copyOfRange(saltStart, saltStart + 16)
            val nonce = backup.copyOfRange(saltStart + 16, headerSize)
            val encrypted = backup.copyOfRange(headerSize, backup.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, deriveBackupKey(passphrase, salt), GCMParameterSpec(128, nonce))
            val json = String(cipher.doFinal(encrypted), Charsets.UTF_8)
            val restored = parseBackupJson(json)
            writeData(restored)
        } finally {
            passphrase.fill('\u0000')
        }
    }

    private fun deriveBackupKey(passphrase: CharArray, salt: ByteArray): javax.crypto.SecretKey {
        val spec = javax.crypto.spec.PBEKeySpec(passphrase, salt, 210_000, 256)
        return try {
            val bytes = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            javax.crypto.spec.SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun backupJson(data: PrivateWellnessData): String = JSONObject().apply {
        put("format", "nivara-backup")
        put("version", 1)
        put("wellness", JSONArray().apply {
            data.wellness.forEach { entry ->
                put(JSONObject().apply {
                    put("date", entry.date); put("mood", entry.mood); put("energy", entry.energy)
                    put("sleepHours", entry.sleepHours); put("notes", entry.notes)
                    put("waterServings", entry.waterServings.coerceIn(0, 20))
                })
            }
        })
        put("cycles", JSONArray().apply {
            data.cycles.forEach { record ->
                put(JSONObject().apply {
                    put("date", record.date); put("event", record.event)
                    put("flow", record.flow); put("notes", record.notes)
                    put("contraception", record.contraception)
                })
            }
        })
        put("symptoms", JSONArray().apply {
            data.symptoms.forEach { record ->
                put(JSONObject().apply {
                    put("date", record.date); put("symptoms", JSONArray(record.symptoms))
                    put("severity", record.severity); put("notes", record.notes)
                })
            }
        })
        data.profile?.let { put("profile", it.toJson()) }
    }.toString()

    private fun parseBackupJson(json: String): PrivateWellnessData {
        val root = JSONObject(json)
        require(root.optString("format") == "nivara-backup" && root.optInt("version") == 1) {
            "This backup version is not supported."
        }
        return PrivateWellnessData(
            wellness = root.optJSONArray("wellness").toWellness(),
            cycles = root.optJSONArray("cycles").toCycles(),
            symptoms = root.optJSONArray("symptoms").toSymptoms(),
            profile = root.optJSONObject("profile")?.toProfile()
        )
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
