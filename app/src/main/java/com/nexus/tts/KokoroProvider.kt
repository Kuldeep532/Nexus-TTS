package com.nexus.tts

import android.content.Context
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** On-device Kokoro synthesis using Google's official MediaPipe Tasks Audio API. */
class KokoroProvider(
    context: Context,
    private val modelStore: KokoroModelStore,
    private val selectedVoiceId: () -> String,
    private val performanceMode: () -> String
) : VoiceProvider {
    private val appContext = context.applicationContext
    private val lock = Any()
    @Volatile private var task: com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech? = null
    @Volatile private var loadedRate = -1f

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
        val voiceId = selectedVoiceId()
        if (KokoroVoices.all.none { it.id == voiceId }) return false

        return try {
            val engine = getEngine(rate)
            val result = engine.synthesize(text, SynthesisOptions(voiceId, null))
            if (isCancelled()) return false
            val samples = result.samples
            if (samples.isEmpty()) return false
            sink.start((result.sampleRateHz * pitch.coerceIn(0.7f, 1.4f)).toInt(), 1)
            val pcm = toPcm16(samples, volume.coerceIn(0f, 2f))
            var offset = 0
            val chunkLimit = 32 * 1024
            while (offset < pcm.size && !isCancelled()) {
                val count = minOf(chunkLimit, pcm.size - offset)
                sink.write(pcm, offset, count)
                offset += count
            }
            !isCancelled() && offset == pcm.size
        } catch (_: Exception) {
            false
        }
    }

    private fun getEngine(rate: Float): com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech =
        synchronized(lock) {
            val safeRate = rate.coerceIn(0.5f, 2f)
            if (task != null && loadedRate == safeRate) return task!!
            task?.close()
            task = null
            val options = TextToSpeechOptions(
                BaseOptions.builder()
                    .setModelAssetPath(modelStore.modelFile().absolutePath)
                    .setDelegate(Delegate.CPU)
                    .build(),
                selectedVoiceId(),
                null,
                safeRate,
                when (performanceMode()) {
                    "mix" -> 128
                    "all" -> 256
                    else -> 64
                },
                appContext.cacheDir.absolutePath
            )
            com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(options).also {
                task = it
                loadedRate = safeRate
            }
        }

    fun cancel() { task?.cancel() }

    fun release() = synchronized(lock) {
        task?.close()
        task = null
        loadedRate = -1f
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
