package com.nexus.nivara

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexus.nivara.data.EncryptedWellnessStore
import com.nexus.nivara.data.WellnessEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val NivaraLight = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF245B8F),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFD5E7FA),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0B2948),
    secondary = androidx.compose.ui.graphics.Color(0xFF526579),
    background = androidx.compose.ui.graphics.Color(0xFFF5F8FC),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE8EEF5),
    onSurface = androidx.compose.ui.graphics.Color(0xFF182331),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF465565)
)

private val NivaraDark = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFFA7C9F2),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF103354),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF294B70),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFD5E7FA),
    secondary = androidx.compose.ui.graphics.Color(0xFFB8C9DB),
    background = androidx.compose.ui.graphics.Color(0xFF101923),
    surface = androidx.compose.ui.graphics.Color(0xFF172330),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF263544),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE4ECF4),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFC0CBD7)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NivaraApp() }
    }
}

@Composable
private fun NivaraApp() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("nivara_preferences", android.content.Context.MODE_PRIVATE)
    }
    val store = remember { EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin")) }
    val scope = rememberCoroutineScope()

    var themeChoice by remember {
        mutableStateOf(preferences.getString("theme", "system") ?: "system")
    }
    val darkTheme = when (themeChoice) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    var selectedTab by remember { mutableStateOf("Today") }
    var entries by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Okay") }
    var energy by remember { mutableStateOf(3f) }
    var sleepHours by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            entries = withContext(Dispatchers.IO) { store.readAll() }
        } catch (_: Exception) {
            message = "Your private information could not be opened. It has not been replaced."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(entries) {
        entries.firstOrNull { it.date == LocalDate.now().toString() }?.let { today ->
            mood = today.mood
            energy = today.energy.toFloat().coerceIn(1f, 5f)
            sleepHours = today.sleepHours
            notes = today.notes
        }
    }

    MaterialTheme(colorScheme = if (darkTheme) NivaraDark else NivaraLight) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar {
                        listOf("Today", "Journal", "Calendar", "Settings").forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab; message = "" },
                                icon = {},
                                label = { Text(tab) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("NIVARA", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            when (selectedTab) {
                                "Today" -> "Your day, in balance."
                                "Journal" -> "Your private journal"
                                "Calendar" -> "Your wellness history"
                                else -> "Your preferences"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Private by nature. Designed around you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (isLoading) {
                        CircularProgressIndicator()
                        Text("Opening your private information.")
                    } else {
                        when (selectedTab) {
                            "Today" -> {
                                SectionCard("Daily check-in", "Record only what you choose. Your entry is encrypted on this device.") {
                                    Text("How are you feeling?", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        listOf("Low", "Okay", "Good", "Great").forEach { option ->
                                            FilterChip(selected = mood == option, onClick = { mood = option }, label = { Text(option) })
                                        }
                                    }
                                    Text("Energy level: ${energy.toInt()} out of 5")
                                    Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..5f, steps = 3)
                                    OutlinedTextField(
                                        value = sleepHours,
                                        onValueChange = { value -> if (value.length <= 5 && value.all { it.isDigit() || it == '.' }) sleepHours = value },
                                        label = { Text("Sleep hours (optional)") },
                                        supportingText = { Text("Enter a value from 0 to 24, for example 7.5") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = notes,
                                        onValueChange = { if (it.length <= 3000) notes = it },
                                        label = { Text("Notes for today (optional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 3
                                    )
                                    Button(
                                        onClick = {
                                            isSaving = true
                                            message = ""
                                            val entry = WellnessEntry(
                                                date = LocalDate.now().toString(),
                                                mood = mood,
                                                energy = energy.toInt(),
                                                sleepHours = sleepHours,
                                                notes = notes.trim()
                                            )
                                            scope.launch {
                                                try {
                                                    withContext(Dispatchers.IO) { store.save(entry) }
                                                    entries = withContext(Dispatchers.IO) { store.readAll() }
                                                    message = "Your check-in was saved securely on this device."
                                                } catch (_: Exception) {
                                                    message = "Your check-in could not be saved. Your previous entries have been kept."
                                                } finally {
                                                    isSaving = false
                                                }
                                            }
                                        },
                                        enabled = !isSaving && isSleepInputValid(sleepHours),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (isSaving) "Saving securely…" else "Save today's check-in")
                                    }
                                }
                                entries.firstOrNull { it.date == LocalDate.now().toString() }?.let { entry ->
                                    EntryCard(entry = entry, onDelete = {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) { store.delete(entry.date) }
                                                entries = withContext(Dispatchers.IO) { store.readAll() }
                                                message = "Today's entry was deleted."
                                            } catch (_: Exception) {
                                                message = "The entry could not be deleted."
                                            }
                                        }
                                    })
                                }
                            }
                            "Journal" -> {
                                if (entries.isEmpty()) EmptyCard("Your journal is ready", "Your saved daily notes will appear here.")
                                entries.forEach { entry ->
                                    EntryCard(entry = entry, onDelete = {
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) { store.delete(entry.date) }
                                                entries = withContext(Dispatchers.IO) { store.readAll() }
                                                message = "Entry deleted."
                                            } catch (_: Exception) {
                                                message = "The entry could not be deleted."
                                            }
                                        }
                                    })
                                }
                            }
                            "Calendar" -> {
                                SectionCard("Your history", "A simple list of the days you have recorded.") {
                                    if (entries.isEmpty()) Text("No entries yet.")
                                    entries.forEach { entry ->
                                        Text("${formatDate(entry.date)} — ${entry.mood}, energy ${entry.energy}/5",
                                            style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                            "Settings" -> {
                                SectionCard("Appearance", "Choose how Nivara looks on this device.") {
                                    listOf("system" to "Use device setting", "light" to "Light", "dark" to "Dark").forEach { (value, label) ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                            OutlinedButton(onClick = {
                                                themeChoice = value
                                                preferences.edit().putString("theme", value).apply()
                                            }) { Text(if (themeChoice == value) "Selected" else "Choose") }
                                        }
                                    }
                                }
                                SectionCard("Privacy and security", "Daily check-ins are encrypted with a key protected by Android on this device. Nivara does not require an account, send health entries to a server or use AI.")
                                SectionCard("About Nivara", "A personal wellness space for adults of all genders. Cycle tracking will be optional and separate from the general wellness tools.")
                            }
                        }
                    }

                    if (message.isNotBlank()) {
                        Text(message, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Nivara is a personal wellness companion, not a medical device or a substitute for professional care.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryCard(entry: WellnessEntry, onDelete: () -> Unit) {
    SectionCard(formatDate(entry.date), "Mood: ${entry.mood}  •  Energy: ${entry.energy} out of 5") {
        if (entry.sleepHours.isNotBlank()) Text("Sleep: ${entry.sleepHours} hours")
        if (entry.notes.isNotBlank()) Text(entry.notes)
        TextButton(onClick = onDelete) { Text("Delete this entry") }
    }
}

@Composable
private fun EmptyCard(title: String, description: String) {
    SectionCard(title, description)
}

@Composable
private fun SectionCard(
    title: String,
    description: String,
    content: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content?.invoke()
        }
    }
}

private fun isSleepInputValid(value: String): Boolean {
    if (value.isBlank()) return true
    val hours = value.toDoubleOrNull() ?: return false
    return hours in 0.0..24.0
}

private fun formatDate(value: String): String = try {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()))
} catch (_: Exception) {
    value
}
