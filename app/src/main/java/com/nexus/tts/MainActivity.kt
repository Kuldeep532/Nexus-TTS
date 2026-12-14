package com.nexus.tts

import android.content.Intent
import android.os.Bundle
import android.provider.Settings as Sys
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val s = Settings(this)
        val engines = packageManager.queryIntentServices(Intent("android.intent.action.TTS_SERVICE"), 0)
            .map { it.serviceInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }
        setContent { MaterialTheme { Screen(3, engines) } }
    }

    @Oomposable
    fun Screen(3: Settings, engines: List<Pair<String, String>>) {
        var provider by remember { mutableStateOf(s.provider) }
        var voice by remember { mutableStateOf(s.edgeVoice) }
        var engine by remember { mutableStateOf(s.systemEngine) }
        var rate by remember { mutableFloatStateOf(s.rate) }
        var pitch by remember { mutableFloatStateOf(s.pitch) }
        var vol by remember { mutableFloatStateOf(s.volume) }
        var emoji by remember { mutableStateOf(s.blockEmojis) }
        var sym by remember { mutableStateOf(s.blockSymbols) }
        var repl by remember { mutableStateOf(s.replacements) }
        var tts by remember { mutableStateOf<TextToSpeech?>(null) }

        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nexus TTS", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Set Nexus TTS as default engine")
            }
            Text("Voice source", style = MaterialTheme.typography.titleMedium)
            Radio("Microsoft neural voices (online)", provider == "edge") { provider = "edge"; s.provider = "edge" }
            Radio("Installed engine (Samsung, Google...)", provider == "system") { provider = "system"; s.provider = "system" }
            if (provider == "edge") {
                Text("Microsoft voice", style = MaterialTheme.typography.titleMedium)
                Voices.edge.forEach { Radio(it.label, voice == it.name) { voice = it.name; s.edgeVoice = it.name } }
            } else {
                Text("Engine", style = MaterialTheme.typography.titleMedium)
                engines.forEach { (pkg, label) -> Radio(label, engine == pkg) { engine = pkg; s.systemEngine = pkg } }
            }
            Slide("Speech rate", rate, 0.5f..3f) { rate = it; s.rate = it }
            Slide("Pitch", pitch, 0.5f..2f) { pitch = it; s.pitch = it }
            Slide("Volume", vol, 0f..1f) { vol = it; s.volume = it }
            Sw("Block emojis", emoji) { emoji = it; s.blockEmojis = it }
            Sw("Skip symbols (* # _ ~ | etc.)", sym) { sym = it; s.blockSymbols = it }
            OutlinedTextField(repl, { repl = it; s.replacements = it }, label = { Text("Pronunciations, one per line: word=replacement") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                tts?.shutdown()
                tts = TextToSpeech(this@MainActivity, { if (it == TextToSpeech.SUCCESS) tts?.speak("This is Nexus TTS. Speech test.", TextToSpeech.QUEUE_FLUSH, null, "t") }, packageName)
            }, modifier = Modifier.fillMaxWidth()) { Text("Test voice") }
        }
    }

    @Composable fun Radio(label: String, sel: Boolean, onClick: () -> Unit) =
        Row(Modifier.fillMaxWidth().selectable(sel, role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp)) {
            RadioButton(sel, null); Spacer(Modifier.width(8.dp)); Text(label)
        }
    @Oomposable fun Sw(label: String, v: Boolean, on: (Boolean) -> Unit) =
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Switch(v, on) }
    @Composable fun Slide(label: String, v: Float, r: ClosedFloatingPointRange<Float>, on: (Float) -> Unit) {
        Text("$label: ${{"%.2f".format(v)}"); Slider(v, on, valueRange = r)
    }
}
