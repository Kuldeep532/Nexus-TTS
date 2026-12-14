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

/** Downloads the official Apache-2.0 Kitten Nano 0.2 English voice pack. */
class KittenTtsModelStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "kitten-tts")
    val modelDir = File(root, MODEL_DIRECTORY)
    private val archive = File(root, "$MODEL_DIRECTORY.tar.bz2")
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun isInstalled(): Boolean =
        File(modelDir, "model.fp16.onnx").isFile &&
            File(modelDir, "voices.bin").isFile &&
            File(modelDir, "tokens.txt").isFile &&
            File(modelDir, "espeak-ng-data").isDirectory

    fun download(onProgress: (Long, Long) -> Unit = { _, _ -> }): File {
        if (isInstalled()) return modelDir
        root.mkdirs()
        require(root.usableSpace > MIN_FREE_SPACE_BYTES) {
            "Please free up at least 100 MB of phone storage, then try again."
        }
        val partial = File(root, "$MODEL_DIRECTORY.part")
        partial.delete()
        archive.delete()
        modelDir.deleteRecursively()
        try {
            val request = Request.Builder().url(MODEL_URL)
                .header("User-Agent", "Nexus-TTS-Android").build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "The Kitten voice model could not be downloaded. Please try again." }
                val body = response.body ?: error("The Kitten voice download was empty.")
                val total = body.contentLength().takeIf { it > 0L } ?: EXPECTED_ARCHIVE_BYTES
                require(total in MIN_ARCHIVE_BYTES..MAX_ARCHIVE_BYTES) {
                    "The Kitten voice download has an unexpected size. Please refresh and try again."
                }
                body.byteStream().use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            copied += count
                            require(copied <= MAX_ARCHIVE_BYTES) {
                                "The Kitten voice download is larger than expected."
                            }
                            output.write(buffer, 0, count)
                            onProgress(copied, total)
                        }
                        output.fd.sync()
                    }
                }
            }
            check(partial.length() in MIN_ARCHIVE_BYTES..MAX_ARCHIVE_BYTES) {
                "The Kitten voice download was incomplete. Please try again."
            }
            check(partial.renameTo(archive)) { "The Kitten voice file could not be saved." }
            extractSafely()
            check(isInstalled()) { "The Kitten voice files could not be prepared. Please try again." }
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
                        "The Kitten voice package contains an invalid file."
                    }
                    if (entry.isDirectory) {
                        output.mkdirs()
                        continue
                    }
                    if (!entry.isFile) continue
                    require(entry.size in 0..MAX_FILE_BYTES) {
                        "A Kitten voice file is larger than expected."
                    }
                    totalExtracted += entry.size
                    require(totalExtracted <= MAX_EXTRACTED_BYTES) {
                        "The Kitten voice package is larger than expected."
                    }
                    output.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(output)).use { stream ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            val count = tar.read(buffer)
                            if (count < 0) break
                            written += count
                            require(written <= entry.size) { "A Kitten voice file is damaged." }
                            stream.write(buffer, 0, count)
                        }
                        check(written == entry.size) { "A Kitten voice file is incomplete." }
                    }
                }
            }
        }
    }

    fun delete(): Boolean = modelDir.deleteRecursively()

    companion object {
        const val MODEL_DIRECTORY = "kitten-nano-en-v0_2-fp16"
        private const val MODEL_URL =
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kitten-nano-en-v0_2-fp16.tar.bz2"
        private const val MIN_FREE_SPACE_BYTES = 160L * 1024L * 1024L
        private const val EXPECTED_ARCHIVE_BYTES = 26_586_708L
        private const val MIN_ARCHIVE_BYTES = 10L * 1024L * 1024L
        private const val MAX_ARCHIVE_BYTES = 100L * 1024L * 1024L
        private const val MAX_EXTRACTED_BYTES = 150L * 1024L * 1024L
        private const val MAX_FILE_BYTES = 100L * 1024L * 1024L
    }
}
