package com.nexus.nivara

import com.nexus.nivara.audio.NivaraSoundEffects
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = if (isHeading) Modifier.semantics { heading() } else Modifier
        )
        Text(body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun PrivacyPolicyScreen() {
    LegalPage {
        Text("Last updated: 19 December 2026", style = MaterialTheme.typography.bodyMedium)
        LegalBlock("1. Who this policy covers",
            "This Privacy Policy applies to the Nivara Android application (package name: com.nexus.nivara). Nivara is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services in India.", isHeading = true)
        LegalBlock("2. Our privacy approach",
            "Nivara is designed to keep personal wellness records on your phone. The app does not require an account and does not upload cycle, pregnancy, symptom, journal or profile records. An internet connection is used only when you choose to send a message from Settings > Contact and feedback. Nivara does not send crash reports or usage information. The app does not include advertising, analytics, AI or cloud-sync services.")
        LegalBlock("3. Information saved on your phone",
            "Depending on the features you choose, Nivara can save your display name; usual cycle length and period duration; optional last period start date; period start and end dates; spotting dates; flow details; optional cycle notes and contraception notes; symptoms, severity and notes; daily mood, energy, sleep duration, water-serving counts and journal notes; reminder preferences; and app appearance and sound preferences. If you enable Pregnancy Mode, the first day of the last menstrual period that you enter and the Pregnancy Mode setting are stored in the encrypted profile to calculate an approximate timeline.")
        LegalBlock("4. Why this information is used",
            "The information is used only on your device to display your records, calculate approximate cycle and pregnancy calendar estimates, prepare reports, show your private journal and schedule reminders that you request. Pregnancy Mode pauses period predictions and period reminders while it is enabled; ending it does not automatically turn period reminders back on. It is not used for advertising, profiling, sale, AI training or automated medical decisions.")
        LegalBlock("5. Storage and security",
            "Wellness records and your profile are encrypted on the device using AES-GCM. The encryption key is protected by Android Keystore. Biometric checks are handled by Android. Nivara does not receive or store your fingerprint or face data. Android automatic app-data backup is disabled for Nivara. These safeguards reduce risk but cannot guarantee that every device, operating system or backup location is secure.")
        LegalBlock("6. Reminders and permissions",
            "If you enable reminders, Android may ask permission to show notifications. Daily check-in and period reminders are scheduled locally on your phone. Their notification text is intentionally general and does not state period, pregnancy or symptom information. Pregnancy Mode pauses period reminders while it is active. Nivara also uses the Android boot notification to reschedule an enabled reminder after the phone restarts. You can turn reminders off in the app or in Android notification settings.")
        LegalBlock("7. Exported backups",
            "You may create a portable, password-protected backup and choose where Android saves it. Nivara encrypts the backup before handing it to the Android file picker. Nivara does not receive the backup file or its password. If you choose a cloud-backed folder or share the file, that storage or sharing provider handles the copy under its own terms. Keep the backup password safe; Nivara cannot recover it.")
        LegalBlock("8. Sharing, feedback and third parties",
            "Nivara does not send your wellness records to the developer and does not share them with advertisers, data brokers or analytics providers. If you use Contact support in Settings or submit the Nivara website contact form, the name and message you provide, plus the subject, reply email address or phone number if supplied, are sent over an encrypted internet connection to FormSubmit, a third-party form-delivery service, which forwards the message to the Nivara support email. FormSubmit states that submissions are retained for 30 days. Do not include period dates, pregnancy details, symptoms or other sensitive health information. If you choose to rate Nivara, the app opens its Google Play listing. Store providers independently handle downloads, ratings and store activity under their own privacy terms. Nivara does not receive your store account or payment details.")
        LegalBlock("9. Retention and deletion",
            "Your records remain in the app's private storage until you delete them or remove the app. Use Settings, then Delete personal records, to erase the saved profile, check-ins, journal notes, cycle records and symptom records from this phone. This action does not erase backup files that you previously exported, and it does not remove general app preferences. Delete exported copies separately using the storage location where you saved them. Uninstalling the app removes its private app data through Android; an exported backup remains wherever you saved it.")
        LegalBlock("10. Children",
            "Nivara is intended for adults aged 18 and over and is not designed for children. The app does not knowingly collect information from children through a server because it does not transmit personal records to a server.")
        LegalBlock("11. Your choices and questions",
            "You can choose what to enter, turn reminders and sounds off, export an encrypted backup, and delete records from within the app. You can send a message using Contact support in Settings > Contact and feedback. Messages are delivered through FormSubmit to kuldeepky538@gmail.com. For privacy questions, email kuldeepky538@gmail.com. Please do not send sensitive health details through the contact form or email.")
        LegalBlock("12. Changes to this policy",
            "If app features or data practices change, this policy will be updated before the changed practice is introduced. The latest version will be available in Nivara and on the public Nivara policy website.")
        LegalBlock("13. Applicable law",
            "This policy is intended to be read with applicable Indian data-protection and consumer-protection laws, including the Digital Personal Data Protection Act, 2023 and the rules and commencement notifications applicable from time to time.")
    }
}

@Composable
fun TermsAndConditionsScreen() {
    LegalPage {
        Text("Last updated: 19 December 2026", style = MaterialTheme.typography.bodyMedium)
        LegalBlock("1. Agreement",
            "These Terms and Conditions apply to your use of the Nivara Android application (com.nexus.nivara), developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services. By installing or using Nivara, you agree to these terms. If you do not agree, do not use the app.", isHeading = true)
        LegalBlock("2. Intended users",
            "Nivara is intended for adults aged 18 and over. It is not designed or marketed as an app for children.")
        LegalBlock("3. What Nivara does",
            "Nivara provides private, on-device tools for recording menstrual dates, spotting, symptoms, daily wellness notes and reminders. It can display approximate cycle, next-period, ovulation and fertile-window calendar estimates. Optional Pregnancy Mode pauses period predictions and period reminders, and displays an approximate pregnancy timeline based on the first day of the last menstrual period that you enter.")
        LegalBlock("4. Not medical advice",
            "Nivara is a personal tracking and information tool. It is not a medical device, healthcare provider or substitute for a qualified doctor. It does not diagnose, treat, cure or prevent any disease or condition. Estimates are not medical predictions and may be inaccurate, especially when cycles are irregular or there are few recorded dates. Do not use cycle, ovulation or fertile-window estimates to prevent pregnancy, plan contraception, confirm pregnancy or make medical decisions. Pregnancy Mode does not confirm pregnancy, assess maternal or fetal health, identify complications, recommend medicines or replace antenatal care. Its due-date estimate may be inaccurate and must not be used to make medical decisions. Seek advice from a qualified healthcare professional for medical questions, unusual symptoms, severe pain, heavy bleeding or concerns during pregnancy. In an emergency, contact local emergency services.")
        LegalBlock("5. Your entries and responsibility",
            "You are responsible for the accuracy of information you enter and for reviewing your records. Nivara's estimates depend on the dates and details you provide. You may edit or delete your records. Do not rely on the app as the only record of important health information.")
        LegalBlock("6. Local storage and backups",
            "Your records are stored on your device. Protect access to your phone with its screen lock and biometric settings. Encrypted backups are protected by the password you choose. If you forget that password, Nivara cannot restore the backup. Restoring a backup replaces the records currently stored in the app. You are responsible for keeping backup files and passwords in a safe place.")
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
    LegalPage {
        LegalBlock(
            "About Nivara",
            "Nivara is a private menstrual and everyday wellness companion. It helps you understand and record your cycle, symptoms and daily wellbeing in one place. The app is designed to keep your personal information on your phone.",
            isHeading = true
        )
        LegalBlock(
            "Cycle tracking and calendar",
            "Record period start and end dates, spotting and cycle notes. View your history in the calendar and see approximate next-period, cycle, ovulation and fertile-window estimates based on the dates you enter."
        )
        LegalBlock(
            "Symptoms and daily wellbeing",
            "Record symptoms, their severity and notes. Use Daily check-in to keep track of mood, energy, sleep and water intake. Review your entries in your private journal, reports and insights."
        )
        LegalBlock(
            "Pregnancy Mode",
            "Pregnancy Mode provides an approximate pregnancy timeline based on the date you enter. It pauses period predictions and period reminders while it is active. It does not confirm pregnancy or replace medical care."
        )
        LegalBlock(
            "Health guide and reminders",
            "The Health Guide provides general information for common cycle and wellbeing questions and works offline. Optional period and daily check-in reminders are scheduled on your phone. You can choose reminder times and manage notification sound and vibration in Settings."
        )
        LegalBlock(
            "Privacy and security",
            "Nivara does not require an account. Your profile, cycle history, symptoms, journal and check-ins are encrypted on your phone using Android Keystore. Nivara does not receive your fingerprint or face data. Your personal wellness records are not uploaded or shared with the developer. An internet connection is used when you choose to contact support or open an external link."
        )
        LegalBlock(
            "Backups and personal controls",
            "You can create a password-protected backup and restore it when needed. You control your app appearance, sounds, vibration, biometric protection and reminders. You can also delete your saved personal records from Settings."
        )
        LegalBlock(
            "Accessibility",
            "Nivara is designed with clear labels, simple navigation and screen-reader support to make its features easier to use."
        )
        LegalBlock(
            "Important health information",
            "Nivara is a personal tracking and information tool, not a medical device or healthcare provider. Cycle and pregnancy dates are estimates. Do not use them for contraception or medical decisions. Speak with a qualified healthcare professional about health concerns."
        )
        LegalBlock(
            "Join the Nivara team",
            "We are inviting a woman to join Nivara as a product-guidance team member. Nivara focuses on menstrual and women’s everyday wellness, so a woman’s lived experience can help us understand real needs, review feature ideas, improve wording and guide ease of use. The role is to provide product feedback and development guidance, not medical advice. If you are interested, send us a message through Settings > Contact and feedback or contact us on Instagram."
        )
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/_kuldeep_kumar_yadav")))
                }.onFailure {
                    Toast.makeText(context, "Instagram could not be opened. Please use Contact and feedback in Settings.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Message us on Instagram") }
        LegalBlock("More from Nivara", "Visit the website or connect through social media.", isHeading = true)
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://nivara-legal.vercel.app/")))
                }.onFailure {
                    Toast.makeText(context, "The Nivara website could not be opened. Please try again.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Nivara website") }
        SocialProfiles()
        Text("Developed by Kuldeep Kumar Yadav — App Developer, Entrepreneur and Digital Product Creator", style = MaterialTheme.typography.bodyMedium)
        Text("Operated by Kuldeep Digital Services", style = MaterialTheme.typography.bodyMedium)
        Text("Korba, Chhattisgarh, India", style = MaterialTheme.typography.bodySmall)
        Text("© 2026 Kuldeep Kumar Yadav. All rights reserved.", style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactSupportScreen(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var replyEmail by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("General question") }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Contact and feedback", style = MaterialTheme.typography.titleLarge)
            Text("Share a question, report a problem or send feedback. Please do not include personal health information.")
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Name (required)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = replyEmail,
                onValueChange = { if (it.length <= 120) replyEmail = it },
                label = { Text("Email (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 30) phone = it },
                label = { Text("Phone number (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = subject,
                onValueChange = { if (it.length <= 100) subject = it },
                label = { Text("Subject") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 5000) message = it },
                label = { Text("Message (required)") },
                placeholder = { Text("Write your message here") },
                supportingText = { Text("Please do not include private health information.") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )
            if (status.isNotBlank()) {
                Text(status)
            }
            Button(
                onClick = {
                    when {
                        name.isBlank() -> status = "Please enter your name."
                        message.isBlank() -> status = "Please write your message."
                        !sending -> {
                            sending = true
                            status = ""
                            scope.launch {
                                val sent = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val endpoint = URL("https://formsubmit.co/ajax/kuldeepky538@gmail.com")
                                        val fields = linkedMapOf(
                                            "name" to name.trim(),
                                            "email" to replyEmail.trim(),
                                            "phone" to phone.trim(),
                                            "_subject" to ("Nivara: " + subject.trim().ifBlank { "Contact request" }),
                                            "message" to message.trim(),
                                            "app" to "Nivara"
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
                                sending = false
                                if (sent) {
                                    NivaraSoundEffects.playConfirmation()
                                    status = "Your message has been sent. Thank you."
                                    name = ""
                                    replyEmail = ""
                                    phone = ""
                                    subject = "General question"
                                    message = ""
                                } else {
                                    status = "Your message could not be sent. Check your internet connection and try again."
                                }
                            }
                        }
                    }
                },
                enabled = !sending,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (sending) "Sending…" else "Send message")
            }
        }
    }
}
