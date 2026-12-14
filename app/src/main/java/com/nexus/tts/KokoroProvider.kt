package com.nexus.tts

import android.content.Context
import android.app.ActivityManager
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.collect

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
    @Volatile private var loadedBucket = -1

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
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        if (memoryInfo.availMem < 1024L * 1024L * 1024L) return false
        val voiceId = selectedVoiceId()
        if (KokoroVoices.all.none { it.id == voiceId }) return false

        return try {
            synchronized(lock) {
                val engine = getEngine(rate)
                var audioStarted = false
                var audioWritten = false
                runBlocking {
                    engine.synthesizeStream(text, SynthesisOptions(voiceId, null)).collect { chunk ->
                        if (isCancelled()) {
                            engine.cancel()
                        } else {
                            if (!audioStarted) {
                                sink.start((chunk.sampleRateHz * pitch.coerceIn(0.7f, 1.4f)).toInt(), 1)
                                audioStarted = true
                            }
                            val pcm = toPcm16(chunk.samples, volume.coerceIn(0f, 2f))
                            if (pcm.isNotEmpty()) {
                                sink.write(pcm, 0, pcm.size)
                                audioWritten = true
                            }
                        }
                    }
                }
                !isCancelled() && audioWritten
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun getEngine(rate: Float): com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech =
        synchronized(lock) {
            val safeRate = rate.coerceIn(0.5f, 2f)
            val bucket = when (performanceMode()) {
                "mix" -> 128
                "all" -> 256
                else -> 64
            }
            if (task != null && loadedRate == safeRate && loadedBucket == bucket) return task!!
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
                bucket,
                appContext.cacheDir.absolutePath
            )
            com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(options).also {
                task = it
                loadedRate = safeRate
                loadedBucket = bucket
            }
        }

    fun cancel() { task?.cancel() }

    fun release() = synchronized(lock) {
        task?.close()
        task = null
        loadedRate = -1f
        loadedBucket = -1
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
