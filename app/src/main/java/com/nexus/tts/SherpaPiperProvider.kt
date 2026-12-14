package com.nexus.tts

import android.content.Context
import com.github.csukuangfj.piper.phonemize.piperPhonemizeInitialize
import com.github.csukuangfj.piper.phonemize.piperPhonemizeText
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.getOfflineTtsConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/**
 * Local Piper synthesis through the official sherpa-onnx Android runtime.
 * Model packages must first be installed by SherpaPiperModelStore.
 */
class SherpaPiperProvider(
    context: Context,
    private val selectedVoiceId: () -> String,
    private val performanceMode: () -> String
) : VoiceProvider {
    private val appContext = context.applicationContext
    private val lock = Any()

    @Volatile private var loadedVoiceId: String? = null
    @Volatile private var loadedPerformanceMode: String? = null
    @Volatile private var engine: OfflineTts? = null

    override fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean {
        if (isCancelled()) return false

        val voiceId = selectedVoiceId()
        if (!voiceId.matches(Regex("[A-Za-z0-9._-]+"))) return false

        val tts = try {
            loadVoice(voiceId)
        } catch (_: Exception) {
            return false
        }

        val phonemeLanguage = tts.lang().ifBlank {
            voiceId.substringBefore('-').replace('_', '-').lowercase(Locale.ROOT)
        }
        val phonemes = try {
            val result = piperPhonemizeText(text, phonemeLanguage) ?: return false
            try {
                Array(result.numSentences) { index -> result.getPhonemes(index) }
            } finally {
                result.close()
            }
        } catch (_: Exception) {
            return false
        }

        if (phonemes.isEmpty() || isCancelled()) return false

        var audioStarted = false
        var audioWritten = false
        return try {
            val generation = GenerationConfig(
                speed = rate.coerceIn(0.5f, 2.0f),
                phonemeCodepoints = phonemes
            )
            synchronized(lock) {
            tts.generateWithConfigAndCallback("", generation) { samples ->
                if (isCancelled()) {
                    0
                } else {
                    if (!audioStarted) {
                        sink.start((tts.sampleRate() * pitch.coerceIn(0.7f, 1.4f)).toInt(), 1)
                        audioStarted = true
                    }
                    val pcm = toPcm16(samples, volume.coerceIn(0f, 2f))
                    if (pcm.isNotEmpty()) {
                        sink.write(pcm, 0, pcm.size)
                        audioWritten = true
                    }
                    1
                }
            }
            !isCancelled() && audioWritten
            }
        } catch (_: Exception) {
            false
        }
    }

    fun release() = synchronized(lock) {
        engine?.release()
        engine = null
        loadedVoiceId = null
        loadedPerformanceMode = null
    }

    private fun loadVoice(voiceId: String): OfflineTts = synchronized(lock) {
        val mode = performanceMode()
        if (loadedVoiceId == voiceId && loadedPerformanceMode == mode) engine?.let { return it }

        engine?.release()
        engine = null
        loadedVoiceId = null

        val directory = File(appContext.filesDir, "piper-voices/$voiceId")
        require(directory.isDirectory) { "This offline voice has not been downloaded." }
        val model = directory.walkTopDown()
            .firstOrNull { it.isFile && it.extension.equals("onnx", ignoreCase = true) }
            ?: error("The offline voice model is missing.")
        require(File(model.parentFile, "tokens.txt").isFile) {
            "The offline voice data is incomplete."
        }

        initializePhonemizer(appContext)
        val config = getOfflineTtsConfig(
            modelDir = model.parentFile?.absolutePath ?: directory.absolutePath,
            modelName = model.name,
            numThreads = when (mode) {
                "optimize" -> 2
                "mix" -> 2
                "all" -> maxOf(2, minOf(4, Runtime.getRuntime().availableProcessors()))
                else -> 2
            }
        )
        val created = OfflineTts(assetManager = null, config = config)
        engine = created
        loadedVoiceId = voiceId
        loadedPerformanceMode = mode
        created
    }

    private fun toPcm16(samples: FloatArray, volume: Float): ByteArray {
        val buffer = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { sample ->
            val scaled = (sample * volume).coerceIn(-1f, 1f)
            buffer.putShort((scaled * Short.MAX_VALUE).toInt().toShort())
        }
        return buffer.array()
    }

    companion object {
        @Volatile private var phonemizerInitialized = false
        private val phonemizerLock = Any()

        private fun initializePhonemizer(context: Context) {
            if (phonemizerInitialized) return
            synchronized(phonemizerLock) {
                if (!phonemizerInitialized) {
                    // The library carries its own phonemizer data; no network is needed.
                    piperPhonemizeInitialize(context)
                    phonemizerInitialized = true
                }
            }
        }
    }
}
