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

### Required repository Actions secret

- `NIVARA_KEYSTORE_PASSWORD` — the password used for the existing PKCS12 signing key. Keep it private; never put it in the repository or share it in chat.

### Existing signing key

The manual **Generate Nivara signing key** workflow creates a PKCS12 file named `nivara.p12`, with alias `nivara`, and uploads it as the `nivara-keystore` artifact for up to 90 days. Generate a key only once, download it and keep a secure backup. Do not replace a key already used for a Play upload key. The combined build workflow also copies the same validated key into its own `nivara-keystore` artifact for 90 days, so the latest successful build run can be used as the key source for the next build.

### One combined testing and production build

Run **Nivara testing APK and production AAB** manually from the GitHub Actions page.

1. Enter the successful signing-key workflow run ID. The current successful key-generation run is `50077683121`; its original artifact is available until 24 December 2026. The combined build workflow preserves the same key in a new 90-day artifact after it validates the key.
2. Enter the version name and a positive version code.
3. Leave Google Play publishing turned off for a build-only test.
4. The workflow always runs Debug and Release unit tests.
5. Optionally enable `run_instrumented_tests` to run the encrypted-storage and backup/restore tests on an Android emulator. This uses additional GitHub Actions time, so it is off by default.
6. It creates a Debug APK for device testing only. This APK uses the standard Debug key and contains Debug-only testing support.
7. It creates a signed Release AAB using the existing Nivara key and alias `nivara`. This is the production package intended for Google Play.
8. It verifies both files and saves two separate artifacts:
   - `Nivara-testing-APK` — Debug APK, retained for seven days.
   - `Nivara-production-AAB` — signed production AAB, retained for fourteen days.
   - `nivara-keystore` — the same validated signing key, retained for ninety days and reusable by the next build run ID.

The workflow does not create a production APK. Google Play receives only the AAB, and only if publishing is explicitly enabled and the required confirmations and optional service-account secret are supplied.

### Optional Google Play publishing secret

Add `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` only if you later want the same workflow to upload the signed AAB to Google Play. Its value must be the complete service-account JSON provided for Google Play Developer API access. Do not add it for ordinary build and device testing.

Before any Play upload, complete and review the store listing, public Privacy Policy URL, Data safety answers, content rating, Health Apps declaration and public contact details. Do not select the production track until those items have been reviewed in Play Console.

## Build and test status

A previous manual run successfully built a Debug APK, ran unit tests and checked Release source compilation on an earlier commit. The current source changes still require a fresh run of the combined workflow. Real-device installation, reminder delivery, backup/restore and TalkBack testing are also required before declaring the app release-ready.

## Project contents

- Android application source: `app/`
- Public legal and About pages: `docs/`
- Manual GitHub Actions workflows: `.github/workflows/`
