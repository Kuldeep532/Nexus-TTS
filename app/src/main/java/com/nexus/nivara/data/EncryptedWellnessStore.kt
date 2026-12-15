package com.nexus.nivara.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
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
    val notes: String
)

class EncryptedWellnessStore(private val file: File) {
    companion object {
        private const val KEY_ALIAS = "nivara_wellness_v1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }

    @Synchronized
    fun readAll(): List<WellnessEntry> {
        if (!file.exists()) return emptyList()
        val bytes = file.readBytes()
        require(bytes.size > 12) { "Stored information could not be read." }
        val nonce = bytes.copyOfRange(0, 12)
        val encrypted = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, nonce))
        val json = String(cipher.doFinal(encrypted), Charsets.UTF_8)
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            WellnessEntry(
                date = item.optString("date"),
                mood = item.optString("mood"),
                energy = item.optInt("energy", 3),
                sleepHours = item.optString("sleepHours"),
                notes = item.optString("notes")
            )
        }.sortedByDescending { it.date }
    }

    @Synchronized
    fun save(entry: WellnessEntry) {
        val entries = readAll().filterNot { it.date == entry.date } + entry
        val array = JSONArray()
        entries.sortedByDescending { it.date }.forEach { item ->
            array.put(JSONObject().apply {
                put("date", item.date)
                put("mood", item.mood)
                put("energy", item.energy)
                put("sleepHours", item.sleepHours)
                put("notes", item.notes)
            })
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        val output = cipher.iv + encrypted
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, file.name + ".new")
        temporary.writeBytes(output)
        if (file.exists() && !file.delete()) {
            temporary.delete()
            error("Could not safely update private information.")
        }
        if (!temporary.renameTo(file)) {
            temporary.delete()
            error("Could not safely save private information.")
        }
    }

    @Synchronized
    fun delete(date: String) {
        val remaining = readAll().filterNot { it.date == date }
        val array = JSONArray()
        remaining.forEach { item ->
            array.put(JSONObject().apply {
                put("date", item.date)
                put("mood", item.mood)
                put("energy", item.energy)
                put("sleepHours", item.sleepHours)
                put("notes", item.notes)
            })
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        val temporary = File(file.parentFile, file.name + ".new")
        temporary.writeBytes(cipher.iv + encrypted)
        if (file.exists() && !file.delete()) {
            temporary.delete()
            error("Could not safely update private information.")
        }
        if (!temporary.renameTo(file)) {
            temporary.delete()
            error("Could not safely update private information.")
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
