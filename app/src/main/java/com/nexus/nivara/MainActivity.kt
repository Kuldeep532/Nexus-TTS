package com.nexus.nivara

import android.os.Bundle
import android.app.Activity
import android.app.TimePickerDialog
import java.io.ByteArrayOutputStream
import java.io.InputStream
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.nexus.nivara.reminders.ReminderScheduler
import com.nexus.nivara.audio.NivaraSoundEffects
import com.nexus.nivara.security.AppLockManager
import com.nexus.nivara.logic.CycleCalculator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.nexus.nivara.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LightColors = lightColorScheme(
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
private val DarkColors = darkColorScheme(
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

private enum class Screen(val title: String) {
    PROFILE_SETUP("Set up your profile"), PROFILE("Your profile"),
    HOME("Nivara"), HEALTH_GUIDE("Health guide"), PREGNANCY("Pregnancy support"), RECORDS("Records"), INSIGHTS("Symptom insights"), VISIT_SUMMARY("Doctor visit summary"), CHECK_IN("Daily check-in"),
    CYCLE("Cycle tracking"), SYMPTOMS("Symptoms"), CALENDAR("Cycle calendar"), CYCLE_GUIDE("Cycle guide"), JOURNAL("Private journal"),
    REMINDERS("Reminders"), REPORTS("Reports"), SETTINGS("Settings"), JOURNAL_EDIT("Edit journal entry"),
    PRIVACY_POLICY("Privacy Policy"), TERMS_AND_CONDITIONS("Terms and Conditions"), ABOUT("About Us")
}

private fun showBiometricUnlock(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onUnavailable: (String) -> Unit
) {
    try {
        // Android 11 and newer support weak biometrics together with device
        // credentials. Older versions use strong biometrics to avoid an
        // unsupported authenticator combination.
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_STRONG
        }
        val availability = BiometricManager.from(activity).canAuthenticate(authenticators)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnavailable("Set up fingerprint, face unlock or a screen lock in your phone settings, then try again.")
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) onUnavailable("Authentication was not completed. Please try again.")
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Nivara")
            .setSubtitle(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                    "Use your fingerprint, face unlock or phone screen lock."
                else "Use your fingerprint to unlock Nivara."
            )
            .setAllowedAuthenticators(authenticators)
            .apply {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    setNegativeButtonText("Cancel")
                }
            }
            .build()
        prompt.authenticate(promptInfo)
    } catch (_: Exception) {
        onUnavailable("Biometric confirmation could not be opened. Your profile can still be saved without app protection.")
    }
}

private fun showBiometricEnableConfirmation(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onUnavailable: (String) -> Unit
) {
    try {
        val authenticator = BIOMETRIC_WEAK
        if (BiometricManager.from(activity).canAuthenticate(authenticator) != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnavailable("Set up fingerprint or face unlock on your phone before turning this on.")
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) onUnavailable("We couldn't confirm your fingerprint. Please try again.")
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Turn on app protection")
            .setSubtitle("Touch your fingerprint sensor to confirm.")
            .setAllowedAuthenticators(authenticator)
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(promptInfo)
    } catch (_: Exception) {
        onUnavailable("Fingerprint confirmation couldn't be opened. Biometric protection is still off.")
    }
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReportManager.install(applicationContext)
        NivaraSoundEffects.initialize(applicationContext)
        setContent { NivaraApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NivaraApp() {
    val context = LocalContext.current
    val lockManager = remember { AppLockManager(context) }
    var locked by remember { mutableStateOf(lockManager.isEnabled()) }
    var lockEnabled by remember { mutableStateOf(lockManager.isEnabled()) }
    var biometricEnabled by remember { mutableStateOf(lockManager.isBiometricEnabled()) }
    var pinEnabled by remember { mutableStateOf(lockManager.hasPin()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && lockManager.isEnabled()) locked = true
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val preferences = remember { context.getSharedPreferences("nivara_preferences", android.content.Context.MODE_PRIVATE) }
    val store = remember { EncryptedWellnessStore(context.filesDir.resolve("private_wellness.bin")) }
    val scope = rememberCoroutineScope()
    var theme by remember { mutableStateOf(preferences.getString("theme", "system") ?: "system") }
    val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var editingEntry by remember { mutableStateOf<WellnessEntry?>(null) }
    var wellness by remember { mutableStateOf<List<WellnessEntry>>(emptyList()) }
    var cycles by remember { mutableStateOf<List<CycleRecord>>(emptyList()) }
    var symptoms by remember { mutableStateOf<List<SymptomRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var savingProfile by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var showExitConfirmation by remember { mutableStateOf(false) }

    fun updateScheduledPeriodReminder(records: List<CycleRecord>, userProfile: UserProfile?) {
        ReminderScheduler.updatePeriodReminder(context, records, userProfile)
    }

    fun refresh() {
        scope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    val records = Triple(store.readAll(), store.readCycles(), store.readSymptoms())
                    records to store.readProfile()
                }
                wellness = data.first.first
                cycles = data.first.second
                symptoms = data.first.third
                profile = data.second
                if (profile == null) screen = Screen.PROFILE_SETUP
                updateScheduledPeriodReminder(cycles, profile)
            } catch (_: Exception) {
                notice = "Your information is unavailable. Please try again."
            }
        }
    }


    fun persistProfile(updated: UserProfile) {
        if (savingProfile) return
        savingProfile = true
        val isFirstSetup = profile == null
        val initialCycle = updated.lastPeriodStart.takeIf { isFirstSetup && it.isNotBlank() }?.let { date ->
            CycleRecord(
                date = date,
                event = "start",
                flow = "Not recorded",
                notes = "Added during profile setup"
            )
        }
        scope.launch {
            try {
                // Save once to encrypted storage. Do not immediately reopen the
                // encrypted file during first-run setup; the successful atomic write
                // is the save confirmation and the UI can continue safely.
                withContext(Dispatchers.IO) {
                    store.saveProfile(updated, initialCycle)
                }
                // Do not re-read unrelated health records after saving the profile.
                // A failure in an unrelated read must never send first-time users
                // back to setup after their profile has already been written.
                if (initialCycle != null && cycles.none {
                    it.event == "start" && it.date == initialCycle.date
                }) {
                    cycles = (cycles + initialCycle).sortedByDescending { it.date }
                }
                profile = updated
                // Complete the profile flow as soon as the encrypted save is verified.
                // Optional reminder setup must never keep a saved profile on the setup screen.
                screen = if (isFirstSetup) Screen.HOME else Screen.SETTINGS
                notice = if (isFirstSetup) "Your profile is ready. Welcome to Nivara."
                    else "Your changes have been saved."
                runCatching {
                    val reminderPreferences = context.getSharedPreferences(
                        "nivara_reminder_preferences",
                        android.content.Context.MODE_PRIVATE
                    )
                    if (updated.remindersEnabled) {
                        reminderPreferences.edit()
                            .putBoolean("period_reminder_enabled", true)
                            .putInt("period_reminder_days", updated.reminderDaysBefore)
                            .apply()
                    } else {
                        reminderPreferences.edit()
                            .putBoolean("period_reminder_enabled", false)
                            .apply()
                        ReminderScheduler.cancel(context)
                    }
                    updateScheduledPeriodReminder(cycles, updated)
                }
                runCatching { NivaraSoundEffects.playConfirmation() }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notice = "We couldn't save your profile. Please try again. Your existing information has been kept."
            } finally {
                savingProfile = false
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val data = withContext(Dispatchers.IO) {
                val records = Triple(store.readAll(), store.readCycles(), store.readSymptoms())
                records to store.readProfile()
            }
            wellness = data.first.first
            cycles = data.first.second
            symptoms = data.first.third
            profile = data.second
            if (profile == null) screen = Screen.PROFILE_SETUP
            updateScheduledPeriodReminder(cycles, profile)
        } catch (_: Exception) {
            notice = "Your information is unavailable. Please try again."
        } finally { loading = false }
    }
    BackHandler(enabled = !locked) {
        if (screen != Screen.HOME && screen != Screen.PROFILE_SETUP) {
            when (screen) {
                Screen.JOURNAL_EDIT -> { screen = Screen.JOURNAL; editingEntry = null }
                Screen.HEALTH_GUIDE -> screen = Screen.HOME
                Screen.PREGNANCY -> screen = Screen.RECORDS
                Screen.PROFILE, Screen.PRIVACY_POLICY, Screen.TERMS_AND_CONDITIONS, Screen.ABOUT -> screen = Screen.SETTINGS
                else -> screen = Screen.HOME
            }
            notice = ""
        } else {
            showExitConfirmation = true
        }
    }

    fun updateBiometricProtection(enabled: Boolean) {
        if (!enabled) {
            lockManager.setBiometricEnabled(false)
            biometricEnabled = false
            lockEnabled = pinEnabled
            if (!lockEnabled) locked = false
            notice = "Biometric protection is off."
            return
        }
        val activity = context as? FragmentActivity
        if (activity == null) {
            notice = "Please close and reopen Nivara, then try again."
            return
        }
        val available = try {
            BiometricManager.from(activity).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            false
        }
        if (!available) {
            notice = "Set up fingerprint or face unlock on your phone before turning this on."
            return
        }
        showBiometricEnableConfirmation(
            activity,
            onSuccess = {
                lockManager.setBiometricEnabled(true)
                biometricEnabled = true
                lockEnabled = true
                notice = "Biometric protection is on. Nivara will ask for confirmation when you open it."
                runCatching { NivaraSoundEffects.playConfirmation() }
            },
            onUnavailable = { notice = it }
        )
    }

    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
            Scaffold(
                modifier = if (locked) Modifier.clearAndSetSemantics {} else Modifier,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (profile != null && !loading && !locked && screen != Screen.PROFILE_SETUP) {
                        TopAppBar(
                            title = {
                                Text(
                                    screen.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1
                                )
                            },
                            navigationIcon = {
                                if (screen != Screen.HOME) {
                                    IconButton(onClick = {
                                        when (screen) {
                                            Screen.JOURNAL_EDIT -> { screen = Screen.JOURNAL; editingEntry = null }
                                            Screen.HEALTH_GUIDE -> screen = Screen.HOME
                                            Screen.PREGNANCY -> screen = Screen.RECORDS
                                            Screen.PROFILE, Screen.PRIVACY_POLICY, Screen.TERMS_AND_CONDITIONS, Screen.ABOUT -> screen = Screen.SETTINGS
                                            else -> screen = Screen.HOME
                                        }
                                        notice = ""
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            },
                            actions = { }
                        )
                    }
                },
                bottomBar = {
                    if (profile != null && !loading && !locked && screen != Screen.PROFILE_SETUP) {
                        val recordsSelected = screen in setOf(
                            Screen.RECORDS, Screen.CHECK_IN, Screen.CYCLE, Screen.SYMPTOMS,
                            Screen.CALENDAR, Screen.CYCLE_GUIDE, Screen.JOURNAL,
                            Screen.JOURNAL_EDIT, Screen.REMINDERS, Screen.REPORTS, Screen.PREGNANCY, Screen.INSIGHTS, Screen.VISIT_SUMMARY
                        )
                        NavigationBar {
                            NavigationBarItem(
                                selected = screen == Screen.HOME || screen == Screen.HEALTH_GUIDE,
                                onClick = { screen = Screen.HOME; notice = "" },
                                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                label = { Text("Home") }
                            )
                            NavigationBarItem(
                                selected = recordsSelected,
                                onClick = { screen = Screen.RECORDS; notice = "" },
                                icon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                                label = { Text("Records") }
                            )
                            NavigationBarItem(
                                selected = screen == Screen.SETTINGS || screen == Screen.PROFILE ||
                                    screen == Screen.PRIVACY_POLICY || screen == Screen.TERMS_AND_CONDITIONS ||
                                    screen == Screen.ABOUT,
                                onClick = { screen = Screen.SETTINGS; notice = "" },
                                icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                label = { Text("Settings") }
                            )
                        }
                    }
                }
            ) { padding ->
                Column(
                    Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (loading) {
                        CircularProgressIndicator()
                        Text("Please wait.")
                    } else when (screen) {
                        Screen.PROFILE_SETUP, Screen.PROFILE -> ProfileSetupScreen(
                            existing = profile,
                            firstRun = screen == Screen.PROFILE_SETUP,
                            biometricEnabled = biometricEnabled,
                            onBiometricToggle = { updateBiometricProtection(it) },
                            saving = savingProfile,
                            onSave = { updated ->
                                persistProfile(updated)
                            }
                        )
                        Screen.RECORDS -> RecordsScreen(
                            wellness = wellness,
                            cycles = cycles,
                            symptoms = symptoms,
                            pregnancyModeEnabled = profile?.pregnancyModeEnabled == true,
                            onOpen = { screen = it; notice = "" }
                        )
                        Screen.HEALTH_GUIDE -> HealthGuideScreen()
                        Screen.PREGNANCY -> PregnancyScreen(profile)
                        Screen.HOME -> HomeScreen(
                            profileName = profile?.displayName.orEmpty(),
                            onOpen = { screen = it; notice = "" },
                            today = wellness.firstOrNull { it.date == LocalDate.now().toString() },
                            lastPeriod = cycles.firstOrNull { it.event == "start" },
                            pregnancyModeEnabled = profile?.pregnancyModeEnabled == true
                        )
                        Screen.CHECK_IN -> CheckInScreen(
                            existing = wellness.firstOrNull { it.date == LocalDate.now().toString() },
                            saving = saving,
                            onSave = { entry ->
                                saving = true
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { store.save(entry.copy(notes = OfflineMessageTemplates.withDescription(OfflineMessageTemplates.dailyCheckIn(entry.mood, entry.energy, entry.sleepHours), entry.notes))) }
                                        refresh(); notice = "Your check-in is saved."; NivaraSoundEffects.playConfirmation()
                                    } catch (_: Exception) { notice = "Your check-in was not saved. Please try again." }
                                    finally { saving = false }
                                }
                            }
                        )
                        Screen.CYCLE -> CycleScreen(cycles, profile?.usualCycleLength, profile?.pregnancyModeEnabled == true, saving, { record ->
                            saving = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { store.saveCycle(record.copy(notes = OfflineMessageTemplates.withDescription(OfflineMessageTemplates.cycle(record.event), record.notes))) }
                                    refresh(); notice = "Your period record is saved."; NivaraSoundEffects.playConfirmation()
                                } catch (_: Exception) { notice = "Your period record was not saved. Please try again." }
                                finally { saving = false }
                            }
                        }, { record ->
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { store.deleteCycle(record.date, record.event) }
                                    refresh(); notice = "The cycle record has been deleted."; NivaraSoundEffects.playConfirmation()
                                } catch (_: Exception) { notice = "This record was not deleted. Please try again." }
                            }
                        })
                        Screen.SYMPTOMS -> SymptomsScreen(symptoms, saving, { record ->
                            saving = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { store.saveSymptoms(record.copy(notes = OfflineMessageTemplates.withDescription(OfflineMessageTemplates.symptoms(record.symptoms, record.severity), record.notes))) }
                                    refresh(); notice = "Your symptom is saved."; NivaraSoundEffects.playConfirmation()
                                } catch (_: Exception) { notice = "Your symptom was not saved. Please try again." }
                                finally { saving = false }
                            }
                        }, { record ->
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { store.deleteSymptoms(record.date) }
                                    refresh(); notice = "The symptom record has been deleted."; NivaraSoundEffects.playConfirmation()
                                } catch (_: Exception) { notice = "This symptom was not deleted. Please try again." }
                            }
                        })
                        Screen.CALENDAR -> CalendarScreen(cycles, symptoms)
                        Screen.CYCLE_GUIDE -> CycleGuideScreen()
                        Screen.JOURNAL -> JournalScreen(
                            entries = wellness,
                            onAddSentence = { sentence ->
                                val today = LocalDate.now().toString()
                                val existing = wellness.firstOrNull { it.date == today }
                                val updated = if (existing != null) {
                                    existing.copy(notes = listOf(existing.notes, sentence).filter { it.isNotBlank() }.joinToString("\\n"))
                                } else {
                                    WellnessEntry(today, "Not recorded", 3, "", sentence, 0)
                                }
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { store.save(updated) }
                                        refresh()
                                        notice = "Your sentence has been saved."
                                        NivaraSoundEffects.playConfirmation()
                                    } catch (_: Exception) {
                                        notice = "Your sentence was not saved. Please try again."
                                    }
                                }
                            },
                            onEdit = { entry -> editingEntry = entry; screen = Screen.JOURNAL_EDIT },
                            onDelete = { entry ->
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { store.deleteJournalNote(entry.date) }
                                        refresh(); notice = "The journal entry has been deleted."; NivaraSoundEffects.playConfirmation()
                                    } catch (_: Exception) { notice = "This note was not deleted. Please try again." }
                                }
                            }
                        )
                        Screen.JOURNAL_EDIT -> editingEntry?.let { entry ->
                            JournalEditScreen(
                                entry = entry,
                                saving = saving,
                                onCancel = { editingEntry = null; screen = Screen.JOURNAL },
                                onSave = { updated ->
                                    saving = true
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { store.save(updated) }
                                            refresh()
                                            editingEntry = null
                                            screen = Screen.JOURNAL
                                            notice = "Your journal entry has been updated."
                                            NivaraSoundEffects.playConfirmation()
                                        } catch (_: Exception) {
                                            notice = "Your note was not updated. Please try again."
                                        } finally { saving = false }
                                    }
                                }
                            )
                        }
                        Screen.REMINDERS -> profile?.let { currentProfile ->
                            RemindersScreen(cycles, currentProfile, onProfileChange = { persistProfile(it) })
                        }
                        Screen.REPORTS -> ReportsScreen(wellness, cycles, symptoms)
                        Screen.INSIGHTS -> InsightsScreen(wellness, symptoms)
                        Screen.VISIT_SUMMARY -> VisitSummaryScreen(wellness, cycles, symptoms)
                        Screen.PRIVACY_POLICY -> PrivacyPolicyScreen()
                        Screen.TERMS_AND_CONDITIONS -> TermsAndConditionsScreen()
                        Screen.ABOUT -> AboutNivaraScreen()
                        Screen.SETTINGS -> SettingsScreen(
                            profile = profile,
                            onEditProfile = { screen = Screen.PROFILE },
                            onProfileUpdate = { persistProfile(it) },
                            onOpenInfo = { screen = it },
                            theme = theme,
                            onTheme = { theme = it; preferences.edit().putString("theme", it).apply() },
                            lockEnabled = lockEnabled,
                            biometricEnabled = biometricEnabled,
                            pinEnabled = pinEnabled,
                            store = store,
                            onDataChanged = { refresh() },
                            onSetPin = { pin ->
                                lockManager.setPin(pin)
                                pinEnabled = true
                                lockEnabled = true
                                notice = "Your password is ready as another unlock option."
                                NivaraSoundEffects.playConfirmation()
                            },
                            onDisablePin = { pin ->
                                val valid = lockManager.verifyPin(pin)
                                if (valid) {
                                    lockManager.clearPin()
                                    pinEnabled = false
                                    lockEnabled = biometricEnabled
                                    notice = if (biometricEnabled) "Your password has been removed. Biometric unlock remains on." else "Your app lock has been turned off."
                                    NivaraSoundEffects.playConfirmation()
                                }
                                valid
                            }
                        )
                    }
                    if (notice.isNotBlank()) Text(notice, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })

                }
            }
            if (showExitConfirmation) {
                AlertDialog(
                    onDismissRequest = { showExitConfirmation = false },
                    title = { Text("Do you want to close this app?") },
                    text = { Text("Your saved information will remain on this phone.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showExitConfirmation = false
                            (context as? Activity)?.finish()
                        }) { Text("Close") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showExitConfirmation = false }) { Text("Cancel") }
                    }
                )
            }
            if (locked) {
                AppLockScreen(
                    biometricEnabled = biometricEnabled,
                    pinEnabled = pinEnabled,
                    onBiometric = {
                        val activity = context as? FragmentActivity
                        if (activity == null) notice = "Please reopen Nivara and try again."
                        else showBiometricUnlock(
                            activity,
                            onSuccess = { locked = false; notice = "" },
                            onUnavailable = { notice = it }
                        )
                    },
                    onVerify = { pin ->
                        val valid = lockManager.verifyPin(pin)
                        if (valid) { locked = false; notice = "" }
                        valid
                    }
                )
            }
            }
        }
    }
}

@Composable
private fun RecordsScreen(
    wellness: List<WellnessEntry>,
    cycles: List<CycleRecord>,
    symptoms: List<SymptomRecord>,
    pregnancyModeEnabled: Boolean,
    onOpen: (Screen) -> Unit
) {
    Section("Your records", "A summary of information you have saved.") {
        Text("Daily check-ins: ${wellness.size}")
        Text("Journal entries: ${wellness.count { it.notes.isNotBlank() }}")
        Text("Cycle records: ${cycles.size}")
        Text("Symptom records: ${symptoms.size}")
        if (wellness.isEmpty() && cycles.isEmpty() && symptoms.isEmpty()) {
            Text("Your saved records will appear here after your first entry.")
        }
    }
}

@Composable
private fun HomeScreen(profileName: String, onOpen: (Screen) -> Unit, today: WellnessEntry?, lastPeriod: CycleRecord?, pregnancyModeEnabled: Boolean) {
    Section("Welcome, " + profileName, "Your personal wellness space.") {
        Text(if (today == null) "Your daily check-in is ready when you are." else "Today's check-in is saved.")
        Text(if (lastPeriod == null) "Start by recording a period date whenever you are ready." else "Latest recorded period start: " + formatDate(lastPeriod.date) + ".")
    }
    FeatureButton("Daily check-in", "Record mood, energy, sleep and personal notes.", Screen.CHECK_IN, onOpen)
    FeatureButton("Cycle tracking", "Record period dates and view approximate calendar estimates.", Screen.CYCLE, onOpen)
    FeatureButton("Symptoms", "Record and review symptoms.", Screen.SYMPTOMS, onOpen)
    FeatureButton("Calendar", "View your recorded dates.", Screen.CALENDAR, onOpen)
    FeatureButton("Journal", "Write and review private notes.", Screen.JOURNAL, onOpen)
    FeatureButton("Reminders", "Manage private reminders.", Screen.REMINDERS, onOpen)
    FeatureButton("Reports", "Review summaries of your records.", Screen.REPORTS, onOpen)
    FeatureButton("Symptom insights", "Review patterns in symptoms, mood, energy and sleep.", Screen.INSIGHTS, onOpen)
    FeatureButton("Doctor visit summary", "Prepare a private summary for an appointment.", Screen.VISIT_SUMMARY, onOpen)
    FeatureButton("Cycle guide", "Learn about cycle records and estimates.", Screen.CYCLE_GUIDE, onOpen)
    FeatureButton("Health guide", "Read trusted health information offline.", Screen.HEALTH_GUIDE, onOpen)
    if (pregnancyModeEnabled) FeatureButton("Pregnancy support", "View pregnancy information and your approximate timeline.", Screen.PREGNANCY, onOpen)
}

@Composable
private fun FeatureButton(title: String, description: String, destination: Screen, onOpen: (Screen) -> Unit) {
    Card(
        onClick = { NivaraSoundEffects.playClick(); onOpen(destination) },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
@Composable
private fun CheckInScreen(existing: WellnessEntry?, saving: Boolean, onSave: (WellnessEntry) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    var mood by remember(existing) { mutableStateOf(existing?.mood ?: "Okay") }
    var energy by remember(existing) { mutableStateOf((existing?.energy ?: 3).toFloat().coerceIn(1f, 5f)) }
    var sleep by remember(existing) { mutableStateOf(existing?.sleepHours ?: "") }
    var waterServings by remember(existing) { mutableIntStateOf(existing?.waterServings?.coerceIn(0, 20) ?: 0) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf("") }

    Section("Daily check-in", "Record how you are feeling today.") {
        Text(if (existing == null) "You have not added today's check-in yet." else "Today's check-in is saved.")
        Button(onClick = { showAddDialog = true; error = "" }, modifier = Modifier.fillMaxWidth()) {
            Text(if (existing == null) "Add Record" else "Update Record")
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { if (!saving) showAddDialog = false },
            title = { Text(if (existing == null) "Add daily check-in" else "Update daily check-in") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("How are you feeling today?")
                    ChoiceRow(listOf("Low", "Okay", "Good", "Great"), mood) { mood = it }
                    Text("Energy level: " + energy.toInt() + " out of 5")
                    Slider(
                        value = energy,
                        onValueChange = { energy = it },
                        valueRange = 1f..5f,
                        steps = 3,
                        modifier = Modifier.semantics {
                            contentDescription = "Energy level"
                            stateDescription = energy.toInt().toString() + " out of 5"
                        }
                    )
                    OutlinedTextField(
                        value = sleep,
                        onValueChange = { value -> if (value.length <= 5 && value.all { it.isDigit() || it == '.' }) sleep = value },
                        label = { Text("Sleep hours, optional") },
                        supportingText = { Text("Enter 0 to 24, for example 7.5") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text("Water servings today: $waterServings")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { waterServings = (waterServings - 1).coerceAtLeast(0) },
                            enabled = waterServings > 0,
                            modifier = Modifier.weight(1f)
                        ) { Text("Remove one") }
                        Button(
                            onClick = { waterServings = (waterServings + 1).coerceAtMost(20) },
                            enabled = waterServings < 20,
                            modifier = Modifier.weight(1f)
                        ) { Text("Add one") }
                    }
                    Text("Count your usual servings. This is a personal log, not a hydration target.")
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 3000) notes = it },
                        label = { Text("Personal notes, optional") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    if (!validSleep(sleep)) error = "Enter sleep hours from 0 to 24."
                    else {
                        onSave(WellnessEntry(LocalDate.now().toString(), mood, energy.toInt(), sleep, notes.trim(), waterServings))
                        showAddDialog = false
                    }
                }) { Text(if (saving) "Saving" else "Save record") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CycleScreen(
    records: List<CycleRecord>,
    usualCycleLength: Int?,
    pregnancyModeEnabled: Boolean,
    saving: Boolean,
    onSave: (CycleRecord) -> Unit,
    onDelete: (CycleRecord) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var flow by remember { mutableStateOf("Medium") }
    var contraception by remember { mutableStateOf("Not recorded") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var recordType by remember { mutableStateOf("Period start") }
    val starts = records.filter { it.event == "start" }.mapNotNull { parseDate(it.date) }
    val forecast = if (pregnancyModeEnabled) null else CycleCalculator.forecast(starts, usualCycleLength)
    val estimate = forecast?.nextPeriodStart

    Section("Cycle tracking", "Review your cycle dates and approximate calendar estimates.", isHeading = true) {
        Button(onClick = {
            date = LocalDate.now().toString()
            flow = "Medium"
            contraception = "Not recorded"
            notes = ""
            error = ""
            recordType = "Period start"
            showAddDialog = true
        }, modifier = Modifier.fillMaxWidth()) { Text("Add Record") }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { if (!saving) showAddDialog = false },
            title = { Text("Add cycle record") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DatePickerField("Period date", date) { date = it; error = "" }
                    ChoiceRow(
                        options = listOf("Period start", "Period end", "Spotting"),
                        selected = recordType,
                        onSelect = { recordType = it },
                        label = "Record type"
                    )
                    if (recordType != "Spotting") {
                        Text("Flow intensity")
                        ChoiceRow(listOf("Light", "Medium", "Heavy"), flow) { flow = it }
                        Text("Contraception use, optional")
                        ChoiceRow(
                            listOf("Not recorded", "Barrier method", "Hormonal method", "IUD", "Other", "Prefer not to say"),
                            contraception
                        ) { contraception = it }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 1000) notes = it },
                        label = { Text("Notes, optional") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    val parsed = parseDate(date)
                    val event = when (recordType) {
                        "Period end" -> "end"
                        "Spotting" -> "spotting"
                        else -> "start"
                    }
                    val precedingStart = parsed?.let { selected -> starts.lastOrNull { !it.isAfter(selected) } }
                    val nextStart = if (precedingStart == null) null else starts.firstOrNull { it.isAfter(precedingStart) }
                    when {
                        parsed == null || parsed.isAfter(LocalDate.now()) ->
                            error = "Choose a date that is today or earlier."
                        event == "end" && precedingStart == null ->
                            error = "Add a period start on or before this date first."
                        event == "end" && nextStart != null && !parsed.isBefore(nextStart) ->
                            error = "Choose an end date before the next period starts."
                        else -> {
                            onSave(CycleRecord(
                                date, event, if (event == "spotting") "Spotting" else flow,
                                notes.trim(), if (event == "spotting" || contraception == "Not recorded") "" else contraception
                            ))
                            showAddDialog = false
                        }
                    }
                }) { Text(if (saving) "Saving" else "Save record") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (pregnancyModeEnabled) {
        Section("Cycle estimates paused", "Pregnancy Mode is active.") {
            Text("Next-period, ovulation and fertile-window estimates are hidden while Pregnancy Mode is on. Your previously saved cycle records remain available.")
            Text("When you end Pregnancy Mode, period reminders stay off. You can decide later whether to turn them on again.")
        }
    } else {
        Section("Your cycle estimate", "These are rough calendar estimates, not medical advice or a way to prevent pregnancy.") {
            if (estimate == null) Text("Add a period start date to see an estimated next start date. Nivara uses your usual cycle length until enough dates are available.")
            else {
                Text("Estimated next period start: " + formatDate(estimate), style = MaterialTheme.typography.titleMedium)
                Text("Estimated ovulation date: " + formatDate(forecast!!.ovulationDate))
                Text("Estimated fertile window: " + formatDate(forecast.fertileWindowStart) + " to " + formatDate(forecast.fertileWindowEnd))
                Text("These dates are approximate calendar estimates only. Do not use them as contraception or for medical decisions.")
            }
        }
    }
    Section("Saved cycle records", "Your most recent entries appear first.") {
        if (records.isEmpty()) Text("No cycle records yet.")
        records.sortedByDescending { it.date }.forEach { item ->
            var confirmDelete by remember(item.date, item.event) { mutableStateOf(false) }
            Text(formatDate(item.date) + ". " + when (item.event) {
                "start" -> "Period started."
                "end" -> "Period ended."
                else -> "Spotting recorded."
            })
            if (item.event != "spotting") Text("Flow: " + item.flow + ".")
            if (item.contraception.isNotBlank()) Text("Contraception noted: " + item.contraception + ".")
            if (item.notes.isNotBlank()) Text(item.notes)
            TextButton(onClick = { confirmDelete = true }) { Text("Delete record for " + formatDate(item.date)) }
            if (confirmDelete) AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this cycle record?") },
                text = { Text("This removes the selected record from this phone. You cannot undo this.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete(item) }) { Text("Delete record") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun MultiSelectDropdown(
    label: String,
    options: List<String>,
    selected: Set<String>,
    onSelectionChanged: (Set<String>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val summary = if (selected.isEmpty()) "None selected" else selected.sorted().joinToString(", ")
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(
                    if (selected.isEmpty()) "Choose symptoms" else "${selected.size} selected",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (selected.isNotEmpty()) {
                    Text(summary, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 360.dp)
        ) {
            options.forEach { option ->
                val checked = option in selected
                DropdownMenuItem(
                    text = { Text(if (checked) "$option, selected" else option) },
                    leadingIcon = {
                        Checkbox(checked = checked, onCheckedChange = null)
                    },
                    onClick = {
                        onSelectionChanged(if (checked) selected - option else selected + option)
                    }
                )
            }
            DropdownMenuItem(text = { Text("Done") }, onClick = { expanded = false })
        }
    }
}

@Composable
private fun SymptomsScreen(
    records: List<SymptomRecord>,
    saving: Boolean,
    onSave: (SymptomRecord) -> Unit,
    onDelete: (SymptomRecord) -> Unit
) {
    val choices = listOf("Cramps", "Headache", "Bloating", "Back pain", "Breast tenderness", "Acne", "Fatigue", "Nausea", "Mood changes", "Cravings", "Dizziness", "Constipation", "Diarrhea", "Pelvic pain", "Other")
    var showAddDialog by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var severity by remember { mutableStateOf("Moderate") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Section("Symptom records", "Review symptoms you have chosen to record.", isHeading = true) {
        Button(onClick = {
            date = LocalDate.now().toString()
            selected = emptySet()
            severity = "Moderate"
            notes = ""
            error = ""
            showAddDialog = true
        }, modifier = Modifier.fillMaxWidth()) { Text("Add Record") }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { if (!saving) showAddDialog = false },
            title = { Text("Add symptom record") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DatePickerField("Symptom date", date) { date = it; error = "" }
                    MultiSelectDropdown(
                        label = "Symptoms",
                        options = choices,
                        selected = selected,
                        onSelectionChanged = { selected = it }
                    )
                    Text("How strong were the symptoms?")
                    ChoiceRow(listOf("Mild", "Moderate", "Severe"), severity) { severity = it }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 1500) notes = it },
                        label = { Text("Additional notes, optional") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    val parsed = parseDate(date)
                    when {
                        parsed == null || parsed.isAfter(LocalDate.now()) ->
                            error = "Choose a date that is today or earlier."
                        selected.isEmpty() && notes.isBlank() ->
                            error = "Choose at least one symptom or add a note."
                        else -> {
                            onSave(SymptomRecord(date, selected.toList(), severity, notes.trim()))
                            showAddDialog = false
                        }
                    }
                }) { Text(if (saving) "Saving" else "Save record") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    Section("Saved symptom records", "Your saved symptom entries appear here.") {
        if (records.isEmpty()) Text("No symptom records yet.")
        records.sortedByDescending { it.date }.forEach { record ->
            var confirmDelete by remember(record.date) { mutableStateOf(false) }
            Text(formatDate(record.date) + ". " + record.symptoms.joinToString().ifBlank { "Personal note" } + ". Severity: " + record.severity + ".")
            if (record.notes.isNotBlank()) Text(record.notes)
            TextButton(onClick = { confirmDelete = true }) { Text("Delete symptom record for " + formatDate(record.date)) }
            if (confirmDelete) AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this symptom record?") },
                text = { Text("This removes the selected entry from this phone. You cannot undo this.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete(record) }) { Text("Delete record") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun CalendarScreen(cycles: List<CycleRecord>, symptoms: List<SymptomRecord>) {
    var visibleMonth by remember { mutableStateOf(java.time.YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val cycleByDate = cycles.groupBy { it.date }
    val symptomsByDate = symptoms.groupBy { it.date }
    val firstDay = visibleMonth.atDay(1)
    val offset = firstDay.dayOfWeek.value - 1
    val totalSlots = ((offset + visibleMonth.lengthOfMonth() + 6) / 7) * 7
    val dates = (0 until totalSlots).map { slot ->
        val day = slot - offset + 1
        if (day in 1..visibleMonth.lengthOfMonth()) visibleMonth.atDay(day) else null
    }

    Section("Monthly calendar", "Choose a date to see the information saved for that day.", isHeading = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { NivaraSoundEffects.playClick(); 
                val target = visibleMonth.minusMonths(1)
                visibleMonth = target
                selectedDate = target.atDay(1)
            }, modifier = Modifier.weight(1f)) {
                Text("Previous month")
            }
            OutlinedButton(onClick = { NivaraSoundEffects.playClick(); 
                val target = visibleMonth.plusMonths(1)
                visibleMonth = target
                selectedDate = target.atDay(1)
            }, modifier = Modifier.weight(1f)) {
                Text("Next month")
            }
        }
        Text(visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
            style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").forEach { day ->
                Text(day.take(2), modifier = Modifier.weight(1f).semantics { contentDescription = day },
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        dates.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    } else {
                        val key = date.toString()
                        val dayCycles = cycleByDate[key].orEmpty()
                        val daySymptoms = symptomsByDate[key].orEmpty()
                        val spoken = buildString {
                            append(formatDate(date))
                            dayCycles.forEach { append(when (it.event) {
                                "start" -> ", period started"
                                "end" -> ", period ended"
                                else -> ", spotting recorded"
                            }) }
                            if (daySymptoms.isNotEmpty()) append(", symptoms recorded")
                            if (dayCycles.isEmpty() && daySymptoms.isEmpty()) append(", no records")
                        }
                        TextButton(
                            onClick = { NivaraSoundEffects.playClick();  selectedDate = date },
                            modifier = Modifier.weight(1f).height(48.dp)
                                .semantics {
                                    contentDescription = spoken
                                    stateDescription = if (selectedDate == date) "Selected date" else ""
                                }
                        ) {
                            Text(date.dayOfMonth.toString(),
                                fontWeight = if (dayCycles.isNotEmpty() || daySymptoms.isNotEmpty()) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        Section("Selected date", "Information saved for " + formatDate(selectedDate) + ".") {
            val key = selectedDate.toString()
            val dayCycles = cycleByDate[key].orEmpty()
            val daySymptoms = symptomsByDate[key].orEmpty()
            if (dayCycles.isEmpty() && daySymptoms.isEmpty()) Text("Nothing has been saved for this date yet.")
            dayCycles.forEach { record ->
                Text(when (record.event) {
                    "start" -> "Period started. Flow: " + record.flow + "."
                    "end" -> "Period ended. Flow: " + record.flow + "."
                    else -> "Spotting recorded."
                })
                if (record.contraception.isNotBlank()) Text("Contraception noted: " + record.contraception + ".")
                if (record.notes.isNotBlank()) Text(record.notes)
            }
            daySymptoms.forEach { record ->
                Text("Symptoms: " + record.symptoms.joinToString().ifBlank { "Personal note" } + ". Severity: " + record.severity + ".")
                if (record.notes.isNotBlank()) Text(record.notes)
            }
        }
    }

    Section("All saved dates", "Your cycle and symptom entries, in date order.") {
        val events = (cycles.map { Triple(it.date, when (it.event) { "start" -> "Period started"; "end" -> "Period ended"; else -> "Spotting recorded" }, if (it.event == "spotting") "" else it.flow + if (it.contraception.isBlank()) "" else ", contraception: " + it.contraception) } +
            symptoms.map { Triple(it.date, "Symptoms: " + it.symptoms.joinToString().ifBlank { "Note" }, it.severity) })
            .sortedByDescending { it.first }
        if (events.isEmpty()) Text("No cycle or symptom entries yet.")
        events.forEach { (date, label, detail) -> Text(formatDate(date) + ". " + label + ". " + detail + ".") }
    }
}

@Composable
private fun CycleGuideScreen() {
    Section("Understanding your cycle", "A simple guide to help you understand the dates and notes you record in Nivara.", isHeading = true) {
        Text("A menstrual cycle is counted from the first day of one period to the first day of the next period.")
        Text("Cycle length and bleeding patterns can vary from person to person and from one cycle to another.")
    }
    Section("What the cycle estimates mean", "Nivara uses your recorded period start dates and straightforward calendar calculations.") {
        Text("The next period date is estimated from the middle value of your recent usable cycle intervals.")
        Text("Ovulation and fertile-window dates are broad calendar estimates. Actual ovulation can happen earlier or later.")
        Text("These estimates are not reliable contraception. Do not use them to prevent pregnancy or make medical decisions.")
    }
    Section("Keeping useful records", "Small, consistent notes can help you describe patterns if you choose to discuss them with a healthcare professional.") {
        Text("Record the first and last day of bleeding as accurately as you can.")
        Text("Use the separate spotting option for bleeding that you do not want to record as a period start or end.")
        Text("Add symptoms, their severity and any notes that matter to you. You can edit saved symptom entries by loading them back into the form.")
    }
    Section("Your privacy", "Your records stay private. You can save a protected copy or delete them.") {
        Text("You can review your saved dates in the calendar, save a protected backup or delete your records in Settings.")
    }
    Section("When you need personal guidance", "This guide is general information, not a diagnosis or treatment plan.") {
        Text("If you are concerned about pain, bleeding, cycle changes or another symptom, speak with a qualified healthcare professional who can consider your personal situation.")
    }
}

@Composable
private fun JournalScreen(
    entries: List<WellnessEntry>,
    onAddSentence: (String) -> Unit,
    onEdit: (WellnessEntry) -> Unit,
    onDelete: (WellnessEntry) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var sentence by remember { mutableStateOf("") }
    Section("Private journal", "Your notes stay private on this phone.", isHeading = true) {
        Button(onClick = { sentence = ""; showAddDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Add Sentence")
        }
        if (entries.none { it.notes.isNotBlank() }) Text("Your saved sentences will appear here.")
        entries.filter { it.notes.isNotBlank() }.sortedByDescending { it.date }.forEach { entry ->
            var confirmDelete by remember(entry.date) { mutableStateOf(false) }
            Text(formatDate(entry.date), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(entry.notes)
            Button(onClick = { onEdit(entry) }, modifier = Modifier.fillMaxWidth()) {
                Text("Edit entry for " + formatDate(entry.date))
            }
            TextButton(onClick = { confirmDelete = true }) { Text("Delete entry for " + formatDate(entry.date)) }
            if (confirmDelete) AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this journal entry?") },
                text = { Text("This removes the selected journal entry from this phone. You cannot undo this.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; onDelete(entry) }) { Text("Delete entry") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
            )
        }
    }
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false; sentence = "" },
            title = { Text("Add a sentence") },
            text = {
                OutlinedTextField(
                    value = sentence,
                    onValueChange = { if (it.length <= 3000) sentence = it },
                    label = { Text("Write your sentence") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4
                )
            },
            confirmButton = {
                TextButton(enabled = sentence.isNotBlank(), onClick = {
                    onAddSentence(sentence.trim())
                    sentence = ""
                    showAddDialog = false
                }) { Text("Save sentence") }
            },
            dismissButton = {
                TextButton(onClick = { sentence = ""; showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun JournalEditScreen(
    entry: WellnessEntry,
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: (WellnessEntry) -> Unit
) {
    var notes by remember(entry.date, entry.notes) { mutableStateOf(entry.notes) }
    Section("Edit journal entry", "Update the private note saved for " + formatDate(entry.date) + ".", isHeading = true) {
        OutlinedTextField(
            value = notes,
            onValueChange = { if (it.length <= 3000) notes = it },
            label = { Text("Journal note") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 5
        )
        Button(onClick = { NivaraSoundEffects.playClick();  onSave(entry.copy(notes = notes.trim())) },
            enabled = !saving, modifier = Modifier.fillMaxWidth()) {
            Text(if (saving) "Saving..." else "Save changes")
        }
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
    }
}

@Composable
private fun ProfileSetupScreen(
    existing: UserProfile?,
    firstRun: Boolean,
    biometricEnabled: Boolean,
    onBiometricToggle: (Boolean) -> Unit,
    saving: Boolean,
    onSave: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    var displayName by remember(existing) { mutableStateOf(existing?.displayName.orEmpty()) }
    var cycleLength by remember(existing) { mutableStateOf((existing?.usualCycleLength ?: 28).toString()) }
    var periodLength by remember(existing) { mutableStateOf((existing?.usualPeriodLength ?: 5).toString()) }
    var includeLastPeriod by remember(existing) { mutableStateOf(existing?.lastPeriodStart?.isNotBlank() == true) }
    var lastPeriodStart by remember(existing) { mutableStateOf(existing?.lastPeriodStart?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()) }
    var remindersEnabled by remember(existing) { mutableStateOf(existing?.remindersEnabled ?: false) }
    var reminderDays by remember(existing) { mutableStateOf(existing?.reminderDaysBefore ?: 3) }
    val timeOptions = listOf("8:00 AM", "9:00 AM", "10:00 AM", "6:00 PM")
    var reminderTime by remember(existing) {
        mutableStateOf(existing?.let { formatReminderTime(it.reminderHour, it.reminderMinute) } ?: "9:00 AM")
    }
    var message by remember { mutableStateOf("") }
    var pendingProfile by remember { mutableStateOf<UserProfile?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val candidate = pendingProfile
        if (candidate != null) {
            onSave(if (granted) candidate else candidate.copy(remindersEnabled = false))
            message = if (granted) "" else "Your profile is saved. You can enable notifications later in your phone settings."
            pendingProfile = null
        }
    }

    Section(
        if (firstRun) "Create your private profile" else "Your personal details",
        if (firstRun) "Add a few details to set up Nivara. Your information stays private."
        else "Update the information Nivara uses for your personal cycle estimates and reminders.",
        isHeading = true
    ) {
        if (BuildConfig.DEBUG) {
            OutlinedButton(
                onClick = {
                    displayName = "Nivara Demo"
                    cycleLength = "29"
                    periodLength = "5"
                    includeLastPeriod = true
                    lastPeriodStart = LocalDate.now().minusDays(29).toString()
                    remindersEnabled = true
                    reminderDays = 3
                    reminderTime = "9:00 AM"
                    message = "Example details are filled in. You can change them before saving."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Fill example details") }
            Text("These are example details. Review them before saving.")
        }
        OutlinedButton(
            onClick = {
                displayName = existing?.displayName.orEmpty()
                cycleLength = (existing?.usualCycleLength ?: 28).toString()
                periodLength = (existing?.usualPeriodLength ?: 5).toString()
                includeLastPeriod = existing?.lastPeriodStart?.isNotBlank() == true
                lastPeriodStart = existing?.lastPeriodStart?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()
                remindersEnabled = existing?.remindersEnabled ?: false
                reminderDays = existing?.reminderDaysBefore ?: 3
                reminderTime = existing?.let { formatReminderTime(it.reminderHour, it.reminderMinute) } ?: "9:00 AM"
                message = if (existing == null) {
                    "The form has been reset to its starting values."
                } else {
                    "Your previously saved details have been loaded."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (existing == null) "Reset form" else "Load previously saved details") }
        Text("This reloads details already saved in Nivara. To restore a backup file, open Settings and choose Protected backup.")
        OutlinedTextField(
            value = displayName,
            onValueChange = { if (it.length <= 60) displayName = it },
            label = { Text("What should Nivara call you?") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = cycleLength,
            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) cycleLength = it },
            label = { Text("Usual cycle length in days") },
            supportingText = { Text("Use a number from 15 to 60. The initial default is 28 days.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = periodLength,
            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) periodLength = it },
            label = { Text("Usual period duration in days") },
            supportingText = { Text("Enter how many days your period usually lasts (2 to 10 days).") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(if (includeLastPeriod) "Last period start date" else "Last period start date is optional.")
        OutlinedButton(
            onClick = { NivaraSoundEffects.playClick();  includeLastPeriod = !includeLastPeriod },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (includeLastPeriod) "Remove last period date" else "Add last period date") }
        if (includeLastPeriod) {
            DatePickerField("Last period start date", lastPeriodStart) { lastPeriodStart = it }
        }
    }
    Section("Gentle reminders", "Would you like a little reminder before your expected date? You can choose when it arrives.") {
        OutlinedButton(
            onClick = { NivaraSoundEffects.playClick();  remindersEnabled = !remindersEnabled },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (remindersEnabled) "Period reminders: on" else "Period reminders: off") }
        if (remindersEnabled) {
            Text("How many days before the estimated date?")
            ChoiceRow(listOf("1 day", "2 days", "3 days", "5 days", "7 days"),
                if (reminderDays == 1) "1 day" else "$reminderDays days") {
                reminderDays = it.substringBefore(" ").toInt()
            }
            Text("Preferred reminder time")
            ChoiceRow(timeOptions + "Custom time", reminderTime) { selected ->
                if (selected == "Custom time") {
                    val current = parseReminderTime(reminderTime)
                    TimePickerDialog(context, { _, hour, minute ->
                        reminderTime = formatReminderTime(hour, minute)
                    }, current.first, current.second, false).show()
                } else {
                    reminderTime = selected
                }
            }
        }
    }
    Section("Your privacy and app protection", "Your personal information stays on this phone.") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Fingerprint protection", modifier = Modifier.weight(1f))
            Switch(
                checked = biometricEnabled,
                onCheckedChange = onBiometricToggle,
                enabled = !saving
            )
        }
        Text(
            if (biometricEnabled) "Fingerprint protection is on. Nivara will ask you to confirm when you open the app."
            else "Fingerprint protection is off. Turn it on if you would like an extra layer of privacy."
        )
        Text("Your fingerprint or face data stays with your phone. Nivara never sees or saves it.")
        Text("You can change this choice whenever you edit your profile.")
        Text("Dates are estimates and may not match your actual cycle. For personal medical advice, speak with a healthcare professional.")
    }
    if (message.isNotBlank()) Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    Button(onClick = { runCatching { NivaraSoundEffects.playClick() }
        val cycle = cycleLength.toIntOrNull()
        val duration = periodLength.toIntOrNull()
        val lastDate = if (includeLastPeriod) parseDate(lastPeriodStart) else null
        if (displayName.isBlank()) message = "Enter the name you would like Nivara to use."
        else if (cycle == null || cycle !in 15..60) message = "Enter a usual cycle length from 15 to 60 days."
        else if (duration == null || duration !in 2..10) message = "Enter a usual period duration from 2 to 10 days."
        else if (includeLastPeriod && (lastDate == null || lastDate.isAfter(LocalDate.now()))) {
            message = "Choose a valid last period start date that is today or earlier."
        } else {
            val selectedTime = parseReminderTime(reminderTime)
            val candidate = UserProfile(
                displayName = displayName.trim(),
                usualCycleLength = cycle,
                usualPeriodLength = duration,
                lastPeriodStart = if (includeLastPeriod) lastPeriodStart else "",
                remindersEnabled = remindersEnabled,
                reminderDaysBefore = reminderDays,
                reminderHour = selectedTime.first,
                reminderMinute = selectedTime.second
            )
            message = ""
            if (candidate.remindersEnabled && Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
            ) {
                pendingProfile = candidate
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else onSave(candidate)
        }
    }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
        Text(if (saving) "Saving..." else if (firstRun) "Save profile and continue" else "Save profile")
    }
    CrashReportSection()
}

private fun formatReminderTime(hour: Int, minute: Int): String {
    val suffix = if (hour < 12) "AM" else "PM"
    val displayHour = when (hour % 12) { 0 -> 12; else -> hour % 12 }
    return "$displayHour:${minute.toString().padStart(2, '0')} $suffix"
}

private fun parseReminderTime(value: String): Pair<Int, Int> {
    val match = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)""", RegexOption.IGNORE_CASE)
        .matchEntire(value.trim()) ?: return 9 to 0
    val displayHour = match.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 9
    val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
    val isPm = match.groupValues[3].equals("PM", ignoreCase = true)
    return (displayHour % 12 + if (isPm) 12 else 0) to minute
}

@Composable
private fun RemindersScreen(
    cycles: List<CycleRecord>,
    profile: UserProfile,
    onProfileChange: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    var daysBefore by remember(profile) { mutableStateOf(profile.reminderDaysBefore) }
    var message by remember { mutableStateOf("") }
    val starts = cycles.filter { it.event == "start" }.mapNotNull { parseDate(it.date) }
    val forecast = if (profile.pregnancyModeEnabled) null else CycleCalculator.forecast(starts, profile.usualCycleLength)
    val predictedPeriod = forecast?.nextPeriodStart

    val scheduleReminder: () -> Unit = {
        val reminderDate = predictedPeriod?.minusDays(daysBefore.toLong())
        if (reminderDate == null) {
            message = "Add the date your last period started in Your Profile or Cycle Tracking, and then you can set a reminder."
        } else if (!reminderDate.isAfter(LocalDate.now())) {
            message = "That reminder date has passed. Update your dates to choose a new one."
        } else {
            onProfileChange(profile.copy(remindersEnabled = true, reminderDaysBefore = daysBefore))
            message = "All set. Your reminder is planned for " +
                formatDate(reminderDate) + " at " + formatReminderTime(profile.reminderHour, profile.reminderMinute) + "."
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scheduleReminder()
        else message = "Nivara can't send reminders yet. Allow notifications in your phone settings if you'd like to receive them."
    }

    Section("A reminder for you", "Nivara can gently remind you before your expected date. Your personal details will stay private.", isHeading = true) {
        if (profile.pregnancyModeEnabled) {
            Text("Period reminders are paused while Pregnancy Mode is active. Existing cycle records remain saved. End Pregnancy Mode in Settings when you are ready; reminders will stay off until you turn them on again.")
        } else if (predictedPeriod == null) {
            Text("Add the date your last period started in Your Profile or Cycle Tracking to see an estimate.")
        } else {
            Text("Estimated next period date: " + formatDate(predictedPeriod))
            Text("Estimate based on your recorded dates and your usual cycle length of " + profile.usualCycleLength + " days.")
            Text("How many days before should Nivara remind you?")
            ChoiceRow(listOf("1 day", "2 days", "3 days", "5 days", "7 days"),
                if (daysBefore == 1) "1 day" else "$daysBefore days") { daysBefore = it.substringBefore(" ").toInt() }
            ChoiceRow(
                listOf("8:00 AM", "9:00 AM", "10:00 AM", "6:00 PM", "Custom time"),
                formatReminderTime(profile.reminderHour, profile.reminderMinute),
                label = "Reminder time"
            ) { selected ->
                if (selected == "Custom time") {
                    TimePickerDialog(context, { _, hour, minute ->
                        onProfileChange(profile.copy(reminderHour = hour, reminderMinute = minute))
                        message = "Your preferred reminder time has been updated."
                    }, profile.reminderHour, profile.reminderMinute, false).show()
                } else {
                    val time = parseReminderTime(selected)
                    onProfileChange(profile.copy(reminderHour = time.first, reminderMinute = time.second))
                    message = "Your preferred reminder time has been updated."
                }
            }
            Button(onClick = { NivaraSoundEffects.playClick(); 
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else scheduleReminder()
            }, modifier = Modifier.fillMaxWidth()) {
                Text(if (profile.remindersEnabled) "Update period reminder" else "Turn on period reminder")
            }
        }
        if (!profile.pregnancyModeEnabled && profile.remindersEnabled) {
            if (predictedPeriod != null) {
                Text("Your reminder updates when you change your cycle dates or profile.")
            } else {
                Text("Your reminder preference is on. Add a last period start date to schedule the first reminder.")
            }
            OutlinedButton(onClick = { NivaraSoundEffects.playClick(); 
                onProfileChange(profile.copy(remindersEnabled = false))
                message = "Your period reminder has been turned off."
            }, modifier = Modifier.fillMaxWidth()) { Text("Turn off period reminder") }
        }
        if (message.isNotBlank()) Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    Section("Privacy and delivery", "Your reminders stay private.") {
        Text("Your reminder will use a gentle, private message. It won't reveal personal details on your lock screen.")
        Text("Your phone's battery-saving settings may sometimes delay a reminder. Make sure Nivara notifications are allowed if you want to receive them.")
        Text("This date is only an estimate and may change as you add more dates. Reminders pause while Pregnancy Mode is on.")
    }
}

@Composable
private fun CrashReportSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasReport by remember { mutableStateOf(CrashReportManager.hasReport(context)) }
    var message by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val report = withContext(Dispatchers.IO) {
                        CrashReportManager.readReport(context)
                            ?: error("No recent app problem report is available.")
                    }
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Choose another place to save the report.")
                        output.use { it.write(report) }
                        CrashReportManager.clearReport(context)
                    }
                    hasReport = false
                    message = "The report has been saved. You can attach it to a message to the developer."
                } catch (_: Exception) {
                    message = "The report could not be saved. Please choose another location and try again."
                }
            }
        } else {
            message = "No report was saved."
        }
    }
    SettingsGroup("App support", "If Nivara closes unexpectedly, you can save a private report to help identify the problem.") {
        Text(if (hasReport) "A recent app problem report is ready to save."
            else "No recent app problem report is available.")
        if (message.isNotBlank()) {
            Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        OutlinedButton(
            onClick = { exportLauncher.launch("nivara-app-problem-report.txt") },
            enabled = hasReport,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save app problem report") }
        Text("The report stays on this phone until you choose to save it. It contains technical details only, not your profile, cycle, symptom or journal entries.")
    }
}

@Composable
private fun ReportsScreen(wellness: List<WellnessEntry>, cycles: List<CycleRecord>, symptoms: List<SymptomRecord>) {
    val starts = cycles.filter { it.event == "start" }.mapNotNull { parseDate(it.date) }
    val cycleLengths = CycleCalculator.cycleIntervals(starts)
    val sortedLengths = cycleLengths.sorted()
    val medianLength = CycleCalculator.medianOf(sortedLengths)
    val symptomCounts = symptoms.flatMap { it.symptoms }.groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }

    Section("Your information", "Your saved health information.", isHeading = true) {
        Text("Daily check-ins: " + wellness.size)
        Text("Water servings recorded: " + wellness.sumOf { it.waterServings })
        Text("Period start dates: " + starts.size)
        Text("Period end dates: " + cycles.count { it.event == "end" })
        Text("Spotting records: " + cycles.count { it.event == "spotting" })
        Text("Symptom records: " + symptoms.size)
        Text("Journal entries with notes: " + wellness.count { it.notes.isNotBlank() })
    }
    Section("Cycle history", "Cycle lengths are calculated from the dates you entered. They are not a diagnosis.") {
        if (cycleLengths.isEmpty()) {
            Text("Add at least two period start dates to see cycle-length information.")
        } else {
            Text("Recorded cycle intervals: " + cycleLengths.size)
            Text("Shortest recorded interval: " + sortedLengths.first() + " days")
            Text("Longest recorded interval: " + sortedLengths.last() + " days")
            Text("Middle recorded interval: " + medianLength + " days")
            Text("These are summaries of your entries, not a prediction of fertility or a medical assessment.")
        }
    }
    Section("Symptoms you have recorded", "This list counts the symptom names in your saved entries.") {
        if (symptomCounts.isEmpty()) Text("No named symptoms have been recorded yet.")
        symptomCounts.forEach { (name, count) -> Text("$name: $count records") }
        Text("Counts do not indicate severity, cause or diagnosis.")
    }
}

@Composable
private fun SettingsScreen(
    profile: UserProfile?,
    onEditProfile: () -> Unit,
    onProfileUpdate: (UserProfile) -> Unit,
    onOpenInfo: (Screen) -> Unit,
    theme: String,
    onTheme: (String) -> Unit,
    lockEnabled: Boolean,
    biometricEnabled: Boolean,
    pinEnabled: Boolean,
    store: EncryptedWellnessStore,
    onDataChanged: () -> Unit,
    onSetPin: (CharArray) -> Unit,
    onDisablePin: (CharArray) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var lockMessage by remember { mutableStateOf("") }
    var showLockDialog by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showPregnancyDialog by remember { mutableStateOf(false) }
    var pregnancyStartInput by remember { mutableStateOf(profile?.pregnancyStartDate.orEmpty()) }
    var pregnancyMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupPassword by remember { mutableStateOf("") }
    var pendingBackupPassword by remember { mutableStateOf("") }
    var backupMessage by remember { mutableStateOf("") }
    var confirmImport by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(NivaraSoundEffects.isEnabled(context)) }
    var hapticsEnabled by remember { mutableStateOf(NivaraSoundEffects.isHapticsEnabled(context)) }
    var vibrationEnabled by remember { mutableStateOf(NivaraSoundEffects.isNotificationVibrationEnabled(context)) }
    var testingRunning by remember { mutableStateOf(false) }
    var testingProgress by remember { mutableIntStateOf(0) }
    var testingMessage by remember { mutableStateOf("") }
    var testingJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val notificationPreferences = remember {
        context.getSharedPreferences("nivara_notification_preferences", android.content.Context.MODE_PRIVATE)
    }
    var dailyReminderEnabled by remember {
        mutableStateOf(notificationPreferences.getBoolean("daily_checkin_enabled", false))
    }
    var dailyReminderTime by remember {
        mutableStateOf(notificationPreferences.getString("daily_checkin_time", "9:00 AM") ?: "9:00 AM")
    }
    val dailyReminderPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val selectedTime = parseReminderTime(dailyReminderTime)
            dailyReminderEnabled = true
            ReminderScheduler.scheduleDailyCheckIn(context, true, selectedTime.first, selectedTime.second)
        } else {
            dailyReminderEnabled = false
            notificationPreferences.edit().putBoolean("daily_checkin_enabled", false).apply()
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        testingMessage = if (granted) {
            "Notifications are allowed. Select Run all tests again."
        } else {
            "Notifications are not allowed. Enable them in your phone settings, then try again."
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val password = pendingBackupPassword
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) { store.exportEncryptedBackup(password.toCharArray()) }
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("That location is unavailable. Please choose another one.")
                        output.use { it.write(bytes) }
                    }
                    backupMessage = "Your password-protected backup has been saved."
                    NivaraSoundEffects.playConfirmation()
                } catch (_: Exception) {
                    backupMessage = "The backup was not saved. Please try another location."
                } finally {
                    pendingBackupPassword = ""; backupPassword = ""
                }
            }
        } else {
            pendingBackupPassword = ""
            backupMessage = "No backup was saved."
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val password = pendingBackupPassword
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { readBackupBytes(it) }
                            ?: error("That backup could not be opened. Please choose another file.")
                    }
                    withContext(Dispatchers.IO) { store.importEncryptedBackup(bytes, password.toCharArray()) }
                    onDataChanged()
                    backupMessage = "Your password-protected backup has been restored to this phone."
                    NivaraSoundEffects.playConfirmation()
                } catch (error: Exception) {
                    backupMessage = if (error is javax.crypto.AEADBadTagException) {
                        "That password does not match this backup, or the file may be damaged. Check the password and try again."
                    } else if (error.message?.contains("supported Nivara backup", ignoreCase = true) == true) {
                        "This is not a Nivara backup file. Choose a backup previously saved from Nivara."
                    } else {
                        "Nivara couldn't open this backup. Choose the saved backup file and check its password."
                    }
                } finally {
                    pendingBackupPassword = ""; backupPassword = ""
                }
            }
        } else {
            pendingBackupPassword = ""
            backupMessage = "The restore was cancelled."
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Replace saved information?") },
            text = { Text("Restoring a backup replaces the records currently saved in Nivara. Export a backup of your current records first if you want to keep them.") },
            confirmButton = {
                TextButton(onClick = { NivaraSoundEffects.playClick(); 
                    confirmImport = false
                    pendingBackupPassword = backupPassword
                    importLauncher.launch("*/*")
                }) { Text("Choose backup file") }
            },
            dismissButton = {
                TextButton(onClick = { NivaraSoundEffects.playClick();  confirmImport = false }) { Text("Cancel") }
            }
        )
    }

    SettingsGroup("Your profile", "Update the details used for your cycle estimates and reminders.", isHeading = true) {
        Text("Name: " + (profile?.displayName ?: "Not set"))
        Text("Usual cycle length: " + (profile?.usualCycleLength?.toString() ?: "Not set") + " days")
        Text("Usual period duration: " + (profile?.usualPeriodLength?.toString() ?: "Not set") + " days")
        Text("Reminder preference: " + if (profile?.remindersEnabled == true) "On" else "Off")
        if (profile?.lastPeriodStart?.isNotBlank() == true) {
            Text("Last period start: " + formatDate(profile.lastPeriodStart))
        }
        Button(onClick = onEditProfile, modifier = Modifier.fillMaxWidth()) { Text("Edit your profile") }
    }
    SettingsGroup("Pregnancy support", "Optional pregnancy tools. This pauses period predictions and period reminders during pregnancy. Existing cycle records are kept. You end the mode manually; period reminders are not automatically restarted.") {
        Text(if (profile?.pregnancyModeEnabled == true) "Pregnancy mode is on. Period reminders are paused." else "Pregnancy mode is off.")
        OutlinedButton(onClick = {
            pregnancyStartInput = profile?.pregnancyStartDate.orEmpty()
            pregnancyMessage = ""
            showPregnancyDialog = true
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (profile?.pregnancyModeEnabled == true) "Manage pregnancy mode" else "Set up pregnancy mode")
        }
        if (profile?.pregnancyModeEnabled == true) {
            OutlinedButton(onClick = { onOpenInfo(Screen.PREGNANCY) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open pregnancy support")
            }
        }
    }
    if (showPregnancyDialog) {
        AlertDialog(
            onDismissRequest = { showPregnancyDialog = false; pregnancyMessage = "" },
            title = { Text("Pregnancy mode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (profile?.pregnancyModeEnabled == true) {
                        Text("Period predictions and period reminders are paused. Your previous cycle records have not been deleted.")
                        Text("When you end pregnancy mode, period reminders will remain off. You can choose to turn them on again later.")
                    } else {
                        Text("Choose the first day of your last menstrual period. Nivara will calculate an approximate timeline and pause period reminders.")
                        DatePickerField(
                            "First day of last menstrual period",
                            pregnancyStartInput
                        ) { pregnancyStartInput = it; pregnancyMessage = "" }
                    }
                    if (pregnancyMessage.isNotBlank()) {
                        Text(pregnancyMessage, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val current = profile
                    if (current == null) {
                        pregnancyMessage = "Set up your profile before enabling pregnancy mode."
                    } else if (current.pregnancyModeEnabled) {
                        onProfileUpdate(current.copy(
                            pregnancyModeEnabled = false,
                            pregnancyStartDate = "",
                            remindersEnabled = false
                        ))
                        showPregnancyDialog = false
                    } else {
                        val parsed = runCatching { LocalDate.parse(pregnancyStartInput) }.getOrNull()
                        if (parsed == null) {
                            pregnancyMessage = "Choose a date from the calendar."
                        } else if (parsed.isAfter(LocalDate.now()) || parsed.isBefore(LocalDate.now().minusDays(300))) {
                            pregnancyMessage = "Enter a date within the last 300 days, not a future date."
                        } else {
                            onProfileUpdate(current.copy(
                                pregnancyModeEnabled = true,
                                pregnancyStartDate = parsed.toString()
                            ))
                            showPregnancyDialog = false
                        }
                    }
                }) { Text(if (profile?.pregnancyModeEnabled == true) "End pregnancy mode" else "Enable pregnancy mode") }
            },
            dismissButton = {
                TextButton(onClick = { showPregnancyDialog = false; pregnancyMessage = "" }) { Text("Cancel") }
            }
        )
    }
    SettingsGroup("Sound and vibration", "One switch turns all Nivara sounds on or off. Touch feedback and reminder vibration remain separate.") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("All app sounds", modifier = Modifier.weight(1f))
            Switch(
                checked = soundEnabled,
                onCheckedChange = { enabled ->
                    soundEnabled = enabled
                    NivaraSoundEffects.setEnabled(context, enabled)
                }
            )
        }
        Text(if (soundEnabled) "All Nivara sounds are on." else "All Nivara sounds, including reminder sounds, are off.")
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Touch vibration", modifier = Modifier.weight(1f))
            Switch(
                checked = hapticsEnabled,
                onCheckedChange = { enabled ->
                    hapticsEnabled = enabled
                    NivaraSoundEffects.setHapticsEnabled(context, enabled)
                }
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Reminder vibration", modifier = Modifier.weight(1f))
            Switch(
                checked = vibrationEnabled,
                onCheckedChange = { enabled ->
                    vibrationEnabled = enabled
                    NivaraSoundEffects.setNotificationVibrationEnabled(context, enabled)
                }
            )
        }
    }
    if (BuildConfig.DEBUG) {
        val testStages = listOf(
            "Period reminder",
            "Daily check-in reminder",
            "Pregnancy reminder pause",
            "Symptom reminder",
            "Cycle date check",
            "Protected records and backup",
            "Final reminder check"
        )
        SettingsGroup("Testing mode", "Run a quick check of reminders and saved information.") {
            Text("Check reminders and saved information in one short test. Keep the app open and allow notifications.")
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        testingMessage = "Allow notifications, then select Run all tests again."
                    } else if (!testingRunning) {
                        testingRunning = true
                        testingProgress = 0
                        testingMessage = "The test sequence has started."
                        testingJob = scope.launch {
                            var allSent = true
                            try {
                            testStages.forEachIndexed { index, stage ->
                                if (index > 0) kotlinx.coroutines.delay(50_000)
                                if (index == 2) {
                                    val regularProfile = profile?.copy(remindersEnabled = true, pregnancyModeEnabled = false)
                                    val pregnancyProfile = profile?.copy(remindersEnabled = true, pregnancyModeEnabled = true)
                                    if (regularProfile == null ||
                                        !ReminderScheduler.isPeriodReminderAllowed(regularProfile) ||
                                        ReminderScheduler.isPeriodReminderAllowed(pregnancyProfile)
                                    ) {
                                        allSent = false
                                        testingMessage = "The pregnancy reminder pause check did not pass. Your saved profile was not changed."
                                        return@launch
                                    }
                                }
                                if (index == 4) {
                                    val sampleStarts = (0..5).map { LocalDate.now().minusMonths(it.toLong()) }
                                    val expectedMonthlyMedian = CycleCalculator.medianCycleLength(sampleStarts)
                                    val sampleForecast = CycleCalculator.forecast(sampleStarts, 28)
                                    if (sampleForecast == null || sampleForecast.medianCycleLength != expectedMonthlyMedian) {
                                        allSent = false
                                        testingMessage = "The monthly calculation check did not pass. Your saved records were not changed."
                                        return@launch
                                    }
                                }
                                if (index == 5) {
                                    val testFile = java.io.File(context.cacheDir, "nivara-self-test-${System.nanoTime()}.bin")
                                    val restoredFile = java.io.File(context.cacheDir, "nivara-restore-test-${System.nanoTime()}.bin")
                                    try {
                                        val testStore = EncryptedWellnessStore(testFile)
                                        val today = LocalDate.now().toString()
                                        testStore.saveProfile(UserProfile(
                                            displayName = "Nivara test",
                                            usualCycleLength = 28,
                                            usualPeriodLength = 5,
                                            pregnancyModeEnabled = true,
                                            pregnancyStartDate = today
                                        ))
                                        testStore.save(WellnessEntry(today, "Okay", 3, "7", "Temporary test note"))
                                        testStore.saveCycle(CycleRecord(today, "start", "Medium", "Temporary test record"))
                                        testStore.saveSymptoms(SymptomRecord(today, listOf("Cramps"), "Mild", "Temporary test symptom"))
                                        val backup = testStore.exportEncryptedBackup("NivaraTest2026".toCharArray())
                                        val restoredStore = EncryptedWellnessStore(restoredFile)
                                        restoredStore.importEncryptedBackup(backup, "NivaraTest2026".toCharArray())
                                        val dataPassed = restoredStore.readProfile()?.pregnancyModeEnabled == true &&
                                            restoredStore.readAll().size == 1 &&
                                            restoredStore.readCycles().size == 1 &&
                                            restoredStore.readSymptoms().size == 1
                                        if (!dataPassed) {
                                            allSent = false
                                            testingMessage = "The private records or backup check did not pass. Your real records were not changed."
                                            return@launch
                                        }
                                    } catch (_: Exception) {
                                        allSent = false
                                        testingMessage = "The saved-information check did not finish. Your personal records were not changed."
                                        return@launch
                                    } finally {
                                        testFile.delete()
                                        java.io.File(testFile.path + ".bak").delete()
                                        restoredFile.delete()
                                        java.io.File(restoredFile.path + ".bak").delete()
                                    }
                                }
                                val sent = ReminderScheduler.sendTestNotification(context, stage, 7400 + index)
                                testingProgress = index + 1
                                if (!sent) {
                                    allSent = false
                                    testingMessage = "A test reminder was not sent. Check that notifications are allowed, then try again."
                                    return@launch
                                }
                            }
                            val nextDayScheduled = allSent && ReminderScheduler.scheduleNextDayTestReminder(
                                context,
                                profile?.reminderHour ?: 9,
                                profile?.reminderMinute ?: 0
                            )
                            testingMessage = if (allSent && nextDayScheduled) {
                                "All seven test notifications were sent. A next-day timing check is also scheduled for your profile reminder time. The monthly calculation used sample dates only; your saved records were not changed."
                            } else if (allSent) {
                                "The seven test reminders were sent, but the next-day check was not scheduled."
                            } else testingMessage
                            } finally {
                                testingRunning = false
                                testingJob = null
                            }
                        }
                    }
                },
                enabled = !testingRunning,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (testingRunning) "Testing in progress" else "Run all tests") }
            if (testingRunning) {
                LinearProgressIndicator(
                    progress = testingProgress / testStages.size.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Notifications sent: $testingProgress of ${testStages.size}.")
            }
            if (testingMessage.isNotBlank()) {
                Text(testingMessage, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            OutlinedButton(
                onClick = {
                    testingJob?.cancel()
                    testingJob = null
                    testingRunning = false
                    testingMessage = "The test sequence was stopped. No saved health records were changed."
                },
                enabled = testingRunning,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Stop testing") }
        }
    }
    SettingsGroup("Appearance", "Choose how Nivara should look.") {
        val themeLabel = when (theme) {
            "light" -> "Light"
            "dark" -> "Dark"
            else -> "Device preference"
        }
        ChoiceRow(
            options = listOf("Device preference", "Light", "Dark"),
            selected = themeLabel,
            onSelect = { selected ->
                onTheme(when (selected) {
                    "Light" -> "light"
                    "Dark" -> "dark"
                    else -> "system"
                })
            },
            label = "App appearance"
        )
    }
    SettingsGroup("App lock", "Use fingerprint, face unlock or your phone screen lock. A password is optional.") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Biometric protection", modifier = Modifier.weight(1f))
            Text(if (biometricEnabled) "On" else "Off")
        }
        Text("You can change biometric protection while editing your profile.")
        OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth()) {
            Text("Edit profile and privacy")
        }
        OutlinedButton(onClick = { showLockDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (pinEnabled) "Change password" else "Set password")
        }
        Text(if (pinEnabled) "A password is available as another way to unlock Nivara." else "You can add a password if you want another unlock option.")
    }
    SettingsGroup("Offline description library", "Ready-made descriptions are included in Nivara and work without internet.") {
        Text("Period start: " + OfflineMessageTemplates.cycle("start"))
        Text("Period end: " + OfflineMessageTemplates.cycle("end"))
        Text("Spotting: " + OfflineMessageTemplates.cycle("spotting"))
        Text("Symptom entries: A short description is added using the symptoms and severity you select.")
        Text("Daily check-ins: A short summary is added using your mood, energy and sleep entry.")
        Text("Your own notes are always kept instead of being replaced by a template.")
    }
    if (showLockDialog) {
        AlertDialog(
            onDismissRequest = {
                showLockDialog = false
                pin = ""; confirmation = ""; lockMessage = ""
            },
            title = { Text("App lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pinEnabled) {
                        Text("Enter your current password to remove it.")
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 64) pin = it },
                            label = { Text("Current password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("Create a password with at least eight characters and confirm it.")
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 64) pin = it },
                            label = { Text("Create password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmation,
                            onValueChange = { if (it.length <= 64) confirmation = it },
                            label = { Text("Confirm password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (lockMessage.isNotBlank()) {
                        Text(lockMessage, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    if (!pinEnabled) {
                        Text("Before setting a password: Nivara cannot reset or recover a forgotten app-lock password because your records stay offline. If you forget it, you can only restore a previously exported backup using that backup password. Biometric or phone screen-lock access is the simpler option.")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinEnabled) {
                        if (pin.isBlank()) lockMessage = "Enter your current password."
                        else if (onDisablePin(pin.toCharArray())) {
                            pin = ""; confirmation = ""; lockMessage = ""
                            showLockDialog = false
                        } else {
                            pin = ""; lockMessage = "That password is not correct."
                        }
                    } else {
                        if (pin.length < 8) lockMessage = "Your password must contain at least eight characters."
                        else if (pin != confirmation) lockMessage = "The two passwords do not match."
                        else {
                            onSetPin(pin.toCharArray())
                            pin = ""; confirmation = ""; lockMessage = ""
                            showLockDialog = false
                        }
                    }
                }) { Text(if (pinEnabled) "Remove password" else "Set password") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLockDialog = false
                    pin = ""; confirmation = ""; lockMessage = ""
                }) { Text("Cancel") }
            }
        )
    }
    SettingsGroup("Daily check-in reminder", "Choose whether Nivara should send a gentle reminder at a time you select.") {
        Text(if (dailyReminderEnabled) "Daily reminder is on. Preferred time: $dailyReminderTime." else "Daily reminder is off.")
        OutlinedButton(onClick = { showReminderDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Manage daily reminder")
        }
    }
    if (showReminderDialog) {
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Daily reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("This optional notification contains only a general check-in message. It never displays period or symptom details.")
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text("Enable daily reminder", modifier = Modifier.weight(1f))
                        Switch(
                            checked = dailyReminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= 33 &&
                                        ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                                            != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        dailyReminderPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val selectedTime = parseReminderTime(dailyReminderTime)
                                        dailyReminderEnabled = true
                                        ReminderScheduler.scheduleDailyCheckIn(context, true, selectedTime.first, selectedTime.second)
                                    }
                                } else {
                                    dailyReminderEnabled = false
                                    ReminderScheduler.scheduleDailyCheckIn(context, false, 9, 0)
                                }
                            },
                            modifier = Modifier.semantics {
                                contentDescription = "Daily check-in reminder"
                                stateDescription = if (dailyReminderEnabled) "On" else "Off"
                            }
                        )
                    }
                    if (dailyReminderEnabled) {
                        Text("Reminder time")
                        ChoiceRow(listOf("8:00 AM", "9:00 AM", "6:00 PM", "Custom time"), dailyReminderTime) { selected ->
                            if (selected == "Custom time") {
                                val current = parseReminderTime(dailyReminderTime)
                                TimePickerDialog(context, { _, hour, minute ->
                                    val customTime = formatReminderTime(hour, minute)
                                    dailyReminderTime = customTime
                                    notificationPreferences.edit().putString("daily_checkin_time", customTime).apply()
                                    ReminderScheduler.scheduleDailyCheckIn(context, true, hour, minute)
                                }, current.first, current.second, false).show()
                            } else {
                                dailyReminderTime = selected
                                notificationPreferences.edit().putString("daily_checkin_time", selected).apply()
                                val selectedTime = parseReminderTime(selected)
                                ReminderScheduler.scheduleDailyCheckIn(context, true, selectedTime.first, selectedTime.second)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Done") } }
        )
    }
    SettingsGroup("Protected backup", "Save a password-protected copy of your records.") {
        if (backupMessage.isNotBlank()) {
            Text(backupMessage, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        OutlinedButton(onClick = { showBackupDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Manage password-protected backup")
        }
    }
    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false; backupPassword = ""; pendingBackupPassword = "" },
            title = { Text("Protected backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Save a protected copy or restore one. Your file and password stay with you.")
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { if (it.length <= 128) backupPassword = it },
                        label = { Text("Backup password, at least 8 characters") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (backupPassword.length < 8) backupMessage = "Choose a backup password with at least eight characters."
                            else {
                                pendingBackupPassword = backupPassword
                                showBackupDialog = false
                                exportLauncher.launch("nivara-private-backup.nivara")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save protected backup") }
                    OutlinedButton(
                        onClick = {
                            if (backupPassword.length < 8) backupMessage = "Enter the password used for the backup. It must have at least eight characters."
                            else {
                                confirmImport = true
                                showBackupDialog = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restore protected backup") }
                    Text("Restoring replaces your current records. Keep your password safe; it cannot be recovered.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false; backupPassword = "" }) { Text("Close") }
            }
        )
    }
    CrashReportSection()
    SettingsGroup("Privacy and legal information", "Read how Nivara handles private information and the conditions for using the app.") {
        Button(onClick = { NivaraSoundEffects.playClick();  onOpenInfo(Screen.PRIVACY_POLICY) }, modifier = Modifier.fillMaxWidth()) {
            Text("Read Privacy Policy")
        }
        OutlinedButton(onClick = { NivaraSoundEffects.playClick();  onOpenInfo(Screen.TERMS_AND_CONDITIONS) }, modifier = Modifier.fillMaxWidth()) {
            Text("Read Terms and Conditions")
        }
        OutlinedButton(onClick = { NivaraSoundEffects.playClick();  onOpenInfo(Screen.ABOUT) }, modifier = Modifier.fillMaxWidth()) {
            Text("About Nivara")
        }
    }
    SettingsGroup("Delete personal records", "Permanently remove your saved health information.") {
        var confirmDelete by remember { mutableStateOf(false) }
        var deleteMessage by remember { mutableStateOf("") }
        OutlinedButton(onClick = { NivaraSoundEffects.playClick();  confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Delete all personal records")
        }
        if (deleteMessage.isNotBlank()) Text(deleteMessage, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete all personal records?") },
                text = { Text("This permanently removes your saved check-ins, journal notes, cycle dates and symptom records from this phone. This cannot be undone. Export a password-protected backup first if you want to keep them.") },
                confirmButton = {
                    TextButton(onClick = { NivaraSoundEffects.playClick(); 
                        confirmDelete = false
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { store.clearAll() }
                                ReminderScheduler.cancel(context)
                                context.getSharedPreferences("nivara_reminder_preferences", android.content.Context.MODE_PRIVATE)
                                    .edit().putBoolean("period_reminder_enabled", false).apply()
                                onDataChanged()
                                deleteMessage = "All personal records have been deleted."
                                NivaraSoundEffects.playConfirmation()
                            } catch (_: Exception) {
                                deleteMessage = "Your records were not deleted. Please try again."
                            }
                        }
                    }) { Text("Delete permanently") }
                },
                dismissButton = {
                    TextButton(onClick = { NivaraSoundEffects.playClick();  confirmDelete = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun InsightsScreen(
    wellness: List<WellnessEntry>,
    symptoms: List<SymptomRecord>
) {
    val symptomCounts = symptoms.flatMap { it.symptoms }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
    val averageEnergy = wellness.map { it.energy }.takeIf { it.isNotEmpty() }?.average()
    val averageSleep = wellness.mapNotNull { it.sleepHours.toDoubleOrNull() }
        .takeIf { it.isNotEmpty() }?.average()
    Section("Your patterns", "A simple summary of the information you have chosen to record. These patterns are not a diagnosis.", isHeading = true) {
        Text("Symptom entries recorded: ${symptoms.size}")
        Text("Daily check-ins recorded: ${wellness.size}")
        Text(averageEnergy?.let { "Average recorded energy: ${"%.1f".format(Locale.getDefault(), it)} out of 5." }
            ?: "Add a few daily check-ins to see your average energy.")
        Text(averageSleep?.let { "Average recorded sleep: ${"%.1f".format(Locale.getDefault(), it)} hours." }
            ?: "Add sleep hours to daily check-ins to see a sleep summary.")
    }
    Section("Frequently recorded symptoms", "Based on the symptoms you have recorded.") {
        if (symptomCounts.isEmpty()) {
            Text("No symptoms have been recorded yet.")
        } else {
            symptomCounts.take(8).forEach { item ->
                Text("${item.key}: ${item.value} entries")
            }
        }
    }
}

@Composable
private fun VisitSummaryScreen(
    wellness: List<WellnessEntry>,
    cycles: List<CycleRecord>,
    symptoms: List<SymptomRecord>
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    val report = remember(wellness, cycles, symptoms) {
        buildString {
            appendLine("Nivara - Personal Health Visit Summary")
            appendLine("Prepared on: ${LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()))}")
            appendLine()
            appendLine("This report contains only information recorded by the app user. It is not a diagnosis.")
            appendLine()
            appendLine("CYCLE RECORDS")
            cycles.sortedByDescending { it.date }.forEach {
                appendLine("${it.date}: ${it.event}; flow: ${it.flow}; notes: ${it.notes}")
            }
            appendLine()
            appendLine("SYMPTOM RECORDS")
            symptoms.sortedByDescending { it.date }.forEach {
                appendLine("${it.date}: ${it.symptoms.joinToString(", ")}; severity: ${it.severity}; notes: ${it.notes}")
            }
            appendLine()
            appendLine("DAILY CHECK-INS")
            wellness.sortedByDescending { it.date }.forEach {
                appendLine("${it.date}: mood: ${it.mood}; energy: ${it.energy}/5; sleep: ${it.sleepHours}; notes: ${it.notes}")
            }
            appendLine()
            appendLine("Please review this information and discuss any concerns with a qualified healthcare professional.")
        }
    }
    val saveReport = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) {
            message = "Report export was cancelled."
        } else {
            message = try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("That location is unavailable. Please choose another one.")
                output.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                NivaraSoundEffects.playConfirmation()
                "Your visit summary has been saved."
            } catch (_: Exception) {
                "The report was not saved. Please try again."
            }
        }
    }
    Section("Doctor visit summary", "Create a readable text report containing your saved cycle, symptom and daily check-in records.", isHeading = true) {
        Text("The report is saved only when you choose a location.")
        Text("Cycle records: ${cycles.size}")
        Text("Symptom records: ${symptoms.size}")
        Text("Daily check-ins: ${wellness.size}")
        Button(onClick = { saveReport.launch("Nivara-visit-summary.txt") }, modifier = Modifier.fillMaxWidth()) {
            Text("Save visit summary")
        }
        if (message.isNotBlank()) {
            Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun AppLockScreen(
    biometricEnabled: Boolean,
    pinEnabled: Boolean,
    onBiometric: () -> Unit,
    onVerify: (CharArray) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Nivara is locked", style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() })
            Text("Use fingerprint, face unlock or your phone screen lock to open your private information.")
            if (biometricEnabled) {
                Button(onClick = onBiometric, modifier = Modifier.fillMaxWidth()) {
                    Text("Unlock with fingerprint or screen lock")
                }
            }
            if (pinEnabled) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 64) { pin = it; message = "" }
                    },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    if (pin.isBlank()) message = "Enter your password."
                    else {
                        val valid = onVerify(pin.toCharArray())
                        pin = ""
                        message = if (valid) "" else "That password is not correct. Please try again."
                    }
                }, enabled = pin.length in 8..64, modifier = Modifier.fillMaxWidth()) {
                    Text("Unlock with password")
                }
            }
            if (message.isNotBlank()) Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceRow(
    options: List<String>,
    selected: String,
    label: String = "Choose an option",
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (selected == option) "$option, selected" else option) },
                    onClick = {
                        NivaraSoundEffects.playClick()
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(label: String, value: String, onDateSelected: (String) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val initialMillis = remember(value) {
        parseDate(value)?.atStartOfDay(java.time.ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
    }
    val pickerState = androidx.compose.runtime.key(value) {
        androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { },
            label = { Text(label) },
            supportingText = { Text("Choose a date from the calendar.") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            singleLine = true,
            isError = value.length == 10 && parseDate(value) == null
        )
        OutlinedButton(onClick = { NivaraSoundEffects.playClick();  showPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Choose $label")
        }
    }
    if (showPicker) {
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = { NivaraSoundEffects.playClick(); 
                    pickerState.selectedDateMillis?.let { millis ->
                        val selected = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDate()
                        onDateSelected(selected.toString())
                    }
                    showPicker = false
                }) { Text("Use selected date") }
            },
            dismissButton = {
                TextButton(onClick = { NivaraSoundEffects.playClick();  showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun Section(
    title: String,
    description: String,
    isHeading: Boolean = false,
    content: @Composable () -> Unit
) {
    val shortDescription = description.takeUnless {
        it.contains("plain-language summary", ignoreCase = true) ||
            it.contains("saved on this device", ignoreCase = true) ||
            it.contains("saved on this phone", ignoreCase = true) ||
            it.contains("encrypted", ignoreCase = true) ||
            it.contains("This list can be read", ignoreCase = true) ||
            it.contains("TalkBack", ignoreCase = true)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = if (isHeading) Modifier.semantics { heading() } else Modifier
            )
            if (!shortDescription.isNullOrBlank()) {
                Text(
                    shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    description: String,
    isHeading: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember(title) {
        mutableStateOf(title == "Your profile" || title == "Appearance")
    }
    Card(
        onClick = { NivaraSoundEffects.playClick(); expanded = !expanded },
        modifier = Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Expanded" else "Collapsed"
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = if (isHeading) Modifier.semantics { heading() } else Modifier
            )
            if (description.isNotBlank()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                if (expanded) "Collapse" else "Expand",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (expanded) content()
        }
    }
}

private fun readBackupBytes(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        require(total <= 20 * 1024 * 1024) { "The selected backup is too large." }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun validSleep(value: String): Boolean {
    if (value.isBlank()) return true
    return value.toDoubleOrNull()?.let { it in 0.0..24.0 } ?: false
}
private fun parseDate(value: String): LocalDate? = try { LocalDate.parse(value) } catch (_: Exception) { null }
private fun formatDate(value: String): String = try { formatDate(LocalDate.parse(value)) } catch (_: Exception) { value }
private fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()))
