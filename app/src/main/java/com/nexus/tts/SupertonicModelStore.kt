package com.nexus.tts

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/** Downloads the official quantized Supertonic 3 model into private app storage. */
class SupertonicModelStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "supertonic-3")
    private val modelDir = File(root, MODEL_DIRECTORY)
    private val archive = File(root, "supertonic-3.tar.bz2")
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun isInstalled(): Boolean = REQUIRED_FILES.all {
        File(modelDir, it).isFile && File(modelDir, it).length() > 0L
    }

    fun modelDirectory(): File = modelDir

    fun download(onProgress: (Long, Long) -> Unit = { _, _ -> }): File {
        if (isInstalled()) return modelDir
        root.mkdirs()
        require(root.usableSpace > MIN_FREE_SPACE_BYTES) {
            "Please free up some storage before downloading this voice pack."
        }
        val partial = File(root, "supertonic-3.part")
        partial.delete()
        archive.delete()
        modelDir.deleteRecursively()
        try {
            val request = Request.Builder().url(MODEL_URL)
                .header("User-Agent", "Nexus-TTS-Android").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "The voice pack could not be downloaded. Please try again." }
                val body = response.body ?: error("The voice pack is empty. Please try again.")
                val total = body.contentLength()
                require(total <= MAX_ARCHIVE_BYTES) { "This voice pack is larger than expected." }
                body.byteStream().use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            copied += count
                            require(copied <= MAX_ARCHIVE_BYTES) { "The voice pack is larger than expected." }
                            output.write(buffer, 0, count)
                            onProgress(copied, total)
                        }
                        output.fd.sync()
                    }
                }
            }
            check(partial.length() > MIN_ARCHIVE_BYTES) { "The voice pack download is incomplete." }
            archive.parentFile?.mkdirs()
            check(partial.renameTo(archive)) { "The voice pack could not be saved." }
            extractSafely()
            check(isInstalled()) { "The voice pack could not be prepared. Please try again." }
            return modelDir
        } finally {
            partial.delete()
            archive.delete()
        }
    }

    private fun extractSafely() {
        val base = root.canonicalFile
        var totalExtracted = 0L
        BZip2CompressorInputStream(BufferedInputStream(archive.inputStream()), true).use { bz ->
            TarArchiveInputStream(bz).use { tar ->
                while (true) {
                    val entry = tar.nextTarEntry ?: break
                    val output = File(root, entry.name).canonicalFile
                    require(output.path.startsWith(base.path + File.separator)) {
                        "The voice pack contains an invalid file."
                    }
                    if (entry.isDirectory) {
                        output.mkdirs()
                        continue
                    }
                    if (!entry.isFile) continue
                    require(entry.size in 0..MAX_FILE_BYTES) { "A voice file is larger than expected." }
                    totalExtracted += entry.size
                    require(totalExtracted <= MAX_EXTRACTED_BYTES) { "The voice pack is larger than expected." }
                    output.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(output)).use { stream ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            val count = tar.read(buffer)
                            if (count < 0) break
                            written += count
                            require(written <= entry.size) { "A voice file is damaged." }
                            stream.write(buffer, 0, count)
                        }
                        check(written == entry.size) { "A voice file is incomplete." }
                    }
                }
            }
        }
    }

    fun delete(): Boolean = modelDir.deleteRecursively()

    companion object {
        const val MODEL_DIRECTORY = "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"
        private const val MODEL_URL =
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
        private const val MIN_FREE_SPACE_BYTES = 400L * 1024L * 1024L
        private const val MIN_ARCHIVE_BYTES = 80L * 1024L * 1024L
        private const val MAX_ARCHIVE_BYTES = 250L * 1024L * 1024L
        private const val MAX_EXTRACTED_BYTES = 400L * 1024L * 1024L
        private const val MAX_FILE_BYTES = 200L * 1024L * 1024L
        val REQUIRED_FILES = listOf(
            "duration_predictor.int8.onnx",
            "text_encoder.int8.onnx",
            "vector_estimator.int8.onnx",
            "vocoder.int8.onnx",
            "tts.json",
            "unicode_indexer.bin",
            "voice.bin"
        )
    }
}
