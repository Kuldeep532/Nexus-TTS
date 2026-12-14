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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = Settings(this)
        val installedEngines = packageManager
            .queryIntentServices(Intent("android.intent.action.TTS_SERVICE"), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }

        setContent {
            MaterialTheme {
                Surface {
                    SettingsScreen(settings, installedEngines)
                }
            }
        }
    }

    @Composable
    private fun SettingsScreen(settings: Settings, installedEngines: List<Pair<String, String>>) {
        var provider by remember { mutableStateOf(settings.provider) }
        var voice by remember { mutableStateOf(settings.edgeVoice) }
        var engine by remember { mutableStateOf(settings.systemEngine) }
        var rate by remember { mutableFloatStateOf(settings.rate) }
        var pitch by remember { mutableFloatStateOf(settings.pitch) }
        var volume by remember { mutableFloatStateOf(settings.volume) }
        var blockEmojis by remember { mutableStateOf(settings.blockEmojis) }
        var blockSymbols by remember { mutableStateOf(settings.blockSymbols) }
        var replacements by remember { mutableStateOf(settings.replacements) }
        var testEngine by remember { mutableStateOf<TextToSpeech?>(null) }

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

            Text("Voice source", style = MaterialTheme.typography.titleMedium)
            ChoiceRow("Microsoft neural voices (online)", provider == "edge") {
                provider = "edge"
                settings.provider = "edge"
            }
            ChoiceRow("Installed phone engine", provider == "system") {
                provider = "system"
                settings.provider = "system"
            }

            if (provider == "edge") {
                Text("Microsoft voice", style = MaterialTheme.typography.titleMedium)
                Voices.edge.forEach { item ->
                    ChoiceRow(item.label, voice == item.name) {
                        voice = item.name
                        settings.edgeVoice = item.name
                    }
                }
            } else {
                Text("Installed engine", style = MaterialTheme.typography.titleMedium)
                if (installedEngines.isEmpty()) {
                    Text("No other text-to-speech engine was found on this phone.")
                } else {
                    installedEngines.forEach { (packageName, label) ->
                        ChoiceRow(label, engine == packageName) {
                            engine = packageName
                            settings.systemEngine = packageName
                        }
                    }
                }
            }

            SliderSetting("Speech rate", rate, 0.5f..3f) {
                rate = it
                settings.rate = it
            }
            SliderSetting("Pitch", pitch, 0.5f..2f) {
                pitch = it
                settings.pitch = it
            }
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
