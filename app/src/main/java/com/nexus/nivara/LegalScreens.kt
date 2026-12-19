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
            "This Privacy Policy applies to the Nivara Android application and the Contact form and Join the Team form on the Nivara website. Nivara is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services in India. The contact details are provided at the end of this policy.", isHeading = true)
        LegalBlock("2. Our approach to privacy",
            "Nivara is designed to keep your personal wellness records on your phone. The app does not require an account and does not upload your profile, cycle, pregnancy, symptom, journal or daily check-in records to a Nivara server. The app does not include advertising, analytics, AI services or automatic online syncing. It does not collect information about how you use the app or send diagnostic reports. An internet connection is used when you choose to send a support message, open an external website or visit an app-store page. Information entered into either website form or the in-app forms is handled as explained in section 8.")
        LegalBlock("3. Information stored on your phone",
            "Depending on the features you use, Nivara may store your display name; usual cycle length and period duration; an optional last period start date; period start and end dates; spotting dates; flow details; cycle and contraception notes; symptoms, severity and notes; daily mood, energy, sleep duration, water-serving counts and journal notes; reminder preferences; and appearance, sound and vibration preferences. If you enable Pregnancy Mode, the date you enter for the first day of your last menstrual period and the Pregnancy Mode setting are stored to calculate an approximate timeline.")
        LegalBlock("4. How your information is used",
            "Your entries are used on your phone to show your records, prepare summaries, display your journal, calculate approximate cycle and pregnancy calendar estimates, and schedule reminders you choose. Pregnancy Mode pauses period predictions and period reminders while it is active. Turning Pregnancy Mode off does not automatically turn period reminders back on. Your records are not used for advertising, profiling, sale, AI training or automated medical decisions.")
        LegalBlock("5. Storage and security",
            "Your profile and wellness records are encrypted on your device using a strong encryption method. The key is protected by Android's secure storage. If you enable biometric protection, Android handles the fingerprint or face check; Nivara does not receive or store your biometric data. Automatic phone backups of Nivara's private app data are turned off. These safeguards help protect your information, but no device or storage method can be guaranteed completely secure.")
        LegalBlock("6. Reminders and permissions",
            "If you enable reminders, Android may ask for permission to show notifications. Period reminders, daily check-in reminders and the estimated delivery-date reminder are scheduled locally on your phone. General reminder messages are designed not to reveal period, pregnancy or symptom details on your lock screen. Nivara limits general reminder messages to no more than two per day. If Pregnancy Mode is active, a separate reminder may appear on the estimated due date you entered. These dates are calendar estimates only. You can turn reminders off in Nivara or in Android notification settings. When your phone restarts, Nivara restores any reminders you have enabled. Notification and vibration permissions are used only for the reminders you choose.")
        LegalBlock("7. Backups and exports",
            "You can create a portable, password-protected backup and choose where Android saves it. Nivara encrypts the backup before handing it to the location you choose on your phone. Nivara does not receive the backup file or its password. If you choose an online storage folder or share the file, that provider or recipient handles the copy under its own terms. Keep your backup password safe; Nivara cannot recover it. Deleting records from the app does not delete backup copies you saved elsewhere.")
        LegalBlock("8. Contact messages and other services",
            "Nivara does not send your wellness records to the developer and does not share them with advertisers, data brokers or companies that track app use. If you choose Contact support or Join the Team in the app, or submit either form on the website, the details you provide are sent over an encrypted connection through FormSubmit, a third-party message service. Contact forms send your name and message, plus your subject, reply email address and phone number if supplied. Team applications send your name, email address, area of interest, optional experience and message. Both types of submission are forwarded to the Nivara support email and handled under FormSubmit's privacy terms and stated retention period. Please keep contact messages general. Do not include period dates, pregnancy details, symptoms, medical records or other sensitive health information. If you choose to rate Nivara, the app opens its app-store listing. Google Play and other app stores independently handle downloads, ratings and store activity under their own privacy terms. Android handles notifications and choosing files.")
        LegalBlock("9. How long information is kept and how to delete it",
            "Your personal records remain in the app's private storage until you delete them or uninstall the app. To remove them, open Settings and choose Delete personal records. This removes your saved profile, check-ins, journal notes, cycle records and symptom records from this phone. It does not delete exported backup files or general app preferences. Delete exported copies separately from the place where you saved them. Uninstalling Nivara removes its private app data through Android; exported backups remain where you saved them. Contact messages and team applications are handled by FormSubmit under its privacy terms and stated retention period.")
        LegalBlock("10. Age requirement",
            "Nivara is intended for adults aged 18 and over. It is not designed for children, and we do not knowingly collect children's personal information through the app.")
        LegalBlock("11. Your choices and privacy questions",
            "You choose what information to enter. You can manage reminders, sound, vibration and biometric protection in the app, export a protected backup, and delete your personal records. For a privacy question or complaint, contact Kuldeep Digital Services at kuldeepky538@gmail.com. Please do not email sensitive health information.")
        LegalBlock("12. Changes to this policy",
            "If Nivara's features or information practices change, this policy will be updated to describe the change. The latest version will be available inside the app and on the public Nivara website.")
        LegalBlock("13. Applicable law",
            "This policy is intended to be read with the data-protection and consumer-protection laws applicable in India, including the Digital Personal Data Protection Act, 2023 and the rules as they come into force. Nothing in this policy limits rights that cannot legally be limited.")
        LegalBlock("Developer and operator",
            "Developed by Kuldeep Kumar Yadav — App Developer. Operated by Kuldeep Digital Services. Sarvamangalanagar, Durpa, Korba, Chhattisgarh, India. Support and privacy contact: kuldeepky538@gmail.com.")
    }
}

@Composable
fun TermsAndConditionsScreen() {
    LegalPage {
        Text("Last updated: 19 December 2026", style = MaterialTheme.typography.bodyMedium)
        LegalBlock("1. Agreement",
            "These Terms and Conditions apply to your use of the Nivara Android application and the Nivara website, including its contact form. Nivara is developed by Kuldeep Kumar Yadav and operated by Kuldeep Digital Services in India. By installing or using Nivara or using the website, you agree to these terms. If you do not agree, do not use the app or website.", isHeading = true)
        LegalBlock("2. Who can use Nivara",
            "Nivara is intended for adults aged 18 and over. It is not designed for children. By using the app, you confirm that you meet this age requirement.")
        LegalBlock("3. What Nivara provides",
            "Nivara provides on-device tools for recording menstrual dates, spotting, symptoms, daily wellness notes and reminders. It can show cycle history and approximate next-period, ovulation and fertile-window calendar estimates. Optional Pregnancy Mode pauses period predictions and period reminders and can display an approximate pregnancy timeline based on the date you enter for the first day of your last menstrual period. The app also provides general offline wellness information, personal summaries and password-protected backup and restore features.")
        LegalBlock("4. Health information and medical disclaimer",
            "Nivara is a personal tracking and general information tool. It is not a medical device, healthcare provider or substitute for a qualified doctor. It does not diagnose, treat, cure or prevent any disease or condition. Health Guide content is general information, not a personal diagnosis or treatment recommendation. Cycle, ovulation, fertile-window and pregnancy dates are estimates and may be inaccurate, especially when cycles are irregular or only a few dates have been recorded. Do not use these estimates to prevent pregnancy, plan contraception, confirm pregnancy or make medical decisions. Pregnancy Mode does not confirm pregnancy, assess maternal or fetal health, identify complications, recommend medicines or replace antenatal care. Contact a qualified healthcare professional about medical questions, unusual symptoms, severe pain, heavy bleeding or pregnancy concerns. In an emergency, contact local emergency services.")
        LegalBlock("5. Your information and entries",
            "You are responsible for the accuracy of the information you enter and for reviewing your records. Nivara's estimates depend on the dates and details you provide. You may edit or delete your records. Do not rely on Nivara as the only record of important health information.")
        LegalBlock("6. Storage, security and backups",
            "Your personal records are stored in encrypted form on your device. Protect your phone with its screen lock and keep your device software up to date. You may create a password-protected backup and choose where to save it. If you forget the backup password, Nivara cannot recover it. Restoring a backup replaces the records currently stored in the app. You are responsible for keeping backup files and passwords safe. Copies saved to cloud storage or shared with another person are handled by that provider or recipient.")
        LegalBlock("7. Reminders and permissions",
            "Reminders are optional and depend on notification permission and your device settings. You can change or turn off reminders in Nivara or Android settings. Reminder delivery can be affected by phone settings, battery-saving features, Android updates or loss of notification permission. Pregnancy Mode may schedule a notification for an estimated due date; this date is only a calendar estimate.")
        LegalBlock("8. Acceptable use",
            "Use Nivara and the website lawfully. Do not attempt to disrupt, damage or misuse the services. Do not attempt to access another person's private records or use Nivara to make decisions that require professional medical assessment. Nothing in these terms restricts an activity or right that applicable law does not allow us to restrict.")
        LegalBlock("9. Availability and changes",
            "We aim to keep Nivara and its website useful and available, but cannot promise uninterrupted access or compatibility with every device, Android version or browser. Features, content and services may be updated, changed, suspended or discontinued. Important changes to privacy practices will be reflected in the Privacy Policy.")
        LegalBlock("10. Intellectual property",
            "The Nivara name, app interface, original text and original app materials are owned by or used by the developer to the extent permitted by law. Android, app-store names and other third-party names and marks belong to their respective owners. You may use Nivara for your personal, lawful purposes; these terms do not transfer ownership of the app or its materials to you.")
        LegalBlock("11. Disclaimers and liability",
            "To the maximum extent permitted by applicable law, Nivara is provided without a promise that estimates will be accurate, uninterrupted or suitable for every purpose. Nothing in these terms excludes rights or remedies that cannot legally be excluded. To the extent permitted by law, the developer and operator are not responsible for losses arising from inaccurate entries, reliance on estimates for contraception or medical decisions, forgotten backup passwords, backup files you choose to store elsewhere, device problems or events outside reasonable control.")
        LegalBlock("12. Privacy",
            "Your use of Nivara and the website contact form is also covered by the Nivara Privacy Policy. The policy explains what stays on your phone and what information is sent if you choose to contact support.")
        LegalBlock("13. Governing law",
            "These terms are governed by the laws of India. Disputes will be subject to the jurisdiction of competent courts in India, subject to mandatory consumer rights and legal protections that apply.")
        LegalBlock("14. Contact",
            "For questions, support or complaints about Nivara or these terms, contact Kuldeep Digital Services at kuldeepky538@gmail.com. You may also use the contact form on the Nivara website. Please do not send sensitive health information through email or the contact form.")
        LegalBlock("Developer and operator",
            "Developed by Kuldeep Kumar Yadav — App Developer. Operated by Kuldeep Digital Services. Sarvamangalanagar, Durpa, Korba, Chhattisgarh, India. Support contact: kuldeepky538@gmail.com.")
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
    var showJoinForm by remember { mutableStateOf(false) }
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
            "Nivara does not require an account. Your profile, cycle history, symptoms, journal and check-ins are encrypted on your phone with protection provided by Android. Nivara does not receive your fingerprint or face data. Your personal wellness records are not uploaded or shared with the developer. An internet connection is used when you choose to contact support or open an external link."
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
            "Join the team",
            "Interested in contributing to Nivara? Send an application through the separate team form. General questions and support requests should use Contact support."
        )
        OutlinedButton(
            onClick = { showJoinForm = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Apply to join the team") }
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinTeamApplicationScreen(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Join the team", style = MaterialTheme.typography.titleLarge)
            Text("Tell us how you would like to contribute. This form is only for team applications.")
            OutlinedTextField(value = name, onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Name (required)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = email, onValueChange = { if (it.length <= 120) email = it },
                label = { Text("Email (required)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = area, onValueChange = { if (it.length <= 100) area = it },
                label = { Text("Area you can help with (required)") },
                placeholder = { Text("For example, product testing or content review") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = experience, onValueChange = { if (it.length <= 2000) experience = it },
                label = { Text("Relevant experience (optional)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = message, onValueChange = { if (it.length <= 4000) message = it },
                label = { Text("Message (required)") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
            if (status.isNotBlank()) Text(status)
            Button(
                onClick = {
                    when {
                        name.isBlank() -> status = "Please enter your name."
                        !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> status = "Please enter a valid email address."
                        area.isBlank() -> status = "Please tell us how you would like to contribute."
                        message.isBlank() -> status = "Please write a short message."
                        !sending -> {
                            sending = true
                            status = ""
                            scope.launch {
                                val sent = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val endpoint = URL("https://formsubmit.co/ajax/kuldeepky538@gmail.com")
                                        val fields = linkedMapOf(
                                            "name" to name.trim(),
                                            "email" to email.trim(),
                                            "area_of_interest" to area.trim(),
                                            "experience" to experience.trim(),
                                            "_subject" to "Nivara team application",
                                            "form_type" to "Team application",
                                            "message" to message.trim(),
                                            "source" to "Nivara Android app"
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
                                        } finally { connection.disconnect() }
                                    }.getOrDefault(false)
                                }
                                sending = false
                                if (sent) {
                                    NivaraSoundEffects.playConfirmation()
                                    status = "Your application has been sent. Thank you."
                                    name = ""; email = ""; area = ""; experience = ""; message = ""
                                } else {
                                    status = "Your application could not be sent. Check your internet connection and try again."
                                }
                            }
                        }
                    }
                },
                enabled = !sending,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (sending) "Sending…" else "Send application") }
        }
    }
}
