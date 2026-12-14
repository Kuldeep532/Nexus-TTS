package com.nexus.tts

import android.media.AudioFormat
import android.speech.tts.*
import java.io.File
import java.util.Locale

class NexusTtsService : TextToSpeechService() {
    @Volatile private var cancelled = false
    private lateinit var s: Settings
    private lateinit var edge: VoiceProvider
    private lateinit var system: VoiceProvider
    private lateinit var piper: SherpaPiperProvider
    private var lang = "eng"
    private var country = "USA"

    override fun onCreate() {
        super.onCreate()
        s = Settings(this)
        edge = EdgeProvider { s.edgeVoice }
        system = SystemProvider(this, { s.systemEngine }, { s.systemVoiceName })
        piper = SherpaPiperProvider(this) { s.piperVoiceId }
    }

    private fun installedPiperVoiceIds(): List<String> {
        val root = File(filesDir, "piper-voices")
        return root.listFiles()?.filter { directory ->
            val model = if (directory.isDirectory) directory.walkTopDown()
                .firstOrNull { it.isFile && it.extension.equals("onnx", true) } else null
            model != null && File(model.parentFile, "tokens.txt").isFile
        }?.map { it.name } ?: emptyList()
    }

    private fun localeForPiper(id: String): Locale {
        val languageRegion = id.substringBefore('-').replace('_', '-')
        return Locale.forLanguageTag(languageRegion)
    }

    private fun supportsLanguage(requested: String): Boolean {
        val edgeMatch = Voices.edge.any {
            val locale = Locale.forLanguageTag(it.locale)
            locale.isO3Language == requested || locale.language.equals(requested, true)
        }
        if (edgeMatch) return true

        return installedPiperVoiceIds().any { id ->
            val locale = localeForPiper(id)
            locale.isO3Language.equals(requested, true) ||
                locale.language.equals(requested, true)
        }
    }

    override fun onIsLanguageAvailable(l: String, c: String?, v: String?): Int =
        if (supportsLanguage(l)) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_NOT_SUPPORTED

    override fun onLoadLanguage(l: String, c: String?, v: String?): Int {
        val result = onIsLanguageAvailable(l, c, v)
        if (result >= 0) {
            lang = l
            country = c ?: ""
        }
        return result
    }

    override fun onGetLanguage(): Array<String> = arrayOf(lang, country, "")

    override fun onGetVoices(): List<Voice> {
        val onlineVoices = Voices.edge.map {
            Voice(
                it.name,
                Locale.forLanguageTag(it.locale),
                Voice.QUALITY_VERY_HIGH,
                Voice.LATENCY_NORMAL,
                true,
                emptySet()
            )
        }
        val offlineVoices = installedPiperVoiceIds().map { id ->
            Voice(
                "piper:$id",
                localeForPiper(id),
                Voice.QUALITY_HIGH,
                Voice.LATENCY_NORMAL,
                false,
                emptySet()
            )
        }
        return onlineVoices + offlineVoices
    }

    override fun onGetDefaultVoiceNameFor(l: String, c: String?, v: String?): String {
        val locale = Locale(l, c ?: "")
        val piperVoice = installedPiperVoiceIds().firstOrNull {
            localeForPiper(it).language.equals(locale.language, true)
        }
        if (piperVoice != null) return "piper:$piperVoice"
        return Voices.edge.firstOrNull {
            Locale.forLanguageTag(it.locale).language.equals(locale.language, true)
        }?.name ?: s.edgeVoice
    }

    override fun onLoadVoice(name: String?): Int {
        if (name.isNullOrBlank()) return TextToSpeech.ERROR
        if (name.startsWith("piper:")) {
            val id = name.removePrefix("piper:")
            if (id in installedPiperVoiceIds()) {
                s.piperVoiceId = id
                s.provider = "piper"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (Voices.edge.any { it.name == name }) {
            s.edgeVoice = name
            s.provider = "edge"
            return TextToSpeech.SUCCESS
        }
        return TextToSpeech.ERROR
    }

    override fun onIsValidVoiceName(name: String?): Int =
        if (name != null && (
            Voices.edge.any { it.name == name } ||
                (name.startsWith("piper:") && name.removePrefix("piper:") in installedPiperVoiceIds())
            )
        ) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onStop() {
        cancelled = true
    }

    override fun onDestroy() {
        piper.release()
        super.onDestroy()
    }

    override fun onSynthesizeText(req: SynthesisRequest, cb: SynthesisCallback) {
        cancelled = false
        val text = TextFilter.apply(req.charSequenceText.toString(), s)
        if (text.isBlank()) {
            cb.start(24000, AudioFormat.ENCODING_PCM_16BIT, 1)
            cb.done()
            return
        }

        val talkBackRate = req.speechRate.coerceIn(50, 300) / 100f
        val useCustomRate = s.speechRateMode == "custom" && s.customRateEnabled
        val rate = if (s.provider == "piper" && useCustomRate) {
            s.rateForVoice(s.piperVoiceId)
        } else if (useCustomRate) {
            s.rate
        } else {
            talkBackRate
        }
        val useCustomPitch = s.customPitchEnabled
        val pitch = if (s.provider == "piper" && useCustomPitch) {
            s.pitchForVoice(s.piperVoiceId)
        } else if (useCustomPitch) {
            s.pitch
        } else {
            req.pitch.coerceIn(50, 200) / 100f
        }
        val tag = if (req.language.isNullOrBlank()) {
            "en-US"
        } else {
            Locale(req.language, req.country ?: "").toLanguageTag()
        }

        val sink = object : PcmSink {
            override fun start(sampleRate: Int, channels: Int) {
                cb.start(sampleRate, AudioFormat.ENCODING_PCM_16BIT, channels)
            }

            override fun write(data: ByteArray, off: Int, len: Int) {
                val max = maxOf(1, cb.maxBufferSize)
                var offset = off
                var remaining = len
                while (remaining > 0 && !cancelled) {
                    val count = minOf(max, remaining)
                    cb.audioAvailable(data, offset, count)
                    offset += count
                    remaining -= count
                }
            }
        }

        val selectedProvider = when (s.provider) {
            "piper" -> piper
            "system" -> system
            else -> edge
        }
        val success = selectedProvider.synthesize(
            text,
            tag,
            rate.coerceIn(0.5f, 3f),
            pitch.coerceIn(0.5f, 2f),
            s.volume,
            sink
        ) { cancelled }

        if (success) cb.done() else if (!cancelled) cb.error()
    }
}
