package com.nexus.tts

import android.content.Context
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Multilingual, offline Supertonic 3 synthesis using the official Sherpa-ONNX Kotlin API. */
class SupertonicProvider(
    context: Context,
    private val store: SupertonicModelStore,
    private val speakerId: () -> Int,
    private val performanceMode: () -> String
) : VoiceProvider {
    private val appContext = context.applicationContext
    private val lock = Any()
    @Volatile private var engine: OfflineTts? = null
    @Volatile private var loadedMode: String? = null

    override fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean {
        if (isCancelled() || !store.isInstalled()) return false
        val language = lang.substringBefore('-').lowercase()
        if (language !in SUPPORTED_LANGUAGES) return false
        return try {
            synchronized(lock) {
                val tts = getEngine()
                val sid = speakerId().coerceIn(0, 9)
                val config = GenerationConfig(
                    sid = sid,
                    speed = rate.coerceIn(0.65f, 1.8f),
                    numSteps = 8,
                    extra = mapOf("lang" to language)
                )
                var started = false
                var wroteAudio = false
                tts.generateWithConfigAndCallback(text, config) { samples ->
                    if (isCancelled()) {
                        0
                    } else {
                        if (!started) {
                            sink.start((tts.sampleRate() * pitch.coerceIn(0.7f, 1.4f)).toInt(), 1)
                            started = true
                        }
                        val pcm = toPcm16(samples, volume.coerceIn(0f, 2f))
                        if (pcm.isNotEmpty()) {
                            sink.write(pcm, 0, pcm.size)
                            wroteAudio = true
                        }
                        1
                    }
                }
                !isCancelled() && wroteAudio
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun getEngine(): OfflineTts = synchronized(lock) {
        val mode = performanceMode()
        if (engine != null && loadedMode == mode) return engine!!
        engine?.release()
        engine = null
        val threads = when (mode) {
            "all" -> maxOf(2, minOf(4, Runtime.getRuntime().availableProcessors()))
            "optimize" -> 1
            else -> 2
        }
        val dir = store.modelDirectory().absolutePath
        val model = OfflineTtsSupertonicModelConfig(
            durationPredictor = "$dir/duration_predictor.int8.onnx",
            textEncoder = "$dir/text_encoder.int8.onnx",
            vectorEstimator = "$dir/vector_estimator.int8.onnx",
            vocoder = "$dir/vocoder.int8.onnx",
            ttsJson = "$dir/tts.json",
            unicodeIndexer = "$dir/unicode_indexer.bin",
            voiceStyle = "$dir/voice.bin"
        )
        val config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                supertonic = model,
                numThreads = threads,
                debug = false
            )
        )
        OfflineTts(config = config).also {
            engine = it
            loadedMode = mode
        }
    }

    fun release() = synchronized(lock) {
        engine?.release()
        engine = null
        loadedMode = null
    }

    private fun toPcm16(samples: FloatArray, volume: Float): ByteArray {
        val output = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { sample ->
            val scaled = (sample * volume).coerceIn(-1f, 1f)
            output.putShort((scaled * Short.MAX_VALUE).toInt().toShort())
        }
        return output.array()
    }

    companion object {
        val SUPPORTED_LANGUAGES = setOf(
            "ar", "bg", "hr", "cs", "da", "nl", "en", "et", "fi", "fr",
            "de", "el", "hi", "hu", "id", "it", "ja", "ko", "lv", "lt",
            "pl", "pt", "ro", "ru", "sk", "sl", "es", "sv", "tr", "uk", "vi"
        )
    }
}
