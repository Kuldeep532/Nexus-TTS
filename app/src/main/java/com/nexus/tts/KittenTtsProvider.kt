package com.nexus.tts

import android.content.Context
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.getOfflineTtsConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** English offline Kitten Nano 0.2 speech synthesis with eight built-in speakers. */
class KittenTtsProvider(
    context: Context,
    private val store: KittenTtsModelStore,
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
        if (!lang.startsWith("en", true) && !lang.startsWith("eng", true)) return false
        return try {
            synchronized(lock) {
                val tts = getEngine()
                val config = GenerationConfig(
                    sid = speakerId().coerceIn(0, 7),
                    speed = rate.coerceIn(0.65f, 1.8f)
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
        val config = getOfflineTtsConfig(
            modelDir = store.modelDir.absolutePath,
            modelName = "model.fp16.onnx",
            voices = "voices.bin",
            dataDir = "${store.modelDir.absolutePath}/espeak-ng-data",
            numThreads = threads,
            isKitten = true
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
            output.putShort((sample * volume).coerceIn(-1f, 1f).let {
                (it * Short.MAX_VALUE).toInt().toShort()
            })
        }
        return output.array()
    }
}
