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
        // Sherpa's converted Piper archives do not all use the same card format.
        // Read the bundled model card and any explicit license document, rather
        // than requiring one exact "License:" line.
        val documents = directory.walkTopDown().filter {
            it.isFile && it.name.uppercase(Locale.ROOT) in setOf(
                "MODEL_CARD", "README.MD", "README", "LICENSE", "LICENSE.TXT",
                "LICENSE.MD", "COPYING"
            )
        }.toList()
        require(documents.isNotEmpty()) {
            "This Piper voice package does not include its license information, so it cannot be installed safely."
        }
        val terms = documents.joinToString("\n") { file ->
            runCatching { file.readText() }.getOrDefault("")
        }
        require(terms.isNotBlank()) {
            "The Piper voice license information could not be read. Please try another voice."
        }

        val licensePattern = Regex(
            "(?im)^\\s*(?:license|spdx-license-identifier)\\s*[:=]\\s*(.+?)\\s*$"
        )
        val declared = licensePattern.find(terms)?.groupValues?.get(1).orEmpty()
        val licenseText = (declared + "\n" + terms).lowercase(Locale.ROOT)
        val normalized = licenseText.replace(Regex("[^a-z0-9]"), "")

        // Accept only licenses that permit redistribution and commercial use.
        // Non-commercial / no-derivatives variants are deliberately excluded.
        val restricted = normalized.contains("creativecommonsattributionnoncommercial") ||
            normalized.contains("ccbyn") ||
            normalized.contains("noncommercial") ||
            normalized.contains("noderivatives") ||
            normalized.contains("ccbynd") ||
            directory.name.contains("lessac", ignoreCase = true)

        val allowed = normalized.contains("cc0") ||
            normalized.contains("ccby30") ||
            normalized.contains("ccby40") ||
            normalized.contains("ccbysa30") ||
            normalized.contains("ccbysa40") ||
            normalized.contains("mitlicense") ||
            Regex("\\bmit\\b", RegexOption.IGNORE_CASE).containsMatchIn(licenseText) ||
            normalized.contains("apachelicenseversion20") ||
            normalized.contains("apache20") ||
            normalized.contains("bsd3clause")

        require(allowed && !restricted) {
            "This Piper voice does not have a clearly verified license that permits this use. Please choose another voice."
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
