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

/**
 * Downloads and safely extracts one sherpa-onnx-ready Piper voice.
 *
 * Call download() from a worker thread. Models remain in app-private storage.
 * The archive is committed only after extraction and basic model checks pass.
 */
class SherpaPiperModelStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, "piper-voices")
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    data class DownloadProgress(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val extracting: Boolean = false
    ) {
        val percent: Int
            get() = if (totalBytes <= 0L) -1 else
                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
    }

    fun isInstalled(voice: SherpaPiperVoice): Boolean =
        modelDirectory(voice).let { directory ->
            val model = if (directory.isDirectory) findModelFile(directory) else null
            model != null && File(model.parentFile, "tokens.txt").isFile
        }

    fun installedVoices(): Set<String> =
        root.listFiles()?.filter { it.isDirectory }?.map { it.name }?.toSet() ?: emptySet()

    fun modelDirectory(voice: SherpaPiperVoice): File =
        File(root, voice.id.replace(Regex("[^A-Za-z0-9._-]"), "_"))

    /**
     * @param onProgress receives download and extraction updates.
     * @return the installed model directory.
     */
    fun download(
        voice: SherpaPiperVoice,
        onProgress: (DownloadProgress) -> Unit = {}
    ): File {
        require(voice.archiveUrl.startsWith("https://")) {
            "This voice download address is not secure."
        }
        require(voice.id.matches(Regex("[A-Za-z0-9._-]+"))) {
            "This voice has an invalid name."
        }

        root.mkdirs()
        val target = modelDirectory(voice)
        if (isInstalled(voice)) return target

        val archive = File(root, "${voice.id}.tar.bz2.part")
        val staging = File(root, "${voice.id}.installing")
        archive.delete()
        staging.deleteRecursively()

        try {
            val request = Request.Builder()
                .url(voice.archiveUrl)
                .header("User-Agent", "Nexus-TTS-Android")
                .build()

            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "The selected voice could not be downloaded." }
                val body = response.body ?: error("The selected voice download was empty.")
                val total = body.contentLength().takeIf { it > 0L } ?: voice.archiveSizeBytes
                require(total <= MAX_ARCHIVE_BYTES) { "This voice package is larger than the supported download limit." }
                val requiredSpace = total.coerceAtLeast(1L) * 2L + MIN_FREE_SPACE_BYTES
                require(root.usableSpace > requiredSpace) {
                    "There is not enough free storage for this voice and its extracted files."
                }

                body.byteStream().use { input ->
                    FileOutputStream(archive).use { fileOutput ->
                        BufferedOutputStream(fileOutput).use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var downloaded = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                downloaded += count
                                require(downloaded <= MAX_ARCHIVE_BYTES) {
                                    "The voice package exceeded the supported download size."
                                }
                                output.write(buffer, 0, count)
                                onProgress(DownloadProgress(downloaded, total))
                            }
                            output.flush()
                        }
                    }
                }
            }

            check(archive.length() > 0L) { "The selected voice download was empty." }
            onProgress(DownloadProgress(archive.length(), archive.length(), extracting = true))
            extractSafely(archive, staging)
            verifyOfficialVoiceLicense(staging)

            val model = findModelFile(staging)
                ?: error("The downloaded voice package does not contain a compatible speech model.")
            check(File(model.parentFile, "tokens.txt").isFile) {
                "The downloaded voice package is missing its speech data."
            }

            // Preserve the complete package layout, including phonemizer data.
            val normalized = File(root, "${voice.id}.ready")
            normalized.deleteRecursively()
            check(staging.renameTo(normalized)) {
                "The voice could not be saved on this phone."
            }
            target.deleteRecursively()
            check(normalized.renameTo(target)) { "The voice could not be activated from storage." }
            return target
        } catch (error: Exception) {
            target.deleteRecursively()
            throw error
        } finally {
            archive.delete()
            staging.deleteRecursively()
            File(root, "${voice.id}.ready").deleteRecursively()
        }
    }

    fun delete(voice: SherpaPiperVoice): Boolean = modelDirectory(voice).deleteRecursively()

    /**
     * Piper voices have individual dataset/model terms. Keep only packages whose
     * official MODEL_CARD states a permissive license and does not identify the
     * known non-commercial Lessac training lineage.
     */
    private fun verifyOfficialVoiceLicense(directory: File) {
        val card = directory.walkTopDown().firstOrNull {
            it.isFile && it.name.equals("MODEL_CARD", ignoreCase = true)
        } ?: error("This Piper voice does not include its official license information, so it cannot be installed.")

        val text = card.readText()
        val license = Regex("(?im)^\\s*License\\s*:\\s*(.+?)\\s*$")
            .find(text)?.groupValues?.get(1)?.trim()
            ?: error("The Piper voice license could not be confirmed. This voice was not installed.")

        val normalized = license.lowercase().replace(Regex("[^a-z0-9]"), "")
        val allowed = normalized == "mit" ||
            normalized.startsWith("cc0") ||
            normalized.startsWith("ccby30") ||
            normalized.startsWith("ccby40") ||
            normalized.startsWith("apache20") ||
            normalized.startsWith("bsd3clause")
        val hasRestrictedLineage = text.contains("lessac", ignoreCase = true)
        require(allowed && !hasRestrictedLineage) {
            "This Piper voice has restricted or unverified usage terms, so it was not installed. Please choose another voice."
        }
    }

    private fun extractSafely(archive: File, destination: File) {
        destination.mkdirs()
        var extractedBytes = 0L
        val base = destination.canonicalFile
        BufferedInputStream(archive.inputStream()).use { buffered ->
            BZip2CompressorInputStream(buffered, true).use { bz ->
                TarArchiveInputStream(bz).use { tar ->
                    while (true) {
                        val entry = tar.nextTarEntry ?: break
                        val output = File(destination, entry.name).canonicalFile
                        require(output.path == base.path || output.path.startsWith(base.path + File.separator)) {
                            "The voice package contains an unsafe file path."
                        }
                        if (entry.isDirectory) {
                            output.mkdirs()
                            continue
                        }
                        if (!entry.isFile) continue

                        extractedBytes += entry.size.coerceAtLeast(0L)
                        require(extractedBytes <= MAX_EXTRACTED_BYTES) {
                            "The extracted voice package is larger than the supported limit."
                        }
                        output.parentFile?.mkdirs()
                        BufferedOutputStream(FileOutputStream(output)).use { stream ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var written = 0L
                            while (true) {
                                val count = tar.read(buffer)
                                if (count < 0) break
                                written += count
                                require(written <= entry.size + 1L) { "A voice file has an invalid size." }
                                stream.write(buffer, 0, count)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun findModelFile(directory: File): File? =
        directory.walkTopDown().firstOrNull {
            it.isFile && it.extension.equals("onnx", ignoreCase = true)
        }

    companion object {
        private const val MAX_ARCHIVE_BYTES = 1_500_000_000L
        private const val MAX_EXTRACTED_BYTES = 2_500_000_000L
        private const val MIN_FREE_SPACE_BYTES = 64L * 1024L * 1024L
    }
}
