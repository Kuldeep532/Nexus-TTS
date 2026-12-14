package com.nexus.tts

import android.content.Context
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.WaveReader
import com.k2fsa.sherpa.onnx.getOfflineTtsConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Offline PocketTTS voice cloning. The reference recording never leaves app-private storage. */
class PocketTtsProvider(
    context: Context,
    private val modelStore: PocketTtsModelStore,
    private val sampleFile: () -> File,
    private val performanceMode: () -> String
) : VoiceProvider {
    private val appContext = context.applicationContext
    private val lock = Any()
    @Volatile private var engine: OfflineTts? = null
    @Volatile private var loadedSamplePath: String? = null
    @Volatile private var loadedPerformanceMode: String? = null

    override fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean {
        if (isCancelled() || !modelStore.isInstalled()) return false
        if (!lang.startsWith("en", true) && !lang.startsWith("eng", true)) return false
        val reference = sampleFile()
        if (!reference.isFile) return false

        return try {
            synchronized(lock) {
                val tts = getEngine(reference)
                val wave = WaveReader.readWave(reference.absolutePath)
                val generation = GenerationConfig(
                    speed = rate.coerceIn(0.7f, 1.5f),
                    referenceAudio = wave.samples,
                    referenceSampleRate = wave.sampleRate,
                    numSteps = 5,
                    extra = mapOf("max_reference_audio_len" to "30")
                )
                var started = false
                var wroteAudio = false
                tts.generateWithConfigAndCallback(text, generation) { samples ->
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

    private fun getEngine(reference: File): OfflineTts = synchronized(lock) {
        val path = "${reference.absolutePath}:${reference.lastModified()}:${reference.length()}"
        val mode = performanceMode()
        if (engine != null && loadedSamplePath == path && loadedPerformanceMode == mode) return engine!!
        engine?.release()
        engine = null
        val threads = when (mode) {
            "all" -> maxOf(2, minOf(4, Runtime.getRuntime().availableProcessors()))
            else -> 2
        }
        val config = getOfflineTtsConfig(
            modelDir = modelStore.modelDir.absolutePath,
            isPocket = true,
            lmFlow = "lm_flow.int8.onnx",
            lmMain = "lm_main.int8.onnx",
            pocketEncoder = "encoder.onnx",
            pocketDecoder = "decoder.int8.onnx",
            textConditioner = "text_conditioner.onnx",
            vocabJson = "vocab.json",
            tokenScoresJson = "token_scores.json",
            voiceEmbeddingCacheCapacity = 4,
            numThreads = threads
        )
        OfflineTts(config = config).also {
            engine = it
            loadedSamplePath = path
            loadedPerformanceMode = mode
        }
    }

    fun release() = synchronized(lock) {
        engine?.release()
        engine = null
        loadedSamplePath = null
        loadedPerformanceMode = null
    }

    private fun toPcm16(samples: FloatArray, volume: Float): ByteArray {
        val buffer = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { sample ->
            val scaled = (sample * volume).coerceIn(-1f, 1f)
            buffer.putShort((scaled * Short.MAX_VALUE).toInt().toShort())
        }
        return buffer.array()
    }
}
