package com.nexus.tts

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.speech.tts.TextToSpeech
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = Settings(this)
        val piperCatalog = SherpaPiperCatalog(this)
        val piperStore = SherpaPiperModelStore(this)
        val kokoroStore = KokoroModelStore(this)
        val pocketStore = PocketTtsModelStore(this)
        val supertonicStore = SupertonicModelStore(this)
        val kittenStore = KittenTtsModelStore(this)
        val voiceSamples = VoiceSampleStore(this)
        val installedEngines = packageManager
            .queryIntentServices(Intent("android.intent.action.TTS_SERVICE"), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF2457C5),
                    onPrimary = Color.White,
                    background = Color(0xFFF5F7FB),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFEAF0FA),
                    onSurface = Color(0xFF182230)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SettingsScreen(settings, installedEngines, piperCatalog, piperStore, kokoroStore, pocketStore, supertonicStore, kittenStore, voiceSamples)
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen(settings: Settings, installedEngines: List<Pair<String, String>>, piperCatalog: SherpaPiperCatalog, piperStore: SherpaPiperModelStore, kokoroStore: KokoroModelStore, pocketStore: PocketTtsModelStore, supertonicStore: SupertonicModelStore, kittenStore: KittenTtsModelStore, voiceSamples: VoiceSampleStore) {
        val scope = rememberCoroutineScope()
        var provider by remember { mutableStateOf(if (settings.provider == "edge") "system" else settings.provider) }
        var voice by remember { mutableStateOf(settings.edgeVoice) }
        var engine by remember { mutableStateOf(settings.systemEngine.takeIf { saved -> installedEngines.any { it.first == saved } } ?: installedEngines.firstOrNull()?.first.orEmpty()) }
        var systemLanguage by remember { mutableStateOf(settings.systemLanguage) }
        val systemVoices = remember { mutableStateListOf<android.speech.tts.Voice>() }
        var settingsTab by remember { mutableStateOf(false) }
        var settingsPage by remember { mutableStateOf("menu") }
        var managedVoiceId by remember { mutableStateOf("") }
        var managedVoiceTitle by remember { mutableStateOf("") }
        var managedVoiceLanguage by remember { mutableStateOf("") }
        var managedVoiceRate by remember { mutableFloatStateOf(1f) }
        var managedVoicePitch by remember { mutableFloatStateOf(1f) }
        var generateVoiceTab by remember { mutableStateOf(false) }
        var downloadsTab by remember { mutableStateOf(false) }
        var supertonicVoiceSid by remember { mutableIntStateOf(settings.supertonicVoiceSid) }
        var kittenVoiceSid by remember { mutableIntStateOf(settings.kittenVoiceSid) }
        var kittenBusy by remember { mutableStateOf(false) }
        var kittenMessage by remember { mutableStateOf(if (kittenStore.isInstalled()) "Kitten English voices are ready." else "Download the Kitten voice pack to use these English voices.") }
        var supertonicLanguage by remember { mutableStateOf(settings.supertonicLanguage) }
        var supertonicBusy by remember { mutableStateOf(false) }
        var supertonicMessage by remember { mutableStateOf(if (supertonicStore.isInstalled()) "Multilingual voices are ready on this phone." else "Choose Download beside a speaker in the Voice Library.") }
        var voiceProfileName by remember { mutableStateOf(settings.pocketVoiceName) }
        var voiceSampleReady by remember { mutableStateOf(voiceSamples.hasSample()) }
        var voiceSampleConsent by remember { mutableStateOf(false) }
        var pocketBusy by remember { mutableStateOf(false) }
        var pocketMessage by remember { mutableStateOf(
            if (voiceSamples.hasSample() && pocketStore.isInstalled()) "Your voice sample and offline model are ready."
            else if (voiceSamples.hasSample()) "Your voice sample is saved on this phone. Press Generate your voice to prepare it."
            else "Choose a clean WAV recording to begin."
        ) }
        var infoPage by remember { mutableStateOf("") }
        var previewSampleUrl by remember { mutableStateOf("") }
        var rate by remember { mutableFloatStateOf(settings.rate) }
        var pitch by remember { mutableFloatStateOf(settings.pitch) }
        var languageMode by remember { mutableStateOf(settings.languageMode) }
        var phoneTtsStatus by remember { mutableStateOf("Phone TTS has not been tested yet.") }
        var phoneTestEngine by remember { mutableStateOf<TextToSpeech?>(null) }
        var volume by remember { mutableFloatStateOf(settings.volume) }
        var blockEmojis by remember { mutableStateOf(settings.blockEmojis) }
        var blockSymbols by remember { mutableStateOf(settings.blockSymbols) }
        var symbolMode by remember { mutableStateOf(settings.symbolMode) }
        var numberMode by remember { mutableStateOf(settings.numberMode) }
        var speechRateMode by remember { mutableStateOf(settings.speechRateMode) }
        var performanceMode by remember { mutableStateOf(settings.performanceMode) }
        var customRateEnabled by remember { mutableStateOf(settings.customRateEnabled) }
        var replacements by remember { mutableStateOf(settings.replacements) }
        var testEngine by remember { mutableStateOf<TextToSpeech?>(null) }
        var speechText by remember { mutableStateOf("Hello! This is a sample of the selected voice.") }
        var speechStatus by remember { mutableStateOf("अपना टेक्स्ट लिखें और आवाज़ जाँचें।") }
        var speechPlaying by remember { mutableStateOf(false) }
        var piperVoices by remember { mutableStateOf(emptyList<SherpaPiperVoice>()) }
        var piperLanguage by remember { mutableStateOf("") }
        var piperVoiceId by remember { mutableStateOf(settings.piperVoiceId) }
        var kokoroLanguage by remember {
            mutableStateOf(
                settings.voiceForLanguage("kokoro", java.util.Locale.getDefault().language).let { saved ->
                    KokoroVoices.all.firstOrNull { it.id == saved }?.locale
                        ?: KokoroVoices.all.firstOrNull { java.util.Locale.forLanguageTag(it.locale).language == java.util.Locale.getDefault().language }?.locale
                        ?: KokoroVoices.all.firstOrNull { it.id == settings.kokoroVoiceId }?.locale
                        ?: "en-US"
                }
            )
        }
        var kokoroVoiceId by remember {
            mutableStateOf(
                settings.voiceForLanguage("kokoro", kokoroLanguage).ifBlank {
                    settings.kokoroVoiceId.takeIf { id ->
                        KokoroVoices.all.any { it.id == id && it.locale == kokoroLanguage }
                    }.orEmpty()
                }
            )
        }
        var kokoroBusy by remember { mutableStateOf(false) }
        var kokoroMessage by remember { mutableStateOf(if (kokoroStore.isInstalled()) "Kokoro voice model is ready." else "Kokoro voice model is not downloaded.") }
        var languageMenuExpanded by remember { mutableStateOf(false) }
        var voiceMenuExpanded by remember { mutableStateOf(false) }
        var ttsMenuExpanded by remember { mutableStateOf(false) }
        var piperBusy by remember { mutableStateOf(false) }
        var piperMessage by remember { mutableStateOf("Getting available voices...") }

        val voiceSamplePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching { voiceSamples.importWave(contentResolver, uri) }
                    }
                    result.onSuccess {
                        voiceSampleReady = true
                        pocketMessage = "Your voice sample is saved privately on this phone."
                    }.onFailure {
                        pocketMessage = "This recording could not be used. Please choose a clear WAV audio file."
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            if (engine.isNotBlank()) settings.systemEngine = engine
            if (settings.provider == "edge") settings.provider = "system"
            settings.customPitchEnabled = true
            val result = withContext(Dispatchers.IO) {
                runCatching { piperCatalog.load() }
            }
            result.onSuccess { voices ->
                piperVoices = voices
                if (piperLanguage.isBlank()) {
                    val phoneLanguage = java.util.Locale.getDefault().language
                    piperLanguage = voices.firstOrNull { java.util.Locale.forLanguageTag(it.locale.replace('_', '-')).language == phoneLanguage }?.locale
                        ?: voices.firstOrNull { it.id == piperVoiceId }?.locale
                        ?: voices.firstOrNull()?.locale.orEmpty()
                }
                val savedForPhoneLanguage = settings.voiceForLanguage("piper", piperLanguage)
                if (savedForPhoneLanguage.isNotBlank()) piperVoiceId = savedForPhoneLanguage
                if (settings.provider == "piper" && settings.piperVoiceId.isNotBlank()) {
                    voices.firstOrNull { it.id == settings.piperVoiceId && piperStore.isInstalled(it) }?.let { model ->
                        if (settings.voiceForLanguage("piper", model.locale).isBlank()) {
                            settings.setVoiceForLanguage("piper", model.locale, model.id)
                        }
                    }
                }
                if (settings.provider == "kokoro" && kokoroStore.isInstalled()) {
                    KokoroVoices.all.firstOrNull { it.id == settings.kokoroVoiceId }?.let { item ->
                        if (settings.voiceForLanguage("kokoro", item.locale).isBlank()) {
                            settings.setVoiceForLanguage("kokoro", item.locale, item.id)
                        }
                    }
                }
                if (settings.provider == "supertonic" && supertonicStore.isInstalled() &&
                    settings.voiceForLanguage("supertonic", supertonicLanguage).isBlank()) {
                    settings.setVoiceForLanguage("supertonic", supertonicLanguage, supertonicVoiceSid.toString())
                }
                piperMessage = if (voices.isEmpty()) "No offline voices are available." else
                    "${voices.size} offline voice choices are available."
            }.onFailure {
                piperMessage = "The voice list is temporarily unavailable. Please try again later."
            }
        }

        DisposableEffect(engine) {
            systemVoices.clear()
            lateinit var probe: TextToSpeech
            probe = TextToSpeech(this@MainActivity, { status ->
                if (status == TextToSpeech.SUCCESS) {
                    systemVoices.clear()
                    systemVoices.addAll(probe.voices?.toList().orEmpty())
                    if (systemLanguage.isBlank()) {
                        systemLanguage = java.util.Locale.getDefault().toLanguageTag()
                        settings.systemLanguage = systemLanguage
                    }
                }
            }, engine)
            onDispose { probe.stop(); probe.shutdown() }
        }

        val piperLanguages = piperVoices.map { it.locale }.distinct().sorted()
        val supertonicLanguages = listOf("ar","bg","hr","cs","da","nl","en","et","fi","fr","de","el","hi","hu","id","it","ja","ko","lv","lt","pl","pt","ro","ru","sk","sl","es","sv","tr","uk","vi")
        val kokoroLanguages = KokoroVoices.all.map { it.locale }.distinct().sorted()
        val kokoroLanguageVoices = KokoroVoices.all.filter { it.locale == kokoroLanguage }
        val systemLanguages = (systemVoices.map { it.locale.toLanguageTag() } + systemLanguage + java.util.Locale.getDefault().toLanguageTag()).distinct().sorted()
        val selectedSystemVoices = systemVoices.filter { it.locale.toLanguageTag() == systemLanguage }
        val languageVoices = piperVoices.filter { it.locale == piperLanguage && piperStore.isInstalled(it) }
        val playLocalVoiceSample: (String, String) -> Unit = { voiceName, languageTag ->
            val savedProvider = settings.provider
            val savedPiper = settings.piperVoiceId
            val savedKokoro = settings.kokoroVoiceId
            val savedSupertonicSid = settings.supertonicVoiceSid
            val savedPocketName = settings.pocketVoiceName
            val savedSystemVoice = settings.systemVoiceName
            val previewEngineKey = voiceName.substringBefore(':')
            val previewLanguageKey = java.util.Locale.forLanguageTag(languageTag).language
            val savedMappedVoice = settings.voiceForLanguage(previewEngineKey, previewLanguageKey)
            val savedSupertonicLanguage = settings.supertonicLanguage
            val localReady = when {
                voiceName.startsWith("piper:") -> piperVoices.firstOrNull { it.id == voiceName.removePrefix("piper:") }?.let { piperStore.isInstalled(it) } == true
                voiceName.startsWith("kokoro:") -> kokoroStore.isInstalled()
                voiceName.startsWith("supertonic:") -> supertonicStore.isInstalled()
                voiceName.startsWith("kitten:") -> kittenStore.isInstalled()
                voiceName.startsWith("pocket:") -> pocketStore.isInstalled() && voiceSamples.hasSample()
                else -> true
            }
            if (!localReady) {
                val url = when {
                    voiceName.startsWith("piper:") -> {
                        val id = voiceName.removePrefix("piper:")
                        val model = piperVoices.firstOrNull { it.id == id }
                        val folder = model?.let { java.util.Locale.forLanguageTag(it.locale).getDisplayLanguage(java.util.Locale.ENGLISH) } ?: "English"
                        "https://k2-fsa.github.io/sherpa/onnx/tts/all/$folder/vits-piper-$id.html"
                    }
                    voiceName.startsWith("kokoro:") -> {
                        val id = voiceName.removePrefix("kokoro:")
                        val sid = KokoroVoices.all.indexOfFirst { it.id == id }
                        "https://k2-fsa.github.io/sherpa/onnx/tts/all/Chinese-English/kokoro-multi-lang-v1_0.html#speaker-$sid"
                    }
                    else -> "https://k2-fsa.github.io/sherpa/onnx/tts/all/English/supertonic-3-en.html#speaker-${voiceName.substringAfter(':', "0")}"
                }
                previewSampleUrl = url
            } else {
                testEngine?.stop()
                testEngine?.shutdown()
                testEngine = TextToSpeech(this@MainActivity, { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val locale = java.util.Locale.forLanguageTag(languageTag)
                        testEngine?.setLanguage(locale)
                        testEngine?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                            private fun restoreSelection() {
                                settings.provider = savedProvider
                                settings.piperVoiceId = savedPiper
                                settings.kokoroVoiceId = savedKokoro
                                settings.supertonicVoiceSid = savedSupertonicSid
                                settings.pocketVoiceName = savedPocketName
                                settings.systemVoiceName = savedSystemVoice
                                settings.supertonicLanguage = savedSupertonicLanguage
                                settings.setVoiceForLanguage(previewEngineKey, previewLanguageKey, savedMappedVoice)
                            }
                            override fun onStart(id: String?) {}
                            override fun onDone(id: String?) { restoreSelection() }
                            override fun onError(id: String?) { restoreSelection() }
                        })
                        testEngine?.voice = android.speech.tts.Voice(voiceName, locale, android.speech.tts.Voice.QUALITY_HIGH, android.speech.tts.Voice.LATENCY_NORMAL, false, emptySet())
                        val sampleText = if (locale.language.equals("hi", true)) "नमस्ते। यह चुनी हुई आवाज़ का नमूना है।" else "Hello! This is a sample of this voice."
                        testEngine?.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "nexus-voice-preview")
                    }
                }, packageName)
            }
        }
        val activeVoiceKey = when (provider) {
            "piper" -> piperVoiceId
            "kokoro" -> kokoroVoiceId
            "pocket" -> settings.pocketVoiceName
            "supertonic" -> "supertonic:$supertonicVoiceSid"
            "kitten" -> "kitten:$kittenVoiceSid"
            "system" -> settings.systemVoiceName
            else -> voice
        }
        LaunchedEffect(activeVoiceKey) {
            if (activeVoiceKey.isNotBlank()) {
                rate = settings.rateForVoice(activeVoiceKey)
                pitch = settings.pitchForVoice(activeVoiceKey)
            }
        }

        BackHandler(enabled = settingsTab || generateVoiceTab || downloadsTab || infoPage.isNotBlank()) {
            if (infoPage.isNotBlank()) { infoPage = "" }
            else if (settingsTab && managedVoiceId.isNotBlank()) {
                managedVoiceId = ""
            } else if (settingsTab && settingsPage != "menu") {
                settingsPage = "menu"
            } else {
                settingsTab = false
                generateVoiceTab = false
                downloadsTab = false
                infoPage = ""
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
          Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            if (infoPage.isNotBlank()) {
                Text(infoPage, style = MaterialTheme.typography.headlineSmall)
                Text("Last updated: 14 December 2026", style = MaterialTheme.typography.bodySmall)
                when (infoPage) {
                    "Privacy Policy" -> {
                        Text("1. About this policy", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS is an offline-first text-to-speech app. You can use supported phone voices and download compatible voice models for speech generation on your device.")
                        Text("2. Information stored on your device", style = MaterialTheme.typography.titleMedium)
                        Text("Your app preferences, selected engine, language, voice settings, downloaded voice models and any personal voice recording are stored in the app’s private storage on your phone. Nexus TTS does not upload your personal recording to our servers. The app does not require an account.")
                        Text("3. Speech text and voice services", style = MaterialTheme.typography.titleMedium)
                        Text("Speech generated by the downloaded offline models is processed on your device. If you choose a phone-provided speech engine, that engine may use its own online service and may send text to its provider, depending on the phone and engine settings. Please review the provider’s privacy information before using an online voice for sensitive text.")
                        Text("4. Downloads and network connections", style = MaterialTheme.typography.titleMedium)
                        Text("When you browse or download voice models, the app connects to model providers such as GitHub or Hugging Face. Those providers may receive ordinary connection information, such as your IP address, under their own privacy policies. Nexus TTS does not receive your speech text or personal recording through these model downloads.")
                        Text("5. Sharing and advertising", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS currently has no account sign-in, advertising feature or analytics service. We do not sell your personal information. Do not share private text with a third-party phone speech service unless you are comfortable with that provider’s practices.")
                        Text("6. Your choices and deletion", style = MaterialTheme.typography.titleMedium)
                        Text("You can change your selected engine and voice in the app. Downloaded models can be deleted from Settings, under Downloaded Voice Management. Your personal recording can be deleted from the Create Voice screen. Uninstalling the app removes its private app data from the device, subject to Android backup settings.")
                        Text("7. Children and changes", style = MaterialTheme.typography.titleMedium)
                        Text("If a child uses the app, a parent or guardian should help review voice permissions and third-party model terms. We may update this policy when app features change. The latest version will be available in the app.")
                        Text("8. Contact", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services. For support, use the developer contact details shown on the app’s Google Play listing.")
                    }
                    "Terms and Conditions" -> {
                        Text("1. Agreement", style = MaterialTheme.typography.titleMedium)
                        Text("By installing or using Nexus TTS, you agree to these terms. If you do not agree, stop using the app and remove it from your device.")
                        Text("2. Permitted use", style = MaterialTheme.typography.titleMedium)
                        Text("Use the app only for lawful purposes. You are responsible for the text you submit, the recordings you select and the way you use generated speech. Do not use the app to threaten, harass, defraud, impersonate, mislead or violate another person’s rights.")
                        Text("3. Personal voice creation", style = MaterialTheme.typography.titleMedium)
                        Text("Only use a voice recording that belongs to you or that you have clear permission to use. Do not create or use a voice that imitates another person without their permission. You are responsible for obtaining consent and complying with applicable privacy, publicity and intellectual-property laws.")
                        Text("4. Third-party engines and models", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS can use Android speech engines and downloadable models created by third parties. Each engine or model may have its own licence, usage rules and privacy terms. Those terms continue to apply when you download or use that model. You must check and follow the relevant licence, especially before commercial use or redistribution.")
                        Text("5. Ownership and restrictions", style = MaterialTheme.typography.titleMedium)
                        Text("The Nexus TTS app interface and original app materials are provided by its developer. Third-party model weights, voices, libraries and trademarks remain the property of their respective owners. You may not redistribute model files or generated voice packs unless their licences allow it.")
                        Text("6. Availability and accuracy", style = MaterialTheme.typography.titleMedium)
                        Text("Voice quality, supported languages, download availability and performance depend on your phone, selected engine and model. The app is provided on an as-available basis. We do not guarantee uninterrupted service, error-free speech or that generated speech will be suitable for every purpose.")
                        Text("7. Your responsibility", style = MaterialTheme.typography.titleMedium)
                        Text("Keep your device secure, review voice permissions, maintain enough storage and keep copies of any original recordings you need. You are responsible for checking generated speech before publishing, sharing or relying on it.")
                        Text("8. Updates and termination", style = MaterialTheme.typography.titleMedium)
                        Text("Features, supported models and these terms may change as the app is improved. You can stop using the app at any time by uninstalling it. Continued use after an updated version of these terms is made available means you accept the updated terms.")
                        Text("9. Applicable law", style = MaterialTheme.typography.titleMedium)
                        Text("These terms are subject to applicable laws of India. Nothing in these terms removes any consumer right that cannot legally be excluded.")
                        Text("10. Contact", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services. For support, use the developer contact details shown on the app’s Google Play listing.")
                    }
                    else -> {
                        Text("Nexus TTS helps you read and listen to text using phone voices and downloadable offline speech models. You can choose an engine, language and voice, adjust speech settings, and manage downloaded models from the app.")
                        Text("Developed by Kuldeep Kumar Yadav")
                        Text("Operated by Kuldeep Digital Services")
                    }
                }
                OutlinedButton(onClick = { infoPage = "" }, modifier = Modifier.fillMaxWidth()) { Text("Back to App Information") }
            } else if (settingsTab) {
                if (managedVoiceId.isNotBlank()) {
                    Text("Voice settings", style = MaterialTheme.typography.headlineSmall)
                    Text(managedVoiceTitle, style = MaterialTheme.typography.titleLarge)
                    Text(java.util.Locale.forLanguageTag(managedVoiceLanguage.replace('_', '-')).getDisplayName())
                    Text("Adjust the settings for this voice. Changes are saved when you press Save.")
                    SliderSetting("Voice speed", managedVoiceRate, 0.5f..3f) { managedVoiceRate = it }
                    SliderSetting("Voice pitch", managedVoicePitch, 0.5f..2f) { managedVoicePitch = it }
                    Button(onClick = {
                        settings.setRateForVoice(managedVoiceId, managedVoiceRate)
                        settings.setPitchForVoice(managedVoiceId, managedVoicePitch)
                        managedVoiceId = ""
                    }, modifier = Modifier.fillMaxWidth()) { Text("Save voice settings") }
                    OutlinedButton(onClick = {
                        playLocalVoiceSample(managedVoiceId, managedVoiceLanguage)
                    }, modifier = Modifier.fillMaxWidth()) { Text("Play voice sample") }
                    val managedVoiceActive = when {
                        managedVoiceId.startsWith("piper:") -> settings.provider == "piper" && settings.isVoiceSelected("piper", managedVoiceId.removePrefix("piper:"))
                        managedVoiceId.startsWith("kokoro:") -> settings.provider == "kokoro" && settings.isVoiceSelected("kokoro", managedVoiceId.removePrefix("kokoro:"))
                        managedVoiceId.startsWith("supertonic:") -> settings.provider == "supertonic" && settings.isVoiceSelected("supertonic", managedVoiceId.removePrefix("supertonic:"))
                        managedVoiceId.startsWith("kitten:") -> settings.provider == "kitten" && settings.isVoiceSelected("kitten", managedVoiceId.removePrefix("kitten:"))
                        managedVoiceId.startsWith("pocket:") -> settings.provider == "pocket"
                        else -> false
                    }
                    OutlinedButton(
                        enabled = !managedVoiceActive,
                        onClick = {
                            when {
                                managedVoiceId.startsWith("piper:") -> {
                                    val id = managedVoiceId.removePrefix("piper:")
                                    piperVoices.firstOrNull { it.id == id }?.let { piperStore.delete(it) }
                                    settings.clearVoiceSelection("piper", id)
                                }
                                managedVoiceId.startsWith("kokoro:") -> {
                                    kokoroStore.delete()
                                    settings.clearVoiceSelections("kokoro")
                                }
                                managedVoiceId.startsWith("supertonic:") -> {
                                    supertonicStore.delete()
                                    settings.clearVoiceSelections("supertonic")
                                }
                                managedVoiceId.startsWith("kitten:") -> {
                                    kittenStore.delete()
                                    settings.clearVoiceSelections("kitten")
                                }
                                managedVoiceId.startsWith("pocket:") -> {
                                    pocketStore.delete()
                                    settings.clearVoiceSelections("pocket")
                                }
                            }
                            managedVoiceId = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Delete downloaded voice") }
                    if (managedVoiceActive) Text("Choose another voice before deleting the voice currently in use.")
                    TextButton(onClick = { managedVoiceId = "" }) { Text("Back to Settings") }
                } else {
                if (settingsPage == "menu") {
                    Text("Settings", style = MaterialTheme.typography.headlineSmall)
                    Text("Choose a section. Each section opens on its own screen.")
                    OutlinedButton(onClick = { settingsPage = "speech" }, modifier = Modifier.fillMaxWidth()) {
                        Text("Speech and reading settings")
                    }
                    OutlinedButton(onClick = { settingsPage = "voices" }, modifier = Modifier.fillMaxWidth()) {
                        Text("Downloaded voice management")
                    }
                    OutlinedButton(onClick = { settingsPage = "about" }, modifier = Modifier.fillMaxWidth()) {
                        Text("App information")
                    }
                } else {
                    TextButton(onClick = { settingsPage = "menu" }) { Text("Back to Settings") }
                    if (settingsPage == "speech") {
                Text("Speech and Number Controls", style = MaterialTheme.typography.titleLarge)
                Text("Number reading style", style = MaterialTheme.typography.titleMedium)
                var numberMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { numberMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(when (numberMode) { "whole" -> "Read numbers as whole numbers"; "digits" -> "Read every digit separately"; "groups" -> "Digital announcement (94 77 46)"; else -> "Automatic (language-aware)" })
                    }
                    DropdownMenu(expanded = numberMenuExpanded, onDismissRequest = { numberMenuExpanded = false }) {
                        listOf("automatic" to "Automatic (language-aware)", "whole" to "Read numbers as whole numbers", "digits" to "Read every digit separately", "groups" to "Digital announcement (94 77 46)").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { numberMode = value; settings.numberMode = value; numberMenuExpanded = false })
                        }
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = customRateEnabled, onCheckedChange = {
                        customRateEnabled = it
                        settings.customRateEnabled = it
                        speechRateMode = if (it) "custom" else "talkback"
                        settings.speechRateMode = speechRateMode
                    })
                    Text("Force speech rate")
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = !blockEmojis, onCheckedChange = {
                        blockEmojis = !it
                        settings.blockEmojis = !it
                    })
                    Text("Speak emojis")
                }
                Text("Symbol reading", style = MaterialTheme.typography.titleMedium)
                var symbolMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { symbolMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(when (symbolMode) {
                            "none" -> "None — do not speak symbols"
                            "basic" -> "Basic — common punctuation only"
                            "standard" -> "Standard — common symbols and punctuation"
                            else -> "All — read every supported symbol"
                        })
                    }
                    DropdownMenu(expanded = symbolMenuExpanded, onDismissRequest = { symbolMenuExpanded = false }) {
                        listOf(
                            "none" to "None — do not speak symbols",
                            "basic" to "Basic — common punctuation only",
                            "standard" to "Standard — common symbols and punctuation",
                            "all" to "All — read every supported symbol"
                        ).forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                symbolMode = value
                                settings.symbolMode = value
                                blockSymbols = value != "all"
                                symbolMenuExpanded = false
                            })
                        }
                    }
                }
                Text("These options apply to speech generated through Nexus TTS.")
                OutlinedTextField(value = replacements, onValueChange = { replacements = it; settings.replacements = it },
                    label = { Text("Pronunciation replacements") }, supportingText = { Text("One rule per line: word=replacement") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3)
                Text("The speed and pitch sliders on the Voice screen are saved separately for each selected voice.")
                Text("Phone performance", style = MaterialTheme.typography.titleMedium)
                var performanceMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { performanceMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(when (performanceMode) { "mix" -> "Balanced"; "all" -> "Faster speech"; "optimize" -> "Save battery and memory"; else -> "Recommended" })
                    }
                    DropdownMenu(expanded = performanceMenuExpanded, onDismissRequest = { performanceMenuExpanded = false }) {
                        listOf("auto" to "Recommended", "mix" to "Balanced", "all" to "Faster speech", "optimize" to "Save battery and memory").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { performanceMode = value; settings.performanceMode = value; performanceMenuExpanded = false })
                        }
                    }
                }
                Text(when (performanceMode) {
                    "optimize" -> "Uses less memory to help keep speech smooth on phones with limited storage or memory."
                    "all" -> "Uses more processing power and may use more battery."
                    "mix" -> "Balances speech speed with battery and memory use."
                    else -> "Automatically chooses balanced settings for your phone."
                })
                SliderSetting("Speech volume", volume, 0f..1f) { volume = it; settings.volume = it }
                    }
                    if (settingsPage == "voices") {
                Text("Downloaded voices", style = MaterialTheme.typography.titleLarge)
                Text("Manage voices saved on this phone. A voice currently selected for speech cannot be deleted until you choose another voice.")
                val savedPiper = piperVoices.filter { piperStore.isInstalled(it) }
                if (savedPiper.isEmpty() && !kokoroStore.isInstalled() && !supertonicStore.isInstalled() && !kittenStore.isInstalled() && !pocketStore.isInstalled()) {
                    Text("No voices have been downloaded yet.")
                }
                savedPiper.forEach { model ->
                    val active = settings.provider == "piper" && settings.isVoiceSelected("piper", model.id)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                TextButton(onClick = {
                                    managedVoiceId = "piper:${model.id}"
                                    managedVoiceTitle = model.name
                                    managedVoiceLanguage = model.locale
                                    managedVoiceRate = settings.rateForVoice(managedVoiceId)
                                    managedVoicePitch = settings.pitchForVoice(managedVoiceId)
                                }) { Text(model.name, style = MaterialTheme.typography.titleMedium) }
                                Text(model.languageName)
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                piperStore.delete(model)
                                settings.clearVoiceSelection("piper", model.id)
                                piperMessage = "The downloaded voice was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                if (kokoroStore.isInstalled()) {
                    val active = settings.provider == "kokoro" && KokoroVoices.all.any { settings.isVoiceSelected("kokoro", it.id) }
                    Text("Kokoro downloaded voices", style = MaterialTheme.typography.titleMedium)
                    Text("These voices share one model pack. Deleting any one removes the entire Kokoro pack.")
                    KokoroVoices.all.forEach { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    TextButton(onClick = {
                                        managedVoiceId = "kokoro:${item.id}"
                                        managedVoiceTitle = item.label
                                        managedVoiceLanguage = item.locale
                                        managedVoiceRate = settings.rateForVoice(managedVoiceId)
                                        managedVoicePitch = settings.pitchForVoice(managedVoiceId)
                                    }) { Text(item.label, style = MaterialTheme.typography.bodyLarge) }
                                    Text(java.util.Locale.forLanguageTag(item.locale).getDisplayName())
                                    if (active && settings.voiceForLanguage("kokoro", item.locale) == item.id) Text("Currently in use")
                                }
                                TextButton(enabled = !active, onClick = {
                                    kokoroStore.delete()
                                    settings.clearVoiceSelections("kokoro")
                                    kokoroMessage = "The Kokoro voice pack was deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                    if (active) Text("Please change the TTS engine first. This voice pack is shared by all Kokoro voices.")
                }
                if (supertonicStore.isInstalled()) {
                    val active = settings.provider == "supertonic" && (0..9).any { settings.isVoiceSelected("supertonic", it.toString()) }
                    Text("Supertonic downloaded voices", style = MaterialTheme.typography.titleMedium)
                    Text("These ten speakers share one model pack. Deleting any speaker removes the entire Supertonic pack.")
                    (0..9).forEach { sid ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    TextButton(onClick = {
                                        managedVoiceId = "supertonic:${sid}"
                                        managedVoiceTitle = "Speaker ${sid + 1}"
                                        managedVoiceLanguage = supertonicLanguage
                                        managedVoiceRate = settings.rateForVoice(managedVoiceId)
                                        managedVoicePitch = settings.pitchForVoice(managedVoiceId)
                                    }) { Text("Speaker ${sid + 1}", style = MaterialTheme.typography.bodyLarge) }
                                    Text("Supertonic 3 · 31 languages")
                                    if (active && settings.voiceForLanguage("supertonic", supertonicLanguage) == sid.toString()) Text("Currently in use")
                                }
                                TextButton(enabled = !active, onClick = {
                                    supertonicStore.delete()
                                    settings.clearVoiceSelections("supertonic")
                                    supertonicMessage = "The Supertonic voice pack was deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                    if (active) Text("Please change the TTS engine first. This voice pack is shared by all Supertonic speakers.")
                }
                if (kittenStore.isInstalled()) {
                    val active = settings.provider == "kitten"
                    Text("Kitten Nano downloaded voices", style = MaterialTheme.typography.titleMedium)
                    Text("Eight English speakers share one offline model. Deleting a speaker removes the shared model pack.")
                    val kittenSpeakerNames = listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")
                    (0..7).forEach { sid ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    TextButton(onClick = {
                                        managedVoiceId = "kitten:$sid"
                                        managedVoiceTitle = kittenSpeakerNames[sid]
                                        managedVoiceLanguage = "en-US"
                                        managedVoiceRate = settings.rateForVoice(managedVoiceId)
                                        managedVoicePitch = settings.pitchForVoice(managedVoiceId)
                                    }) { Text(kittenSpeakerNames[sid]) }
                                    if (active && settings.kittenVoiceSid == sid) Text("Currently in use")
                                }
                                TextButton(enabled = !active, onClick = {
                                    kittenStore.delete()
                                    settings.clearVoiceSelections("kitten")
                                    kittenMessage = "The Kitten voice pack was deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                    if (active) Text("Choose another speech engine before deleting this shared voice pack.")
                }
                if (pocketStore.isInstalled()) {
                    val active = settings.provider == "pocket"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                TextButton(onClick = {
                                    managedVoiceId = "pocket:custom"
                                    managedVoiceTitle = "Pocket TTS personal voice model"
                                    managedVoiceLanguage = "en-US"
                                    managedVoiceRate = settings.rateForVoice(managedVoiceId)
                                    managedVoicePitch = settings.pitchForVoice(managedVoiceId)
                                }) { Text("Pocket TTS personal voice model", style = MaterialTheme.typography.titleMedium) }
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                pocketStore.delete()
                                settings.clearVoiceSelections("pocket")
                                pocketMessage = "The personal voice model was deleted. Your recording is still saved."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                    }
                    if (settingsPage == "about") {
                Text("App Information", style = MaterialTheme.typography.titleLarge)
                Text("Nexus TTS")
                Text("Version 1.0")
                listOf("About Us", "Privacy Policy", "Terms and Conditions").forEach { page ->
                    OutlinedButton(onClick = { infoPage = page }, modifier = Modifier.fillMaxWidth()) { Text(page) }
                }
                Text("Developed by Kuldeep Kumar Yadav")
                Text("Operated by Kuldeep Digital Services")
                    }
                }
                }
            } else if (generateVoiceTab) {
                Text("Generate your own voice", style = MaterialTheme.typography.headlineSmall)
                Text("Create a personal offline voice using a recording that belongs to you or that you have permission to use.")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Name your voice", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = voiceProfileName, onValueChange = { voiceProfileName = it.take(40) },
                            label = { Text("Voice name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Text("Add a recording", style = MaterialTheme.typography.titleMedium)
                        Text("Choose a clear mono WAV recording, 3 to 30 seconds long. Record in a quiet room with one speaker.")
                        OutlinedButton(onClick = { voiceSamplePicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (voiceSampleReady) "Choose another recording" else "Choose voice recording")
                        }
                        Text(if (voiceSampleReady) "Recording saved privately on this phone." else "No recording selected yet.")
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(checked = voiceSampleConsent, onCheckedChange = { voiceSampleConsent = it })
                            Text("This is my voice or I have permission to use it.")
                        }
                    }
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Generate your voice", style = MaterialTheme.typography.titleMedium)
                        Text(if (pocketStore.isInstalled()) "The offline voice model is ready." else "The first generation downloads the required offline model. No separate model download button is needed.")
                        if (pocketBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                pocketBusy = true
                                pocketMessage = if (pocketStore.isInstalled()) "Preparing your personal voice..." else "Downloading and preparing the offline voice model..."
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { if (pocketStore.isInstalled()) pocketStore.modelDir else pocketStore.download() }
                                    }
                                    result.onSuccess {
                                        settings.pocketVoiceName = voiceProfileName.trim().ifBlank { "My Voice" }
                                        settings.setVoiceForLanguage("pocket", "en", settings.pocketVoiceName)
                                        settings.provider = "pocket"
                                        provider = "pocket"
                                        pocketMessage = "Your personal voice is ready. Select it on the Voice screen to use it."
                                    }.onFailure { error ->
                                        pocketMessage = error.message?.take(180)
                                            ?: "Your voice could not be prepared. Check your internet connection and available phone storage, then try again."
                                    }
                                    pocketBusy = false
                                }
                            },
                            enabled = voiceSampleReady && voiceSampleConsent && voiceProfileName.isNotBlank() && !pocketBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Generate your voice") }
                        Text(pocketMessage)
                    }
                }
                if (voiceSampleReady) {
                    OutlinedButton(onClick = {
                        voiceSamples.deleteSample()
                        voiceSampleReady = false
                        voiceSampleConsent = false
                        pocketMessage = "The saved recording was deleted from this phone."
                        if (settings.provider == "pocket") { settings.provider = "system"; provider = "system" }
                    }, enabled = !pocketBusy, modifier = Modifier.fillMaxWidth()) { Text("Delete saved recording") }
                }
                Text("Pocket TTS currently creates personal voices in English. The model is stored on this phone after generation.")
            } else if (downloadsTab) {
                Text("Voice Library", style = MaterialTheme.typography.headlineSmall)
                Text("Choose a voice, listen to its sample, and download the model only when you want to use it.")
                Text("Kitten Nano 0.2 · English · 8 voices", style = MaterialTheme.typography.titleMedium)
                Text("A compact offline English model with eight speaker choices. Download the model once, then choose any speaker.")
                val kittenSpeakerNames = listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")
                (0..7).forEach { sid ->
                    val selected = settings.voiceForLanguage("kitten", "en") == sid.toString()
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = {
                                if (kittenStore.isInstalled()) playLocalVoiceSample("kitten:$sid", "en-US")
                                else {
                                    val speakerAnchors = listOf("speaker-0---expr-voice-2-m", "speaker-1---expr-voice-2-f", "speaker-2---expr-voice-3-m", "speaker-3---expr-voice-3-f", "speaker-4---expr-voice-4-m", "speaker-5---expr-voice-4-f", "speaker-6---expr-voice-5-m", "speaker-7---expr-voice-5-f")
                                    previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/English/kitten-nano-en-v0_2.html#${speakerAnchors[sid]}"
                                }
                            }, modifier = Modifier.weight(1f)) { Text(kittenSpeakerNames[sid]) }
                            if (selected && settings.provider == "kitten") Text("Currently in use")
                            if (!kittenStore.isInstalled()) {
                                TextButton(enabled = !kittenBusy, onClick = {
                                    kittenBusy = true
                                    kittenMessage = "Downloading the Kitten English voice model..."
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) { runCatching { kittenStore.download() } }
                                        result.onSuccess { kittenMessage = "Kitten is downloaded. Choose Use voice to activate a speaker." }
                                        result.onFailure { error -> kittenMessage = error.message?.take(180) ?: "The Kitten voice model could not be downloaded. Check your connection and storage, then try again." }
                                        kittenBusy = false
                                    }
                                }) { Text(if (kittenBusy) "Downloading" else "Download") }
                            } else if (!selected || settings.provider != "kitten") {
                                TextButton(onClick = {
                                    kittenVoiceSid = sid
                                    settings.kittenVoiceSid = sid
                                    settings.setVoiceForLanguage("kitten", "en", sid.toString())
                                    provider = "kitten"; settings.provider = "kitten"
                                }) { Text("Use voice") }
                            }
                        }
                    }
                }
                if (kittenBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(kittenMessage)
                Divider()
                Text("Supertonic 3 · 10 speakers", style = MaterialTheme.typography.titleMedium)
                Text("Tap a voice name to hear its sample. Download saves the voice. After it is downloaded, Use voice makes it active for that language.")

                Text("Supertonic 3 · 10 speakers", style = MaterialTheme.typography.titleMedium)
                Text("One shared model supports 31 languages. Download it once, then choose any speaker.")
                var supertonicBrowseLanguageExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { supertonicBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(java.util.Locale.forLanguageTag(supertonicLanguage).getDisplayName())
                    }
                    DropdownMenu(expanded = supertonicBrowseLanguageExpanded, onDismissRequest = { supertonicBrowseLanguageExpanded = false }) {
                        supertonicLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code.replace('_', '-')).getDisplayName()) }, onClick = {
                                supertonicLanguage = code
                                settings.supertonicLanguage = code
                                supertonicVoiceSid = settings.voiceForLanguage("supertonic", code).toIntOrNull() ?: supertonicVoiceSid
                                supertonicBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                (0..9).forEach { sid ->
                    val selected = settings.voiceForLanguage("supertonic", supertonicLanguage) == sid.toString()
                    val active = selected && settings.provider == "supertonic"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = {
                                if (supertonicStore.isInstalled()) playLocalVoiceSample("supertonic:$sid", supertonicLanguage)
                                else previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/English/supertonic-3-en.html#speaker-$sid"
                            }, modifier = Modifier.weight(1f)) { Text("Speaker ${sid + 1}") }
                            if (active) Text("Currently in use")
                            if (!supertonicStore.isInstalled()) {
                                TextButton(enabled = !supertonicBusy, onClick = {
                                    supertonicBusy = true
                                    supertonicMessage = "Downloading the Supertonic voice pack..."
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) { runCatching { supertonicStore.download() } }
                                        supertonicMessage = if (result.isSuccess) "Supertonic is downloaded. Choose Use voice for your speaker." else result.exceptionOrNull()?.message?.take(180) ?: "The voice pack could not be downloaded. Check storage and connection."
                                        supertonicBusy = false
                                    }
                                }) { Text(if (supertonicBusy) "Downloading" else "Download") }
                            } else if (!active) {
                                TextButton(onClick = {
                                    settings.setVoiceForLanguage("supertonic", supertonicLanguage, sid.toString())
                                    settings.supertonicLanguage = supertonicLanguage
                                    settings.supertonicVoiceSid = sid
                                    supertonicVoiceSid = sid
                                    provider = "supertonic"; settings.provider = "supertonic"
                                }) { Text("Use voice") }
                            }
                        }
                    }
                }
                if (supertonicBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(supertonicMessage)

                Text("Kokoro · 54 voices", style = MaterialTheme.typography.titleMedium)
                var kokoroBrowseLanguageExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { kokoroBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(java.util.Locale.forLanguageTag(kokoroLanguage).getDisplayName())
                    }
                    DropdownMenu(expanded = kokoroBrowseLanguageExpanded, onDismissRequest = { kokoroBrowseLanguageExpanded = false }) {
                        kokoroLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code.replace('_', '-')).getDisplayName()) }, onClick = {
                                kokoroLanguage = code
                                val saved = settings.voiceForLanguage("kokoro", code)
                                kokoroVoiceId = saved.ifBlank {
                                    settings.kokoroVoiceId.takeIf { id -> KokoroVoices.all.any { it.id == id && it.locale == code } }.orEmpty()
                                }
                                kokoroBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                kokoroLanguageVoices.forEach { item ->
                    val selected = settings.voiceForLanguage("kokoro", item.locale) == item.id
                    val active = selected && settings.provider == "kokoro"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = {
                                if (kokoroStore.isInstalled()) playLocalVoiceSample("kokoro:${item.id}", item.locale)
                                else {
                                    val sid = KokoroVoices.all.indexOfFirst { it.id == item.id }
                                    previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/Chinese-English/kokoro-multi-lang-v1_0.html#speaker-$sid"
                                }
                            }, modifier = Modifier.weight(1f)) { Text(item.label) }
                            if (active) Text("Currently in use")
                            if (!kokoroStore.isInstalled()) {
                                TextButton(enabled = !kokoroBusy, onClick = {
                                    kokoroBusy = true
                                    kokoroMessage = "Downloading the Kokoro voice pack..."
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) { runCatching { kokoroStore.download() } }
                                        kokoroMessage = if (result.isSuccess) "Kokoro is downloaded. Choose Use voice for this voice." else result.exceptionOrNull()?.message?.take(180) ?: "Kokoro could not be downloaded. Check storage and connection."
                                        kokoroBusy = false
                                    }
                                }) { Text(if (kokoroBusy) "Downloading" else "Download") }
                            } else if (!active) {
                                TextButton(onClick = {
                                    settings.setVoiceForLanguage("kokoro", item.locale, item.id)
                                    kokoroVoiceId = item.id
                                    settings.kokoroVoiceId = item.id
                                    provider = "kokoro"; settings.provider = "kokoro"
                                }) { Text("Use voice") }
                            }
                        }
                    }
                }
                if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(kokoroMessage)

                Text("Piper · Individual voice downloads", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(enabled = !piperBusy, onClick = {
                    piperMessage = "Refreshing the voice list..."
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { runCatching { piperCatalog.load(refresh = true) } }
                        result.onSuccess { voices ->
                            piperVoices = voices
                            if (voices.none { it.locale == piperLanguage }) piperLanguage = voices.firstOrNull()?.locale.orEmpty()
                            piperMessage = "The voice list has been refreshed."
                        }
                        result.onFailure { error -> piperMessage = error.message?.take(180) ?: "The voice list could not be refreshed. Try again later." }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Refresh available voices") }
                var piperBrowseLanguageExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { piperBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (piperLanguage.isBlank()) "Choose language" else java.util.Locale.forLanguageTag(piperLanguage.replace('_', '-')).getDisplayName())
                    }
                    DropdownMenu(expanded = piperBrowseLanguageExpanded, onDismissRequest = { piperBrowseLanguageExpanded = false }) {
                        piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code
                                val saved = settings.voiceForLanguage("piper", code)
                                piperVoiceId = saved.ifBlank {
                                    settings.piperVoiceId.takeIf { id -> piperVoices.any { it.id == id && it.locale == code && piperStore.isInstalled(it) } }.orEmpty()
                                }
                                piperBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                piperVoices.filter { it.locale == piperLanguage }.forEach { model ->
                    val installed = piperStore.isInstalled(model)
                    val selected = settings.voiceForLanguage("piper", model.locale) == model.id
                    val active = selected && settings.provider == "piper"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = {
                                if (installed) playLocalVoiceSample("piper:${model.id}", model.locale)
                                else {
                                    val folder = java.util.Locale.forLanguageTag(model.locale.replace('_', '-')).getDisplayLanguage(java.util.Locale.ENGLISH)
                                    previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/$folder/vits-piper-${model.id}.html"
                                }
                            }, modifier = Modifier.weight(1f)) { Text(model.name) }
                            if (active) Text("Currently in use")
                            if (!installed) {
                                TextButton(enabled = !piperBusy, onClick = {
                                    piperBusy = true
                                    piperMessage = "Downloading ${model.name}..."
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) { runCatching { piperStore.download(model) } }
                                        piperMessage = if (result.isSuccess) "${model.name} is downloaded. Choose Use voice to activate it." else result.exceptionOrNull()?.message?.take(180) ?: "This voice could not be downloaded. Check storage and connection."
                                        piperBusy = false
                                    }
                                }) { Text(if (piperBusy) "Downloading" else "Download") }
                            } else if (!active) {
                                TextButton(onClick = {
                                    settings.setVoiceForLanguage("piper", model.locale, model.id)
                                    piperVoiceId = model.id
                                    settings.piperVoiceId = model.id
                                    provider = "piper"; settings.provider = "piper"
                                }) { Text("Use voice") }
                            }
                        }
                        Text("${model.languageName} · ${model.quality} quality · ${model.sizeLabel}", modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp))
                    }
                }
                if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(piperMessage)
            } else {
            Text("Nexus TTS", style = MaterialTheme.typography.headlineMedium)
            Text("Choose your speech engine, language and voice.")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            Text("Voice Setup", style = MaterialTheme.typography.titleLarge)
            Text("Select a voice engine, language and speaker.")
            Text("Select Engine", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { ttsMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "piper" -> "Piper — Offline"
                        "kokoro" -> "Kokoro — Offline"
                        "pocket" -> "Pocket TTS — Personal voice"
                        "supertonic" -> "Supertonic 3 — Multilingual offline"
                        "kitten" -> "Kitten Nano 0.2 — English offline"
                        "system" -> installedEngines.firstOrNull { it.first == engine }?.second ?: "Installed phone engine"
                        else -> "Installed phone engine"
                    })
                }
                DropdownMenu(expanded = ttsMenuExpanded, onDismissRequest = { ttsMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Piper — Offline") }, onClick = {
                        provider = "piper"; settings.provider = "piper"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Kokoro — Offline (54 voices)") }, onClick = {
                        provider = "kokoro"; settings.provider = "kokoro"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Supertonic 3 — Multilingual offline (31 languages)") }, onClick = {
                        provider = "supertonic"; settings.provider = "supertonic"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Kitten Nano 0.2 — English offline (8 voices)") }, onClick = {
                        provider = "kitten"; settings.provider = "kitten"; ttsMenuExpanded = false
                        if (!kittenStore.isInstalled()) { downloadsTab = true; settingsTab = false; generateVoiceTab = false }
                    })
                    DropdownMenuItem(text = { Text("Pocket TTS — Personal voice") }, onClick = {
                        ttsMenuExpanded = false
                        if (voiceSamples.hasSample() && pocketStore.isInstalled()) {
                            provider = "pocket"; settings.provider = "pocket"
                        } else {
                            settingsTab = false
                            generateVoiceTab = true
                            pocketMessage = if (voiceSamples.hasSample()) {
                                "Your recording is ready. Press Generate your voice to download and prepare the model."
                            } else {
                                "First add a permitted voice recording. Then press Generate your voice to prepare it."
                            }
                        }
                    })
                    installedEngines.forEach { (packageName, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            engine = packageName
                            settings.systemEngine = packageName
                            settings.systemVoiceName = ""
                            provider = "system"
                            settings.provider = "system"
                            ttsMenuExpanded = false
                        })
                    }
                }
            }

            Text("Select Language", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = provider != "piper" || piperLanguages.isNotEmpty()) {
                    Text(when (provider) {
                        "pocket" -> "English (United States)"
                        "kitten" -> "English (United States)"
                        "supertonic" -> java.util.Locale.forLanguageTag(supertonicLanguage).getDisplayName()
                        "kokoro" -> kokoroLanguages.firstOrNull { it == kokoroLanguage }?.let {
                            java.util.Locale.forLanguageTag(it.replace('_', '-')).getDisplayName()
                        } ?: "Choose Kokoro language"
                        "piper" -> piperLanguages.firstOrNull { it == piperLanguage }
                            ?.let { java.util.Locale.forLanguageTag(it).getDisplayName() } ?: "Loading available languages"
                        else -> java.util.Locale.forLanguageTag(systemLanguage).getDisplayName()
                    })
                }
                DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                    when (provider) {
                        "pocket", "kitten" -> DropdownMenuItem(text = { Text("English (United States)") }, onClick = { languageMenuExpanded = false })
                        "supertonic" -> supertonicLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                supertonicLanguage = code
                                settings.supertonicLanguage = code
                                supertonicVoiceSid = settings.voiceForLanguage("supertonic", code).toIntOrNull() ?: supertonicVoiceSid
                                settings.supertonicVoiceSid = supertonicVoiceSid
                                languageMenuExpanded = false
                            })
                        }
                        "kokoro" -> kokoroLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                kokoroLanguage = code
                                val saved = settings.voiceForLanguage("kokoro", code)
                                kokoroVoiceId = saved.ifBlank {
                                    settings.kokoroVoiceId.takeIf { id ->
                                        KokoroVoices.all.any { it.id == id && it.locale == code }
                                    }.orEmpty()
                                }
                                languageMenuExpanded = false
                            })
                        }
                        "piper" -> piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code
                                val saved = settings.voiceForLanguage("piper", code)
                                val choices = piperVoices.filter { it.locale == code && piperStore.isInstalled(it) }
                                piperVoiceId = saved.takeIf { id -> choices.any { it.id == id } }
                                    ?: settings.piperVoiceId.takeIf { id -> choices.any { it.id == id } }.orEmpty()
                                languageMenuExpanded = false
                            })
                        }
                        else -> systemLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                systemLanguage = code
                                settings.systemLanguage = code
                                settings.systemVoiceName = settings.voiceForLanguage("system", code).ifBlank {
                                    systemVoices.firstOrNull { it.locale.toLanguageTag() == code }?.name.orEmpty()
                                }
                                languageMenuExpanded = false
                            })
                        }
                    }
                }
            }

            Text("Select Voice", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = {
                    when (provider) {
                        "piper", "kokoro", "supertonic" -> {
                            downloadsTab = true
                            settingsTab = false
                            generateVoiceTab = false
                        }
                        "kitten" -> { downloadsTab = true; settingsTab = false; generateVoiceTab = false }
                        "pocket" -> {
                            if (pocketStore.isInstalled() && voiceSamples.hasSample()) voiceMenuExpanded = true
                            else {
                                downloadsTab = false
                                settingsTab = false
                                generateVoiceTab = true
                            }
                        }
                        else -> voiceMenuExpanded = true
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "pocket" -> if (pocketStore.isInstalled()) settings.pocketVoiceName.ifBlank { "My Voice" } else "Generate your personal voice first"
                        "kitten" -> listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")[kittenVoiceSid]
                        "supertonic" -> settings.voiceForLanguage("supertonic", supertonicLanguage).toIntOrNull()?.let { "Speaker ${it + 1}" } ?: "Choose a speaker in Voice Library"
                        "kokoro" -> KokoroVoices.all.firstOrNull { it.id == settings.voiceForLanguage("kokoro", kokoroLanguage) }?.label ?: "Choose a voice for this language"
                        "piper" -> languageVoices.firstOrNull { it.id == settings.voiceForLanguage("piper", piperLanguage) }?.let {
                            "${it.name} — ${it.quality}, ${it.sizeLabel}"
                        } ?: "Choose a voice in Voice Library"
                        else -> selectedSystemVoices.firstOrNull { it.name == settings.systemVoiceName }?.name
                            ?: selectedSystemVoices.firstOrNull()?.name ?: "Choose installed voice"
                    })
                }
                DropdownMenu(expanded = voiceMenuExpanded, onDismissRequest = { voiceMenuExpanded = false }) {
                    when (provider) {
                        "kitten" -> (0..7).forEach { sid ->
                            val speakerNames = listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")
                            DropdownMenuItem(text = { Text(speakerNames[sid]) }, onClick = {
                                kittenVoiceSid = sid
                                settings.kittenVoiceSid = sid
                                settings.setVoiceForLanguage("kitten", "en", sid.toString())
                                provider = "kitten"; settings.provider = "kitten"
                                voiceMenuExpanded = false
                            }, trailingIcon = { TextButton(onClick = { playLocalVoiceSample("kitten:$sid", "en-US") }) { Text("Play") } })
                        }
                        "pocket" -> DropdownMenuItem(
                            text = { Text(settings.pocketVoiceName.ifBlank { "My Voice" }) },
                            onClick = { voiceMenuExpanded = false },
                            trailingIcon = { TextButton(onClick = { playLocalVoiceSample("pocket:custom", "en-US") }) { Text("Test") } }
                        )
                        "supertonic" -> (0..9).forEach { sid ->
                            DropdownMenuItem(
                                text = { Text("Speaker ${sid + 1}") },
                                onClick = {
                                    supertonicVoiceSid = sid
                                    settings.supertonicVoiceSid = sid
                                    settings.setVoiceForLanguage("supertonic", supertonicLanguage, sid.toString())
                                    voiceMenuExpanded = false
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (supertonicStore.isInstalled()) {
                                            playLocalVoiceSample("supertonic:$sid", supertonicLanguage)
                                        } else {
                                            previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/English/supertonic-3-en.html#speaker-$sid"
                                        }
                                    }) { Text("Test") }
                                }
                            )
                        }
                        "kokoro" -> kokoroLanguageVoices.forEach { item ->
                            val sid = KokoroVoices.all.indexOfFirst { it.id == item.id }
                            DropdownMenuItem(
                                text = { Text(item.label) },
                                onClick = {
                                    voiceMenuExpanded = false
                                    kokoroVoiceId = item.id
                                    settings.kokoroVoiceId = item.id
                                    settings.setVoiceForLanguage("kokoro", item.locale, item.id)
                                    provider = "kokoro"; settings.provider = "kokoro"
                                    kokoroMessage = "This voice is selected for this language."
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (kokoroStore.isInstalled()) {
                                            playLocalVoiceSample("kokoro:${item.id}", item.locale)
                                        } else {
                                            previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/Chinese-English/kokoro-multi-lang-v1_0.html#speaker-$sid"
                                        }
                                    }) { Text("Test") }
                                }
                            )
                        }
                        "piper" -> languageVoices.forEach { item ->
                            val folder = java.util.Locale.forLanguageTag(item.locale).getDisplayLanguage(java.util.Locale.ENGLISH)
                            DropdownMenuItem(
                                text = { Text("${item.name}, ${item.quality} quality, ${item.sizeLabel}") },
                                onClick = {
                                    voiceMenuExpanded = false
                                    piperVoiceId = item.id
                                    settings.piperVoiceId = item.id
                                    settings.setVoiceForLanguage("piper", item.locale, item.id)
                                    provider = "piper"; settings.provider = "piper"
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (piperStore.isInstalled(item)) {
                                            playLocalVoiceSample("piper:${item.id}", item.locale)
                                        } else {
                                            previewSampleUrl = "https://k2-fsa.github.io/sherpa/onnx/tts/all/$folder/vits-piper-${item.id}.html"
                                        }
                                    }) { Text("Test") }
                                }
                            )
                        }
                        else -> selectedSystemVoices.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.name) },
                                onClick = {
                                    settings.systemVoiceName = item.name
                                    settings.setVoiceForLanguage("system", systemLanguage, item.name)
                                    voiceMenuExpanded = false
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        settings.systemVoiceName = item.name
                                        playLocalVoiceSample("system:default", item.locale.toLanguageTag())
                                    }) { Text("Test") }
                                }
                            )
                        }
                    }
                }
            }
            Text("Currently in use: " + when (provider) {
                "piper" -> languageVoices.firstOrNull { it.id == settings.voiceForLanguage("piper", piperLanguage) }?.name ?: "No voice selected for this language"
                "kokoro" -> KokoroVoices.all.firstOrNull { it.id == settings.voiceForLanguage("kokoro", kokoroLanguage) }?.label ?: "No voice selected for this language"
                "supertonic" -> settings.voiceForLanguage("supertonic", supertonicLanguage).toIntOrNull()?.let { "Speaker ${it + 1}" } ?: "No voice selected for this language"
                "kitten" -> "Kitten speaker ${kittenVoiceSid + 1}"
                "pocket" -> settings.pocketVoiceName
                else -> settings.voiceForLanguage("system", systemLanguage).ifBlank { settings.systemVoiceName.ifBlank { "Phone default voice" } }
            })
            if (provider == "pocket") {
                Text("Your personal voice is generated on this phone. The recording is not sent to an online service.")
            }
            if (provider == "supertonic") {
                Text("Supertonic 3 supports 31 languages and 10 built-in speakers. Download a speaker pack from the Voice Library, then choose Use voice.")
                if (!supertonicStore.isInstalled()) {
                    OutlinedButton(onClick = { downloadsTab = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("View voice pack and previews")
                    }
                } else {
                    Text("Multilingual voice pack is ready for offline speech.")
                }
            }
            if (provider == "kokoro") {
                Text(kokoroMessage)
                if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (provider == "piper") {
                Text(piperMessage)
                if (piperBusy) CircularProgressIndicator()
            }
            if (provider == "system" && systemVoices.isEmpty()) {
                Text("Phone voices are still loading, or the selected phone speech engine has no available voices.")
                if (installedEngines.isNotEmpty()) {
                    Text("Choose an installed phone speech engine here:")
                    installedEngines.forEach { (enginePackage, engineLabel) ->
                        OutlinedButton(
                            onClick = {
                                engine = enginePackage
                                settings.systemEngine = enginePackage
                                settings.systemVoiceName = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(engineLabel) }
                    }
                } else {
                    Text("No additional phone speech engine was found on this device.")
                }
            }

            Text("Language reading mode", style = MaterialTheme.typography.titleMedium)
            var languageModeExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { languageModeExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (languageMode == "auto") "Auto — Hindi and English voices" else "Optimize — one selected voice")
                }
                DropdownMenu(expanded = languageModeExpanded, onDismissRequest = { languageModeExpanded = false }) {
                    DropdownMenuItem(text = { Text("Optimize — one selected voice") }, onClick = { languageMode = "optimize"; settings.languageMode = "optimize"; languageModeExpanded = false })
                    DropdownMenuItem(text = { Text("Auto — Hindi and English voices") }, onClick = { languageMode = "auto"; settings.languageMode = "auto"; languageModeExpanded = false })
                }
            }
            Text(if (languageMode == "auto") "Hindi sections use a Hindi voice and English sections use an English voice. The app switches automatically." else "The complete text is read with one selected language and voice, without switching between Hindi and English.")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phone TTS check", style = MaterialTheme.typography.titleMedium)
                    Text("Phone engine: " + (installedEngines.firstOrNull { it.first == engine }?.second ?: "Not selected"))
                    Text("Available phone engines")
                    installedEngines.forEach { item -> Text(item.second) }
                    Text(systemVoices.size.toString() + " phone voices found for this engine.")
                    systemVoices.forEach { item -> Text(item.name + " — " + item.locale.getDisplayName()) }
                    OutlinedButton(onClick = {
                        phoneTestEngine?.stop()
                        phoneTestEngine?.shutdown()
                        phoneTtsStatus = "Checking the phone speech engine..."
                        phoneTestEngine = TextToSpeech(this@MainActivity, { status ->
                            if (status == TextToSpeech.SUCCESS) {
                                val locale = java.util.Locale.forLanguageTag(systemLanguage.ifBlank { java.util.Locale.getDefault().toLanguageTag() })
                                val voices = phoneTestEngine?.voices.orEmpty()
                                val chosen = voices.firstOrNull { it.locale.language.equals(locale.language, true) } ?: voices.firstOrNull()
                                if (chosen != null) phoneTestEngine?.voice = chosen
                                phoneTestEngine?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                    override fun onStart(id: String?) { phoneTtsStatus = "Phone speech is playing." }
                                    override fun onDone(id: String?) { phoneTtsStatus = "Phone TTS test completed." }
                                    override fun onError(id: String?) { phoneTtsStatus = "Phone TTS could not play the test." }
                                })
                                val result = phoneTestEngine?.speak("This is a direct test of your phone text to speech engine.", TextToSpeech.QUEUE_FLUSH, null, "nexus-phone-tts-check")
                                phoneTtsStatus = if (result == TextToSpeech.ERROR) "The phone engine could not start speech." else "The phone engine accepted the test."
                            } else phoneTtsStatus = "The selected phone speech engine could not start."
                        }, engine)
                    }, modifier = Modifier.fillMaxWidth()) { Text("Test phone TTS directly") }
                    Text(phoneTtsStatus)
                }
            }
            Text("Voice controls", style = MaterialTheme.typography.titleMedium)
            SliderSetting("Speech rate", rate, 0.5f..3f, enabled = customRateEnabled) {
                rate = it
                settings.setRateForVoice(activeVoiceKey, it)
            }
            SliderSetting("Voice pitch", pitch, 0.5f..2f) {
                pitch = it
                settings.customPitchEnabled = true
                settings.setPitchForVoice(activeVoiceKey, it)
            }
            if (!customRateEnabled) Text("Speech rate follows the speed requested by TalkBack.")
            Text("Speech rate and pitch are saved separately for the selected voice.")
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Try the selected voice", style = MaterialTheme.typography.titleLarge)
                    Text("यहाँ टेक्स्ट लिखकर चुनी हुई TTS आवाज़ जाँचें।")
                    OutlinedTextField(
                        value = speechText,
                        onValueChange = { speechText = it },
                        label = { Text("Text to speak") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 7
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val sample = speechText.trim()
                                if (sample.isBlank()) {
                                    speechStatus = "पहले बोलने के लिए टेक्स्ट लिखें।"
                                } else {
                                    testEngine?.stop()
                                    testEngine?.shutdown()
                                    speechPlaying = false
                                    testEngine = TextToSpeech(this@MainActivity, { status ->
                                        if (status == TextToSpeech.SUCCESS) {
                                            testEngine?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                                override fun onStart(id: String?) {
                                                    speechPlaying = true
                                                    speechStatus = "आवाज़ चल रही है।"
                                                }
                                                override fun onDone(id: String?) {
                                                    speechPlaying = false
                                                    speechStatus = "परीक्षण पूरा हुआ।"
                                                }
                                                override fun onError(id: String?) {
                                                    speechPlaying = false
                                                    speechStatus = "आवाज़ नहीं चल सकी। चुनी हुई आवाज़ और डाउनलोड स्थिति जाँचें।"
                                                }
                                            })
                                            val selectedLocale = when (provider) {
                                                "piper" -> piperLanguage
                                                "kokoro" -> kokoroLanguage
                                                "pocket" -> "en-US"
                                                "supertonic" -> supertonicLanguage
                                                "kitten" -> "en-US"
                                                else -> systemLanguage
                                            }
                                            testEngine?.setLanguage(java.util.Locale.forLanguageTag(selectedLocale))
                                            val selectedVoiceName = when (provider) {
                                                "piper" -> "piper:$piperVoiceId"
                                                "kokoro" -> "kokoro:$kokoroVoiceId"
                                                "pocket" -> "pocket:custom"
                                                "supertonic" -> "supertonic:$supertonicVoiceSid"
                                                "kitten" -> "kitten:$kittenVoiceSid"
                                                else -> "system:default"
                                            }
                                            val selectedLocaleObject = java.util.Locale.forLanguageTag(selectedLocale)
                                            testEngine?.voice = android.speech.tts.Voice(selectedVoiceName, selectedLocaleObject, android.speech.tts.Voice.QUALITY_HIGH, android.speech.tts.Voice.LATENCY_NORMAL, false, emptySet())
                                            val result = testEngine?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "nexus-screen-test")
                                            if (result == TextToSpeech.ERROR) {
                                                speechStatus = "आवाज़ शुरू नहीं हो सकी।"
                                            } else {
                                                speechStatus = "आवाज़ शुरू की जा रही है।"
                                            }
                                        } else {
                                            speechPlaying = false
                                            speechStatus = "फोन का TTS इंजन शुरू नहीं हो सका।"
                                        }
                                    }, packageName)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Test speech") }
                        OutlinedButton(
                            onClick = {
                                testEngine?.stop()
                                speechPlaying = false
                                speechStatus = "आवाज़ रोक दी गई।"
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Stop") }
                    }
                    Text(speechStatus, style = MaterialTheme.typography.bodyMedium)
                }
            }

            }
          }
          NavigationBar {
              NavigationBarItem(
                  selected = !settingsTab && !generateVoiceTab && !downloadsTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; downloadsTab = false },
                  icon = { Text("TTS") },
                  label = { Text("Home") }
              )
              NavigationBarItem(
                  selected = generateVoiceTab,
                  onClick = { settingsTab = false; generateVoiceTab = true; downloadsTab = false },
                  icon = { Text("VOICE") },
                  label = { Text("Create Voice") }
              )
              NavigationBarItem(
                  selected = downloadsTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; downloadsTab = true },
                  icon = { Text("DL") },
                  label = { Text("Voice Library") }
              )
              NavigationBarItem(
                  selected = settingsTab,
                  onClick = { settingsTab = true; settingsPage = "menu"; managedVoiceId = ""; generateVoiceTab = false; downloadsTab = false },
                  icon = { Text("SET") },
                  label = { Text("Settings") }
              )
          }
        }

        if (previewSampleUrl.isNotBlank()) {
            AlertDialog(
                onDismissRequest = { previewSampleUrl = "" },
                title = { Text("Voice sample") },
                text = {
                    AndroidView(
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView, url: String?) {
                                        view.evaluateJavascript(
                                            "(function(){var hash=decodeURIComponent(location.hash.slice(1));var target=hash?document.getElementById(hash):null;var node=target;var audio=null;for(var i=0;i<30&&node;i++,node=node.nextElementSibling){audio=node.tagName==='AUDIO'?node:node.querySelector&&node.querySelector('audio');if(audio)break;if(i>0&&/^H[1-6]$/.test(node.tagName))break;}audio=audio||document.querySelector('audio');if(audio){audio.play();}})();",
                                            null
                                        )
                                    }
                                }
                                loadUrl(previewSampleUrl)
                            }
                        },
                        update = { view -> if (view.url != previewSampleUrl) view.loadUrl(previewSampleUrl) },
                        modifier = Modifier.fillMaxWidth().height(420.dp)
                    )
                },
                confirmButton = { TextButton(onClick = { previewSampleUrl = "" }) { Text("Close") } }
            )
        }
        DisposableEffect(Unit) {
            onDispose {
                testEngine?.stop()
                testEngine?.shutdown()
            }
        }
    }

    @Composable
    private fun SliderSetting(
        label: String,
        value: Float,
        range: ClosedFloatingPointRange<Float>,
        enabled: Boolean = true,
        onChange: (Float) -> Unit
    ) {
        Column {
            Text(label + ": " + "%.2f".format(value))
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = label }
            )
        }
    }
}
