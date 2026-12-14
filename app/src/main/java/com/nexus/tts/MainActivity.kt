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
        if (settings.provider == "supertonic") settings.provider = "kokoro"\n        if (settings.provider !in setOf("system", "piper", "kokoro", "kitten", "pocket")) settings.provider = "system"
        val installedEngines = packageManager
            .queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), android.content.pm.PackageManager.MATCH_ALL)
            .mapNotNull { resolve ->
                val service = resolve.serviceInfo ?: return@mapNotNull null
                val label = runCatching { service.loadLabel(packageManager).toString() }
                    .getOrDefault(service.packageName)
                service.packageName to label
            }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedWith(compareBy<Pair<String, String>> { if (it.first == "com.google.android.tts") 0 else 1 }.thenBy { it.second })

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
        var provider by remember { mutableStateOf(settings.provider.takeIf { it in setOf("system", "piper", "kokoro", "kitten", "pocket") } ?: "system") }
        var engine by remember { mutableStateOf(settings.systemEngine.takeIf { saved -> saved.isNotBlank() && saved != packageName && installedEngines.any { it.first == saved } } ?: installedEngines.firstOrNull { it.first != packageName }?.first.orEmpty()) }
        var systemLanguage by remember { mutableStateOf(settings.systemLanguage) }
        val systemVoices = remember { mutableStateListOf<android.speech.tts.Voice>() }
        var systemVoicesLoaded by remember { mutableStateOf(false) }
        var voiceRefreshKey by remember { mutableIntStateOf(0) }
        var settingsTab by remember { mutableStateOf(false) }
        var settingsPage by remember { mutableStateOf("menu") }
        var managedVoiceId by remember { mutableStateOf("") }
        var managedVoiceTitle by remember { mutableStateOf("") }
        var managedVoiceLanguage by remember { mutableStateOf("") }
        var managedVoiceRate by remember { mutableFloatStateOf(1f) }
        var managedVoicePitch by remember { mutableFloatStateOf(1f) }
        var generateVoiceTab by remember { mutableStateOf(false) }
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
        var piperCatalogLoading by remember { mutableStateOf(false) }
        var piperRefreshKey by remember { mutableIntStateOf(0) }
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

        LaunchedEffect(piperRefreshKey) {
            if (engine.isNotBlank()) settings.systemEngine = engine
            scope.launch {
                piperCatalogLoading = true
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
                piperCatalogLoading = false
            }
        }

        DisposableEffect(engine, voiceRefreshKey) {
            systemVoices.clear()
            systemVoicesLoaded = false
            // Never create TextToSpeech with a null or own-engine package.
            // A null package means Android's current default engine. If Nexus
            // is the default, this can recursively start Nexus from its own
            // configuration screen and crash the app.
            val safeExternalEngine = engine.takeIf {
                it.isNotBlank() && it != packageName && installedEngines.any { entry -> entry.first == it }
            }
            if (safeExternalEngine == null) {
                onDispose { }
            } else {
                var probe: TextToSpeech? = null
                val callbackHandler = android.os.Handler(mainLooper)
                val createdProbe = TextToSpeech(this@MainActivity, { status ->
                    callbackHandler.post {
                        val activeProbe = probe ?: return@post
                        if (status == TextToSpeech.SUCCESS) {
                            runCatching { activeProbe.voices?.toList().orEmpty() }.onSuccess { available ->
                                systemVoices.clear()
                                systemVoices.addAll(available)
                                if (systemLanguage.isBlank() || available.none {
                                        it.locale.language.equals(java.util.Locale.forLanguageTag(systemLanguage).language, true)
                                    }) {
                                    systemLanguage = available.firstOrNull()?.locale?.toLanguageTag()
                                        ?: java.util.Locale.getDefault().toLanguageTag()
                                    settings.systemLanguage = systemLanguage
                                }
                                systemVoicesLoaded = true
                            }.onFailure { systemVoicesLoaded = false }
                        } else {
                            systemVoicesLoaded = false
                        }
                    }
                }, safeExternalEngine)
                probe = createdProbe
                onDispose {
                    runCatching { createdProbe.stop() }
                    runCatching { createdProbe.shutdown() }
                    probe = null
                }
            }
        }

        val piperLanguages = piperVoices.map { it.locale }.distinct().sorted()
        val supertonicLanguages = listOf("ar","bg","hr","cs","da","nl","en","et","fi","fr","de","el","hi","hu","id","it","ja","ko","lv","lt","pl","pt","ro","ru","sk","sl","es","sv","tr","uk","vi")
        val kokoroLanguageVoices = KokoroVoices.all
        val systemLanguages = if (systemVoicesLoaded) systemVoices.map { it.locale.toLanguageTag() }.distinct().sorted() else emptyList()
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
                val sampleEnginePackage = if (voiceName.startsWith("system:")) engine.takeIf { it.isNotBlank() } else packageName
                var previewEngine: TextToSpeech? = null
                try {
                    val created = TextToSpeech(this@MainActivity, { status ->
                        val active = previewEngine
                        if (status == TextToSpeech.SUCCESS && active != null) {
                            val restoreSelection = {
                                settings.provider = savedProvider
                                settings.piperVoiceId = savedPiper
                                settings.kokoroVoiceId = savedKokoro
                                settings.supertonicVoiceSid = savedSupertonicSid
                                settings.pocketVoiceName = savedPocketName
                                settings.systemVoiceName = savedSystemVoice
                                settings.supertonicLanguage = savedSupertonicLanguage
                                settings.setVoiceForLanguage(previewEngineKey, previewLanguageKey, savedMappedVoice)
                                runCatching { active.stop(); active.shutdown() }
                                if (testEngine === active) testEngine = null
                            }
                            val setup = runCatching {
                                active.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                    override fun onStart(id: String?) = Unit
                                    override fun onDone(id: String?) = restoreSelection()
                                    override fun onError(id: String?) = restoreSelection()
                                    override fun onError(id: String?, errorCode: Int) = restoreSelection()
                                })
                                val locale = java.util.Locale.forLanguageTag(languageTag)
                                val matchingVoice = active.voices?.firstOrNull { it.name == voiceName }
                                val result = if (matchingVoice != null) {
                                    active.voice = matchingVoice
                                    TextToSpeech.SUCCESS
                                } else {
                                    active.setLanguage(locale)
                                }
                                check(result >= TextToSpeech.LANG_AVAILABLE) {
                                    "This voice does not support the selected language."
                                }
                                check(active.speak(
                                    sampleTextForLanguage(locale.toLanguageTag()),
                                    TextToSpeech.QUEUE_FLUSH,
                                    android.os.Bundle(),
                                    "nexus-voice-preview"
                                ) == TextToSpeech.SUCCESS) {
                                    "This voice could not start its preview."
                                }
                            }
                            if (setup.isFailure) restoreSelection()
                        } else {
                            runCatching { active?.shutdown() }
                            if (testEngine === active) testEngine = null
                        }
                    }, sampleEnginePackage)
                    previewEngine = created
                    testEngine = created
                } catch (_: Exception) {
                    runCatching { previewEngine?.shutdown() }
                    testEngine = null
                }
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

        BackHandler(enabled = settingsTab || generateVoiceTab || myVoicesTab || infoPage.isNotBlank()) {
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
                        Text("Effective date: 15 December 2026", style = MaterialTheme.typography.bodySmall)
                        Text("1. Who we are", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services.")
                        Text("2. Information the app stores", style = MaterialTheme.typography.titleMedium)
                        Text("The app stores your selected speech engine, language, voice, reading preferences and voice speed and pitch settings on your device. Downloaded speech models and any personal voice recording you import are kept in the app's private storage. Nexus TTS does not require you to create an account.")
                        Text("3. Speech and personal recordings", style = MaterialTheme.typography.titleMedium)
                        Text("Speech generated with downloaded offline models is processed on your device. A personal voice recording selected in Generate Voice is imported into the app's private storage and used to prepare the personal voice model on this device. Do not import a recording unless you have the right and permission to use it.")
                        Text("4. Phone speech engines", style = MaterialTheme.typography.titleMedium)
                        Text("If you select an Android speech engine supplied by Google, Samsung or another provider, that engine may process speech text online or share it with its provider. This depends on that provider's service and your phone settings. Review the provider's privacy policy before reading sensitive information.")
                        Text("5. Downloads and network information", style = MaterialTheme.typography.titleMedium)
                        Text("Downloading voice models requires an internet connection. The model host may receive connection information such as your IP address and request details under its own privacy policy. Your text is not sent to a model host merely because you download a voice.")
                        Text("6. Sharing, advertising and analytics", style = MaterialTheme.typography.titleMedium)
                        Text("The current app version does not provide account sign-in, in-app advertising or an analytics feature. We do not sell personal information. This statement describes the current app version and may change if future versions add connected services.")
                        Text("7. Your controls and deletion", style = MaterialTheme.typography.titleMedium)
                        Text("You can change or delete downloaded voice models from My Voices. You can delete your imported personal recording and its model from Generate Voice. Android app-data clearing or uninstalling removes app-private data, subject to your device's backup settings.")
                        Text("8. Children and policy updates", style = MaterialTheme.typography.titleMedium)
                        Text("The app is not designed to collect personal information from children. A parent or guardian should supervise any child's use of personal recordings and third-party speech services. This policy may be updated when app features or legal requirements change.")
                        Text("9. Contact", style = MaterialTheme.typography.titleMedium)
                        Text("For support, use the developer contact details shown on the Nexus TTS Google Play listing. Developer: Kuldeep Kumar Yadav. Operator: Kuldeep Digital Services.")
                    }
                    "Terms and Conditions" -> {
                        Text("Effective date: 15 December 2026", style = MaterialTheme.typography.bodySmall)
                        Text("1. Acceptance", style = MaterialTheme.typography.titleMedium)
                        Text("By installing or using Nexus TTS, you agree to these terms. If you do not agree, stop using the app and uninstall it.")
                        Text("2. Lawful use", style = MaterialTheme.typography.titleMedium)
                        Text("You are responsible for the text, recordings and voices you choose and for how you use generated speech. Use the app only for lawful purposes. Do not use it to defraud, threaten, harass, impersonate, mislead or violate another person's rights.")
                        Text("3. Permission to use voices", style = MaterialTheme.typography.titleMedium)
                        Text("You must have the necessary rights and consent before importing a personal voice recording or using a voice to represent another person. Do not create or use speech to impersonate someone without permission or to cause harm.")
                        Text("4. Third-party engines, models and licences", style = MaterialTheme.typography.titleMedium)
                        Text("Nexus TTS supports Piper, Kokoro, Supertonic, Kitten, Pocket TTS personal voice features and speech engines installed on your Android device. Each third-party engine, model, voice and library may have separate licences, attribution duties, usage restrictions and privacy terms. You agree to follow the applicable terms. Their owners retain their rights and trademarks.")
                        Text("5. Downloads and device requirements", style = MaterialTheme.typography.titleMedium)
                        Text("Some voices require an internet connection and additional device storage. Availability, quality, language support, speed and compatibility depend on the model, provider and your device. You are responsible for maintaining sufficient storage and a compatible Android version.")
                        Text("6. No guarantee", style = MaterialTheme.typography.titleMedium)
                        Text("The app is provided on an as-available basis. We do not promise uninterrupted operation, error-free output or that generated speech will be suitable for every purpose. Check generated speech before relying on, publishing or sharing it.")
                        Text("7. Intellectual property", style = MaterialTheme.typography.titleMedium)
                        Text("The original Nexus TTS app interface and materials are provided by its developer. Third-party code, model weights, voices and trademarks remain with their respective owners. Do not copy or redistribute third-party materials except as their licences permit.")
                        Text("8. Changes and termination", style = MaterialTheme.typography.titleMedium)
                        Text("Features and these terms may change as the app develops. You may stop using the app at any time by uninstalling it.")
                        Text("9. Applicable law", style = MaterialTheme.typography.titleMedium)
                        Text("These terms are governed by the applicable laws of India. They do not limit any consumer rights that cannot legally be excluded.")
                        Text("10. Contact", style = MaterialTheme.typography.titleMedium)
                        Text("For support, use the developer contact details shown on the Nexus TTS Google Play listing. Developer: Kuldeep Kumar Yadav. Operator: Kuldeep Digital Services.")
                    }
                    else -> {
                        Text("Nexus TTS is an Android text-to-speech app focused on accessible reading, Hindi-English language switching and offline speech. Select an engine, choose a language and voice, preview it, and manage downloaded voices from one place.")
                        Text("Features", style = MaterialTheme.typography.titleMedium)
                        Text("• Android speech engine support")
                        Text("• Downloadable Piper, Kokoro, Supertonic and Kitten voices")
                        Text("• Personal voice workflow with Pocket TTS")
                        Text("• Language detection, speech rate, pitch and reading controls")
                        Text("Developer", style = MaterialTheme.typography.titleMedium)
                        Text("Kuldeep Kumar Yadav")
                        Text("Operated by Kuldeep Digital Services")
                        Text("Version 1.0")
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
                    OutlinedButton(onClick = { settingsPage = "about" }, modifier = Modifier.fillMaxWidth()) {
                        Text("App information")
                    }
                } else {
                    TextButton(onClick = { settingsPage = "menu" }) { Text("Back to Settings") }
                    if (settingsPage == "speech") {
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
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
                        "supertonic" -> "Supertonic — Offline"
                        "pocket" -> "My Voice — Personal voice"
                        "system" -> installedEngines.firstOrNull { it.first == engine }?.second ?: "Installed phone engine"
                        else -> "Installed phone engine"
                    })
                }
                if (ttsMenuExpanded) {
                    AlertDialog(
                        onDismissRequest = { ttsMenuExpanded = false },
                        title = { Text("Choose speech engine") },
                        text = {
                            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                                TextButton(onClick = {
                                    provider = "piper"; settings.provider = "piper"; ttsMenuExpanded = false
                                }, modifier = Modifier.fillMaxWidth()) { Text("Piper — Offline voices") }
                                TextButton(onClick = {
                                    provider = "kokoro"; settings.provider = "kokoro"; ttsMenuExpanded = false
                                }, modifier = Modifier.fillMaxWidth()) { Text("Kokoro — Offline (54 voices)") }
                                TextButton(onClick = {
                                    provider = "kitten"; settings.provider = "kitten"; ttsMenuExpanded = false
                                }, modifier = Modifier.fillMaxWidth()) { Text("Kitten Nano — English offline") }
                                TextButton(onClick = {
                                    provider = "pocket"; settings.provider = "pocket"; ttsMenuExpanded = false
                                    if (!pocketStore.isInstalled() || !voiceSamples.hasSample()) {
                                        generateVoiceTab = true
                                        settingsTab = false
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("My Voice — Personal voice") }
                                if (installedEngines.isNotEmpty()) {
                                    Text("Phone engines", style = MaterialTheme.typography.titleSmall)
                                    installedEngines.forEach { (packageName, label) ->
                                        TextButton(onClick = {
                                            engine = packageName
                                            settings.systemEngine = packageName
                                            settings.systemVoiceName = ""
                                            provider = "system"
                                            settings.provider = "system"
                                            systemVoicesLoaded = false
                                            languageMenuExpanded = false
                                            voiceMenuExpanded = false
                                            ttsMenuExpanded = false
                                        }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { ttsMenuExpanded = false }) { Text("Close") } }
                    )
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
                                        Text(if (piperCatalogLoading) "Loading available languages. Please wait." else piperMessage)
                                        TextButton(enabled = !piperCatalogLoading, onClick = { piperRefreshKey++ }) { Text("Load languages again") }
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
                                    else -> if (!systemVoicesLoaded) {
                                        Text("Checking the voices installed in the selected phone engine. Please wait.")
                                        TextButton(onClick = { voiceRefreshKey++ }) { Text("Check again") }
                                    } else if (systemVoices.isEmpty()) {
                                        Text("This phone engine has not provided any voices. Install a voice in Android Text-to-speech settings, then check again.")
                                        TextButton(onClick = { voiceRefreshKey++ }) { Text("Check again") }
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
                                    "pocket" -> if (pocketStore.isInstalled() && voiceSamples.hasSample()) {
                                        TextButton(onClick = {
                                            provider = "pocket"
                                            settings.provider = "pocket"
                                            voiceMenuExpanded = false
                                        }) { Text("Use My Voice") }
                                    } else {
                                        Text("Prepare your personal voice in Generate Voice.")
                                        TextButton(onClick = {
                                            voiceMenuExpanded = false
                                            settingsTab = false
                                            generateVoiceTab = true
                                        }) { Text("Generate Voice") }
                                    }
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
                                        if (choices.isEmpty()) {
                                            Text(if (piperCatalogLoading) "Loading voices. Please wait." else "No voices are available for this language.")
                                            TextButton(enabled = !piperCatalogLoading, onClick = { piperRefreshKey++ }) { Text("Load voices again") }
                                        }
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
                                        if (!systemVoicesLoaded) {
                                            Text("Loading voices from the selected phone engine.")
                                            TextButton(onClick = { voiceRefreshKey++ }) { Text("Check again") }
                                        } else if (choices.isEmpty()) {
                                            Text("No voices are available for this language in the selected phone engine. Install the language in Android Text-to-speech settings.")
                                            TextButton(onClick = { voiceRefreshKey++ }) { Text("Check again") }
                                        }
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
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (piperBusy) "Downloading voice…" else "Download Voice") }
                        if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(piperMessage)
                    } else if (selected != null) {
                        Button(onClick = {
                            piperVoiceId = selected.id
                            settings.piperVoiceId = selected.id
                            settings.setVoiceForLanguage("piper", selected.locale, selected.id)
                            provider = "piper"; settings.provider = "piper"
                            speechStatus = "This voice is ready and selected."
                        }, modifier = Modifier.fillMaxWidth()) { Text("Use This Voice") }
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
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kokoroBusy) "Downloading voice…" else "Download Voice") }
                    if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(kokoroMessage)
                } else {
                    Button(onClick = {
                        settings.kokoroVoiceId = kokoroVoiceId
                        settings.setVoiceForLanguage("kokoro", kokoroLanguage, kokoroVoiceId)
                        provider = "kokoro"; settings.provider = "kokoro"
                        speechStatus = "This voice is ready and selected."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Use This Voice") }
                }
                "supertonic" -> if (!supertonicStore.isInstalled()) {
                    Button(enabled = !supertonicBusy, onClick = {
                        supertonicBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { supertonicStore.download() } }
                            supertonicMessage = if (result.isSuccess) "Selected language voice is ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                            supertonicBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (supertonicBusy) "Downloading voice…" else "Download Voice") }
                    if (supertonicBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(supertonicMessage)
                } else {
                    Button(onClick = {
                        settings.supertonicVoiceSid = supertonicVoiceSid
                        settings.supertonicLanguage = supertonicLanguage
                        settings.setVoiceForLanguage("supertonic", supertonicLanguage, supertonicVoiceSid.toString())
                        provider = "supertonic"; settings.provider = "supertonic"
                        speechStatus = "This voice is ready and selected."
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (provider == "supertonic" &&
                                settings.supertonicLanguage.equals(supertonicLanguage, true) &&
                                settings.supertonicVoiceSid == supertonicVoiceSid
                            ) "Currently Using" else "Use This Voice"
                        )
                    }
                }
                "kitten" -> if (!kittenStore.isInstalled()) {
                    Button(enabled = !kittenBusy, onClick = {
                        kittenBusy = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kittenStore.download() } }
                            kittenMessage = if (result.isSuccess) "English voice is ready." else result.exceptionOrNull()?.message ?: "Voice download failed."
                            kittenBusy = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kittenBusy) "Downloading voice…" else "Download Voice") }
                    if (kittenBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(kittenMessage)
                } else {
                    Button(onClick = {
                        settings.kittenVoiceSid = kittenVoiceSid
                        settings.setVoiceForLanguage("kitten", "en", kittenVoiceSid.toString())
                        provider = "kitten"; settings.provider = "kitten"
                        speechStatus = "This voice is ready and selected."
                    }, modifier = Modifier.fillMaxWidth()) { Text("Use This Voice") }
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
                            else -> settings.systemVoiceName
                                .takeIf { it.isNotBlank() }
                                ?: selectedSystemVoices.firstOrNull()?.name.orEmpty()
                        }
                        val sample = sampleTextForLanguage(selectedLocale)
                        val previewEnginePackage = if (provider == "system") engine.takeIf { it.isNotBlank() } else packageName
                        testEngine = TextToSpeech(this@MainActivity, { status ->
                            val preview = testEngine
                            if (status == TextToSpeech.SUCCESS && preview != null) {
                                val setup = runCatching {
                                    preview.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                        override fun onStart(id: String?) {
                                            speechPlaying = true
                                            speechStatus = "आवाज़ चल रही है।"
                                        }
                                        override fun onDone(id: String?) {
                                            speechPlaying = false
                                            speechStatus = "परीक्षण पूरा हुआ।"
                                            runCatching { preview.shutdown() }
                                            if (testEngine === preview) testEngine = null
                                        }
                                        override fun onError(id: String?) {
                                            speechPlaying = false
                                            speechStatus = "आवाज़ नहीं चल सकी।"
                                            runCatching { preview.shutdown() }
                                            if (testEngine === preview) testEngine = null
                                        }
                                        override fun onError(id: String?, errorCode: Int) = onError(id)
                                    })
                                    val locale = java.util.Locale.forLanguageTag(selectedLocale)
                                    val matchingVoice = preview.voices?.firstOrNull { it.name == selectedVoiceName }
                                    val selectionResult = if (matchingVoice != null) {
                                        preview.voice = matchingVoice
                                        TextToSpeech.SUCCESS
                                    } else {
                                        preview.setLanguage(locale)
                                    }
                                    check(selectionResult != null && selectionResult >= TextToSpeech.LANG_AVAILABLE) {
                                        "The selected language is not available."
                                    }
                                    check(preview.speak(sample, TextToSpeech.QUEUE_FLUSH, android.os.Bundle(), "nexus-screen-test") == TextToSpeech.SUCCESS) {
                                        "Speech could not be started."
                                    }
                                }
                                if (setup.isFailure) {
                                    speechPlaying = false
                                    speechStatus = "यह आवाज़ अभी शुरू नहीं हो सकी। दूसरी आवाज़ चुनें या Android की Text-to-speech सेटिंग में भाषा जाँचें।"
                                    runCatching { preview.stop(); preview.shutdown() }
                                    if (testEngine === preview) testEngine = null
                                }
                            } else {
                                speechPlaying = false
                                speechStatus = "आवाज़ शुरू नहीं हो सकी। Android की Text-to-speech सेटिंग में इंजन जाँचें।"
                                runCatching { preview?.shutdown() }
                                if (testEngine === preview) testEngine = null
                            }
                        }, previewEnginePackage)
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
                  selected = !settingsTab && !generateVoiceTab && !myVoicesTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; myVoicesTab = false; infoPage = "" },
                  icon = { Text("TTS") },
                  label = { Text("Configure") }
              )
              NavigationBarItem(
                  selected = myVoicesTab,
                  onClick = {
                      myVoicesTab = true
                      settingsTab = true
                      settingsPage = "voices"
                      infoPage = ""
                      generateVoiceTab = false
                      managedVoiceId = ""
                  },
                  icon = { Text("VOICES") },
                  label = { Text("My Voices") }
              )
              NavigationBarItem(
                  selected = generateVoiceTab,
                  onClick = { generateVoiceTab = true; settingsTab = false; myVoicesTab = false; infoPage = "" },
                  icon = { Text("CREATE") },
                  label = { Text("Generate Voice") }
              )
              NavigationBarItem(
                  selected = settingsTab,
                  onClick = {
                      settingsTab = true
                      settingsPage = "speech"
                      infoPage = ""
                      managedVoiceId = ""
                      generateVoiceTab = false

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
