package com.nexus.nivara

import com.nexus.nivara.audio.NivaraSoundEffects
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import androidx.compose.runtime.setValue
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
private fun LegalPage(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
private fun LegalBlock(title: String, body: String, isHeading: Boolean = false) {
    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large, tonalElevation = 1.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                modifier = if (isHeading) Modifier.semantics { heading() } else Modifier)
            Text(body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun PrivacyPolicyScreen() {
    LegalPage {
        Text("Last updated: 16 December 2026", style = MaterialTheme.typography.bodyMedium)
        LegalBlock("1. Who this policy covers",
            "This Privacy Policy applies to the Nivara Android application (package name: com.nexus.nivara). Nivara is developed by Kuldeep Kumar Yadav as an independent personal project in India.", isHeading = true)
        LegalBlock("2. Our privacy approach",
            "Nivara is designed to keep personal wellness records on your phone. The app does not require an account and does not upload cycle, pregnancy, symptom, journal or profile records. An internet connection is used only when you voluntarily submit a message through Contact the developer. That message is sent to FormSubmit for delivery to the developer's support email. Nivara does not send crash reports automatically. If the app closes unexpectedly, a limited technical report may be saved privately on your phone. You can choose to export it from App support; it does not contain your profile, cycle, symptom or journal entries. The app does not include advertising, analytics, AI or cloud-sync services.")
        LegalBlock("3. Information saved on your phone",
            "Depending on the features you choose, Nivara can save your display name; usual cycle length and period duration; optional last period start date; period start and end dates; spotting dates; flow details; optional cycle notes and contraception notes; symptoms, severity and notes; daily mood, energy, sleep duration, water-serving counts and journal notes; reminder preferences; and app appearance and sound preferences. If you enable Pregnancy Mode, the first day of the last menstrual period that you enter and the Pregnancy Mode setting are stored in the encrypted profile to calculate an approximate timeline. If you enable the app lock, Nivara stores a salted, derived verifier for your app-lock password rather than the password itself.")
        LegalBlock("4. Why this information is used",
            "The information is used only on your device to display your records, calculate approximate cycle and pregnancy calendar estimates, prepare reports, show your private journal and schedule reminders that you request. Pregnancy Mode pauses period predictions and period reminders while it is enabled; ending it does not automatically turn period reminders back on. It is not used for advertising, profiling, sale, AI training or automated medical decisions.")
        LegalBlock("5. Storage and security",
            "Wellness records and your profile are encrypted on the device using AES-GCM. The encryption key is protected by Android Keystore. Any optional crash diagnostic report is stored separately in the app's private storage and is not sent anywhere unless you choose to export it. The optional app-lock password verifier is derived using PBKDF2 with a random salt. Android automatic app-data backup is disabled for Nivara. These safeguards reduce risk but cannot guarantee that every device, operating system or backup location is secure.")
        LegalBlock("6. Reminders and permissions",
            "If you enable reminders, Android may ask permission to show notifications. Daily check-in and period reminders are scheduled locally on your phone. Their notification text is intentionally general and does not state period, pregnancy or symptom information. Pregnancy Mode pauses period reminders while it is active. Nivara also uses the Android boot notification to reschedule an enabled reminder after the phone restarts. You can turn reminders off in the app or in Android notification settings.")
        LegalBlock("7. Exported backups",
            "You may create a portable, password-protected backup and choose where Android saves it. Nivara encrypts the backup before handing it to the Android file picker. Nivara does not receive the backup file or its password. If you choose a cloud-backed folder or share the file, that storage or sharing provider handles the copy under its own terms. Keep the backup password safe; Nivara cannot recover it.")
        LegalBlock("8. Sharing, feedback and third parties",
            "Nivara does not send your wellness records to the developer and does not share them with advertisers, data brokers or analytics providers. If you choose Contact the developer and submit the form, the name and reply email you provide (if any), subject and message are sent over an encrypted internet connection to FormSubmit, a third-party form-delivery service, which forwards the message to the developer's support email. FormSubmit states that submissions are retained for 30 days. Do not include period dates, pregnancy details, symptoms or other sensitive health information. If you choose to rate Nivara, Android opens the app listing in the store where it was installed when that store can be identified. Store providers independently handle downloads, ratings and store activity under their own privacy terms. Nivara does not receive your store account or payment details.")
        LegalBlock("9. Retention and deletion",
            "Your records remain in the app's private storage until you delete them or remove the app. Use Settings, then Delete personal records, to erase the saved profile, check-ins, journal notes, cycle records and symptom records from this phone. This action does not erase backup files that you previously exported, and it does not remove general app preferences or the optional app-lock PIN. Delete exported copies separately using the storage location where you saved them. Uninstalling the app removes its private app data through Android; an exported backup remains wherever you saved it.")
        LegalBlock("10. Children",
            "Nivara is intended for adults aged 18 and over and is not designed for children. The app does not knowingly collect information from children through a server because it does not transmit personal records to a server.")
        LegalBlock("11. Your choices and questions",
            "You can choose what to enter, turn reminders and sounds off, export an encrypted backup, and delete records from within the app. You can contact the developer from About Nivara using the in-app message form. Messages are delivered through FormSubmit to kuldeepky538@gmail.com. For privacy questions, email kuldeepky538@gmail.com. Please do not send sensitive health details through the contact form or email.")
        LegalBlock("12. Changes to this policy",
            "If app features or data practices change, this policy will be updated before the changed practice is introduced. The latest version will be available in Nivara and on the public Nivara policy website.")
        LegalBlock("13. Applicable law",
            "This policy is intended to be read with applicable Indian data-protection and consumer-protection laws, including the Digital Personal Data Protection Act, 2023 and the rules and commencement notifications applicable from time to time.")
    }
}

@Composable
fun TermsAndConditionsScreen() {
    LegalPage {
        Text("Last updated: 16 December 2026", style = MaterialTheme.typography.bodyMedium)
        LegalBlock("1. Agreement",
            "These Terms and Conditions apply to your use of the Nivara Android application (com.nexus.nivara), developed by Kuldeep Kumar Yadav as an independent personal project. By installing or using Nivara, you agree to these terms. If you do not agree, do not use the app.", isHeading = true)
        LegalBlock("2. Intended users",
            "Nivara is intended for adults aged 18 and over. It is not designed or marketed as an app for children.")
        LegalBlock("3. What Nivara does",
            "Nivara provides private, on-device tools for recording menstrual dates, spotting, symptoms, daily wellness notes and reminders. It can display approximate cycle, next-period, ovulation and fertile-window calendar estimates. Optional Pregnancy Mode pauses period predictions and period reminders, and displays an approximate pregnancy timeline based on the first day of the last menstrual period that you enter.")
        LegalBlock("4. Not medical advice",
            "Nivara is a personal tracking and information tool. It is not a medical device, healthcare provider or substitute for a qualified doctor. It does not diagnose, treat, cure or prevent any disease or condition. Estimates are not medical predictions and may be inaccurate, especially when cycles are irregular or there are few recorded dates. Do not use cycle, ovulation or fertile-window estimates to prevent pregnancy, plan contraception, confirm pregnancy or make medical decisions. Pregnancy Mode does not confirm pregnancy, assess maternal or fetal health, identify complications, recommend medicines or replace antenatal care. Its due-date estimate may be inaccurate and must not be used to make medical decisions. Seek advice from a qualified healthcare professional for medical questions, unusual symptoms, severe pain, heavy bleeding or concerns during pregnancy. In an emergency, contact local emergency services.")
        LegalBlock("5. Your entries and responsibility",
            "You are responsible for the accuracy of information you enter and for reviewing your records. Nivara's estimates depend on the dates and details you provide. You may edit or delete your records. Do not rely on the app as the only record of important health information.")
        LegalBlock("6. Local storage, app lock and backups",
            "Your records are stored on your device. You are responsible for protecting access to your phone and any app-lock PIN you set. Encrypted backups are protected by the password you choose. If you forget that password, Nivara cannot restore the backup. Restoring a backup replaces the records currently stored in the app. You are responsible for keeping backup files and passwords in a safe place.")
        LegalBlock("7. Acceptable use",
            "Use Nivara lawfully and do not attempt to disrupt, damage, reverse engineer or misuse the app, except to the extent such restriction is not permitted by applicable law. Do not use Nivara to make decisions that require professional medical assessment.")
        LegalBlock("8. Availability and changes",
            "Nivara is provided as a personal software project. Features may be updated, changed, suspended or discontinued. We will take reasonable care when making changes, but cannot promise uninterrupted operation or compatibility with every device or Android version.")
        LegalBlock("9. Intellectual property",
            "The Nivara name, app interface, original text and original app materials are owned by or used by the developer to the extent permitted by law. Android and other third-party names and marks belong to their respective owners.")
        LegalBlock("10. Disclaimers and liability",
            "To the maximum extent permitted by applicable law, Nivara is provided without a promise that estimates will be accurate, uninterrupted or suitable for every purpose. Nothing in these terms excludes rights or remedies that cannot legally be excluded. To the extent permitted by law, the developer is not responsible for losses caused by inaccurate user entries, reliance on estimates for contraception or medical decisions, forgotten backup passwords, loss of access to a device or user-controlled backup location, or events outside reasonable control.")
        LegalBlock("11. Privacy",
            "Your use of Nivara is also covered by the Nivara Privacy Policy, available from Settings in the app and on the public Nivara policy website.")
        LegalBlock("12. Governing law",
            "These terms are governed by the laws of India. Disputes will be subject to the jurisdiction of competent courts in India, subject to any mandatory consumer rights and legal protections that apply.")
        LegalBlock("13. Contact",
            "For questions about these terms, email kuldeepky538@gmail.com. Please do not send unnecessary sensitive health details by email.")
    }
}


@Composable
private fun SocialProfiles() {
    val context = LocalContext.current
    val profiles = listOf(
        "Instagram" to "https://www.instagram.com/_kuldeep_kumar_yadav",
        "Facebook" to "https://www.facebook.com/share/1AHw1AevM5/",
        "X" to "https://x.com/kuldeep8577",
        "LinkedIn" to "https://www.linkedin.com/in/kuldeep-kumar-yadav-36042421b",
        "Discord" to "https://discord.gg/zm9UHNwu",
        "Snapchat" to "https://www.snapchat.com/add/kuldeep81710688"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Social profiles", style = MaterialTheme.typography.titleSmall,
            )
        profiles.forEach { (label, url) ->
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open $label profile") }
        }
    }
}

@Composable
fun AboutNivaraScreen() {
    val context = LocalContext.current
    var showContactForm by remember { mutableStateOf(false) }
    var contactName by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var contactSubject by remember { mutableStateOf("General question") }
    var contactMessage by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun openStoreListing() {
        val packageName = context.packageName
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        val storeIntent = when (installer) {
            "com.android.vending" -> Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + packageName))
            "com.sec.android.app.samsungapps" -> Intent(Intent.ACTION_VIEW, Uri.parse("samsungapps://ProductDetail/" + packageName))
            "com.amazon.venezia" -> Intent(Intent.ACTION_VIEW, Uri.parse("amzn://apps/android?p=" + packageName))
            else -> null
        }
        try {
            if (storeIntent != null) {
                context.startActivity(storeIntent)
            } else if (!installer.isNullOrBlank()) {
                val storeHome = context.packageManager.getLaunchIntentForPackage(installer)
                if (storeHome != null) {
                    context.startActivity(storeHome)
                    Toast.makeText(context, "Search for Nivara in your app store to leave feedback.", Toast.LENGTH_LONG).show()
                } else {
                    context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + packageName)))
                }
            } else {
                context.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + packageName)))
            }
        } catch (_: Exception) {
            Toast.makeText(context, "The app store could not be opened. Please try again later.", Toast.LENGTH_LONG).show()
        }
    }

    fun sendContactMessage() {
        if (contactMessage.isBlank()) {
            Toast.makeText(context, "Please write a message before sending.", Toast.LENGTH_SHORT).show()
            return
        }
        if (isSending) return
        isSending = true
        scope.launch {
            val sent = withContext(Dispatchers.IO) {
                runCatching {
                    val endpoint = URL("https://formsubmit.co/ajax/kuldeepky538@gmail.com")
                    val fields = linkedMapOf(
                        "name" to contactName.trim(),
                        "email" to contactEmail.trim(),
                        "_subject" to ("Nivara: " + contactSubject.trim().ifBlank { "Contact request" }),
                        "message" to contactMessage.trim(),
                        "app" to "Nivara",
                        "package" to context.packageName
                    )
                    val body = fields.entries.joinToString("&") { (key, value) ->
                        URLEncoder.encode(key, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8")
                    }
                    val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15000
                        readTimeout = 15000
                        doOutput = true
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    }
                    try {
                        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                        val code = connection.responseCode
                        val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                            ?.bufferedReader()?.use { it.readText() }.orEmpty()
                        code in 200..299 && response.contains("success", ignoreCase = true)
                    } finally {
                        connection.disconnect()
                    }
                }.getOrDefault(false)
            }
            isSending = false
            if (sent) {
                NivaraSoundEffects.playConfirmation()
                Toast.makeText(context, "Your message has been submitted.", Toast.LENGTH_LONG).show()
                contactName = ""
                contactEmail = ""
                contactSubject = "General question"
                contactMessage = ""
                showContactForm = false
            } else {
                Toast.makeText(context, "Your message could not be sent. Please check your internet connection and try again.", Toast.LENGTH_LONG).show()
            }
        }
    }
    LegalPage {
        LegalBlock("Nivara",
            "A private women's menstrual and everyday wellness companion, built around the idea that personal health records should remain under the user's control.", isHeading = true)
        LegalBlock("About Us",
            "Nivara is an independent project developed by Kuldeep Kumar Yadav. It began with a simple goal: make everyday menstrual and wellness tracking easier while keeping personal records private on the user's own phone.")
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://nivara-legal.vercel.app/")))
                }.onFailure {
                    Toast.makeText(context, "The Nivara website could not be opened. Please try again.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Visit Nivara website") }
        LegalBlock("The story behind Nivara",
            "Nivara began with an ordinary conversation with a close friend. She wanted a simple way to keep track of period dates and everyday wellbeing, but maintaining separate notes and spreadsheets felt inconvenient. She was also uncomfortable with the idea of placing personal health notes in an online account. That conversation led to a practical question: could a small, straightforward app keep these records organised on the phone, without asking for an account or sending them to a cloud service? Nivara is an independent project shaped by that everyday need. The friend's identity and private details are not shared.")
        LegalBlock("निवारा की शुरुआत",
            "निवारा की शुरुआत एक करीबी मित्र के साथ हुई सामान्य बातचीत से हुई। उन्हें मासिक धर्म की तारीख़ों और रोज़मर्रा की सेहत से जुड़ी बातों को व्यवस्थित रखने का आसान तरीका चाहिए था, लेकिन अलग-अलग नोट्स और स्प्रेडशीट संभालना सुविधाजनक नहीं लग रहा था। वे अपनी निजी स्वास्थ्य जानकारी किसी ऑनलाइन खाते में रखने को लेकर भी सहज नहीं थीं। इसी बातचीत से एक व्यावहारिक विचार आया: क्या ऐसा सरल ऐप बनाया जा सकता है जो जानकारी को फ़ोन पर ही व्यवस्थित रखे, खाता बनाने की माँग न करे और उसे किसी क्लाउड सेवा पर न भेजे? निवारा इसी रोज़मर्रा की ज़रूरत से प्रेरित एक स्वतंत्र परियोजना है। मित्र की पहचान और उनकी निजी जानकारी साझा नहीं की जाती।")
        LegalBlock("What you can do",
            "Record period dates and spotting; track symptoms and daily check-ins; keep a private journal; view cycle calendars and approximate estimates; optionally pause period predictions and reminders with Pregnancy Mode; view an approximate pregnancy timeline and offline educational information; set local reminders; protect the app with an optional PIN; and create a password-protected backup.")
        LegalBlock("Privacy by design",
            "Your wellness records are encrypted and stored on your phone and are not uploaded. An internet connection is used only for optional contact-form submissions. Nivara does not require sign-in, cloud sync, AI, advertising or analytics.")
        LegalBlock("Accessibility",
            "Nivara is designed with accessibility in mind, with clear text labels, screen-reader-friendly controls, structured headings and written alternatives for information that might otherwise be shown visually.")
        LegalBlock("Health information",
            "Nivara includes general menstrual and pregnancy information bundled inside the app for offline reading. The original summaries are based on public guidance from the World Health Organization, India's National Health Mission Mother and Child Protection Card, NHS pregnancy safety information, and India's Ministry of Health and Family Welfare. They are educational only; they do not assess personal symptoms, confirm pregnancy, diagnose, prescribe treatment or provide contraception advice. Cycle and due-date estimates are approximate and should not replace antenatal care.")
        LegalBlock("Developer",
            "Developed by Kuldeep Kumar Yadav. Nivara is an independently developed personal project.")
        LegalBlock("Support and contact",
            "Use the Contact the developer form below to send a message to the developer without opening an email application. FormSubmit forwards it to the support email after the receiving address has been activated once. Email: kuldeepky538@gmail.com")
        Button(onClick = { showContactForm = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Contact the developer")
        }
        OutlinedButton(onClick = { openStoreListing() }, modifier = Modifier.fillMaxWidth()) {
            Text("Rate Nivara and send feedback")
        }
        SocialProfiles()
        LegalBlock("App information",
            "App name: Nivara\nPackage name: com.nexus.nivara\nMinimum Android version: Android 9 (API 28)")
        LegalBlock("Copyright", "© 2026 Kuldeep Kumar Yadav. All rights reserved.")
    }

    if (showContactForm) {
        AlertDialog(
            onDismissRequest = { showContactForm = false },
            title = { Text("Contact the developer") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Write your message here and submit it. The first test submission may trigger a one-time email to the developer to activate the receiving address. After that address is confirmed, later messages should be delivered directly. Do not include private health details.")
                    OutlinedTextField(value = contactName, onValueChange = { contactName = it },
                        label = { Text("Your name (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it },
                        label = { Text("Reply email (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = contactSubject, onValueChange = { contactSubject = it },
                        label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = contactMessage, onValueChange = { contactMessage = it },
                        label = { Text("Message") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                }
            },
            confirmButton = { Button(onClick = { sendContactMessage() }, enabled = !isSending) { Text(if (isSending) "Sending…" else "Send message") } },
            dismissButton = { TextButton(onClick = { showContactForm = false }) { Text("Cancel") } }
        )
    }
}
