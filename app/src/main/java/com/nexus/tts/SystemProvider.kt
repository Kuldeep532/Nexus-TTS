package com.nexus.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Forwards synthesis to an installed phone engine.
 * Audio is streamed from a temporary WAV file in small blocks to avoid loading
 * an entire long utterance into memory.
 */
class SystemProvider(
    private val ctx: Context,
    private val enginePkg: () -> String,
    private val voiceName: () -> String
) : VoiceProvider {

    override fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean {
        val pkg = enginePkg()
        if (pkg == ctx.packageName || isCancelled()) return false

        val ready = CountDownLatch(1)
        var initOk = false
        val tts = TextToSpeech(ctx, { status ->
            initOk = status == TextToSpeech.SUCCESS
            ready.countDown()
        }, pkg)
        val output = File(ctx.cacheDir, "nexus-speech-${UUID.randomUUID()}.wav")

        try {
            if (!ready.await(8, TimeUnit.SECONDS) || !initOk || isCancelled()) return false

            val requestedLocale = Locale.forLanguageTag(lang.ifBlank { "en-US" })
            val requestedVoice = voiceName()
            val matchingVoice = tts.voices?.firstOrNull { it.name == requestedVoice }
                ?: tts.voices?.firstOrNull {
                    it.locale.language.equals(requestedLocale.language, true) &&
                        (requestedLocale.country.isBlank() ||
                            it.locale.country.equals(requestedLocale.country, true))
                }

            if (matchingVoice != null) {
                tts.voice = matchingVoice
            } else {
                val languageResult = tts.setLanguage(requestedLocale)
                if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                    languageResult == TextToSpeech.LANG_NOT_SUPPORTED
                ) return false
            }

            tts.setSpeechRate(rate.coerceIn(0.5f, 3f))
            tts.setPitch(pitch.coerceIn(0.5f, 2f))

            val finished = CountDownLatch(1)
            var succeeded = false
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    succeeded = true
                    finished.countDown()
                }
                @Deprecated("Deprecated by Android")
                override fun onError(utteranceId: String?) {
                    finished.countDown()
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    finished.countDown()
                }
            })

            val parameters = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            }
            val utteranceId = UUID.randomUUID().toString()
            if (tts.synthesizeToFile(text, parameters, output, utteranceId) != TextToSpeech.SUCCESS) {
                return false
            }

            while (!finished.await(100, TimeUnit.MILLISECONDS)) {
                if (isCancelled()) {
                    tts.stop()
                    return false
                }
            }
            if (!succeeded || isCancelled() || !output.isFile || output.length() < 44L) return false

            return streamPcmWave(output, sink, isCancelled)
        } catch (_: Exception) {
            return false
        } finally {
            output.delete()
            runCatching { tts.stop() }
            tts.shutdown()
        }
    }

    private fun streamPcmWave(file: File, sink: PcmSink, isCancelled: () -> Boolean): Boolean {
        RandomAccessFile(file, "r").use { input ->
            require(readAscii(input, 4) == "RIFF")
            input.readIntLE() // RIFF size
            require(readAscii(input, 4) == "WAVE")

            var channels = 0
            var sampleRate = 0
            var bitsPerSample = 0
            var audioFormat = 0
            var dataOffset = -1L
            var dataLength = 0L

            while (input.filePointer + 8L <= input.length()) {
                val chunkName = readAscii(input, 4)
                val chunkSize = input.readIntLE().toLong() and 0xffffffffL
                val chunkStart = input.filePointer
                require(chunkSize <= input.length() - chunkStart)

                when (chunkName) {
                    "fmt " -> {
                        require(chunkSize >= 16L)
                        audioFormat = input.readUnsignedShortLE()
                        channels = input.readUnsignedShortLE()
                        sampleRate = input.readIntLE()
                        input.readIntLE() // byte rate
                        input.readUnsignedShortLE() // block alignment
                        bitsPerSample = input.readUnsignedShortLE()
                    }
                    "data" -> {
                        dataOffset = chunkStart
                        dataLength = chunkSize
                        break
                    }
                }
                input.seek(chunkStart + chunkSize + (chunkSize and 1L))
            }

            require(audioFormat == 1 && bitsPerSample == 16)
            require(channels in 1..2 && sampleRate in 8000..96000)
            require(dataOffset >= 0L && dataLength > 0L)
            sink.start(sampleRate, channels)

            input.seek(dataOffset)
            val buffer = ByteArray(32 * 1024)
            var remaining = dataLength
            while (remaining > 0L && !isCancelled()) {
                val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (count <= 0) break
                sink.write(buffer, 0, count)
                remaining -= count
            }
            return remaining == 0L && !isCancelled()
        }
    }

    private fun readAscii(input: RandomAccessFile, count: Int): String {
        val bytes = ByteArray(count)
        input.readFully(bytes)
        return String(bytes, Charsets.US_ASCII)
    }

    private fun RandomAccessFile.readUnsignedShortLE(): Int {
        val low = readUnsignedByte()
        val high = readUnsignedByte()
        return low or (high shl 8)
    }

    private fun RandomAccessFile.readIntLE(): Int {
        val b0 = readUnsignedByte()
        val b1 = readUnsignedByte()
        val b2 = readUnsignedByte()
        val b3 = readUnsignedByte()
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }
}
