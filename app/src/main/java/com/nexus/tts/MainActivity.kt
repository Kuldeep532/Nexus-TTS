package com.nexus.tts

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
        if (settings.provider !in setOf("system", "piper", "kokoro", "kitten", "supertonic", "pocket")) settings.provider = "system"
        val installedEngines = packageManager
            .queryIntentServices(Intent("android.intent.action.TTS_SERVICE"), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF6750A4),
                    onPrimary = Color.White,
                    background = Color(0xFFFCF8FF),
                    surface = Color(0xFFFCF8FF),
                    surfaceVariant = Color(0xFFE9E1EC),
                    onSurface = Color(0xFF1D1B20)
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
        var provider by remember { mutableStateOf(settings.provider.takeIf { it in setOf("system", "piper", "kokoro", "kitten", "supertonic", "pocket") } ?: "system") }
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
        var myVoicesTab by remember { mutableStateOf(false) }
        var supertonicVoiceSid by remember { mutableIntStateOf(settings.supertonicVoiceSid) }
        var kittenVoiceSid by remember { mutableIntStateOf(settings.kittenVoiceSid) }
        var kittenBusy by remember { mutableStateOf(false) }
        var kittenMessage by remember { mutableStateOf(if (kittenStore.isInstalled()) "Kitten English voices are ready." else "Download the Kitten voice pack to use these English voices.") }
        var supertonicLanguage by remember { mutableStateOf(settings.supertonicLanguage) }
        var supertonicBusy by remember { mutableStateOf(false) }
        var supertonicMessage by remember { mutableStateOf(if (supertonicStore.isInstalled()) "Multilingual voices are ready on this phone." else "Choose a language and voice, then download it here.") }
        var voiceSampleReady by remember { mutableStateOf(voiceSamples.hasSample()) }
        var voiceSampleConsent by remember { mutableStateOf(false) }
        var pocketBusy by remember { mutableStateOf(false) }
        var pocketMessage by remember { mutableStateOf(
            if (voiceSamples.hasSample() && pocketStore.isInstalled()) "Your voice sample and offline model are ready."
            else if (voiceSamples.hasSample()) "Your voice sample is saved on this phone."
            else "Choose a clean WAV recording to begin."
        ) }
        var infoPage by remember { mutableStateOf("") }
        var rate by remember { mutableFloatStateOf(settings.rate) }
        var pitch by remember { mutableFloatStateOf(settings.pitch) }
        var languageMode by remember { mutableStateOf(settings.languageMode) }
        var languageDetectionEnabled by remember { mutableStateOf(settings.languageDetectionEnabled) }
        var preferredLanguage by remember { mutableStateOf(settings.preferredLanguage) }
        var numberProcessingEnabled by remember { mutableStateOf(settings.numberProcessingEnabled) }
        var shortNumberMode by remember { mutableStateOf(settings.shortNumberMode) }
        var longNumberMode by remember { mutableStateOf(settings.longNumberMode) }
        var pauseBetweenDigits by remember { mutableStateOf(settings.pauseBetweenDigits) }
        var phoneNumbersDigitByDigit by remember { mutableStateOf(settings.phoneNumbersDigitByDigit) }
        var otherLanguageBehavior by remember { mutableStateOf(settings.otherLanguageBehavior) }
        var samplingRate by remember { mutableIntStateOf(settings.samplingRate) }
        var customPitchEnabled by remember { mutableStateOf(settings.customPitchEnabled) }
        var volume by remember { mutableFloatStateOf(settings.volume) }
        var blockEmojis by remember { mutableStateOf(settings.blockEmojis) }
        var blockSymbols by remember { mutableStateOf(settings.blockSymbols) }
        var symbolMode by remember { mutableStateOf(settings.symbolMode) }
        var numberMode by remember { mutableStateOf(settings.numberMode) }
        var speechRateMode by remember { mutableStateOf(settings.speechRateMode) }
        var performanceMode by remember { mutableStateOf(settings.performanceMode) }
        var customRateEnabled by remember { mutableStateOf(settings.customRateEnabled) }
        var testEngine by remember { mutableStateOf<TextToSpeech?>(null) }
        var speechStatus by remember { mutableStateOf("") }
        var speechPlaying by remember { mutableStateOf(false) }
        var piperVoices by remember { mutableStateOf(emptyList<SherpaPiperVoice>()) }
        var piperLanguage by remember { mutableStateOf("") }
        var piperVoiceId by remember { mutableStateOf(settings.piperVoiceId) }
        var kokoroVoiceId by remember {
            mutableStateOf(settings.kokoroVoiceId.takeIf { id -> KokoroVoices.all.any { it.id == id } } ?: "af_heart")
        }
        var kokoroLanguage by remember {
            mutableStateOf(KokoroVoices.all.firstOrNull { it.id == kokoroVoiceId }?.locale ?: "en-US")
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
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { piperCatalog.load() } }
                result.onSuccess { catalog ->
                    piperVoices = catalog
                    val savedVoice = catalog.firstOrNull { it.id == settings.piperVoiceId }
                    piperLanguage = savedVoice?.locale
                        ?: catalog.firstOrNull { it.locale.substringBefore("-").equals(java.util.Locale.getDefault().language, true) }?.locale
                        ?: catalog.firstOrNull()?.locale.orEmpty()
                    piperVoiceId = settings.piperVoiceId
                    piperMessage = if (catalog.isEmpty()) "No compatible Piper voices are currently listed." else "Piper offline voices are available. Each download is checked against its official voice license."
                }.onFailure {
                    piperMessage = "Piper voice list could not be loaded. Check your internet connection and try again."
                }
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
        val kokoroLanguageVoices = KokoroVoices.all
        val systemLanguages = (systemVoices.map { it.locale.toLanguageTag() } + systemLanguage + java.util.Locale.getDefault().toLanguageTag()).distinct().sorted()
        val selectedSystemVoices = systemVoices.filter {
            it.locale.toLanguageTag().equals(systemLanguage, true) ||
                it.locale.language.equals(java.util.Locale.forLanguageTag(systemLanguage).language, true)
        }
        val languageVoices = piperVoices.filter { it.locale == piperLanguage }
        val sampleTextForLanguage: (String) -> String = { language ->
            when (language.substringBefore('-').lowercase()) {
                "hi" -> "नमस्ते। यह चुनी हुई आवाज़ का नमूना है।"
                "es" -> "Hola. Esta es una muestra de la voz seleccionada."
                "fr" -> "Bonjour. Voici un exemple de la voix sélectionnée."
                "it" -> "Ciao. Questo è un esempio della voce selezionata."
                "pt" -> "Olá. Esta é uma amostra da voz selecionada."
                "zh" -> "你好。这是所选语音的试听。"
                "ja" -> "こんにちは。選択した音声のサンプルです。"
                else -> "Hello. This is a sample of the selected voice."
            }
        }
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
                if (voiceName.startsWith("piper:")) piperMessage = "Download this Piper voice to hear its sample."
                else if (voiceName.startsWith("kokoro:")) kokoroMessage = "Download Kokoro to hear this voice."
                else if (voiceName.startsWith("kitten:")) kittenMessage = "Download Kitten to hear this voice."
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
                                runCatching { testEngine?.stop(); testEngine?.shutdown() }
                                testEngine = null
                            }
                            override fun onStart(id: String?) {}
                            override fun onDone(id: String?) { restoreSelection() }
                            override fun onError(id: String?) { restoreSelection() }
                        })
                        val matchingVoice = testEngine?.voices?.firstOrNull { it.name == voiceName }
                        if (matchingVoice != null) testEngine?.voice = matchingVoice else testEngine?.setLanguage(locale)
                        val sampleText = sampleTextForLanguage(locale.toLanguageTag())
                        testEngine?.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "nexus-voice-preview")
                    }
                }, packageName)
            }
        }
        val storageVoiceKey: (String) -> String = { id ->
            when {
                id.startsWith("piper:") -> id.removePrefix("piper:")
                id.startsWith("kokoro:") -> id.removePrefix("kokoro:")
                id.startsWith("pocket:") -> settings.pocketVoiceName
                else -> id
            }
        }
        val canPreviewVoice = when (provider) {
            "piper" -> piperVoices.firstOrNull { it.id == piperVoiceId && it.locale == piperLanguage }?.let { piperStore.isInstalled(it) } == true
            "kokoro" -> kokoroStore.isInstalled()
            "supertonic" -> supertonicStore.isInstalled()
            "kitten" -> kittenStore.isInstalled()
            "pocket" -> pocketStore.isInstalled() && voiceSamples.hasSample()
            else -> true
        }
        val activeVoiceKey = when (provider) {
            "piper" -> piperVoiceId
            "kokoro" -> kokoroVoiceId
            "pocket" -> settings.pocketVoiceName
            "supertonic" -> "supertonic:$supertonicVoiceSid"
            "kitten" -> "kitten:$kittenVoiceSid"
            "system" -> settings.systemVoiceName.ifBlank { "system:default" }
            else -> "system:default"
        }
        LaunchedEffect(activeVoiceKey) {
            if (activeVoiceKey.isNotBlank()) {
                rate = settings.rateForVoice(activeVoiceKey)
                pitch = settings.pitchForVoice(activeVoiceKey)
            }
        }

        BackHandler(enabled = settingsTab || generateVoiceTab || downloadsTab || myVoicesTab || infoPage.isNotBlank()) {
            if (infoPage.isNotBlank()) { infoPage = "" }
            else if (settingsTab && managedVoiceId.isNotBlank()) {
                managedVoiceId = ""
            } else if (myVoicesTab) {
                myVoicesTab = false
                settingsTab = false
                settingsPage = "menu"
            } else if (settingsTab && settingsPage != "menu") {
                settingsPage = "menu"
            } else {
                settingsTab = false
                generateVoiceTab = false
                downloadsTab = false
                myVoicesTab = false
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
                        Text("Your app preferences, selected engine, language, voice settings and downloaded voice models are stored in the app’s private storage on your phone. If you create a personal voice, its recording stays in the app's private storage on this phone and is used locally when generating speech. You can delete it from Generate Voice. Clearing app data also removes it. The app does not require an account.")
                        Text("3. Speech text and voice services", style = MaterialTheme.typography.titleMedium)
                        Text("Speech generated by the downloaded offline models is processed on your device. If you choose a phone-provided speech engine, that engine may use its own online service and may send text to its provider, depending on the phone and engine settings. Please review the provider’s privacy information before using an online voice for sensitive text.")
                        Text("4. Downloads and network connections", style = MaterialTheme.typography.titleMedium)
                        Text("When you download a voice model, the app connects to its model provider. That provider may receive ordinary connection information, such as your IP address, under its own privacy policy. Downloading a model does not send your speech text to Nexus TTS.")
                        Text("5. Sharing and advertising", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS currently has no account sign-in, advertising feature or analytics service. We do not sell your personal information. Do not share private text with a third-party phone speech service unless you are comfortable with that provider’s practices.")
                        Text("6. Your choices and deletion", style = MaterialTheme.typography.titleMedium)
                        Text("You can change your selected engine and voice in the app. Downloaded models can be deleted from Settings. Uninstalling the app removes its private app data from the device, subject to Android backup settings.")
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
                        Text("3. Voice use", style = MaterialTheme.typography.titleMedium)
                        Text("Use built-in voices and installed phone voices only in ways permitted by their respective providers. Do not use generated speech to impersonate, mislead, threaten or harm another person.")
                        Text("4. Third-party engines and models", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS currently offers the Kokoro and Kitten offline models and speech engines already installed on your phone. Each model or phone engine has its own licence, usage rules and privacy terms. Those terms continue to apply when you download or use a voice.")
                        Text("5. Ownership and restrictions", style = MaterialTheme.typography.titleMedium)
                        Text("The Nexus TTS app interface and original app materials are provided by its developer. Third-party model weights, voices, libraries and trademarks remain the property of their respective owners. You may not redistribute model files or generated voice packs unless their licences allow it.")
                        Text("6. Availability and accuracy", style = MaterialTheme.typography.titleMedium)
                        Text("Voice quality, supported languages, download availability and performance depend on your phone, selected engine and model. The app is provided on an as-available basis. We do not guarantee uninterrupted service, error-free speech or that generated speech will be suitable for every purpose.")
                        Text("7. Your responsibility", style = MaterialTheme.typography.titleMedium)
                        Text("Keep your device secure and maintain enough storage. You are responsible for checking generated speech before publishing, sharing or relying on it.")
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
            } else if (generateVoiceTab) {
                Text("Generate Voice", style = MaterialTheme.typography.headlineSmall)
                Text("Create your personal offline voice from a short recording. Your recording stays on this phone.")
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = voiceSampleConsent, onCheckedChange = { voiceSampleConsent = it })
                    Text("I understand this recording will be used to create my personal voice on this device.")
                }
                OutlinedButton(
                    onClick = { voiceSamplePicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = voiceSampleConsent && !pocketBusy
                ) { Text(if (voiceSampleReady) "Replace voice recording" else "Choose voice recording (WAV)") }
                Text(if (voiceSampleReady) "A voice recording is saved on this phone." else "Choose a clear 3–30 second WAV recording.")
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            pocketBusy = true
                            pocketMessage = "Preparing your offline personal voice model. Keep the app open."
                            val result = withContext(Dispatchers.IO) { runCatching { pocketStore.download() } }
                            result.onSuccess {
                                provider = "pocket"
                                settings.provider = "pocket"
                                pocketMessage = "Your personal voice is ready. Select My Voice in Configure to use it."
                            }.onFailure {
                                pocketMessage = it.message ?: "The personal voice could not be prepared. Please try again."
                            }
                            pocketBusy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = voiceSampleReady && voiceSampleConsent && !pocketBusy && !pocketStore.isInstalled()
                ) { Text(if (pocketBusy) "Preparing voice..." else if (pocketStore.isInstalled()) "Offline voice engine ready" else "Prepare offline voice") }
                if (pocketStore.isInstalled() && voiceSampleReady) {
                    Button(onClick = {
                        provider = "pocket"; settings.provider = "pocket"
                        generateVoiceTab = false
                    }, modifier = Modifier.fillMaxWidth()) { Text("Use My Voice") }
                }
                OutlinedButton(
                    onClick = {
                        if (settings.provider == "pocket") {
                            provider = "system"
                            settings.provider = "system"
                        }
                        voiceSamples.deleteSample()
                        pocketStore.delete()
                        voiceSampleReady = false
                        pocketMessage = "Your personal recording and generated model were deleted from this phone."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = voiceSampleReady || pocketStore.isInstalled()
                ) { Text("Delete personal voice data") }
                Text(pocketMessage)
            } else if (settingsTab) {
                if (managedVoiceId.isNotBlank()) {
                    Text("Optimize voice", style = MaterialTheme.typography.headlineSmall)
                    Text(managedVoiceTitle, style = MaterialTheme.typography.titleLarge)
                    Text(java.util.Locale.forLanguageTag(managedVoiceLanguage.replace('_', '-')).getDisplayName())
                    Text("Tune this voice for comfortable listening. Speed and pitch are saved automatically.")
                    SliderSetting("Voice speed", managedVoiceRate, 0.5f..3f) {
                        managedVoiceRate = it
                        settings.setRateForVoice(storageVoiceKey(managedVoiceId), it)
                        settings.customRateEnabled = true
                        settings.speechRateMode = "custom"
                        customRateEnabled = true
                        speechRateMode = "custom"
                    }
                    SliderSetting("Voice pitch", managedVoicePitch, 0.5f..2f) {
                        managedVoicePitch = it
                        settings.setPitchForVoice(storageVoiceKey(managedVoiceId), it)
                    }
                    Text("Changes are saved automatically.")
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
                    TextButton(onClick = { managedVoiceId = "" }) { Text("Back to My Voices") }
                } else {
                if (settingsPage == "menu") {
                    Text("Settings", style = MaterialTheme.typography.headlineSmall)
                    Text("Configure speech, manage downloaded voices, and personalize language behavior.")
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
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(
                    onClick = { myVoicesTab = true; settingsTab = true; settingsPage = "voices" },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Manage downloaded voices") }
                Text("Language detection", style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Enable language detection", modifier = Modifier.weight(1f))
                    Switch(checked = languageDetectionEnabled, onCheckedChange = {
                        languageDetectionEnabled = it
                        settings.languageDetectionEnabled = it
                    }, modifier = Modifier.semantics { contentDescription = "Enable language detection" })
                }
                Text("Language detection mode", style = MaterialTheme.typography.titleMedium)
                var detectionModeExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { detectionModeExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (languageMode == "mixed") "Mixed Language" else "Auto Language")
                    }
                    DropdownMenu(expanded = detectionModeExpanded, onDismissRequest = { detectionModeExpanded = false }) {
                        DropdownMenuItem(text = { Text("Mixed Language") }, onClick = {
                            languageMode = "mixed"; settings.languageMode = "mixed"; detectionModeExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Auto Language") }, onClick = {
                            languageMode = "auto"; settings.languageMode = "auto"; detectionModeExpanded = false
                        })
                    }
                }
                Text("Other language behavior", style = MaterialTheme.typography.titleMedium)
                var otherLanguageExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { otherLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (otherLanguageBehavior == "primary") "Use preferred language" else "Use detected language")
                    }
                    DropdownMenu(expanded = otherLanguageExpanded, onDismissRequest = { otherLanguageExpanded = false }) {
                        DropdownMenuItem(text = { Text("Use preferred language") }, onClick = {
                            otherLanguageBehavior = "primary"; settings.otherLanguageBehavior = "primary"; otherLanguageExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Use detected language") }, onClick = {
                            otherLanguageBehavior = "detected"; settings.otherLanguageBehavior = "detected"; otherLanguageExpanded = false
                        })
                    }
                }
                Text("Preferred language", style = MaterialTheme.typography.titleMedium)
                var primaryLanguageExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { primaryLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (preferredLanguage == "hi") "Hindi" else "English")
                    }
                    DropdownMenu(expanded = primaryLanguageExpanded, onDismissRequest = { primaryLanguageExpanded = false }) {
                        listOf("hi" to "Hindi", "en" to "English").forEach { (code, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                preferredLanguage = code
                                settings.preferredLanguage = code
                                primaryLanguageExpanded = false
                            })
                        }
                    }
                }
                Text("Speech and Number Controls", style = MaterialTheme.typography.titleLarge)
                Text("Current voice adjustments", style = MaterialTheme.typography.titleMedium)
                Text("Set a separate speed and pitch for the voice currently selected on Configure.")
                if (activeVoiceKey.isNotBlank()) {
                    SliderSetting("Voice speed", rate, 0.5f..3f) { rate = it }
                    SliderSetting("Voice pitch", pitch, 0.5f..2f) { pitch = it }
                    Button(onClick = {
                        settings.setRateForVoice(activeVoiceKey, rate)
                        settings.setPitchForVoice(activeVoiceKey, pitch)
                        customRateEnabled = true
                        settings.customRateEnabled = true
                        speechRateMode = "custom"
                        settings.speechRateMode = "custom"
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save current voice settings")
                    }
                } else {
                    Text("Choose a voice on the Home screen to adjust its speed and pitch.")
                }
                Text("Number processing", style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Enable number processing", modifier = Modifier.weight(1f))
                    Switch(checked = numberProcessingEnabled, onCheckedChange = {
                        numberProcessingEnabled = it
                        settings.numberProcessingEnabled = it
                    })
                }
                NumberModeSelector("Numbers up to five digits", shortNumberMode, numberProcessingEnabled) {
                    shortNumberMode = it; settings.shortNumberMode = it
                }
                NumberModeSelector("Numbers longer than five digits", longNumberMode, numberProcessingEnabled) {
                    longNumberMode = it; settings.longNumberMode = it
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = pauseBetweenDigits, onCheckedChange = {
                        pauseBetweenDigits = it; settings.pauseBetweenDigits = it
                    }, enabled = numberProcessingEnabled)
                    Text("Pause between digit groups")
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = phoneNumbersDigitByDigit, onCheckedChange = {
                        phoneNumbersDigitByDigit = it; settings.phoneNumbersDigitByDigit = it
                    }, enabled = numberProcessingEnabled)
                    Text("Read 10–15 digit phone numbers digit by digit")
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
                    Checkbox(checked = customPitchEnabled, onCheckedChange = {
                        customPitchEnabled = it
                        settings.customPitchEnabled = it
                    })
                    Text("Force pitch")
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(checked = !blockEmojis, onCheckedChange = {
                        blockEmojis = !it
                        settings.blockEmojis = !it
                    })
                    Text("Emoji processing")
                }
                Text("Symbol reading", style = MaterialTheme.typography.titleMedium)
                var symbolMenuExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { symbolMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(when (symbolMode) {
                            "none" -> "None — do not speak symbols"
                            "some" -> "Some — essential punctuation"
                            "most" -> "Most — punctuation and common symbols"
                            else -> "All — read every supported symbol"
                        })
                    }
                    DropdownMenu(expanded = symbolMenuExpanded, onDismissRequest = { symbolMenuExpanded = false }) {
                        listOf(
                            "none" to "None — do not speak symbols",
                            "some" to "Some — essential punctuation",
                            "most" to "Most — punctuation and common symbols",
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
                Text("Sampling rate")
                var samplingExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { samplingExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${samplingRate / 1000.0} kHz")
                    }
                    DropdownMenu(expanded = samplingExpanded, onDismissRequest = { samplingExpanded = false }) {
                        listOf(16000, 22050, 24000, 44100, 48000).forEach { hz ->
                            DropdownMenuItem(text = { Text("${hz / 1000.0} kHz") }, onClick = {
                                samplingRate = hz; settings.samplingRate = hz; samplingExpanded = false
                            })
                        }
                    }
                }
                Text("These options apply to speech generated through Nexus TTS. Installed engines may manage their own pronunciation and audio format.")
                Text("Voice speed and pitch are saved separately for each selected voice.")
                Text("Phone performance", style = MaterialTheme.typography.titleMedium)
                Text("Kokoro starts preparing its offline model when you select a downloaded voice. It uses GPU acceleration when supported by the phone and automatically falls back to CPU when needed. The first run can take longer while the model is prepared; later speech reuses the loaded engine.")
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
                SliderSetting("Nexus TTS volume", volume, 0f..1f) { volume = it; settings.volume = it }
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
                                Text(model.name, style = MaterialTheme.typography.titleMedium)
                                Text(model.languageName)
                                TextButton(onClick = {
                                    managedVoiceId = "piper:${model.id}"
                                    managedVoiceTitle = model.name
                                    managedVoiceLanguage = model.locale
                                    managedVoiceRate = settings.rateForVoice(storageVoiceKey(managedVoiceId))
                                    managedVoicePitch = settings.pitchForVoice(storageVoiceKey(managedVoiceId))
                                }) { Text("Optimize voice") }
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
                    val active = settings.provider == "kokoro"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Kokoro voice pack", style = MaterialTheme.typography.titleMedium)
                                Text("54 voices available")
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                kokoroStore.delete()
                                settings.clearVoiceSelections("kokoro")
                                kokoroMessage = "The Kokoro voice pack was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Choose another speech engine before deleting this voice pack.")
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
                                        managedVoiceRate = settings.rateForVoice(storageVoiceKey(managedVoiceId))
                                        managedVoicePitch = settings.pitchForVoice(storageVoiceKey(managedVoiceId))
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Kitten Nano voice pack", style = MaterialTheme.typography.titleMedium)
                                Text("Eight English voices available")
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                kittenStore.delete()
                                settings.clearVoiceSelections("kitten")
                                kittenMessage = "The Kitten voice pack was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Choose another speech engine before deleting this voice pack.")
                if (voiceSampleReady || pocketStore.isInstalled()) {
                    val active = settings.provider == "pocket"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("My Personal Voice", style = MaterialTheme.typography.titleMedium)
                            Text("Pocket TTS · English")
                            if (active) Text("Currently in use")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    managedVoiceId = "pocket:custom"
                                    managedVoiceTitle = "My Personal Voice"
                                    managedVoiceLanguage = "en-US"
                                    managedVoiceRate = settings.rateForVoice("pocket:custom")
                                    managedVoicePitch = settings.pitchForVoice("pocket:custom")
                                }) { Text("Optimize voice") }
                                TextButton(enabled = !active, onClick = {
                                    pocketStore.delete()
                                    voiceSamples.deleteSample()
                                    voiceSampleReady = false
                                    settings.clearVoiceSelections("pocket")
                                    pocketMessage = "Your personal voice data was deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                    if (active) Text("Please select another voice before deleting your personal voice.")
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
            }
            } else if (downloadsTab) {
                Text("Voice Library", style = MaterialTheme.typography.headlineSmall)
                Text("Choose a voice and download its model once.")
                Text("Piper · Offline voices", style = MaterialTheme.typography.titleMedium)
                Text("Official Piper voice packages are checked against their included voice license before they are kept. Voices with missing, unclear or restricted terms are not activated.")
                var piperBrowseLanguageExpanded by remember { mutableStateOf(false) }
                var piperBrowseVoiceExpanded by remember { mutableStateOf(false) }
                val piperBrowseVoices = piperVoices.filter { it.locale == piperLanguage }
                Box {
                    OutlinedButton(onClick = { piperBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = piperLanguages.isNotEmpty()) {
                        Text(piperLanguages.firstOrNull { it == piperLanguage }?.let { java.util.Locale.forLanguageTag(it).getDisplayName() } ?: "Choose Piper language")
                    }
                    DropdownMenu(expanded = piperBrowseLanguageExpanded, onDismissRequest = { piperBrowseLanguageExpanded = false }) {
                        piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code
                                val saved = settings.voiceForLanguage("piper", code)
                                piperVoiceId = saved.takeIf { id -> piperVoices.any { it.id == id && it.locale == code } }
                                    ?: piperVoices.firstOrNull { it.locale == code }?.id.orEmpty()
                                piperBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { piperBrowseVoiceExpanded = true }, modifier = Modifier.fillMaxWidth(), enabled = piperBrowseVoices.isNotEmpty()) {
                        Text(piperBrowseVoices.firstOrNull { it.id == piperVoiceId }?.let { "${it.name} — ${it.quality}, ${it.sizeLabel}" } ?: "Choose a Piper voice")
                    }
                    DropdownMenu(expanded = piperBrowseVoiceExpanded, onDismissRequest = { piperBrowseVoiceExpanded = false }) {
                        piperBrowseVoices.forEach { item ->
                            DropdownMenuItem(text = { Text("${item.name}, ${item.quality} quality, ${item.sizeLabel}") }, onClick = {
                                piperVoiceId = item.id
                                piperBrowseVoiceExpanded = false
                                if (piperStore.isInstalled(item)) playLocalVoiceSample("piper:${item.id}", item.locale)
                            })
                        }
                    }
                }
                val selectedPiper = piperBrowseVoices.firstOrNull { it.id == piperVoiceId }
                if (selectedPiper != null && !piperStore.isInstalled(selectedPiper)) {
                    OutlinedButton(enabled = !piperBusy, onClick = {
                        piperBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { piperStore.download(selectedPiper) } }
                            piperMessage = if (result.isSuccess) "Piper voice is ready to use offline." else result.exceptionOrNull()?.message ?: "This voice could not be installed."
                            piperBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (piperBusy) "Downloading…" else "Download selected Piper voice") }
                } else if (selectedPiper != null) {
                    OutlinedButton(onClick = {
                        piperVoiceId = selectedPiper.id
                        settings.piperVoiceId = selectedPiper.id
                        settings.setVoiceForLanguage("piper", selectedPiper.locale, selectedPiper.id)
                        settings.provider = "piper"
                        provider = "piper"
                        downloadsTab = false
                    }, modifier = Modifier.fillMaxWidth()) { Text("Use selected Piper voice") }
                }
                if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(piperMessage)
                Divider()
                Text("Kitten Nano · English", style = MaterialTheme.typography.titleMedium)
                val kittenSpeakerNames = listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")
                var kittenBrowseExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { kittenBrowseExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(kittenSpeakerNames[kittenVoiceSid.coerceIn(0, 7)])
                    }
                    DropdownMenu(expanded = kittenBrowseExpanded, onDismissRequest = { kittenBrowseExpanded = false }) {
                        kittenSpeakerNames.forEachIndexed { sid, name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                kittenVoiceSid = sid
                                settings.kittenVoiceSid = sid
                                settings.setVoiceForLanguage("kitten", "en", sid.toString())
                                kittenBrowseExpanded = false
                                if (kittenStore.isInstalled()) playLocalVoiceSample("kitten:$sid", "en-US")
                                else kittenMessage = "Download Kitten to hear this voice."
                            })
                        }
                    }
                }
                if (!kittenStore.isInstalled()) {
                    OutlinedButton(enabled = !kittenBusy, onClick = {
                        kittenBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kittenStore.download() } }
                            kittenMessage = if (result.isSuccess) "Kitten voice is ready." else "Download नहीं हो सका। इंटरनेट और खाली जगह जाँचकर फिर कोशिश करें।"
                            kittenBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kittenBusy) "Downloading…" else "Download Kitten") }
                } else {
                    OutlinedButton(onClick = {
                        settings.kittenVoiceSid = kittenVoiceSid
                        settings.setVoiceForLanguage("kitten", "en", kittenVoiceSid.toString())
                        settings.provider = "kitten"
                        provider = "kitten"
                        downloadsTab = false
                    }, modifier = Modifier.fillMaxWidth()) { Text("Use selected Kitten voice") }
                }
                if (kittenBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(kittenMessage)
                Divider()
                Text("Kokoro · 54 offline voices", style = MaterialTheme.typography.titleMedium)
                Text("Choose one voice. The first download installs the shared Kokoro model, which contains all 54 voice profiles. After that, you can switch voices without downloading the model again.")
                var kokoroBrowseVoiceExpanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { kokoroBrowseVoiceExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(KokoroVoices.all.firstOrNull { it.id == kokoroVoiceId }?.label ?: "Choose a Kokoro voice")
                    }
                    DropdownMenu(expanded = kokoroBrowseVoiceExpanded, onDismissRequest = { kokoroBrowseVoiceExpanded = false }) {
                        KokoroVoices.all.forEach { item ->
                            DropdownMenuItem(text = { Text("${item.label} — ${java.util.Locale.forLanguageTag(item.locale).getDisplayLanguage()}") }, onClick = {
                                kokoroVoiceId = item.id
                                kokoroLanguage = item.locale
                                settings.kokoroVoiceId = item.id
                                settings.setVoiceForLanguage("kokoro", item.locale, item.id)
                                kokoroBrowseVoiceExpanded = false
                                if (kokoroStore.isInstalled()) playLocalVoiceSample("kokoro:${item.id}", item.locale)
                                else kokoroMessage = "Download this Kokoro voice pack to hear the selected voice."
                            })
                        }
                    }
                }
                if (!kokoroStore.isInstalled()) {
                    OutlinedButton(enabled = !kokoroBusy && KokoroVoices.all.any { it.id == kokoroVoiceId }, onClick = {
                        kokoroBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kokoroStore.download() } }
                            kokoroMessage = if (result.isSuccess) "Kokoro voice pack is downloaded. Select Use Voice to activate the chosen voice." else "Download नहीं हो सका। इंटरनेट और खाली जगह जाँचकर फिर कोशिश करें।"
                            kokoroBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kokoroBusy) "Downloading…" else "Download selected voice") }
                } else {
                    OutlinedButton(onClick = {
                        settings.kokoroVoiceId = kokoroVoiceId
                        kokoroLanguage = KokoroVoices.all.first { it.id == kokoroVoiceId }.locale
                        settings.setVoiceForLanguage("kokoro", kokoroLanguage, kokoroVoiceId)
                        settings.provider = "kokoro"
                        provider = "kokoro"
                        downloadsTab = false
                    }, modifier = Modifier.fillMaxWidth(), enabled = KokoroVoices.all.any { it.id == kokoroVoiceId }) {
                        Text("Use selected voice")
                    }
                }
                if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(kokoroMessage)

            } else {
            Text("Nexus TTS", style = MaterialTheme.typography.headlineMedium)
            Text("Choose an engine, language and voice, then preview the selected voice.")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            Text("Voice Setup", style = MaterialTheme.typography.titleLarge)
            Text("Choose the speech engine and voice you want to use.")
            Text("Select Engine", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { ttsMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "piper" -> "Piper — Offline"
                        "kokoro" -> "Kokoro — Offline"
                        "kitten" -> "Kitten Nano 0.2 — English offline"
                        "system" -> installedEngines.firstOrNull { it.first == engine }?.second ?: "Installed phone engine"
                        else -> "Installed phone engine"
                    })
                }
                DropdownMenu(expanded = ttsMenuExpanded, onDismissRequest = { ttsMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Piper — Offline voices") }, onClick = {
                        provider = "piper"; settings.provider = "piper"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Kokoro — Offline (54 voices)") }, onClick = {
                        provider = "kokoro"; settings.provider = "kokoro"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Kitten Nano 0.2 — English offline (8 voices)") }, onClick = {
                        provider = "kitten"; settings.provider = "kitten"; ttsMenuExpanded = false
                        if (!kittenStore.isInstalled()) speechStatus = "Choose a voice, then download it below."
                    })
                    DropdownMenuItem(text = { Text("Supertonic — Offline (31 languages)") }, onClick = {
                        provider = "supertonic"; settings.provider = "supertonic"; ttsMenuExpanded = false
                        supertonicLanguage = settings.supertonicLanguage
                        if (!supertonicStore.isInstalled()) speechStatus = "Choose a language and speaker, then download it below."
                    })
                    DropdownMenuItem(text = { Text("My Voice — Personal voice") }, onClick = {
                        provider = "pocket"; settings.provider = "pocket"; ttsMenuExpanded = false
                        if (!pocketStore.isInstalled() || !voiceSamples.hasSample()) { generateVoiceTab = true; settingsTab = false; downloadsTab = false }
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
                OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "pocket" -> "English (United States)"
                        "kitten" -> "English (United States)"
                        "supertonic" -> java.util.Locale.forLanguageTag(supertonicLanguage).getDisplayName()
                        "kokoro" -> java.util.Locale.forLanguageTag(kokoroLanguage).getDisplayName()
                        "piper" -> piperLanguages.firstOrNull { it == piperLanguage }
                            ?.let { java.util.Locale.forLanguageTag(it).getDisplayName() } ?: "Loading available languages"
                        else -> java.util.Locale.forLanguageTag(systemLanguage).getDisplayName()
                    })
                }
                if (languageMenuExpanded) {
                    AlertDialog(
                        onDismissRequest = { languageMenuExpanded = false },
                        title = { Text("Choose language") },
                        text = {
                            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                                when (provider) {
                                    "pocket", "kitten" -> TextButton(onClick = { languageMenuExpanded = false }) { Text("English (United States)") }
                                    "kokoro" -> KokoroVoices.all.map { java.util.Locale.forLanguageTag(it.locale).language }.distinct().forEach { code ->
                                        TextButton(onClick = {
                                            kokoroLanguage = code
                                            val selected = KokoroVoices.all.firstOrNull { java.util.Locale.forLanguageTag(it.locale).language == code }
                                            if (selected != null) {
                                                kokoroVoiceId = selected.id
                                                settings.kokoroVoiceId = selected.id
                                                settings.setVoiceForLanguage("kokoro", selected.locale, selected.id)
                                            }
                                            voiceMenuExpanded = false
                                            languageMenuExpanded = false
                                        }) { Text(java.util.Locale.forLanguageTag(code).getDisplayLanguage()) }
                                    }
                                    "supertonic" -> supertonicLanguages.forEach { code ->
                                        TextButton(onClick = {
                                            supertonicLanguage = code
                                            settings.supertonicLanguage = code
                                            supertonicVoiceSid = settings.voiceForLanguage("supertonic", code).toIntOrNull() ?: 0
                                            settings.supertonicVoiceSid = supertonicVoiceSid
                                            voiceMenuExpanded = false
                                            languageMenuExpanded = false
                                        }) { Text(java.util.Locale.forLanguageTag(code).getDisplayLanguage()) }
                                    }
                                    "piper" -> if (piperLanguages.isEmpty()) {
                                        Text("Loading available languages. Please wait.")
                                    } else piperLanguages.forEach { code ->
                                        TextButton(onClick = {
                                            piperLanguage = code
                                            val choices = piperVoices.filter { it.locale == code }
                                            val saved = settings.voiceForLanguage("piper", code)
                                            piperVoiceId = saved.takeIf { id -> choices.any { it.id == id } }
                                                ?: choices.firstOrNull()?.id.orEmpty()
                                            voiceMenuExpanded = false
                                            languageMenuExpanded = false
                                        }) { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }
                                    }
                                    else -> if (systemLanguages.isEmpty()) {
                                        Text("Checking the voices installed on this phone. Please wait.")
                                    } else systemLanguages.forEach { code ->
                                        TextButton(onClick = {
                                            systemLanguage = code
                                            settings.systemLanguage = code
                                            settings.systemVoiceName = settings.voiceForLanguage("system", code).ifBlank {
                                                systemVoices.firstOrNull { it.locale.toLanguageTag() == code }?.name.orEmpty()
                                            }
                                            voiceMenuExpanded = false
                                            languageMenuExpanded = false
                                        }) { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { languageMenuExpanded = false }) { Text("Close") } }
                    )
                }
            }

            Text("Select Voice", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = {
                    when (provider) {
                        "piper", "kokoro", "supertonic", "kitten" -> voiceMenuExpanded = true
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
                        "supertonic" -> settings.voiceForLanguage("supertonic", supertonicLanguage).toIntOrNull()?.let { "Speaker ${it + 1}" } ?: "Choose a speaker"
                        "kokoro" -> KokoroVoices.all.firstOrNull { it.id == settings.kokoroVoiceId }?.label ?: "Choose a Kokoro voice"
                        "piper" -> languageVoices.firstOrNull { it.id == settings.voiceForLanguage("piper", piperLanguage) }?.let {
                            "${it.name} — ${it.quality}, ${it.sizeLabel}"
                        } ?: "Choose a voice"
                        else -> selectedSystemVoices.firstOrNull { it.name == settings.systemVoiceName }?.name
                            ?: selectedSystemVoices.firstOrNull()?.name ?: "Choose installed voice"
                    })
                }
                if (voiceMenuExpanded) {
                    AlertDialog(
                        onDismissRequest = { voiceMenuExpanded = false },
                        title = { Text("Choose voice") },
                        text = {
                            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                                when (provider) {
                                    "kitten" -> (0..7).forEach { sid ->
                                        val names = listOf("Expr Voice 2 Male", "Expr Voice 2 Female", "Expr Voice 3 Male", "Expr Voice 3 Female", "Expr Voice 4 Male", "Expr Voice 4 Female", "Expr Voice 5 Male", "Expr Voice 5 Female")
                                        TextButton(onClick = {
                                            kittenVoiceSid = sid
                                            settings.kittenVoiceSid = sid
                                            settings.setVoiceForLanguage("kitten", "en", sid.toString())
                                            voiceMenuExpanded = false
                                        }) { Text(names[sid]) }
                                    }
                                    "pocket" -> Text("Your personal voice is managed in Generate Voice.")
                                    "supertonic" -> (0..9).forEach { sid ->
                                        TextButton(onClick = {
                                            supertonicVoiceSid = sid
                                            settings.supertonicVoiceSid = sid
                                            settings.setVoiceForLanguage("supertonic", supertonicLanguage, sid.toString())
                                            voiceMenuExpanded = false
                                        }) { Text("Speaker ${sid + 1}") }
                                    }
                                    "kokoro" -> {
                                        val choices = KokoroVoices.all.filter { java.util.Locale.forLanguageTag(it.locale).language == java.util.Locale.forLanguageTag(kokoroLanguage).language }
                                        if (choices.isEmpty()) Text("No voices are available for this language.")
                                        choices.forEach { item ->
                                            TextButton(onClick = {
                                                kokoroVoiceId = item.id
                                                settings.kokoroVoiceId = item.id
                                                kokoroLanguage = item.locale
                                                settings.setVoiceForLanguage("kokoro", item.locale, item.id)
                                                voiceMenuExpanded = false
                                            }) { Text(item.label) }
                                        }
                                    }
                                    "piper" -> {
                                        val choices = piperVoices.filter { it.locale == piperLanguage }
                                        if (choices.isEmpty()) Text(if (piperVoices.isEmpty()) "Loading voices. Please wait." else "No voices are available for this language.")
                                        choices.forEach { item ->
                                            TextButton(onClick = {
                                                piperVoiceId = item.id
                                                settings.piperVoiceId = item.id
                                                settings.setVoiceForLanguage("piper", item.locale, item.id)
                                                voiceMenuExpanded = false
                                            }) { Text("${item.name} — ${item.quality}, ${item.sizeLabel}") }
                                        }
                                    }
                                    else -> {
                                        val choices = systemVoices.filter {
                                            it.locale.toLanguageTag().equals(systemLanguage, true) ||
                                                it.locale.language.equals(java.util.Locale.forLanguageTag(systemLanguage).language, true)
                                        }
                                        if (choices.isEmpty()) Text("No matching system voices have loaded yet. Wait a moment, or install a voice in Android text-to-speech settings.")
                                        choices.forEach { item ->
                                            TextButton(onClick = {
                                                settings.systemVoiceName = item.name
                                                settings.setVoiceForLanguage("system", systemLanguage, item.name)
                                                voiceMenuExpanded = false
                                            }) { Text(item.name) }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { voiceMenuExpanded = false }) { Text("Close") } }
                    )
                }
            }
            when (provider) {
                "piper" -> {
                    val selected = piperVoices.firstOrNull { it.id == piperVoiceId && it.locale == piperLanguage }
                    if (selected != null && !piperStore.isInstalled(selected)) {
                        Button(enabled = !piperBusy, onClick = {
                            piperBusy = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { runCatching { piperStore.download(selected) } }
                                piperMessage = if (result.isSuccess) "Voice downloaded and ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                                if (result.isSuccess) settings.setVoiceForLanguage("piper", selected.locale, selected.id)
                                piperBusy = false
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (piperBusy) "Downloading voice…" else "Download selected voice") }
                        if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(piperMessage)
                    }
                }
                "kokoro" -> if (!kokoroStore.isInstalled()) {
                    Button(enabled = !kokoroBusy, onClick = {
                        kokoroBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kokoroStore.download() } }
                            kokoroMessage = if (result.isSuccess) "Kokoro voice is ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                            kokoroBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kokoroBusy) "Downloading voice engine…" else "Download selected voice") }
                    if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(kokoroMessage)
                }
                "supertonic" -> if (!supertonicStore.isInstalled()) {
                    Button(enabled = !supertonicBusy, onClick = {
                        supertonicBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { supertonicStore.download() } }
                            supertonicMessage = if (result.isSuccess) "Selected language voice is ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                            supertonicBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (supertonicBusy) "Downloading voice…" else "Download selected language voice") }
                    if (supertonicBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(supertonicMessage)
                }
                "kitten" -> if (!kittenStore.isInstalled()) {
                    Button(enabled = !kittenBusy, onClick = {
                        kittenBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kittenStore.download() } }
                            kittenMessage = if (result.isSuccess) "English voice is ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                            kittenBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kittenBusy) "Downloading voice…" else "Download selected English voice") }
                    if (kittenBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(kittenMessage)
                }
            }
            Text("Currently in use: " + when (provider) {
                "piper" -> languageVoices.firstOrNull { it.id == settings.voiceForLanguage("piper", piperLanguage) }?.name ?: "No voice selected for this language"
                "kokoro" -> KokoroVoices.all.firstOrNull { it.id == settings.kokoroVoiceId }?.label ?: "No Kokoro voice selected"
                "supertonic" -> settings.voiceForLanguage("supertonic", supertonicLanguage).toIntOrNull()?.let { "Speaker ${it + 1}" } ?: "No voice selected for this language"
                "kitten" -> "Kitten speaker ${kittenVoiceSid + 1}"
                "pocket" -> settings.pocketVoiceName
                else -> settings.voiceForLanguage("system", systemLanguage).ifBlank { settings.systemVoiceName.ifBlank { "Phone default voice" } }
            })
            if (activeVoiceKey.isNotBlank()) {
                Text("Speech rate, ${(rate * 50f).toInt()}%", style = MaterialTheme.typography.titleLarge)
                Slider(value = rate, onValueChange = {
                    rate = it
                    settings.setRateForVoice(activeVoiceKey, it)
                    settings.customRateEnabled = true
                    settings.speechRateMode = "custom"
                    customRateEnabled = true
                    speechRateMode = "custom"
                }, valueRange = 0.5f..2f, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Speech rate" })
                Text("Pitch, ${(pitch * 50f).toInt()}%", style = MaterialTheme.typography.titleLarge)
                Slider(value = pitch, onValueChange = {
                    pitch = it
                    settings.setPitchForVoice(activeVoiceKey, it)
                }, valueRange = 0.5f..2f, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Voice pitch" })
            }
            if (activeVoiceKey.isNotBlank()) {
                OutlinedButton(
                    enabled = canPreviewVoice,
                    onClick = {
                        runCatching {
                        testEngine?.stop()
                        testEngine?.shutdown()
                        speechPlaying = false
                        val selectedLocale = when (provider) {
                            "piper" -> piperLanguage
                            "kokoro" -> KokoroVoices.all.firstOrNull { it.id == kokoroVoiceId }?.locale ?: "en-US"
                            "kitten", "pocket" -> "en-US"
                            "supertonic" -> supertonicLanguage
                            else -> systemLanguage
                        }
                        val selectedVoiceName = when (provider) {
                            "piper" -> "piper:$piperVoiceId"
                            "kokoro" -> "kokoro:$kokoroVoiceId"
                            "kitten" -> "kitten:$kittenVoiceSid"
                            "supertonic" -> "supertonic:$supertonicVoiceSid"
                            "pocket" -> "pocket:custom"
                            else -> "system:default"
                        }
                        val sample = sampleTextForLanguage(selectedLocale)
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
                                        runCatching { testEngine?.shutdown() }
                                        testEngine = null
                                    }
                                    override fun onError(id: String?) {
                                        speechPlaying = false
                                        speechStatus = "आवाज़ नहीं चल सकी।"
                                        runCatching { testEngine?.shutdown() }
                                        testEngine = null
                                    }
                                })
                                testEngine?.setLanguage(java.util.Locale.forLanguageTag(selectedLocale))
                                val locale = java.util.Locale.forLanguageTag(selectedLocale)
                                val matchingVoice = testEngine?.voices?.firstOrNull { it.name == selectedVoiceName }
                                if (matchingVoice != null) testEngine?.voice = matchingVoice else testEngine?.setLanguage(locale)
                                val result = testEngine?.speak(sample, TextToSpeech.QUEUE_FLUSH, null, "nexus-screen-test")
                                if (result == TextToSpeech.ERROR) speechStatus = "आवाज़ शुरू नहीं हो सकी।"
                            } else {
                                speechPlaying = false
                                speechStatus = "आवाज़ शुरू नहीं हो सकी।"
                            }
                        }, packageName)
                        }.onFailure {
                            speechPlaying = false
                            speechStatus = "Preview could not start. Please select the voice again."
                            runCatching { testEngine?.shutdown() }
                            testEngine = null
                        }
                    },
                    modifier = Modifier.wrapContentWidth()
                ) { Text(if (speechPlaying) "Playing" else "Preview Voice") }
            }
            if (speechStatus.isNotBlank()) Text(speechStatus, style = MaterialTheme.typography.bodySmall)


            }
          }
            }
          }
          NavigationBar {
              NavigationBarItem(
                  selected = !settingsTab && !generateVoiceTab && !downloadsTab && !myVoicesTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; downloadsTab = false; myVoicesTab = false },
                  icon = { Text("TTS") },
                  label = { Text("Configure") }
              )
              NavigationBarItem(
                  selected = myVoicesTab,
                  onClick = {
                      myVoicesTab = true
                      settingsTab = true
                      settingsPage = "voices"
                      downloadsTab = false
                      generateVoiceTab = false
                      managedVoiceId = ""
                  },
                  icon = { Text("VOICES") },
                  label = { Text("My Voices") }
              )
              NavigationBarItem(
                  selected = generateVoiceTab,
                  onClick = { generateVoiceTab = true; settingsTab = false; downloadsTab = false; myVoicesTab = false },
                  icon = { Text("CREATE") },
                  label = { Text("Generate Voice") }
              )
              NavigationBarItem(
                  selected = settingsTab,
                  onClick = {
                      settingsTab = true
                      settingsPage = "speech"
                      managedVoiceId = ""
                      generateVoiceTab = false
                      downloadsTab = false
                      myVoicesTab = false
                  },
                  icon = { Text("SET") },
                  label = { Text("Settings") }
              )
          }
        }

        DisposableEffect(Unit) {
            onDispose {
                testEngine?.stop()
                testEngine?.shutdown()
            }
        }
    }

    @Composable
    private fun NumberModeSelector(
        title: String,
        value: String,
        enabled: Boolean,
        onSelect: (String) -> Unit
    ) {
        var expanded by remember { mutableStateOf(false) }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
                Text(when (value) { "individual" -> "Individual digits"; "pairs" -> "Pairs of digits"; else -> "Full number" })
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                listOf("full" to "Full number", "individual" to "Individual digits", "pairs" to "Pairs of digits").forEach { (mode, label) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { onSelect(mode); expanded = false })
                }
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
