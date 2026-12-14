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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
                    SettingsScreen(settings, installedEngines, piperCatalog, piperStore, kokoroStore, pocketStore, supertonicStore, voiceSamples)
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen(settings: Settings, installedEngines: List<Pair<String, String>>, piperCatalog: SherpaPiperCatalog, piperStore: SherpaPiperModelStore, kokoroStore: KokoroModelStore, pocketStore: PocketTtsModelStore, supertonicStore: SupertonicModelStore, voiceSamples: VoiceSampleStore) {
        val scope = rememberCoroutineScope()
        var provider by remember { mutableStateOf(if (settings.provider == "edge") "system" else settings.provider) }
        var voice by remember { mutableStateOf(settings.edgeVoice) }
        var engine by remember { mutableStateOf(settings.systemEngine) }
        var systemLanguage by remember { mutableStateOf(settings.systemLanguage) }
        val systemVoices = remember { mutableStateListOf<android.speech.tts.Voice>() }
        var settingsTab by remember { mutableStateOf(false) }
        var generateVoiceTab by remember { mutableStateOf(false) }
        var downloadsTab by remember { mutableStateOf(false) }
        var supertonicVoiceSid by remember { mutableIntStateOf(settings.supertonicVoiceSid) }
        var supertonicLanguage by remember { mutableStateOf(settings.supertonicLanguage) }
        var supertonicBusy by remember { mutableStateOf(false) }
        var supertonicMessage by remember { mutableStateOf(if (supertonicStore.isInstalled()) "Multilingual voices are ready on this phone." else "The voice pack downloads automatically the first time you generate speech.") }
        var speechRateMenuExpanded by remember { mutableStateOf(false) }
        var voiceProfileName by remember { mutableStateOf(settings.pocketVoiceName) }
        var voiceSampleReady by remember { mutableStateOf(voiceSamples.hasSample()) }
        var voiceSampleConsent by remember { mutableStateOf(false) }
        var pocketBusy by remember { mutableStateOf(false) }
        var pocketProgress by remember { mutableFloatStateOf(0f) }
        var pocketMessage by remember { mutableStateOf(
            if (voiceSamples.hasSample() && pocketStore.isInstalled()) "Your voice sample and offline model are ready."
            else if (voiceSamples.hasSample()) "Your voice sample is saved on this phone. The model downloads automatically the first time you generate speech."
            else "Choose a clean WAV recording to begin."
        ) }
        var infoPage by remember { mutableStateOf("") }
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
        var customPitchEnabled by remember { mutableStateOf(settings.customPitchEnabled) }
        var selectedDownloadedVoice by remember { mutableStateOf<SherpaPiperVoice?>(null) }
        var showKokoroVoiceSettings by remember { mutableStateOf(false) }
        var voiceRateEdit by remember { mutableFloatStateOf(1f) }
        var voicePitchEdit by remember { mutableFloatStateOf(1f) }
        var replacements by remember { mutableStateOf(settings.replacements) }
        var testEngine by remember { mutableStateOf<TextToSpeech?>(null) }
        var speechText by remember { mutableStateOf("Hello! This is a sample of the selected voice.") }
        var speechStatus by remember { mutableStateOf("अपना टेक्स्ट लिखें और आवाज़ जाँचें।") }
        var speechPlaying by remember { mutableStateOf(false) }
        var piperVoices by remember { mutableStateOf(emptyList<SherpaPiperVoice>()) }
        var piperLanguage by remember { mutableStateOf("") }
        var piperVoiceId by remember { mutableStateOf(settings.piperVoiceId) }
        var kokoroVoiceId by remember { mutableStateOf(settings.kokoroVoiceId) }
        var kokoroLanguage by remember { mutableStateOf(KokoroVoices.all.firstOrNull { it.id == settings.kokoroVoiceId }?.locale ?: "en-US") }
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
            if (settings.provider == "edge") settings.provider = "system"
            val result = withContext(Dispatchers.IO) {
                runCatching { piperCatalog.load() }
            }
            result.onSuccess { voices ->
                piperVoices = voices
                if (piperLanguage.isBlank()) {
                    piperLanguage = voices.firstOrNull { it.id == piperVoiceId }?.locale
                        ?: voices.firstOrNull()?.locale.orEmpty()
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
        val systemLanguages = systemVoices.map { it.locale.toLanguageTag() }.distinct().sorted()
        val selectedSystemVoices = systemVoices.filter { it.locale.toLanguageTag() == systemLanguage }
        val languageVoices = piperVoices.filter { it.locale == piperLanguage && piperStore.isInstalled(it) }
        val playLocalVoiceSample: (String, String) -> Unit = { voiceName, languageTag ->
            when {
                voiceName.startsWith("piper:") -> { settings.provider = "piper"; provider = "piper"; settings.piperVoiceId = voiceName.removePrefix("piper:"); piperVoiceId = settings.piperVoiceId }
                voiceName.startsWith("kokoro:") -> { settings.provider = "kokoro"; provider = "kokoro"; settings.kokoroVoiceId = voiceName.removePrefix("kokoro:"); kokoroVoiceId = settings.kokoroVoiceId }
                voiceName.startsWith("supertonic:") -> { settings.provider = "supertonic"; provider = "supertonic"; settings.supertonicVoiceSid = voiceName.removePrefix("supertonic:").toIntOrNull() ?: 0; supertonicVoiceSid = settings.supertonicVoiceSid }
                voiceName.startsWith("pocket:") -> { settings.provider = "pocket"; provider = "pocket" }
                else -> { settings.provider = "system"; provider = "system" }
            }
            testEngine?.stop()
            testEngine?.shutdown()
            testEngine = TextToSpeech(this@MainActivity, { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val locale = java.util.Locale.forLanguageTag(languageTag)
                    testEngine?.setLanguage(locale)
                    testEngine?.voice = android.speech.tts.Voice(voiceName, locale, android.speech.tts.Voice.QUALITY_HIGH, android.speech.tts.Voice.LATENCY_NORMAL, false, emptySet())
                    val sampleText = if (locale.language.equals("hi", true)) "नमस्ते। यह चुनी हुई आवाज़ का नमूना है।" else "Hello! This is a sample of this voice."
                    testEngine?.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "nexus-voice-preview")
                }
            }, packageName)
        }
        val activeVoiceKey = when (provider) {
            "piper" -> piperVoiceId
            "kokoro" -> kokoroVoiceId
            "pocket" -> settings.pocketVoiceName
            "supertonic" -> "supertonic:$supertonicVoiceSid"
            "system" -> settings.systemVoiceName
            else -> voice
        }
        LaunchedEffect(activeVoiceKey) {
            if (activeVoiceKey.isNotBlank()) {
                rate = settings.rateForVoice(activeVoiceKey)
                pitch = settings.pitchForVoice(activeVoiceKey)
            }
        }

        BackHandler(enabled = settingsTab || generateVoiceTab || downloadsTab) {
            settingsTab = false
            generateVoiceTab = false
            downloadsTab = false
            infoPage = ""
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
            Text("Nexus TTS", style = MaterialTheme.typography.headlineMedium)
            if (settingsTab) {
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
                Text("Speech rate behavior", style = MaterialTheme.typography.titleMedium)
                Box {
                    OutlinedButton(onClick = { speechRateMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (speechRateMode == "custom") "Use a custom speed for each voice" else "Follow the phone's reading speed")
                    }
                    DropdownMenu(expanded = speechRateMenuExpanded, onDismissRequest = { speechRateMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Follow the phone's reading speed") }, onClick = {
                            speechRateMode = "talkback"; settings.speechRateMode = "talkback"; speechRateMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Use a custom speed for each voice") }, onClick = {
                            speechRateMode = "custom"; settings.speechRateMode = "custom"; speechRateMenuExpanded = false
                        })
                    }
                }
                Text("Speed and pitch for each voice", style = MaterialTheme.typography.titleMedium)
                Text("Each selected voice can keep its own speed and pitch. The default TalkBack-controlled rate stays locked until custom control is enabled.")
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
                Text("Custom speed and pitch settings apply to supported downloaded voices. Other phone voices use their own settings.")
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
                Text("Downloaded voices", style = MaterialTheme.typography.titleLarge)
                Text("Manage voices saved on this phone. A voice currently selected for speech cannot be deleted until you choose another voice.")
                val savedPiper = piperVoices.filter { piperStore.isInstalled(it) }
                savedPiper.forEach { model ->
                    val active = (provider == "piper" && piperVoiceId == model.id) ||
                        settings.isVoiceSelected("piper", model.id)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(model.name, style = MaterialTheme.typography.titleMedium)
                                Text(model.languageName)
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                piperStore.delete(model)
                                piperMessage = "The downloaded voice was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                if (kokoroStore.isInstalled()) {
                    val active = provider == "kokoro" || settings.isVoiceSelected("kokoro", kokoroVoiceId)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Kokoro-82M shared model", style = MaterialTheme.typography.titleMedium)
                                Text("54 voices · shared download")
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                kokoroStore.delete()
                                kokoroMessage = "The Kokoro model was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                if (supertonicStore.isInstalled()) {
                    val active = provider == "supertonic" || settings.isVoiceSelected("supertonic", supertonicVoiceSid.toString())
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Supertonic 3 shared model", style = MaterialTheme.typography.titleMedium)
                                Text("31 languages · 10 speakers")
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                supertonicStore.delete()
                                supertonicMessage = "The Supertonic model was deleted."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                if (pocketStore.isInstalled()) {
                    val active = provider == "pocket"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Pocket TTS personal voice model", style = MaterialTheme.typography.titleMedium)
                                if (active) Text("Currently in use")
                            }
                            TextButton(enabled = !active, onClick = {
                                pocketStore.delete()
                                pocketMessage = "The personal voice model was deleted. Your recording is still saved."
                            }) { Text("Delete") }
                        }
                    }
                    if (active) Text("Please change TTS or voice first.")
                }
                Text("App Information", style = MaterialTheme.typography.titleLarge)
                Text("Nexus TTS")
                Text("Version 1.0")
                listOf("About Us", "Privacy Policy", "Terms and Conditions").forEach { page ->
                    OutlinedButton(onClick = { infoPage = page }, modifier = Modifier.fillMaxWidth()) { Text(page) }
                }
                Text("Developed by Kuldeep Kumar Yadav")
                Text("Operated by Kuldeep Digital Services")
            } else if (generateVoiceTab) {
                Text("Generate your own voice", style = MaterialTheme.typography.headlineSmall)
                Text("Create a personal offline voice using a recording that belongs to you or that you have permission to use.")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1. Name your voice", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = voiceProfileName, onValueChange = { voiceProfileName = it.take(40) },
                            label = { Text("Voice name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Text("2. Add a recording", style = MaterialTheme.typography.titleMedium)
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
                        Text("3. Generate your voice", style = MaterialTheme.typography.titleMedium)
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
                                    }.onFailure {
                                        pocketMessage = "Your voice could not be prepared. Check your internet connection and available phone storage, then try again."
                                    }
                                    pocketBusy = false
                                }
                            },
                            enabled = voiceSampleReady && voiceSampleConsent && voiceProfileName.isNotBlank() && !pocketBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (pocketStore.isInstalled()) "Generate voice" else "Generate voice and download model") }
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
                Text("Tap a voice to play it. Its model downloads automatically the first time you use it.")

                Text("Downloaded voices", style = MaterialTheme.typography.titleLarge)
                val downloadedVoices = piperVoices.filter { piperStore.isInstalled(it) }
                if (downloadedVoices.isEmpty() && !kokoroStore.isInstalled() && !pocketStore.isInstalled() && !supertonicStore.isInstalled()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Nothing downloaded yet", style = MaterialTheme.typography.titleMedium)
                            Text("Your downloaded voices will appear here.")
                        }
                    }
                }
                if (supertonicStore.isInstalled()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Supertonic 3", style = MaterialTheme.typography.titleMedium)
                            Text("31 languages · 10 speakers · About 145 MB")
                            Text("Ready to use offline")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    provider = "supertonic"; settings.provider = "supertonic"
                                    settingsTab = false; generateVoiceTab = false; downloadsTab = false
                                }) { Text("Play a voice") }
                                TextButton(onClick = {
                                    supertonicStore.delete()
                                    if (settings.provider == "supertonic") { settings.provider = "system"; provider = "system" }
                                    supertonicMessage = "Supertonic voices were removed from this phone."
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
                if (kokoroStore.isInstalled()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Kokoro-82M", style = MaterialTheme.typography.titleMedium)
                            Text("54 voices · About 295 MB")
                            Text("Ready to use offline")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    settings.provider = "kokoro"; provider = "kokoro"
                                    settingsTab = false; generateVoiceTab = false; downloadsTab = false
                                }) { Text("Use these voices") }
                                TextButton(onClick = {
                                    showKokoroVoiceSettings = true
                                    voiceRateEdit = settings.rateForVoice(kokoroVoiceId)
                                    voicePitchEdit = settings.pitchForVoice(kokoroVoiceId)
                                    voiceRateText = voiceRateEdit.toString()
                                    voicePitchText = voicePitchEdit.toString()
                                }) { Text("Voice settings") }
                                TextButton(onClick = {
                                    kokoroStore.delete()
                                    if (settings.provider == "kokoro") { settings.provider = "system"; provider = "system" }
                                    kokoroMessage = "Kokoro voices were removed from this phone."
                                }) { Text("Delete shared model") }
                            }
                        }
                    }
                }
                if (pocketStore.isInstalled()) {
                    Card(onClick = { playLocalVoiceSample("pocket:custom", "en-US") }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pocket TTS", style = MaterialTheme.typography.titleMedium)
                            Text("Your personal English voice · About 98 MB")
                            Text("Ready to use offline")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    provider = "pocket"; settings.provider = "pocket"
                                    settingsTab = false; generateVoiceTab = false; downloadsTab = false
                                }) { Text("Use my voice") }
                                TextButton(onClick = {
                                    playLocalVoiceSample("pocket:custom", "en-US")
                                }) { Text("Test") }
                                TextButton(onClick = {
                                    generateVoiceTab = true; settingsTab = false; downloadsTab = false
                                }) { Text("Manage recording") }
                                TextButton(onClick = {
                                    pocketStore.delete()
                                    if (settings.provider == "pocket") { settings.provider = "system"; provider = "system" }
                                    pocketMessage = "The voice model was removed. Your recording is still saved."
                                }) { Text("Delete voice model") }
                            }
                        }
                    }
                }
                downloadedVoices.forEach { model ->
                    Card(onClick = { playLocalVoiceSample("piper:${model.id}", model.locale) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(model.name, style = MaterialTheme.typography.titleMedium)
                            Text("${model.languageName} · ${model.quality} quality · ${model.sizeLabel}")
                            Text("Ready to use offline")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    playLocalVoiceSample("piper:${model.id}", model.locale)
                                }) { Text("Test") }
                                TextButton(onClick = {
                                    piperVoiceId = model.id; settings.piperVoiceId = model.id
                                    provider = "piper"; settings.provider = "piper"
                                    settingsTab = false; generateVoiceTab = false; downloadsTab = false
                                }) { Text("Play this voice") }
                                TextButton(onClick = {
                                    selectedDownloadedVoice = model
                                    voiceRateEdit = settings.rateForVoice(model.id)
                                    voicePitchEdit = settings.pitchForVoice(model.id)
                                    voiceRateText = voiceRateEdit.toString()
                                    voicePitchText = voicePitchEdit.toString()
                                }) { Text("Settings") }
                                TextButton(onClick = {
                                    piperStore.delete(model)
                                    if (settings.piperVoiceId == model.id && settings.provider == "piper") {
                                        settings.provider = "system"; provider = "system"
                                    }
                                    piperMessage = "Voice removed from this phone."
                                }) { Text("Delete") }
                            }
                        }
                    }
                }

                Divider()
                Text("Explore voices", style = MaterialTheme.typography.titleLarge)
                Text("Preview samples are available. Tapping a voice inside the library starts its first-use download and plays it when ready.")

                Text("Supertonic 3 · 10 built-in speakers", style = MaterialTheme.typography.titleMedium)
                Text("31 languages · 145 MB model pack · Offline after download")
                (0..9).forEach { sid ->
                    Card(onClick = { supertonicLanguage = "en"; settings.supertonicLanguage = "en"; supertonicVoiceSid = sid; settings.supertonicVoiceSid = sid; playLocalVoiceSample("supertonic:$sid", "en-US") }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text("Speaker ${sid + 1}", modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                supertonicLanguage = "en"
                                settings.supertonicLanguage = "en"
                                supertonicVoiceSid = sid
                                settings.supertonicVoiceSid = sid
                                playLocalVoiceSample("supertonic:$sid", "en-US")
                            }) { Text("Play") }
                            if (supertonicStore.isInstalled()) {
                                TextButton(onClick = {
                                    supertonicStore.delete()
                                    if (settings.provider == "supertonic") { settings.provider = "system"; provider = "system" }
                                    supertonicMessage = "The shared Supertonic model and all its speakers were deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
                if (!supertonicStore.isInstalled()) Text("Supertonic downloads automatically when you first play a voice.")

                Text("Kokoro · 54 built-in voices", style = MaterialTheme.typography.titleMedium)
                Text("Choose a language to browse its voices.")
                Box {
                    var kokoroBrowseLanguageExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { kokoroBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(java.util.Locale.forLanguageTag(kokoroLanguage).getDisplayName())
                    }
                    DropdownMenu(expanded = kokoroBrowseLanguageExpanded, onDismissRequest = { kokoroBrowseLanguageExpanded = false }) {
                        kokoroLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                kokoroLanguage = code
                                kokoroVoiceId = KokoroVoices.all.firstOrNull { it.locale == code }?.id ?: kokoroVoiceId
                                kokoroBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                kokoroLanguageVoices.forEach { item ->
                    val sid = KokoroVoices.all.indexOfFirst { it.id == item.id }
                    Card(onClick = { kokoroVoiceId = item.id; settings.kokoroVoiceId = item.id; playLocalVoiceSample("kokoro:${item.id}", item.locale) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(item.label, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                kokoroVoiceId = item.id
                                settings.kokoroVoiceId = item.id
                                playLocalVoiceSample("kokoro:${item.id}", item.locale)
                            }) { Text("Play") }
                            if (kokoroStore.isInstalled()) {
                                TextButton(onClick = {
                                    kokoroStore.delete()
                                    if (settings.provider == "kokoro") { settings.provider = "system"; provider = "system" }
                                    kokoroMessage = "The shared Kokoro model and all its voices were deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
                if (!kokoroStore.isInstalled()) Text("Kokoro downloads automatically when you first play a voice.")

                Text("Piper · Download individual voices", style = MaterialTheme.typography.titleMedium)
                Text("Choose a language and play any voice. Its model downloads only when you first use it.")
                Box {
                    var piperBrowseLanguageExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { piperBrowseLanguageExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (piperLanguage.isBlank()) "Choose language" else java.util.Locale.forLanguageTag(piperLanguage).getDisplayName())
                    }
                    DropdownMenu(expanded = piperBrowseLanguageExpanded, onDismissRequest = { piperBrowseLanguageExpanded = false }) {
                        piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code
                                piperBrowseLanguageExpanded = false
                            })
                        }
                    }
                }
                languageVoices.forEach { model ->
                    val installed = piperStore.isInstalled(model)
                    val languageFolder = java.util.Locale.forLanguageTag(model.locale).getDisplayLanguage(java.util.Locale.ENGLISH)
                    Card(onClick = { piperVoiceId = model.id; settings.piperVoiceId = model.id; playLocalVoiceSample("piper:${model.id}", model.locale) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(model.name, style = MaterialTheme.typography.titleMedium)
                            Text("${model.languageName} · ${model.quality} quality · ${model.sizeLabel}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    piperVoiceId = model.id
                                    settings.piperVoiceId = model.id
                                    playLocalVoiceSample("piper:${model.id}", model.locale)
                                }) { Text("Test") }
                                Text(if (installed) "Downloaded" else "First playback downloads and prepares this voice automatically.")
                            }
                        }
                    }
                }
                Text(piperMessage)
                if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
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
                                                else -> systemLanguage
                                            }
                                            testEngine?.setLanguage(java.util.Locale.forLanguageTag(selectedLocale))
                                            val selectedVoiceName = when (provider) {
                                                "piper" -> "piper:$piperVoiceId"
                                                "kokoro" -> "kokoro:$kokoroVoiceId"
                                                "pocket" -> "pocket:custom"
                                                "supertonic" -> "supertonic:$supertonicVoiceSid"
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            Text("Choose your voice", style = MaterialTheme.typography.titleLarge)
            Text("Select a voice engine, language and speaker.")
            Text("Voice engine", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { ttsMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "piper" -> "Piper — Offline"
                        "kokoro" -> "Kokoro — Offline"
                        "pocket" -> "Pocket TTS — Personal voice"
                        "supertonic" -> "Supertonic 3 — Multilingual offline"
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
                    DropdownMenuItem(text = { Text("Pocket TTS — Personal voice") }, onClick = {
                        ttsMenuExpanded = false
                        if (voiceSamples.hasSample()) {
                            provider = "pocket"; settings.provider = "pocket"
                        } else {
                            settingsTab = false
                            generateVoiceTab = true
                            pocketMessage = "First add a permitted voice recording. The offline model downloads the first time you use the voice."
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

            Text("Language", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = provider != "piper" || piperLanguages.isNotEmpty()) {
                    Text(when (provider) {
                        "pocket" -> "English (United States)"
                        "supertonic" -> java.util.Locale.forLanguageTag(supertonicLanguage).getDisplayName()
                        "kokoro" -> kokoroLanguages.firstOrNull { it == kokoroLanguage }?.let {
                            java.util.Locale.forLanguageTag(it).getDisplayName()
                        } ?: "Choose Kokoro language"
                        "piper" -> piperLanguages.firstOrNull { it == piperLanguage }
                            ?.let { java.util.Locale.forLanguageTag(it).getDisplayName() } ?: "Loading available languages"
                        else -> java.util.Locale.forLanguageTag(systemLanguage).getDisplayName()
                    })
                }
                DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                    when (provider) {
                        "pocket" -> DropdownMenuItem(text = { Text("English (United States)") }, onClick = { languageMenuExpanded = false })
                        "supertonic" -> supertonicLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                supertonicLanguage = code
                                settings.supertonicLanguage = code
                                languageMenuExpanded = false
                            })
                        }
                        "kokoro" -> kokoroLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                kokoroLanguage = code
                                kokoroVoiceId = KokoroVoices.all.firstOrNull { it.locale == code }?.id ?: kokoroVoiceId
                                languageMenuExpanded = false
                            })
                        }
                        "piper" -> piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code; languageMenuExpanded = false
                                val choices = piperVoices.filter { it.locale == code }
                                if (choices.none { it.id == piperVoiceId }) piperVoiceId = choices.firstOrNull()?.id.orEmpty()
                            })
                        }
                        else -> systemLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                systemLanguage = code
                                settings.systemLanguage = code
                                systemVoices.firstOrNull { it.locale.toLanguageTag() == code }?.let {
                                    settings.systemVoiceName = it.name
                                }
                                languageMenuExpanded = false
                            })
                        }
                    }
                }
            }

            Text("Voice", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { voiceMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = provider != "piper" || (languageVoices.isNotEmpty() && !piperBusy)) {
                    Text(when (provider) {
                        "pocket" -> settings.pocketVoiceName.ifBlank { "My Voice" }
                        "supertonic" -> "Speaker ${supertonicVoiceSid + 1}"
                        "kokoro" -> KokoroVoices.all.firstOrNull { it.id == kokoroVoiceId }?.label ?: "Choose Kokoro voice"
                        "piper" -> languageVoices.firstOrNull { it.id == piperVoiceId }?.let {
                            "${it.name} — ${it.quality}, ${it.sizeLabel}"
                        } ?: "Choose offline voice"
                        else -> selectedSystemVoices.firstOrNull { it.name == settings.systemVoiceName }?.name
                            ?: selectedSystemVoices.firstOrNull()?.name ?: "Choose installed voice"
                    })
                }
                DropdownMenu(expanded = voiceMenuExpanded, onDismissRequest = { voiceMenuExpanded = false }) {
                    when (provider) {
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
                                    voiceMenuExpanded = false
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (supertonicStore.isInstalled()) {
                                            supertonicVoiceSid = sid
                                            settings.supertonicVoiceSid = sid
                                            playLocalVoiceSample("supertonic:$sid", supertonicLanguage)
                                        } else {
                                            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                                "https://k2-fsa.github.io/sherpa/onnx/tts/all/English/supertonic-3-en.html#speaker-$sid"
                                            )))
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
                                    if (kokoroStore.isInstalled()) {
                                        settings.kokoroVoiceId = item.id
                                        provider = "kokoro"; settings.provider = "kokoro"
                                        kokoroMessage = "Kokoro is ready for offline speech."
                                    } else {
                                        kokoroVoiceId = item.id; settings.kokoroVoiceId = item.id; provider = "kokoro"; settings.provider = "kokoro"
                                    }
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (kokoroStore.isInstalled()) {
                                            kokoroVoiceId = item.id
                                            settings.kokoroVoiceId = item.id
                                            playLocalVoiceSample("kokoro:${item.id}", item.locale)
                                        } else {
                                            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                                "https://k2-fsa.github.io/sherpa/onnx/tts/all/Chinese-English/kokoro-multi-lang-v1_0.html#speaker-$sid"
                                            )))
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
                                    piperVoiceId = item.id; settings.piperVoiceId = item.id; provider = "piper"; settings.provider = "piper"
                                },
                                trailingIcon = {
                                    TextButton(onClick = {
                                        if (piperStore.isInstalled(item)) {
                                            piperVoiceId = item.id
                                            settings.piperVoiceId = item.id
                                            playLocalVoiceSample("piper:${item.id}", item.locale)
                                        } else {
                                            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                                "https://k2-fsa.github.io/sherpa/onnx/tts/all/$folder/vits-piper-${item.id}.html"
                                            )))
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
            if (provider == "pocket") {
                Text("Your personal voice is generated on this phone. The recording is not sent to an online service.")
            }
            if (provider == "supertonic") {
                Text("Supertonic 3 supports 31 languages and 10 built-in speakers. Download once, then use the voices offline.")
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
                Text("No voices are available from this phone service yet. You can add voices in your phone's speech settings.")
                OutlinedButton(onClick = { startActivity(Intent("com.android.settings.TTS_SETTINGS")) },
                    modifier = Modifier.fillMaxWidth()) { Text("Open phone speech settings") }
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
            OutlinedTextField(
                value = rateInput,
                onValueChange = { value ->
                    rateInput = value.filter { it.isDigit() || it == '.' }
                    rateInput.toFloatOrNull()?.let { number ->
                        rate = number.coerceIn(0.5f, 3f)
                        settings.setRateForVoice(activeVoiceKey, rate)
                    }
                },
                label = { Text("Speech rate (0.5 to 3.0)") },
                supportingText = { Text("Enter a number. Example: 1.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = speechRateMode == "custom" && customRateEnabled,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pitchInput,
                onValueChange = { value ->
                    pitchInput = value.filter { it.isDigit() || it == '.' }
                    pitchInput.toFloatOrNull()?.let { number ->
                        pitch = number.coerceIn(0.5f, 2f)
                        settings.setPitchForVoice(activeVoiceKey, pitch)
                    }
                },
                label = { Text("Voice pitch (0.5 to 2.0)") },
                supportingText = { Text("Enter a number. Example: 1.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = customPitchEnabled,
                modifier = Modifier.fillMaxWidth()
            )
            if (speechRateMode == "talkback") Text("Speech rate follows the rate requested by TalkBack. Change this in Settings to enable custom voice speed.")
            if (provider == "piper" || provider == "kokoro") Text("You can save different speed and pitch settings for each downloaded voice in the Downloads tab.")
                }
            }
            }
          }
          NavigationBar {
              NavigationBarItem(
                  selected = !settingsTab && !generateVoiceTab && !downloadsTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; downloadsTab = false },
                  icon = { Text("TTS") },
                  label = { Text("Voice") }
              )
              NavigationBarItem(
                  selected = generateVoiceTab,
                  onClick = { settingsTab = false; generateVoiceTab = true; downloadsTab = false },
                  icon = { Text("VOICE") },
                  label = { Text("My Voice") }
              )
              NavigationBarItem(
                  selected = downloadsTab,
                  onClick = { settingsTab = false; generateVoiceTab = false; downloadsTab = true },
                  icon = { Text("DL") },
                  label = { Text("Downloads") }
              )
              NavigationBarItem(
                  selected = settingsTab,
                  onClick = { settingsTab = true; generateVoiceTab = false; downloadsTab = false },
                  icon = { Text("SET") },
                  label = { Text("Settings") }
              )
          }
        }

        if (showKokoroVoiceSettings) {
            AlertDialog(
                onDismissRequest = { showKokoroVoiceSettings = false },
                title = { Text("Kokoro voice settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Selected voice: $kokoroVoiceId")
                        Text("Language: " + java.util.Locale.forLanguageTag(KokoroVoices.all.firstOrNull { it.id == kokoroVoiceId }?.locale ?: "en-US").getDisplayName())
                        Text("These settings are saved for this voice. Turn on custom speed or pitch in Settings to use them.")
                        OutlinedTextField(value = voiceRateText, onValueChange = { voiceRateText = it.filter { ch -> ch.isDigit() || ch == '.' }; voiceRateText.toFloatOrNull()?.let { voiceRateEdit = it.coerceIn(0.5f, 2f) } }, label = { Text("Speech rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        OutlinedTextField(value = voicePitchText, onValueChange = { voicePitchText = it.filter { ch -> ch.isDigit() || ch == '.' }; voicePitchText.toFloatOrNull()?.let { voicePitchEdit = it.coerceIn(0.7f, 1.4f) } }, label = { Text("Pitch") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        settings.setRateForVoice(kokoroVoiceId, voiceRateText.toFloatOrNull()?.coerceIn(0.5f, 2f) ?: voiceRateEdit)
                        settings.setPitchForVoice(kokoroVoiceId, voicePitchText.toFloatOrNull()?.coerceIn(0.7f, 1.4f) ?: voicePitchEdit)
                        showKokoroVoiceSettings = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showKokoroVoiceSettings = false }) { Text("Cancel") } }
            )
        }
        if (selectedDownloadedVoice != null) {
            AlertDialog(
                onDismissRequest = { selectedDownloadedVoice = null },
                title = { Text("${selectedDownloadedVoice?.name} voice settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Language: ${selectedDownloadedVoice?.languageName}")
                        Text("These settings apply only to this downloaded voice. Enable custom rate or pitch in Settings to use these values.")
                        OutlinedTextField(value = voiceRateText, onValueChange = { voiceRateText = it.filter { ch -> ch.isDigit() || ch == '.' }; voiceRateText.toFloatOrNull()?.let { voiceRateEdit = it.coerceIn(0.5f, 2f) } }, label = { Text("Speech rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        OutlinedTextField(value = voicePitchText, onValueChange = { voicePitchText = it.filter { ch -> ch.isDigit() || ch == '.' }; voicePitchText.toFloatOrNull()?.let { voicePitchEdit = it.coerceIn(0.7f, 1.4f) } }, label = { Text("Pitch") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        selectedDownloadedVoice?.let { model ->
                            settings.setRateForVoice(model.id, voiceRateText.toFloatOrNull()?.coerceIn(0.5f, 2f) ?: voiceRateEdit)
                            settings.setPitchForVoice(model.id, voicePitchText.toFloatOrNull()?.coerceIn(0.7f, 1.4f) ?: voicePitchEdit)
                        }
                        selectedDownloadedVoice = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { selectedDownloadedVoice = null }) { Text("Cancel") } }
            )
        }
        if (pendingPiperVoice != null) {
            val candidate = pendingPiperVoice!!
            AlertDialog(
                onDismissRequest = { if (!piperBusy) pendingPiperVoice = null },
                title = { Text("Preview before downloading") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(candidate.name)
                        Text("${candidate.languageName} · ${candidate.quality} quality · ${candidate.sizeLabel}")
                        Text("Listen to the published sample for this voice before downloading it.")
                        if (piperBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(piperMessage)
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !piperBusy,
                        onClick = {
                            piperBusy = true
                            piperMessage = "Downloading ${candidate.name}..."
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { runCatching { piperStore.download(candidate) } }
                                result.onSuccess {
                                    piperVoiceId = candidate.id
                                    settings.piperVoiceId = candidate.id
                                    provider = "piper"
                                    settings.provider = "piper"
                                    piperMessage = "${candidate.name} is downloaded and selected."
                                    pendingPiperVoice = null
                                }.onFailure {
                                    piperMessage = "This voice could not be downloaded. Please check your connection and available storage."
                                }
                                piperBusy = false
                            }
                        }
                    ) { Text("Download voice") }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            enabled = !piperBusy,
                            onClick = {
                                val folder = java.util.Locale.forLanguageTag(candidate.locale).getDisplayLanguage(java.util.Locale.ENGLISH)
                                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                    "https://k2-fsa.github.io/sherpa/onnx/tts/all/$folder/vits-piper-${candidate.id}.html"
                                )))
                            }
                        ) { Text("Test sample") }
                        TextButton(onClick = { pendingPiperVoice = null }, enabled = !piperBusy) { Text("Cancel") }
                    }
                }
            )
        }
        if (pendingKokoroVoiceId.isNotBlank()) {
            val candidate = KokoroVoices.all.first { it.id == pendingKokoroVoiceId }
            AlertDialog(
                onDismissRequest = { if (!kokoroBusy) pendingKokoroVoiceId = "" },
                title = { Text("Preview before downloading") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(candidate.label)
                        Text(java.util.Locale.forLanguageTag(candidate.locale).getDisplayName())
                        Text("Listen to the published sample for this voice before downloading the voice pack.")
                        if (kokoroBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(kokoroMessage)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !kokoroBusy, onClick = {
                        kokoroBusy = true
                        kokoroMessage = "Downloading the Kokoro model (about 295 MB)..."
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { kokoroStore.download() } }
                            result.onSuccess {
                                settings.kokoroVoiceId = candidate.id
                                kokoroVoiceId = candidate.id
                                provider = "kokoro"
                                settings.provider = "kokoro"
                                kokoroMessage = "Kokoro is downloaded and ready for offline speech."
                                pendingKokoroVoiceId = ""
                            }.onFailure {
                                kokoroMessage = "Kokoro voices could not be downloaded. Please check your connection and available storage."
                            }
                            kokoroBusy = false
                        }
                    }) { Text("Download voice") }
                },
                dismissButton = {
                    Row {
                        TextButton(enabled = !kokoroBusy, onClick = {
                            val sid = KokoroVoices.all.indexOfFirst { it.id == candidate.id }
                            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                                "https://k2-fsa.github.io/sherpa/onnx/tts/all/Chinese-English/kokoro-multi-lang-v1_0.html#speaker-$sid"
                            )))
                        }) { Text("Test sample") }
                        TextButton(enabled = !kokoroBusy, onClick = { pendingKokoroVoiceId = "" }) { Text("Cancel") }
                    }
                }
            )
        }

        if (infoPage.isNotBlank()) {
            AlertDialog(
                onDismissRequest = { infoPage = "" },
                title = { Text(infoPage) },
                text = {
                    Text(when (infoPage) {
                        "About Us" -> "Nexus TTS helps you listen to text with phone voices and downloadable voices that can work offline. Developed by Kuldeep Kumar Yadav. Operated by Kuldeep Digital Services."
                        "Privacy Policy" -> "Your choices and downloaded voices stay on this phone. Your personal voice recording stays inside the app and is not uploaded. Some phone voice services may use an internet connection and send the text to their provider. Avoid speaking private information through a voice service that works online."
                        else -> "Use only voices that you own or are allowed to use. Each voice may have its own usage conditions. Downloaded voices can be removed from the Downloads screen."
                    })
                },
                confirmButton = { TextButton(onClick = { infoPage = "" }) { Text("Close") } }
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
    private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        var expanded by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (checked) "On" else "Off")
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("On") }, onClick = { onChange(true); expanded = false })
                    DropdownMenuItem(text = { Text("Off") }, onClick = { onChange(false); expanded = false })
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
