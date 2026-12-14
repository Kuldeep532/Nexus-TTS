package com.nexus.tts

import android.media.AudioFormat
import android.speech.tts.*
import java.util.Locale

class NexusTtsService : TextToSpeechService() {
    @Volatile private var cancelled = false
    private lateinit var s: Settings
    private lateinit var edge: VoiceProvider
    private lateinit var system: VoiceProvider
    private var lang = "eng"; private var country = "USA"

    override fun onCreate() {
        super.onCreate()
        s = Settings(this)
        edge = EdgeProvider { s.edgeVoice }
        system = SystemProvider(this) { s.systemEngine }
    }

    private fun supported(l: String) = Voices.edge.any { Locale.forLanguageTag(it.locale).isO3Language == l || it.locale.startsWith(l) }

    override fun onIsLanguageAvailable(l: String, c: String?, v: String?): Int =
        if (supported(l)) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_NOT_SUPPORTED
    override fun onLoadLanguage(l: String, c: String?, v: String?): Int {
        val r = onIsLanguageAvailable(l, c, v); if (r >= 0) { lang = l; country = c ?: "" }; return r
    }
    override fun onGetLanguage(): Array<String> = arrayOf(lang, country, "")
    override fun onGetVoices(): List<Voice> = Voices.edge.map {
        Voice(it.name, Locale.forLanguageTag(it.locale), Voice.QUALITY_VERY_HIGH, Voice.LATENCY_NORMAL, true, emptySet())
    }
    override fun onGetDefaultVoiceNameFor(l: String, c: String?, v: String?): String =
        Voices.edge.firstOrNull { it.locale.startsWith(Locale(l).language) }?.name ?: s.edgeVoice
    override fun onLoadVoice(name: String?): Int {
        if (Voices.edge.any { it.name == name }) { s.edgeVoice = name!!; return TextToSpeech.SUCCESS }
        return TextToSpeech.ERROR
    }
    override fun onIsValidVoiceName(name: String?): Int =
        if (Voices.edge.any { it.name == name }) TextToSpeech.SUCCESS else TextToSpeech.ERROR
    override fun onStop() { cancelled = true }

    override fun onSynthesizeText(req: SynthesisRequest, cb: SynthesisCallback) {
        cancelled = false
        val text = TextFilter.apply(req.charSequenceText.toString(), s)
        if (text.isBlank ()) { cb.start(24000, AudioFormat.ENCODING_PCM_16BIT, 1); cb.done(); return }
        // Android speech rate / pitch: 100 = normal
        val rate = s.rate * req.speechRate / 100f
        val pitch = s.pitch * req.pitch / 100f
        val tag = if (req.language.isNullOrBlank()) "en-US" else Locale(req.language, req.country ?: "").toLanguageTag()
        val sink = object : PcmSink {
            override fun start(sampleRate: Int, channels: Int) { cb.start(sampleRate, AudioFormat.ENCODING_PCM_16BIT, channels) }
            override fun write(data: ByteArray, off: Int, len: Int) {
                val max = cb.maxBufferSize; var o = off; var left = len
                while (left > 0 && !cancelled) { val n = minOf(max, left); cb.audioAvailable(data, o, n); o += n; left -= n }
            }
        }
        val ok = (if (s.provider == "edge") edge else system)
            .synthesize(text, tag, rate.coerceIn(0.5f, 3f), pitch.coerceIn(0.5f, 2f), s.volume, sink) { cancelled }
        if (ok) cb.done() else if (!cancelled) cb.error() 
    }
}
