package com.nexus.nivara.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class EncryptedWellnessStoreTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun newFile(): File =
        File(context.cacheDir, "nivara-test-${UUID.randomUUID()}.bin")

    @Test
    fun recordsAreEncryptedAndPortableBackupRestoresAllRecordTypes() {
        val sourceFile = newFile()
        val targetFile = newFile()
        try {
            val source = EncryptedWellnessStore(sourceFile)
            val wellness = WellnessEntry("2026-12-01", "Good", 4, "7.5", "Private note", 6)
            val cycle = CycleRecord("2026-12-01", "start", "Medium", "Cycle note", "Barrier method")
            val spotting = CycleRecord("2026-12-02", "spotting", "Spotting", "Spotting note")
            val symptom = SymptomRecord("2026-12-02", listOf("Cramps"), "Mild", "Symptom note")
            val profile = UserProfile("Ananya", 30, 5, "2026-12-01", true, 3, 8, 30)

            source.save(wellness)
            source.saveCycle(cycle)
            source.saveCycle(spotting)
            source.saveSymptoms(symptom)
            source.saveProfile(profile)

            val storedBytes = sourceFile.readBytes()
            val rawStoredText = String(storedBytes, Charsets.ISO_8859_1)
            assertFalse(rawStoredText.contains("Private note"))
            assertFalse(rawStoredText.contains("Cycle note"))
            assertFalse(rawStoredText.contains("Barrier method"))
            assertFalse(rawStoredText.contains("Spotting note"))
            assertFalse(rawStoredText.contains("Ananya"))

            val backup = source.exportEncryptedBackup("NivaraBackup2026".toCharArray())
            val restored = EncryptedWellnessStore(targetFile)
            restored.importEncryptedBackup(backup, "NivaraBackup2026".toCharArray())

            assertEquals(listOf(wellness), restored.readAll())
            assertEquals(listOf(cycle, spotting).sortedByDescending { it.date }, restored.readCycles())
            assertEquals(listOf(symptom), restored.readSymptoms())
            assertEquals(profile, restored.readProfile())
        } finally {
            sourceFile.delete()
            targetFile.delete()
        }
    }

    @Test
    fun deletingJournalNoteKeepsDailyCheckInDetails() {
        val file = newFile()
        try {
            val store = EncryptedWellnessStore(file)
            val entry = WellnessEntry("2026-12-05", "Good", 4, "7.5", "Keep other details", 5)
            store.save(entry)

            store.deleteJournalNote(entry.date)

            assertEquals(listOf(entry.copy(notes = "")), store.readAll())
        } finally {
            file.delete()
        }
    }

    @Test
    fun wrongBackupPasswordDoesNotReplaceExistingRecords() {
        val sourceFile = newFile()
        val targetFile = newFile()
        try {
            val source = EncryptedWellnessStore(sourceFile)
            source.save(WellnessEntry("2026-12-01", "Good", 4, "7", "Source note"))
            val backup = source.exportEncryptedBackup("CorrectBackupPass".toCharArray())

            val target = EncryptedWellnessStore(targetFile)
            val existing = WellnessEntry("2026-12-10", "Okay", 3, "8", "Keep this note")
            target.save(existing)

            var rejected = false
            try {
                target.importEncryptedBackup(backup, "WrongBackupPass".toCharArray())
            } catch (_: Exception) {
                rejected = true
            }

            assertEquals(true, rejected)
            assertEquals(listOf(existing), target.readAll())
        } finally {
            sourceFile.delete()
            targetFile.delete()
        }
    }
}
