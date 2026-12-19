# Nivara

**A private women's wellness companion.**

Nivara is designed for everyday use, with clear navigation, screen-reader-friendly controls and written alternatives to visual information.

## Product principles

- **Privacy first:** personal health records are encrypted and kept on the device.
- **Accessible by design:** clear labels, structured headings, spoken date descriptions and written alternatives to calendar views.
- **Offline health tracking:** cycle estimates, records, guides and reminders work on the device.
- **No account or health-data cloud sync:** Nivara does not upload cycle, pregnancy, symptom, journal or profile records.
- **Optional contact form:** if you choose to contact Nivara support from inside the app, the message is sent to FormSubmit for delivery to the support email. The app therefore requests internet access for this voluntary feature only.
- **No advertising, analytics, crash reporting or AI.**
- **Version 1.0 scope:** the AI chatbot is intentionally deferred to Version 2.0. Its offline question-and-answer dataset is kept outside the Android app assets, so it is not included in the Version 1.0 APK or AAB.
- **User control:** records can be reviewed, edited, deleted and exported in a password-protected encrypted backup.

## App details

- App name: **Nivara**
- Android application ID: `com.nexus.nivara`
- First public release target: **1.0**
- Version name default: `1.0.0`
- Minimum Android version: Android 9 (API 28)
- Target SDK: 36
- Developer: Kuldeep Kumar Yadav, Independent Professional Android Developer
- Support: kuldeepky538@gmail.com

## Current features

- Three primary destinations: Home, Records and Settings.
- Encrypted first-run profile and profile editing, including usual cycle length, period duration, optional last-period date and reminder preferences.
- Daily mood, energy, sleep, personal notes and a user-defined water-serving log.
- Period start and end records, spotting, flow details, notes and optional contraception notes.
- Cycle interval summaries and approximate next-period, ovulation and fertile-window calendar estimates. These are not contraception guidance.
- Symptom logging, calendar, private journal and reports.
- Offline Cycle Guide and Health Guide.
- Optional Pregnancy Mode with an approximate week/day and due-date overview, antenatal appointment checklist and offline pregnancy safety guide. Pregnancy Mode pauses period predictions and period reminders without deleting existing cycle records.
- Local period and daily check-in reminders. Notification messages are general and do not reveal personal health details on the lock screen.
- Optional fingerprint or face protection. No separate Nivara password is required.
- Encrypted backup and restore, individual record deletion and permanent deletion of personal records.
- In-app Privacy Policy, Terms and Conditions, About Nivara and a contact form.
- Light and Dark appearance options.

## Sound and vibration

The sound assets are included in `app/src/main/res/raw/`:

- `secure_click.mp3` — gentle success-confirmation sound, played only after supported actions succeed; it is not a tap sound.
- `soft_mar_notification.mp3` — reminder notification sound for Period and Daily Check-in notifications.
- `gentle_reminder.mp3` — retained as an unused alternate asset; it is not played as an additional reminder sound.

The master sound switch controls app and reminder sounds. Touch vibration and reminder vibration have separate controls. Ordinary taps, navigation and cancellations use haptic feedback only.

## Privacy and safety

Personal wellness records and the profile are encrypted at rest using AES-GCM. The encryption key is protected by Android Keystore. Android automatic app-data backup is disabled. Health records are not sent to a server.

The optional in-app contact form sends only the message details that the user chooses to submit (name and message are required; reply email and phone are optional, with a subject) to FormSubmit over an encrypted connection. FormSubmit states that submissions are retained for 30 days. Do not include health details in contact messages. See the [Privacy Policy](https://nivara-legal.vercel.app/privacy-policy.html).

Portable backups use a separate password-based encryption key, allowing restoration on another device. The password is not saved by Nivara and cannot be recovered by the developer. Restoring a backup replaces the records currently stored in the app.

Cycle, ovulation, fertile-window and pregnancy due-date calculations are approximate calendar estimates. They may be inaccurate and must not be used to avoid pregnancy, confirm pregnancy or make medical decisions. Pregnancy Mode does not assess maternal or fetal health. Nivara is not a medical device and does not diagnose or replace professional care.

## Accessibility status

The interface includes TalkBack-oriented labels, headings, status announcements, text-first controls and written alternatives to visual calendar information. Real-device TalkBack testing with blind users has not yet been completed. Accessibility must not be described as fully verified until manual testing and any resulting fixes are complete.

The sample testing profile and notification-delivery test are available only in Debug/testing builds. They are not included in the production build. Real-device notification delivery and TalkBack navigation remain part of the manual release checks.

## Public legal and information pages

The public website is hosted on Vercel:

- About Nivara: https://nivara-legal.vercel.app/
- Privacy Policy: https://nivara-legal.vercel.app/privacy-policy.html
- Terms and Conditions: https://nivara-legal.vercel.app/terms-and-conditions.html

Support email: kuldeepky538@gmail.com.

The website content is published from the repository's `docs/` folder. The Vercel project is deployed manually from the `main` branch; a GitHub edit alone does not update the live website. After website changes, create a new Production deployment for the `docs` directory.

## Signing and build workflows

All GitHub Actions workflows are manual. A push or pull request does not start an Android build, test or release.

### Required repository Actions secrets

- `NIVARA_KEYSTORE_BASE64` — Base64 text of the existing `nivara.p12` signing key.
- `NIVARA_KEYSTORE_PASSWORD` — password for the existing PKCS12 signing key.

Keep both secrets private. The workflow restores the key only on its temporary runner, validates alias `nivara`, uses it to sign release files, and removes the temporary signing file at the end. No signing-key artifact or previous workflow run ID is needed. Do not generate a replacement key; updates must keep using the original signing key.

### Three build choices

Run **Nivara Android Build** manually from GitHub Actions:

1. **Debug APK** — creates a Debug APK for phone testing. It includes Debug-only testing support and does not need the production signing key.
2. **Production APK + AAB** — runs Debug and Release unit tests, then creates and verifies both signed release files using the existing Nivara key.
3. **Compile and Upload** — creates the signed Production APK and AAB, then uploads the AAB to the selected store.

Enter a version name and a positive version code. Increase the version code for every new store release. Emulator tests are optional and use additional GitHub Actions time, so they remain off by default.

Build files are saved as temporary downloadable GitHub artifacts:
- `Nivara-Debug-APK` — retained for 7 days.
- `Nivara-Production-APK` — retained for 14 days.
- `Nivara-Production-AAB` — retained for 14 days.

These are app build downloads, not signing-key storage. They expire automatically and can be recreated by running the manual workflow again.

### Store upload setup

**Google Play Store:** add `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` to repository Actions secrets and configure the service account with the required Play Console access. The workflow uploads the AAB to the selected track (internal, alpha, beta or production). Before uploading, complete the store listing, public Privacy Policy, Data safety, content rating, Health Apps declaration and required contact details. Production-track upload requires confirmation.

**Indus Appstore:** add `INDUS_APP_STORE_API_TOKEN` to repository Actions secrets. Indus automated uploads are for updates after the app's first release has already been approved and published there; the first submission and listing must be completed manually in the Indus Developer Dashboard. The workflow then uploads the signed AAB using the same Nivara signing key.

The two store credentials are only needed for the corresponding upload choice. They are not needed for Debug APK or Production APK + AAB builds.

## Build and test status

A previous manual run successfully built a Debug APK, ran unit tests and checked Release source compilation on an earlier commit. The current source changes still require a fresh run of the combined workflow. Real-device installation, reminder delivery, backup/restore and TalkBack testing are also required before declaring the app release-ready.

## Project contents

- Android application source: `app/`
- Public legal and About pages: `docs/`
- Manual GitHub Actions workflows: `.github/workflows/`
