package com.nexus.tts

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class PocketTtsModelStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "pocket-tts")
    val modelDir = File(root, MODEL_DIRECTORY)
    private val archive = File(root, "$MODEL_DIRECTORY.tar.bz2")
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun isInstalled(): Boolean = REQUIRED_FILES.all { File(modelDir, it).isFile && File(modelDir, it).length() > 0L }

    fun download(onProgress: (Long, Long) -> Unit = { _, _ -> }): File {
        root.mkdirs()
        require(root.usableSpace > 350L * 1024L * 1024L) {
            "Please keep at least 350 MB of free storage before downloading the offline voice model."
        }
        val partial = File(root, "pocket-model-download.part")
        partial.delete()
        try {
            val request = Request.Builder().url(MODEL_URL)
                .header("User-Agent", "Nexus-TTS-Android").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "The offline voice model could not be downloaded." }
                val body = response.body ?: error("The offline voice model download was empty.")
                val total = body.contentLength()
                require(total <= MAX_ARCHIVE_BYTES && (total < 0L || total > 50L * 1024L * 1024L)) {
                    "The downloaded voice model file did not pass its size check."
                }
                body.byteStream().use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var countTotal = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            countTotal += count
                            require(countTotal <= MAX_ARCHIVE_BYTES) { "The voice model download is larger than expected." }
                            output.write(buffer, 0, count)
                            onProgress(countTotal, total)
                        }
                        output.fd.sync()
                    }
                }
            }
            check(partial.length() > 50L * 1024L * 1024L) { "The downloaded voice model is incomplete." }
            archive.delete()
            check(partial.renameTo(archive)) { "The downloaded voice model could not be saved." }
            extractArchive()
            check(isInstalled()) { "The offline voice model is missing required files." }
            return modelDir
        } finally {
            partial.delete()
        }
    }

    private fun extractArchive() {
        val rootPath = root.canonicalFile
        modelDir.deleteRecursively()
        var totalExtracted = 0L
        BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive))).use { bz ->
            TarArchiveInputStream(bz).use { tar ->
                while (true) {
                    val entry = tar.nextTarEntry ?: break
                    val output = File(root, entry.name)
                    val canonical = output.canonicalFile
                    require(canonical.path.startsWith(rootPath.path + File.separator)) {
                        "The voice model archive contains an invalid file path."
                    }
                    if (entry.isDirectory) {
                        output.mkdirs()
                    } else {
                        require(entry.size in 0..MAX_EXTRACTED_FILE_BYTES) {
                            "The voice model archive contains an unexpected file size."
                        }
                        totalExtracted += entry.size
                        require(totalExtracted <= MAX_EXTRACTED_BYTES) {
                            "The extracted voice model is larger than expected."
                        }
                        output.parentFile?.mkdirs()
                        FileOutputStream(output).use { out ->
                            val buffer = ByteArray(64 * 1024)
                            var copied = 0L
                            while (true) {
                                val count = tar.read(buffer)
                                if (count < 0) break
                                copied += count
                                require(copied <= entry.size) { "A voice model file is larger than expected." }
                                out.write(buffer, 0, count)
                            }
                            check(copied == entry.size) { "A voice model file is incomplete." }
                            out.fd.sync()
                        }
                    }
                }
            }
        }
        archive.delete()
    }

    fun delete(): Boolean = modelDir.deleteRecursively()

    companion object {
        const val MODEL_DIRECTORY = "sherpa-onnx-pocket-tts-int8-2026-01-26"
        private const val MODEL_URL =
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-pocket-tts-int8-2026-01-26.tar.bz2"
        private const val MAX_ARCHIVE_BYTES = 180L * 1024L * 1024L
        private const val MAX_EXTRACTED_BYTES = 300L * 1024L * 1024L
        private const val MAX_EXTRACTED_FILE_BYTES = 180L * 1024L * 1024L
        private val REQUIRED_FILES = listOf(
            "lm_flow.int8.onnx", "lm_main.int8.onnx", "encoder.onnx",
            "decoder.int8.onnx", "text_conditioner.onnx", "vocab.json", "token_scores.json"
        )
    }
}
