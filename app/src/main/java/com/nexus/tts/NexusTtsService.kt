package com.nexus.tts

import android.media.AudioFormat
import android.speech.tts.*
import java.io.File
import java.util.Locale

class NexusTtsService : TextToSpeechService() {
    @Volatile private var cancelled = false
    private lateinit var s: Settings
    private lateinit var system: VoiceProvider
    private lateinit var piper: SherpaPiperProvider
    private lateinit var kokoro: KokoroProvider
    private lateinit var kokoroStore: KokoroModelStore
    private lateinit var pocket: PocketTtsProvider
    private lateinit var pocketStore: PocketTtsModelStore
    private lateinit var supertonicStore: SupertonicModelStore
    private lateinit var supertonic: SupertonicProvider
    private lateinit var voiceSamples: VoiceSampleStore
    private var lang = "eng"
    private var country = "USA"

    override fun onCreate() {
        super.onCreate()
        s = Settings(this)
        if (s.provider == "edge") s.provider = "system"
        system = SystemProvider(this, { s.systemEngine }, { s.systemVoiceName })
        piper = SherpaPiperProvider(this, { s.piperVoiceId }, { s.performanceMode })
        kokoroStore = KokoroModelStore(this)
        kokoro = KokoroProvider(this, kokoroStore, { s.kokoroVoiceId }, { s.performanceMode })
        pocketStore = PocketTtsModelStore(this)
        voiceSamples = VoiceSampleStore(this)
        pocket = PocketTtsProvider(this, pocketStore, { voiceSamples.sampleFile }, { s.performanceMode })
        supertonicStore = SupertonicModelStore(this)
        supertonic = SupertonicProvider(this, supertonicStore, { s.supertonicVoiceSid }, { s.performanceMode })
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
        if (s.provider == "system" && requested.isNotBlank()) return true
        val normalizedRequested = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Language.equals(requested, true) }.getOrDefault(false) }
            ?.language ?: requested.lowercase()
        if (supertonicStore.isInstalled() && normalizedRequested in SupertonicProvider.SUPPORTED_LANGUAGES) return true
        if (pocketStore.isInstalled() && voiceSamples.hasSample() && (requested.equals("eng", true) || requested.equals("en", true))) return true
        if (kokoroStore.isInstalled() && KokoroVoices.all.any {
            val locale = Locale.forLanguageTag(it.locale)
            locale.isO3Language.equals(requested, true) || locale.language.equals(requested, true)
        }) return true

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
        val pocketVoices = if (pocketStore.isInstalled() && voiceSamples.hasSample()) listOf(
            Voice("pocket:custom", Locale.US, Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        ) else emptyList()
        val kokoroVoices = if (kokoroStore.isInstalled()) KokoroVoices.all.map {
            Voice("kokoro:${it.id}", Locale.forLanguageTag(it.locale), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        } else emptyList()
        val supertonicVoices = if (supertonicStore.isInstalled()) (0..9).map { sid ->
            Voice(
                "supertonic:$sid",
                Locale.forLanguageTag(s.supertonicLanguage),
                Voice.QUALITY_HIGH,
                Voice.LATENCY_NORMAL,
                false,
                emptySet()
            )
        } else emptyList()
        val systemVoice = listOf(
            Voice(
                "system:default",
                Locale.forLanguageTag(s.systemLanguage.ifBlank { "en-US" }),
                Voice.QUALITY_HIGH,
                Voice.LATENCY_NORMAL,
                false,
                emptySet()
            )
        )
        return systemVoice + offlineVoices + kokoroVoices + pocketVoices + supertonicVoices
    }

    override fun onGetDefaultVoiceNameFor(l: String, c: String?, v: String?): String {
        val languageCode = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Language.equals(l, true) }.getOrDefault(false) }
            ?.language ?: l
        val countryCode = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Country.equals(c.orEmpty(), true) }.getOrDefault(false) }
            ?.country ?: c.orEmpty()
        val locale = Locale(languageCode, countryCode)
        if (s.provider == "system") return "system:default"
        if (s.provider == "supertonic" && supertonicStore.isInstalled() &&
            locale.language.lowercase() in SupertonicProvider.SUPPORTED_LANGUAGES) {
            return "supertonic:${s.supertonicVoiceSid}"
        }
        if (s.provider == "piper") {
            val installed = installedPiperVoiceIds()
            val selected = s.piperVoiceId.takeIf { it in installed }
            val matching = selected?.takeIf {
                localeForPiper(it).language.equals(locale.language, true)
            } ?: installed.firstOrNull {
                localeForPiper(it).language.equals(locale.language, true)
            }
            if (matching != null) return "piper:$matching"
        }
        if (s.provider == "pocket" && pocketStore.isInstalled() && voiceSamples.hasSample() &&
            (locale.language.equals("en", true) || l.equals("eng", true))) {
            return "pocket:custom"
        }
        if (s.provider == "kokoro" && kokoroStore.isInstalled()) {
            val selected = KokoroVoices.all.firstOrNull {
                it.id == s.kokoroVoiceId &&
                    Locale.forLanguageTag(it.locale).language.equals(locale.language, true)
            }
            val matching = selected ?: KokoroVoices.all.firstOrNull {
                Locale.forLanguageTag(it.locale).language.equals(locale.language, true)
            }
            if (matching != null) return "kokoro:${matching.id}"
        }
        return "system:default"
    }

    override fun onLoadVoice(name: String?): Int {
        if (name.isNullOrBlank()) return TextToSpeech.ERROR
        if (name == "system:default") {
            s.provider = "system"
            return TextToSpeech.SUCCESS
        }
        if (name.startsWith("supertonic:")) {
            val sid = name.removePrefix("supertonic:").toIntOrNull()
            if (sid != null && sid in 0..9 && supertonicStore.isInstalled()) {
                s.supertonicVoiceSid = sid
                s.provider = "supertonic"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name == "pocket:custom") {
            if (pocketStore.isInstalled() && voiceSamples.hasSample()) {
                s.pocketVoiceName = s.pocketVoiceName.ifBlank { "My Voice" }
                s.provider = "pocket"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name.startsWith("kokoro:")) {
            val id = name.removePrefix("kokoro:")
            if (kokoroStore.isInstalled() && KokoroVoices.all.any { it.id == id }) {
                s.kokoroVoiceId = id
                s.provider = "kokoro"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name.startsWith("piper:")) {
            val id = name.removePrefix("piper:")
            if (id in installedPiperVoiceIds()) {
                s.piperVoiceId = id
                s.provider = "piper"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        return TextToSpeech.ERROR
    }

    override fun onIsValidVoiceName(name: String?): Int =
        if (name != null && (
            name == "system:default" ||
                (name == "pocket:custom" && pocketStore.isInstalled() && voiceSamples.hasSample()) ||
                (name.startsWith("supertonic:") && (name.removePrefix("supertonic:").toIntOrNull() ?: -1) in 0..9 && supertonicStore.isInstalled()) ||
                (name.startsWith("kokoro:") && kokoroStore.isInstalled() && KokoroVoices.all.any { it.id == name.removePrefix("kokoro:") }) ||
                (name.startsWith("piper:") && name.removePrefix("piper:") in installedPiperVoiceIds())
            )
        ) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onStop() {
        cancelled = true
        if (::kokoro.isInitialized) kokoro.cancel()
        cancelled = true
    }

    override fun onDestroy() {
        piper.release()
        if (::kokoro.isInitialized) kokoro.release()
        if (::pocket.isInitialized) pocket.release()
        if (::supertonic.isInitialized) supertonic.release()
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
        val voiceKey = when (s.provider) {
            "piper" -> s.piperVoiceId
            "kokoro" -> s.kokoroVoiceId
            "pocket" -> s.pocketVoiceName
            "supertonic" -> "supertonic:${s.supertonicVoiceSid}"
            "system" -> s.systemVoiceName
            else -> s.edgeVoice
        }
        val rate = if (useCustomRate) s.rateForVoice(voiceKey) else talkBackRate
        val pitch = if (s.customPitchEnabled) {
            s.pitchForVoice(voiceKey)
        } else {
            req.pitch.coerceIn(50, 200) / 100f
        }
        val requestedLanguage = req.language.orEmpty()
        val languageCode = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Language.equals(requestedLanguage, true) }.getOrDefault(false) }
            ?.language ?: requestedLanguage.ifBlank { "en" }
        val requestedCountry = req.country.orEmpty()
        val countryCode = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Country.equals(requestedCountry, true) }.getOrDefault(false) }
            ?.country ?: requestedCountry
        val tag = Locale(languageCode, countryCode).toLanguageTag()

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
            "kokoro" -> kokoro
            "pocket" -> pocket
            "supertonic" -> supertonic
            "system" -> system
            else -> system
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
