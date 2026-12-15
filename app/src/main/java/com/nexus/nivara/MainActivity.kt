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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val NivaraLight = lightColorScheme(
    primary = Color(0xFF245B8F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E7FA),
    onPrimaryContainer = Color(0xFF0B2948),
    secondary = Color(0xFF526579),
    background = Color(0xFFF5F8FC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EEF5),
    onSurface = Color(0xFF182331),
    onSurfaceVariant = Color(0xFF465565)
)

private val NivaraDark = darkColorScheme(
    primary = Color(0xFFA7C9F2),
    onPrimary = Color(0xFF103354),
    primaryContainer = Color(0xFF294B70),
    onPrimaryContainer = Color(0xFFD5E7FA),
    secondary = Color(0xFFB8C9DB),
    background = Color(0xFF101923),
    surface = Color(0xFF172330),
    surfaceVariant = Color(0xFF263544),
    onSurface = Color(0xFFE4ECF4),
    onSurfaceVariant = Color(0xFFC0CBD7)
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
    var themeChoice by remember {
        mutableStateOf(preferences.getString("theme", "system") ?: "system")
    }
    val darkTheme = when (themeChoice) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    var selectedTab by remember { mutableStateOf("Today") }

    MaterialTheme(colorScheme = if (darkTheme) NivaraDark else NivaraLight) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar {
                        listOf("Today", "Journal", "Calendar", "Settings").forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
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
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "NIVARA",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (selectedTab) {
                                "Today" -> "Your day, in balance."
                                "Journal" -> "Your private journal"
                                "Calendar" -> "Your personal calendar"
                                else -> "Your preferences"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Private by nature. Designed around you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (selectedTab == "Settings") {
                        SectionCard(title = "Appearance", description = "Choose how Nivara looks on this device.") {
                            listOf("system" to "Use device setting", "light" to "Light", "dark" to "Dark").forEach { (value, label) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                    OutlinedButton(onClick = {
                                        themeChoice = value
                                        preferences.edit().putString("theme", value).apply()
                                    }) {
                                        Text(if (themeChoice == value) "Selected" else "Choose")
                                    }
                                }
                            }
                        }
                        SectionCard(
                            title = "Privacy comes first",
                            description = "Nivara is being built around on-device storage and user control. No account or online health profile is required."
                        )
                        SectionCard(
                            title = "About Nivara",
                            description = "A personal wellness space for adults of all genders. Optional cycle tracking will remain a private, user-controlled feature."
                        )
                    } else {
                        SectionCard(
                            title = when (selectedTab) {
                                "Today" -> "A calmer way to check in"
                                "Journal" -> "A space that belongs to you"
                                else -> "Understand your patterns"
                            },
                            description = when (selectedTab) {
                                "Today" -> "Your personal wellness tools will live here. Nothing is shared unless you choose to export it."
                                "Journal" -> "Private notes and daily reflections will be stored on this device."
                                else -> "A clear view of your personal entries, reminders and patterns."
                            }
                        )
                        SectionCard(
                            title = "Built for privacy",
                            description = "No AI, no mandatory sign-in and no cloud account. Calculations and reminders are designed to work on your device."
                        )
                        SectionCard(
                            title = "Your control",
                            description = "You will be able to review, change and export your own information. Sensitive features will always be optional."
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nivara is a personal wellness companion, not a medical device or a substitute for professional care.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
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
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content?.invoke()
        }
    }
}
