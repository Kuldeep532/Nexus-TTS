package com.nexus.tts

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Downloads Piper voice packages on demand.
 *
 * Each voice is stored in the app's private files directory. A model is only
 * considered installed after both the ONNX model and its JSON configuration
 * have been downloaded and their catalog checksums have been verified.
 */
data class PiperVoice(
    val key: String,
    val displayName: String,
    val languageCode: String,
    val languageName: String,
    val quality: String,
    val speakerCount: Int,
    val modelPath: String,
    val configPath: String,
    val modelSizeBytes: Long,
    val configSizeBytes: Long,
    val modelMd5: String,
    val configMd5: String
) {
    val folderName: String get() = key.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val totalSizeBytes: Long get() = modelSizeBytes + configSizeBytes
}

class PiperVoiceLibrary(context: Context) {
    private val root = File(context.applicationContext.filesDir, "voice-library/piper")
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    fun loadCatalog(): List<PiperVoice> {
        val request = Request.Builder()
            .url(CATALOG_URL)
            .header("User-Agent", "Nexus-TTS-Android")
            .build()

        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Voice catalog is temporarily unavailable." }
            val body = response.body?.string()
                ?: throw IllegalStateException("Voice catalog is empty.")
            val json = JSONObject(body)
            val voices = ArrayList<PiperVoice>()

            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = json.optJSONObject(key) ?: continue
                val language = item.optJSONObject("language") ?: continue
                val files = item.optJSONObject("files") ?: continue

                val modelEntry = findFile(files, ".onnx") ?: continue
                val configEntry = findFile(files, ".onnx.json") ?: continue

                voices += PiperVoice(
                    key = key,
                    displayName = item.optString("name", key),
                    languageCode = language.optString("code", ""),
                    languageName = language.optString("name_english", ""),
                    quality = item.optString("quality", "unknown"),
                    speakerCount = item.optInt("num_speakers", 1),
                    modelPath = modelEntry.first,
                    configPath = configEntry.first,
                    modelSizeBytes = modelEntry.second.optLong("size_bytes", -1L),
                    configSizeBytes = configEntry.second.optLong("size_bytes", -1L),
                    modelMd5 = modelEntry.second.optString("md5_digest", ""),
                    configMd5 = configEntry.second.optString("md5_digest", "")
                )
            }

            return voices.sortedWith(
                compareBy<PiperVoice> { it.languageName.lowercase() }
                    .thenBy { it.displayName.lowercase() }
                    .thenBy { it.quality }
            )
        }
    }

    fun isInstalled(voice: PiperVoice): Boolean {
        val folder = File(root, voice.folderName)
        val model = File(folder, "model.onnx")
        val config = File(folder, "model.onnx.json")
        return model.isFile && config.isFile &&
            checksum(model) == voice.modelMd5 &&
            checksum(config) == voice.configMd5
    }

    /**
     * Downloads a voice after the user selects it. The callback reports
     * combined progress from 0 to 100. This method should run off the UI thread.
     */
    fun downloadVoice(
        voice: PiperVoice,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _, _ -> }
    ): File {
        root.mkdirs()
        val destination = File(root, voice.folderName)
        destination.mkdirs()

        val model = File(destination, "model.onnx")
        val config = File(destination, "model.onnx.json")
        val total = voice.totalSizeBytes
        var completed = 0L

        try {
            if (!isValidFile(model, voice.modelMd5)) {
                completed = 0L
                downloadFile(voice.modelPath, model, voice.modelMd5) { bytes ->
                    onProgress(progress(completed + bytes, total), completed + bytes, total)
                }
                completed += model.length()
            } else {
                completed += model.length()
            }

            if (!isValidFile(config, voice.configMd5)) {
                downloadFile(voice.configPath, config, voice.configMd5) { bytes ->
                    onProgress(progress(completed + bytes, total), completed + bytes, total)
                }
            }

            check(isValidFile(model, voice.modelMd5) && isValidFile(config, voice.configMd5)) {
                "The downloaded voice could not be verified. Please try again."
            }
            onProgress(100, total, total)
            return destination
        } catch (error: Exception) {
            model.takeIf { it.exists() && !isValidFile(it, voice.modelMd5) }?.delete()
            config.takeIf { it.exists() && !isValidFile(it, voice.configMd5) }?.delete()
            throw error
        }
    }

    fun installedVoices(catalog: List<PiperVoice>): List<PiperVoice> =
        catalog.filter(::isInstalled)

    private fun downloadFile(
        relativePath: String,
        destination: File,
        expectedMd5: String,
        onBytes: (Long) -> Unit
    ) {
        val encodedPath = relativePath.split("/").joinToString("/") { segment ->
            java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        val request = Request.Builder()
            .url("$MODEL_BASE/$encodedPath")
            .header("User-Agent", "Nexus-TTS-Android")
            .build()

        val temporary = File(destination.parentFile, destination.name + ".partial")
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "This voice could not be downloaded right now." }
            val body = response.body ?: throw IllegalStateException("The voice download was empty.")
            var downloaded = 0L
            body.byteStream().use { input ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        onBytes(downloaded)
                    }
                    output.fd.sync()
                }
            }

            check(expectedMd5.isNotBlank() && checksum(temporary) == expectedMd5) {
                "The voice file did not pass its safety check."
            }
            if (destination.exists()) destination.delete()
            check(temporary.renameTo(destination)) { "The voice could not be saved on this phone." }
        }
    }

    private fun findFile(files: JSONObject, suffix: String): Pair<String, JSONObject>? {
        val iterator = files.keys()
        while (iterator.hasNext()) {
            val path = iterator.next()
            if ((suffix == ".onnx" && path.endsWith(".onnx")) ||\n                (suffix != ".onnx" && path.endsWith(suffix))) {
                return path to (files.optJSONObject(path) ?: JSONObject())
            }
        }
        return null
    }

    private fun isValidFile(file: File, md5: String): Boolean =
        file.isFile && md5.isNotBlank() && checksum(file) == md5

    private fun checksum(file: File): String {
        val digest = MessageDigest.getInstance("MD5")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun progress(downloaded: Long, total: Long): Int =
        if (total <= 0L) 0 else ((downloaded * 100L) / total).toInt().coerceIn(0, 99)

    companion object {
        private const val CATALOG_URL =
            "https://huggingface.co/rhasspy/piper-voices/resolve/main/voices.json"
        private const val MODEL_BASE =
            "https://huggingface.co/rhasspy/piper-voices/resolve/main"
    }
}
