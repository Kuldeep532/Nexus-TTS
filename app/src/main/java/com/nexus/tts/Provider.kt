package com.nexus.tts

/** Receives raw 16-bit mono or stereo PCM audio. */
interface PcmSink {
    fun start(sampleRate: Int, channels: Int)
    fun write(data: ByteArray, offset: Int, length: Int)
}

interface VoiceProvider {
    fun synthesize(
        text: String,
        lang: String,
        rate: Float,
        pitch: Float,
        volume: Float,
        sink: PcmSink,
        isCancelled: () -> Boolean
    ): Boolean
}
