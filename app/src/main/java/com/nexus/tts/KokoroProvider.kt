package com.nexus.tts

import android.content.Context
import android.app.ActivityManager
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.collect

/**
 * On-device Kokoro synthesis.
 *
 * The model stays initialized between utterances. A background warm-up starts
 * as soon as Android selects a Kokoro voice, reducing first-speech delay.
 * Streaming output is forwarded chunk-by-chunk to Android's TTS callback.
 */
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
    @Volatile private var warming = false
    @Volatile private var released = false

    /**
     * Load the model before the first utterance when Android has selected a
     * Kokoro voice. This is deliberately asynchronous so voice selection
     * never blocks the Android speech service.
     */
    fun warmUp(rate: Float = 1f) {
        if (released || !modelStore.isInstalled() || task != null || warming) return
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        if (memoryInfo.lowMemory && memoryInfo.availMem < MIN_AVAILABLE_MEMORY) return
        synchronized(lock) {
            if (released || !modelStore.isInstalled() || task != null || warming) return
            warming = true
        }
        Thread({
            try {
                if (!released && modelStore.isInstalled()) getEngine(rate)
            } catch (_: Exception) {
                // The normal synthesis path reports a friendly TTS failure
                // and can retry initialization on the next request.
            } finally {
                warming = false
            }
        }, "Nexus-Kokoro-Warmup").start()
    }

    override fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean {
        if (released || isCancelled() || !modelStore.isInstalled()) return false

        // Do not reject ordinary devices merely because Android reports less
        // than 1 GB of currently free RAM. That old threshold disabled Kokoro
        // on many otherwise capable phones.
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        if (memoryInfo.lowMemory && memoryInfo.availMem < MIN_AVAILABLE_MEMORY) return false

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
                                // Kokoro returns mono float PCM. The Android
                                // service normalizes it to its common output rate.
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
                // Shorter target buckets reduce first-audio latency. Keep the
                // normal and speed-focused profiles on the smallest bucket.
                "all" -> 64
                else -> 64
            }
            if (task != null && loadedRate == safeRate && loadedBucket == bucket) return task!!

            task?.close()
            task = null

            fun options(delegate: Delegate) = TextToSpeechOptions(
                BaseOptions.builder()
                    .setModelAssetPath(modelStore.modelFile().absolutePath)
                    .setDelegate(delegate)
                    .build(),
                selectedVoiceId(),
                null,
                safeRate,
                bucket,
                File(appContext.filesDir, "kokoro-cache").apply { mkdirs() }.absolutePath
            )

            // GPU accelerates Kokoro's vocoder on supported Android devices.
            // If the device/runtime cannot create the GPU delegate, retry on CPU.
            val created = try {
                com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(options(Delegate.GPU))
            } catch (_: Exception) {
                com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(options(Delegate.CPU))
            } catch (_: LinkageError) {
                // Some phones do not expose the GPU runtime libraries. Treat
                // that as an unavailable accelerator and retry with CPU.
                com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(options(Delegate.CPU))
            }

            task = created
            loadedRate = safeRate
            loadedBucket = bucket
            created
        }

    fun cancel() {
        task?.cancel()
    }

    fun release() = synchronized(lock) {
        released = true
        task?.close()
        task = null
        loadedRate = -1f
        loadedBucket = -1
        warming = false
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

    companion object {
        private const val MIN_AVAILABLE_MEMORY = 300L * 1024L * 1024L
    }
}
