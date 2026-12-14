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
    private lateinit var piperStore: SherpaPiperModelStore
    private lateinit var piperCatalog: SherpaPiperCatalog
    private lateinit var kokoro: KokoroProvider
    private lateinit var kokoroStore: KokoroModelStore
    private lateinit var pocket: PocketTtsProvider
    private lateinit var pocketStore: PocketTtsModelStore
    private lateinit var supertonicStore: SupertonicModelStore
    private lateinit var supertonic: SupertonicProvider
    private lateinit var kittenStore: KittenTtsModelStore
    private lateinit var kitten: KittenTtsProvider
    private lateinit var voiceSamples: VoiceSampleStore
    private var lang = "eng"
    private var country = "USA"

    override fun onCreate() {
        super.onCreate()
        s = Settings(this)
        if (s.provider !in setOf("system", "piper", "kokoro", "kitten", "supertonic", "pocket")) s.provider = "system"
        system = SystemProvider(this, { s.systemEngine }, { s.systemVoiceName })
        piper = SherpaPiperProvider(this, { s.piperVoiceId }, { s.performanceMode })
        piperStore = SherpaPiperModelStore(this)
        piperCatalog = SherpaPiperCatalog(this)
        kokoroStore = KokoroModelStore(this)
        kokoro = KokoroProvider(this, kokoroStore, { s.kokoroVoiceId }, { s.performanceMode })
        pocketStore = PocketTtsModelStore(this)
        voiceSamples = VoiceSampleStore(this)
        pocket = PocketTtsProvider(this, pocketStore, { voiceSamples.sampleFile }, { s.performanceMode })
        supertonicStore = SupertonicModelStore(this)
        supertonic = SupertonicProvider(this, supertonicStore, { s.supertonicVoiceSid }, { s.performanceMode })
        kittenStore = KittenTtsModelStore(this)
        kitten = KittenTtsProvider(this, kittenStore, { s.kittenVoiceSid }, { s.performanceMode })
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
        if (s.provider == "kitten") return kittenStore.isInstalled() && (requested.equals("en", true) || requested.equals("eng", true))
        if (requested.isNotBlank() && s.provider != "system") return true
        if (s.provider == "system" && requested.isNotBlank()) return true
        val normalizedRequested = Locale.getAvailableLocales()
            .firstOrNull { runCatching { it.isO3Language.equals(requested, true) }.getOrDefault(false) }
            ?.language ?: requested.lowercase()
        if (supertonicStore.isInstalled() && normalizedRequested in SupertonicProvider.SUPPORTED_LANGUAGES) return true
        if (kittenStore.isInstalled() && normalizedRequested in setOf("en", "eng")) return true
        if (voiceSamples.hasSample() && (requested.equals("eng", true) || requested.equals("en", true))) return true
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
        if (s.provider == "kokoro" && kokoroStore.isInstalled()) {
            kokoro.warmUp(s.rateForVoice(s.kokoroVoiceId))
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
        val pocketVoices = if (pocketStore.isInstalled() && voiceSamples.hasSample()) listOf(
            Voice("pocket:custom", Locale.US, Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        ) else emptyList()
        val kokoroVoices = if (kokoroStore.isInstalled()) KokoroVoices.all.map {
            Voice("kokoro:${it.id}", Locale.forLanguageTag(it.locale), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        } else emptyList()
        val kittenVoices = if (kittenStore.isInstalled()) (0..7).map { sid ->
            Voice("kitten:$sid", Locale.US, Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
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
        return systemVoice + offlineVoices + kokoroVoices + pocketVoices + supertonicVoices + kittenVoices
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
        if (s.provider == "kitten" && locale.language.equals("en", true) && kittenStore.isInstalled()) {
            val saved = s.voiceForLanguage("kitten", "en").toIntOrNull() ?: s.kittenVoiceSid
            return "kitten:${saved.coerceIn(0, 7)}"
        }
        if (s.provider == "supertonic" &&
            locale.language.lowercase() in SupertonicProvider.SUPPORTED_LANGUAGES &&
            supertonicStore.isInstalled()) {
            val saved = s.voiceForLanguage("supertonic", locale.language).toIntOrNull()
            if (saved != null) return "supertonic:${saved.coerceIn(0, 9)}"
        }
        if (s.provider == "piper") {
            val installed = installedPiperVoiceIds()
            val saved = s.voiceForLanguage("piper", locale.language)
            val matching = saved.takeIf {
                it in installed && localeForPiper(it).language.equals(locale.language, true)
            }
            if (matching != null) return "piper:$matching"
        }
        if (s.provider == "pocket" && pocketStore.isInstalled() && voiceSamples.hasSample() &&
            (locale.language.equals("en", true) || l.equals("eng", true))) {
            return "pocket:custom"
        }
        if (s.provider == "kokoro" && kokoroStore.isInstalled()) {
            // Kokoro voice selection is explicit in Nexus TTS. Do not silently
            // switch back to the phone voice just because Android requested a
            // different default locale; the selected voice carries its locale.
            val selected = KokoroVoices.all.firstOrNull { it.id == s.kokoroVoiceId }
            if (selected != null) return "kokoro:${selected.id}"
        }
        return "system:default"
    }

    override fun onLoadVoice(name: String?): Int {
        if (name.isNullOrBlank()) return TextToSpeech.ERROR
        if (name.startsWith("piper:")) {
            val id = name.removePrefix("piper:")
            if (id.matches(Regex("[A-Za-z0-9._-]+")) && id in installedPiperVoiceIds()) {
                s.piperVoiceId = id
                s.setVoiceForLanguage("piper", localeForPiper(id).language, id)
                s.provider = "piper"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name.startsWith("kitten:")) {
            val sid = name.removePrefix("kitten:").toIntOrNull()
            if (sid != null && sid in 0..7 && kittenStore.isInstalled()) {
                s.kittenVoiceSid = sid
                s.setVoiceForLanguage("kitten", "en", sid.toString())
                s.provider = "kitten"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name.startsWith("supertonic:")) {
            val sid = name.removePrefix("supertonic:").toIntOrNull()
            if (sid != null && sid in 0..9 && supertonicStore.isInstalled()) {
                s.supertonicVoiceSid = sid
                s.setVoiceForLanguage("supertonic", s.supertonicLanguage, sid.toString())
                s.provider = "supertonic"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name == "pocket:custom") {
            if (pocketStore.isInstalled() && voiceSamples.hasSample()) {
                s.provider = "pocket"
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        if (name == "system:default") {
            s.provider = "system"
            return TextToSpeech.SUCCESS
        }
        if (name.startsWith("kokoro:")) {
            val id = name.removePrefix("kokoro:")
            if (KokoroVoices.all.any { it.id == id }) {
                s.kokoroVoiceId = id
                KokoroVoices.all.firstOrNull { it.id == id }?.let { s.setVoiceForLanguage("kokoro", it.locale, id) }
                s.provider = "kokoro"
                kokoro.warmUp(s.rateForVoice(id))
                return TextToSpeech.SUCCESS
            }
            return TextToSpeech.ERROR
        }
        return TextToSpeech.ERROR
    }

    override fun onIsValidVoiceName(name: String?): Int =
        if (name != null && (
            name == "system:default" ||
                (name.startsWith("piper:") && name.removePrefix("piper:").matches(Regex("[A-Za-z0-9._-]+")) && name.removePrefix("piper:") in installedPiperVoiceIds()) ||
                (name.startsWith("kitten:") && (name.removePrefix("kitten:").toIntOrNull() ?: -1) in 0..7 && kittenStore.isInstalled()) ||
                (name.startsWith("supertonic:") && (name.removePrefix("supertonic:").toIntOrNull() ?: -1) in 0..9 && supertonicStore.isInstalled()) ||
                (name == "pocket:custom" && pocketStore.isInstalled() && voiceSamples.hasSample()) ||
                (name.startsWith("kokoro:") && kokoroStore.isInstalled() && KokoroVoices.all.any { it.id == name.removePrefix("kokoro:") })
            )
        ) TextToSpeech.SUCCESS else TextToSpeech.ERROR

    override fun onStop() {
        cancelled = true
        if (::kokoro.isInitialized) kokoro.cancel()
    }

    override fun onDestroy() {
        piper.release()
        if (::kokoro.isInitialized) kokoro.release()
        if (::pocket.isInitialized) pocket.release()
        if (::supertonic.isInitialized) supertonic.release()
        if (::kitten.isInitialized) kitten.release()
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
        val requestedLanguage = req.language.orEmpty()
        val requestedCountry = req.country.orEmpty()
        val requestLocale = Locale.getAvailableLocales().firstOrNull {
            runCatching { it.isO3Language.equals(requestedLanguage, true) }.getOrDefault(false)
        } ?: Locale.forLanguageTag(requestedLanguage.ifBlank { Locale.getDefault().toLanguageTag() })
        val requestTag = Locale(
            requestLocale.language,
            Locale.getAvailableLocales().firstOrNull {
                runCatching { it.isO3Country.equals(requestedCountry, true) }.getOrDefault(false)
            }?.country ?: requestLocale.country
        ).toLanguageTag()

        val originalProvider = s.provider
        val originalPiperVoice = s.piperVoiceId
        val originalKokoroVoice = s.kokoroVoiceId
        val originalSupertonicLanguage = s.supertonicLanguage
        var outputStarted = false
        var inputRate = 24000
        var inputChannels = 1
        val unifiedSink = object : PcmSink {
            override fun start(sampleRate: Int, channels: Int) {
                inputRate = sampleRate.coerceIn(8000, 96000)
                inputChannels = channels.coerceIn(1, 2)
                if (!outputStarted) {
                    cb.start(24000, AudioFormat.ENCODING_PCM_16BIT, 1)
                    outputStarted = true
                }
            }

            override fun write(data: ByteArray, offset: Int, length: Int) {
                if (cancelled || length < 2) return
                val frameBytes = inputChannels * 2
                val inputFrames = length / frameBytes
                if (inputFrames <= 0) return
                val outputFrames = maxOf(1, (inputFrames.toDouble() * 24000.0 / inputRate).toInt())
                val converted = ByteArray(outputFrames * 2)
                var out = 0
                for (frame in 0 until outputFrames) {
                    val sourceFrame = minOf(inputFrames - 1, (frame.toDouble() * inputRate / 24000.0).toInt())
                    val sampleOffset = offset + sourceFrame * frameBytes
                    val left = ((data[sampleOffset].toInt() and 0xff) or (data[sampleOffset + 1].toInt() shl 8)).toShort().toInt()
                    val mono = if (inputChannels == 2) {
                        val rightOffset = sampleOffset + 2
                        val right = ((data[rightOffset].toInt() and 0xff) or (data[rightOffset + 1].toInt() shl 8)).toShort().toInt()
                        (left + right) / 2
                    } else left
                    converted[out++] = (mono and 0xff).toByte()
                    converted[out++] = ((mono shr 8) and 0xff).toByte()
                }
                val max = maxOf(2, cb.maxBufferSize - (cb.maxBufferSize % 2))
                var sent = 0
                while (sent < converted.size && !cancelled) {
                    val count = minOf(max, converted.size - sent)
                    cb.audioAvailable(converted, sent, count)
                    sent += count
                }
            }
        }

        fun voiceKey(): String = when (s.provider) {
            "piper" -> s.piperVoiceId
            "kokoro" -> s.kokoroVoiceId
            "pocket" -> s.pocketVoiceName
            "supertonic" -> "supertonic:${s.supertonicVoiceSid}"
            "kitten" -> "kitten:${s.kittenVoiceSid}"
            else -> s.systemVoiceName
        }

        fun ensureModel(language: String) {
            when (s.provider) {
                "piper" -> {
                    val model = piperCatalog.load().firstOrNull { it.id == s.piperVoiceId }
                        ?: error("Please choose a voice from the voice library.")
                    check(piperStore.isInstalled(model)) { "Please download this voice from the voice library, then choose Use voice." }
                }
                "kokoro" -> check(kokoroStore.isInstalled()) { "Please download the Kokoro voice pack from the voice library, then choose Use voice." }
                "supertonic" -> check(supertonicStore.isInstalled()) { "Please download the Supertonic voice pack from the voice library, then choose Use voice." }
                "kitten" -> check(kittenStore.isInstalled()) { "Please download the Kitten voice pack from the voice library, then choose Use voice." }
                "pocket" -> {
                    check(voiceSamples.hasSample()) { "Add your personal voice recording before using this voice." }
                    check(pocketStore.isInstalled()) { "Please generate your personal voice first." }
                }
            }
        }

        fun chooseLanguageVoice(language: String) {
            when (s.provider) {
                "kitten" -> {
                    val saved = s.voiceForLanguage("kitten", language).toIntOrNull() ?: s.kittenVoiceSid
                    if (!language.equals("en", true) || !kittenStore.isInstalled() || saved == null) {
                        s.provider = "system"
                    } else {
                        s.kittenVoiceSid = saved.coerceIn(0, 7)
                    }
                }
                "piper" -> {
                    val candidates = piperCatalog.load().filter {
                        localeForPiper(it.id).language.equals(language, true) && piperStore.isInstalled(it)
                    }
                    val saved = s.voiceForLanguage("piper", language)
                    val chosen = candidates.firstOrNull { it.id == saved }
                    if (chosen == null) s.provider = "system" else s.piperVoiceId = chosen.id
                }
                "kokoro" -> {
                    val saved = s.voiceForLanguage("kokoro", language)
                    val chosen = KokoroVoices.all.firstOrNull {
                        it.id == saved && Locale.forLanguageTag(it.locale).language.equals(language, true)
                    }
                    if (chosen == null || !kokoroStore.isInstalled()) s.provider = "system" else s.kokoroVoiceId = chosen.id
                }
                "supertonic" -> {
                    val saved = s.voiceForLanguage("supertonic", language).toIntOrNull()
                    if (language !in SupertonicProvider.SUPPORTED_LANGUAGES || !supertonicStore.isInstalled() || saved == null) {
                        s.provider = "system"
                    } else {
                        s.supertonicLanguage = language
                        s.supertonicVoiceSid = saved.coerceIn(0, 9)
                    }
                }
                "pocket" -> if (!language.equals("en", true) || !pocketStore.isInstalled()) s.provider = "system"
                "system" -> {
                    val saved = s.voiceForLanguage("system", language)
                    if (saved.isNotBlank()) s.systemVoiceName = saved
                }
            }
        }

        fun scriptSegments(source: String): List<Pair<String, String>> {
            val result = ArrayList<Pair<String, String>>()
            val current = StringBuilder()
            val primaryLanguage = s.preferredLanguage.ifBlank { Locale.getDefault().language }
            var currentLanguage = if (primaryLanguage.equals("hi", true)) "hi" else primaryLanguage
            fun flush() {
                if (current.isNotEmpty()) {
                    result += current.toString() to currentLanguage
                    current.clear()
                }
            }
            for (character in source) {
                val block = Character.UnicodeBlock.of(character)
                val nextLanguage = when {
                    block == Character.UnicodeBlock.DEVANAGARI -> "hi"
                    character.isLetter() && block == Character.UnicodeBlock.BASIC_LATIN -> "en"
                    else -> null
                }
                if (nextLanguage != null && nextLanguage != currentLanguage && current.isNotEmpty()) flush()
                if (nextLanguage != null) currentLanguage = nextLanguage
                current.append(character)
            }
            flush()
            return result
        }

        val useCustomRate = s.speechRateMode == "custom" && s.customRateEnabled
        val requestedMode = s.languageMode
        val detectionEnabled = s.languageDetectionEnabled
        val segments = if (detectionEnabled && requestedMode == "mixed") {
            scriptSegments(text)
        } else if (detectionEnabled && detectionEnabled && requestedMode in setOf("auto", "mixed")) {
            val hindiCount = text.count { Character.UnicodeBlock.of(it) == Character.UnicodeBlock.DEVANAGARI }
            val englishCount = text.count { it.isLetter() && Character.UnicodeBlock.of(it) == Character.UnicodeBlock.BASIC_LATIN }
            listOf(text to if (hindiCount > englishCount) "hi" else "en")
        } else {
            val selectedLanguage = when (originalProvider) {
                "piper" -> originalPiperVoice.substringBefore('-').substringBefore('_')
                "kokoro" -> KokoroVoices.all.firstOrNull { it.id == originalKokoroVoice }?.locale?.substringBefore('-')
                "pocket" -> "en"
                "supertonic" -> originalSupertonicLanguage
                "kitten" -> "en"
                else -> s.systemLanguage.substringBefore('-')
            }.orEmpty().ifBlank { requestLocale.language.ifBlank { Locale.getDefault().language } }
            listOf(text to selectedLanguage)
        }

        var success = true
        try {
            for ((part, language) in segments) {
                if (cancelled) { success = false; break }
                s.provider = originalProvider
                s.piperVoiceId = originalPiperVoice
                s.kokoroVoiceId = originalKokoroVoice
                s.supertonicLanguage = originalSupertonicLanguage
                if (detectionEnabled && requestedMode in setOf("auto", "mixed")) chooseLanguageVoice(language)
                val tag = if (detectionEnabled && requestedMode in setOf("auto", "mixed")) {
                    Locale.forLanguageTag(language).toLanguageTag()
                } else {
                    when (originalProvider) {
                        "piper" -> Locale.forLanguageTag(originalPiperVoice.substringBefore('-').replace('_', '-')).toLanguageTag()
                        "kokoro" -> KokoroVoices.all.firstOrNull { it.id == originalKokoroVoice }?.locale ?: requestTag
                        "pocket" -> "en-US"
                        "supertonic" -> originalSupertonicLanguage
                        "kitten" -> "en-US"
                        else -> s.systemLanguage.ifBlank { requestTag }
                    }
                }
                val currentVoiceKey = voiceKey()
                val rate = if (useCustomRate) s.rateForVoice(currentVoiceKey) else talkBackRate
                val pitch = if (s.customPitchEnabled) s.pitchForVoice(currentVoiceKey)
                    else req.pitch.coerceIn(50, 200) / 100f
                ensureModel(language)
                val selectedProvider = when (s.provider) {
                    "piper" -> piper
                    "kokoro" -> kokoro
                    "pocket" -> pocket
                    "supertonic" -> supertonic
                    "kitten" -> kitten
                    else -> system
                }
                val spoken = selectedProvider.synthesize(
                    part,
                    tag,
                    rate.coerceIn(0.5f, 3f),
                    pitch.coerceIn(0.5f, 2f),
                    s.volume,
                    unifiedSink
                ) { cancelled }
                if (!spoken) { success = false; break }
            }
        } catch (_: Exception) {
            success = false
        } finally {
            s.provider = originalProvider
            s.piperVoiceId = originalPiperVoice
            s.kokoroVoiceId = originalKokoroVoice
            s.supertonicLanguage = originalSupertonicLanguage
        }

        if (success && outputStarted) cb.done() else if (!cancelled) cb.error()
    }
}
