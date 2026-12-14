package com.nexus.tts

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class KokoroModelStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "kokoro")
    private val model = File(root, MODEL_NAME)
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun isInstalled(): Boolean = model.isFile && model.length() > MIN_MODEL_BYTES
    fun modelFile(): File = model

    fun download(onProgress: (Long, Long) -> Unit = { _, _ -> }): File {
        root.mkdirs()
        require(root.usableSpace > 450L * 1024L * 1024L) {
            "At least 450 MB of free storage is required for this voice model."
        }
        val partial = File(root, "$MODEL_NAME.part")
        partial.delete()
        try {
            val request = Request.Builder().url(MODEL_URL)
                .header("User-Agent", "Nexus-TTS-Android").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "The Kokoro voice model could not be downloaded." }
                val body = response.body ?: error("The Kokoro voice model download was empty.")
                val total = body.contentLength()
                require(total <= MAX_MODEL_BYTES && (total < 0L || total >= MIN_MODEL_BYTES)) {
                    "The downloaded model size is not valid."
                }
                body.byteStream().use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var countTotal = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            countTotal += count
                            require(countTotal <= MAX_MODEL_BYTES) { "The model file is larger than expected." }
                            output.write(buffer, 0, count)
                            onProgress(countTotal, total)
                        }
                        output.fd.sync()
                    }
                }
            }
            check(partial.length() > MIN_MODEL_BYTES) { "The downloaded model file is incomplete." }
            model.delete()
            check(partial.renameTo(model)) { "The model could not be saved on this phone." }
            return model
        } finally {
            partial.delete()
        }
    }

    fun delete(): Boolean = model.delete()

    companion object {
        const val MODEL_NAME = "kokoro_int8_fp16.litertlm"
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/Kokoro-82M/resolve/main/kokoro_int8_fp16.litertlm"
        private const val MIN_MODEL_BYTES = 200L * 1024L * 1024L
        private const val MAX_MODEL_BYTES = 500L * 1024L * 1024L
    }
}
