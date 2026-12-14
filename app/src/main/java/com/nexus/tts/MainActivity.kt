package com.nexus.tts

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
        val installedEngines = packageManager
            .queryIntentServices(Intent("android.intent.action.TTS_SERVICE"), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }

        setContent {
            MaterialTheme {
                Surface {
                    SettingsScreen(settings, installedEngines, piperCatalog, piperStore)
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen(settings: Settings, installedEngines: List<Pair<String, String>>, piperCatalog: SherpaPiperCatalog, piperStore: SherpaPiperModelStore) {
        val scope = rememberCoroutineScope()
        var provider by remember { mutableStateOf(settings.provider) }
        var voice by remember { mutableStateOf(settings.edgeVoice) }
        var edgeLanguage by remember { mutableStateOf(Voices.edge.firstOrNull { it.name == settings.edgeVoice }?.locale ?: "en-US") }
        var engine by remember { mutableStateOf(settings.systemEngine) }
        var rate by remember { mutableFloatStateOf(settings.rate) }
        var pitch by remember { mutableFloatStateOf(settings.pitch) }
        var volume by remember { mutableFloatStateOf(settings.volume) }
        var blockEmojis by remember { mutableStateOf(settings.blockEmojis) }
        var blockSymbols by remember { mutableStateOf(settings.blockSymbols) }
        var replacements by remember { mutableStateOf(settings.replacements) }
        var testEngine by remember { mutableStateOf<TextToSpeech?>(null) }
        var piperVoices by remember { mutableStateOf(emptyList<SherpaPiperVoice>()) }
        var piperLanguage by remember { mutableStateOf("") }
        var piperVoiceId by remember { mutableStateOf(settings.piperVoiceId) }
        var languageMenuExpanded by remember { mutableStateOf(false) }
        var voiceMenuExpanded by remember { mutableStateOf(false) }
        var ttsMenuExpanded by remember { mutableStateOf(false) }
        var advancedExpanded by remember { mutableStateOf(false) }
        var piperBusy by remember { mutableStateOf(false) }
        var piperMessage by remember { mutableStateOf("Loading offline voice list...") }

        LaunchedEffect(Unit) {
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
                piperMessage = it.message ?: "The offline voice list could not be loaded."
            }
        }

        val piperLanguages = piperVoices.map { it.locale }.distinct().sorted()
        val languageVoices = piperVoices.filter { it.locale == piperLanguage }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Nexus TTS", style = MaterialTheme.typography.headlineMedium)

            Button(
                onClick = { startActivity(Intent("com.android.settings.TTS_SETTINGS")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open text-to-speech settings")
            }

            Text("1. TTS", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { ttsMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(when (provider) {
                        "piper" -> "Piper — Offline"
                        "system" -> "Installed phone engine"
                        else -> "Online voices — unofficial service"
                    })
                }
                DropdownMenu(expanded = ttsMenuExpanded, onDismissRequest = { ttsMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Piper — Offline") }, onClick = {
                        provider = "piper"; settings.provider = "piper"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Installed phone engine (Microsoft, if officially installed)") }, onClick = {
                        provider = "system"; settings.provider = "system"; ttsMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Online voices — unofficial service") }, onClick = {
                        provider = "edge"; settings.provider = "edge"; ttsMenuExpanded = false
                    })
                }
            }

            Text("2. Language", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { languageMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = provider != "piper" || piperLanguages.isNotEmpty()) {
                    Text(when (provider) {
                        "piper" -> piperLanguages.firstOrNull { it == piperLanguage }
                            ?.let { java.util.Locale.forLanguageTag(it).getDisplayName() } ?: "Loading offline languages"
                        "edge" -> Voices.edge.firstOrNull { it.name == voice }?.let {
                            java.util.Locale.forLanguageTag(it.locale).getDisplayName()
                        } ?: "English (United States)"
                        else -> "Manage in phone TTS settings"
                    })
                }
                DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                    when (provider) {
                        "piper" -> piperLanguages.forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                piperLanguage = code; languageMenuExpanded = false
                                val choices = piperVoices.filter { it.locale == code }
                                if (choices.none { it.id == piperVoiceId }) piperVoiceId = choices.firstOrNull()?.id.orEmpty()
                            })
                        }
                        "edge" -> Voices.edge.map { it.locale }.distinct().forEach { code ->
                            DropdownMenuItem(text = { Text(java.util.Locale.forLanguageTag(code).getDisplayName()) }, onClick = {
                                edgeLanguage = code
                                voice = Voices.edge.firstOrNull { it.locale == code }?.name ?: voice
                                settings.edgeVoice = voice; languageMenuExpanded = false
                            })
                        }
                        else -> DropdownMenuItem(text = { Text("Open phone language and voice settings") }, onClick = {
                            languageMenuExpanded = false
                            startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                        })
                    }
                }
            }

            Text("3. Voice", style = MaterialTheme.typography.titleMedium)
            Box {
                OutlinedButton(onClick = { voiceMenuExpanded = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = provider != "piper" || (languageVoices.isNotEmpty() && !piperBusy)) {
                    Text(when (provider) {
                        "piper" -> languageVoices.firstOrNull { it.id == piperVoiceId }?.let {
                            "${it.name} — ${it.quality}, ${it.sizeLabel}"
                        } ?: "Choose offline voice"
                        "edge" -> Voices.edge.firstOrNull { it.name == voice }?.label ?: "Choose online voice"
                        else -> installedEngines.firstOrNull { it.first == engine }?.second ?: "Use phone engine voice"
                    })
                }
                DropdownMenu(expanded = voiceMenuExpanded, onDismissRequest = { voiceMenuExpanded = false }) {
                    when (provider) {
                        "piper" -> languageVoices.forEach { item ->
                            DropdownMenuItem(text = { Text("${item.name}, ${item.quality} quality, ${item.sizeLabel}") }, onClick = {
                                voiceMenuExpanded = false; piperBusy = true; piperMessage = "Preparing ${item.name}..."
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { runCatching { piperStore.download(item) } }
                                    result.onSuccess {
                                        piperVoiceId = item.id; settings.piperVoiceId = item.id
                                        provider = "piper"; settings.provider = "piper"
                                        piperMessage = "${item.name} is downloaded and selected."
                                    }.onFailure { piperMessage = it.message ?: "This voice could not be downloaded." }
                                    piperBusy = false
                                }
                            })
                        }
                        "edge" -> Voices.edge.filter { it.locale == edgeLanguage }.forEach { item ->
                            DropdownMenuItem(text = { Text(item.label) }, onClick = {
                                voice = item.name; settings.edgeVoice = item.name; voiceMenuExpanded = false
                            })
                        }
                        else -> installedEngines.forEach { (packageName, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                engine = packageName; settings.systemEngine = packageName; voiceMenuExpanded = false
                            })
                        }
                    }
                }
            }
            if (provider == "piper") {
                Text(piperMessage)
                if (piperBusy) CircularProgressIndicator()
            }
            if (provider == "system") {
                Text("The selected phone engine manages its own downloaded languages and individual voices.")
                OutlinedButton(onClick = { startActivity(Intent("com.android.settings.TTS_SETTINGS")) },
                    modifier = Modifier.fillMaxWidth()) { Text("Manage phone languages and voices") }
            }

            Text("Speech controls", style = MaterialTheme.typography.titleMedium)
            SliderSetting("Speech rate", rate, 0.5f..3f) {
                rate = it
                settings.rate = it
            }
            SliderSetting("Pitch", pitch, 0.5f..2f) {
                pitch = it
                settings.pitch = it
            }
            if (provider == "piper") {
                Text("Piper voices currently use their natural pitch. This pitch control applies to the other voice sources.")
            }
            TextButton(onClick = { advancedExpanded = !advancedExpanded }) {
                Text(if (advancedExpanded) "Hide advanced settings" else "Advanced settings")
            }
            if (advancedExpanded) {
                SliderSetting("Volume", volume, 0f..1f) {
                    volume = it
                    settings.volume = it
                }
                SettingSwitch("Block emojis", blockEmojis) {
                blockEmojis = it
                settings.blockEmojis = it
            }
                SettingSwitch("Skip symbols", blockSymbols) {
                    blockSymbols = it
                    settings.blockSymbols = it
                }

                OutlinedTextField(
                value = replacements,
                onValueChange = {
                    replacements = it
                    settings.replacements = it
                },
                label = { Text("Pronunciation replacements") },
                supportingText = {
                    Text("Enter one rule per line in this format: word=replacement")
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

                Button(
                onClick = {
                    testEngine?.shutdown()
                    testEngine = TextToSpeech(this@MainActivity, { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            testEngine?.speak(
                                "This is Nexus TTS. Speech test.",
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "nexus-tts-test"
                            )
                        }
                    }, packageName)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Test voice")
                }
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
    private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.width(12.dp))
            Text(label, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                modifier = Modifier.semantics { contentDescription = label }
            )
        }
    }

    @Composable
    private fun SliderSetting(
        label: String,
        value: Float,
        range: ClosedFloatingPointRange<Float>,
        onChange: (Float) -> Unit
    ) {
        Column {
            Text(label + ": " + "%.2f".format(value))
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                modifier = Modifier.semantics { contentDescription = label }
            )
        }
    }
}
