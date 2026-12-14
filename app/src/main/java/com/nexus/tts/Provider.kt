package com.nexus.tts

/** Receives raw 16-bit mono/stereo PCM. */
interface PcmSink {
    fun start(sampleRate: Int, channels: Int)
    fun write(data: ByteArray, off: Int, len: Int)
}

interface VoiceProvider {
    /** Blocks until finished or isCancelled() is true. Returns false on failure. */
    fun synthesize(text: String, lang: String, rate: Float, pitch: Float, volume: Float,
                   sink: PcmSink, isCanceled: () -> Boolean): Boolean
}

data class EdgeVoice(val name: String, val locale: String, val label: String)

object Voices {
    val edge = listOf(
        EdgeVoice("en-US-AriaNeural", "en-US", "Aria (US English)"),
        EdgeVoice("en-US-GuyNeural", "en-US", "Guy (US English)"),
        EdgeVoice("en-GB-SoniaNeural", "en-GB", "Sonia (UK English)"),
        EdgeVoice("en-IN-NeerjaNeural", "en-IN", "Neerja (Indian English)"),
        EdgeVoice("hi-IN-SwaraNeural", "hi-IN", "Swara (Hindi)"),
        EdgeVoice("ta-IN-PallaviNeural", "ta-IN", "Pallavi (Tamil)"),
        EdgeVoice("ar-SA-ZariyahNeural", "ar-SA", "Zariyah (Arabic)"),
        EdgeVoice("es-ES-ElviraNeural", "es-ES", "Elvira (Spanish)"),
        EdgeVoice("fr-FR-DeniseNeural", "fr-FR", "Denise (French)"),
        EdgeVoice("de-DE-KatjaNeural", "de-DE", "Katja (German)"),
        EdgeVoice("pt-BR-FranciscaNeural", "pt-BR", "Francisca (Portuguese)"),
        EdgeVoice("ru-RU-SvetlanaNeural", "ru-RU", "Svetlana (Russian)"),
        EdgeVoice("ja-JP-NanamiNeural", "ja-JP", "Nanami (Japanese)"),
        EdgeVoice("hz-CN-XiaoxiaoNeural", "zh-CN", "Xiaoxiao (Chinese)")
    )
}
