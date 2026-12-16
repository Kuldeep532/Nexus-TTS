# Nivara

**A private women's wellness companion, designed with blind women in mind.**

Nivara is being developed for women, with particular attention to blind and low-vision users. Each feature has a separate screen, predictable navigation, clear spoken labels and written alternatives to visual-only information.

## Product principles

- **For women:** menstrual and personal wellness are central to the experience.
- **Build with Accessibility:** clear spoken labels, headings, accessible date selection and written alternatives to visual-only information.
- **Privacy first:** personal records are encrypted on the device.
- **Offline by design:** no account, cloud sync or internet permission.
- **No AI:** cycle estimates use transparent calendar calculations.
- **User control:** records can be reviewed, deleted and exported in an encrypted backup.
- **Accessible appearance:** system-following Light/Dark themes with manual overrides.

## Current app features

- App name: **Nivara**
- Android application ID and namespace: `com.nexus.nivara`
- Dedicated screens for Home, Daily Check-in, Cycle Tracking, Symptoms, Calendar, Cycle Guide, Journal, Reminders, Reports and Settings.
- Mandatory first-run local profile with preferred name, usual cycle length, usual period duration, optional last period start date, reminder lead time and preferred reminder time.
- Profile details are stored in the encrypted local wellness file and included in password-protected backups. Nivara does not request phone number, email, home address, contacts, location or date of birth.
- Daily mood, energy, sleep, personal notes and a simple water-serving log (user-defined servings, not a prescribed hydration target).
- Period start and end records, separate spotting records, flow intensity, notes and optional private contraception notes.
- Cycle interval summaries and estimated next period date using the median of recent recorded intervals.
- Approximate ovulation date and fertile-window display, clearly marked as estimates and never as contraception guidance.
- Symptom logging with severity and optional notes, including loading saved entries back into the form for editing.
- Interactive monthly calendar with spoken date descriptions, selected-day details and a complete written history.
- Offline Cycle Guide with simple explanations of cycle dates, estimates, safe use and record keeping.
- Offline Health Guide with curated question-and-answer information on menstrual health, period pain, heavy bleeding, anaemia, hygiene, mental wellbeing, warning signs and preparing for a health appointment. Content is bundled in the app and does not make network requests.
- Optional Pregnancy Mode, with encrypted on-device storage of the entered last-period date, an approximate pregnancy-week and due-date overview, an antenatal appointment preparation checklist, and offline pregnancy safety Q&A.
- Pregnancy Mode pauses period predictions and period reminders without deleting existing cycle records. Ending the mode leaves period reminders off; the user must decide whether to re-enable them.
- Three primary destinations: Home, Records and Settings. Secondary settings actions such as app lock, appearance, daily reminder and encrypted backup open in focused dialogs.
- Accessible date picker for cycle and symptom entries.
- Local period reminders using Android notifications at the time selected in the profile. The reminder text is intentionally general so sensitive information is not shown on the lock screen. Android may delay delivery to save battery.
- Optional daily check-in reminders at a user-selected time. Notification text is generic and does not reveal cycle or symptom details. Both reminder types are scheduled on-device and restored after device restart.
- Optional six-digit app lock. The current PIN is required before the lock can be disabled.
- Individual record deletion and a permanent delete-all-records option.
- In-app Privacy Policy, Terms and Conditions, and About Nivara pages; matching public static pages are in the `docs/` folder.
- Portable, password-protected encrypted backup and restore. The backup can be moved to another device; the password is never saved by Nivara.
- AES-GCM encrypted local records with a key protected by Android Keystore.
- No TTS engines, voice models, speech services, internet permission, sign-in, analytics or cloud integration.

## Sound effects

The app includes optional sound controls in Settings. The sound files are not currently included in this repository.

Place these files in `app/src/main/res/raw/` (create the `raw` folder if it does not exist):

- `secure_click.mp3` — short button feedback inside the app.
- `gentle_reminder.mp3` — reminder preview inside Settings.
- `soft_mar_notification.mp3` — sound for Android reminder notifications.

Use lowercase file names and underscores only. The Sound effects switch in Settings turns app and reminder notification sounds on or off. Missing sound files do not prevent the project from compiling; the Settings section remains available and explains which files are missing.

## Accessibility and release status

The interface includes TalkBack-oriented labels, headings, status announcements, large text-first controls, separate spotting records, and a written alternative to the monthly calendar. However, **real-device TalkBack testing with blind women has not yet been completed**. Accessibility should not be described as fully verified until that testing and any resulting fixes are complete.

The sample testing profile and notification-delivery test are shown only in Debug/testing builds. They are not included in the production build. The notification test checks whether Android accepts a test notification; the user should also confirm that it appears on the device. Real-device notification and TalkBack checks remain part of manual release verification.

## Privacy and safety

Personal records are encrypted at rest using AES-GCM. The encryption key is created and held by Android Keystore. Android backup is disabled. The app has no internet permission and does not send health records to a server.

Portable backups use a separate password-based encryption key, allowing restoration on another device. Keep the backup password safe: Nivara does not store it and cannot recover a forgotten password. Restoring a backup replaces the records currently saved on the phone.

If the phone is reset, the app is uninstalled, or the protected key becomes unavailable, locally stored records may become unrecoverable unless an encrypted backup has been made.

Cycle, ovulation, fertile-window and pregnancy due-date calculations are approximate calendar estimates. They may be inaccurate and must not be used to avoid pregnancy, confirm pregnancy or make medical decisions. Pregnancy Mode does not assess maternal or fetal health. Nivara is not a medical device and does not diagnose or replace professional care.

## Public legal pages

The Privacy Policy, Terms and Conditions and About Nivara pages are provided as static HTML files in `docs/` for a separate Vercel-hosted legal website. The intended Vercel project name is `nivara-legal`, with `docs/` as its root directory. Publish the site and verify each page over HTTPS before entering its Privacy Policy URL in Google Play Console. Support email: `kuldeepky538@gmail.com`. The About page includes the developer's public social profile links.

## Release and signing workflows

All release workflows are manual. A push to the repository does not create a signed release or publish anything.

1. Add repository Actions secrets named `NIVARA_KEYSTORE_PASSWORD`, using strong, unique passwords.
2. Run **Generate Nivara upload signing key** once from the Actions page. Download the `nivara-upload-key` artifact and keep it in a safe place. The workflow creates a password-protected PKCS12 upload key for **Kuldeep Kumar Yadav, Independent Android Developer**. It does not identify a company.
3. Note the run ID of the key-generation workflow. The release workflow needs this ID to retrieve the key artifact. The artifact expires after seven days.
4. Add a Google Play service-account JSON as the repository secret `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` only if you want the workflow to upload to Google Play.
5. Run **Release Nivara APK and publish to Google Play** with the next version code and version name. The workflow creates a signed APK and Android App Bundle (AAB), and attaches the APK to a GitHub Release. Google Play publishing is off unless you explicitly confirm it and confirm that the store listing, privacy policy, Data safety answers, content rating and public contact details are ready. Production needs a second confirmation.
6. After downloading and safely storing the upload key, delete `.github/workflows/generate-signing-keystore.yml` as planned. Deleting the workflow file does not delete the already-created run artifact.

**Important:** Google Play accepts Android App Bundles (AAB) for new app publishing; the APK is provided as a separate installable release file. The release workflow publishes the AAB, not the APK, to the selected Play track. The country availability, including India, is configured in Play Console. Do not select production until the store listing, privacy policy, Data safety answers, content rating and required declarations have been reviewed.

The upload key is not the same as the Google Play app-signing key. Enrol in Play App Signing when creating the Play listing and keep the upload key and its passwords backed up securely.

## Build a debug APK

APK builds are manual only. A push or pull request does not start a build. The build workflow is triggered only by an explicit manual action from the Actions page.

1. Open the repository's Actions page.
2. Select **Build Nivara APK**.
3. Choose **Run workflow** on the `main` branch.
4. When the run finishes, download the **Nivara-debug-apk** artifact.

Do not run this workflow until the implementation is ready for the agreed compilation and testing stage.

## App details

- App name: Nivara
- Android application ID: `com.nexus.nivara`
- Google Play target API: 36 (Android 16)
- Minimum Android version: Android 9 (API 28)
- Developer: Kuldeep Kumar Yadav
- Developer type: Independent Android developer
- Project type: Personal project, not developed or operated by a company
