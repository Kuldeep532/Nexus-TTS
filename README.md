# Nivara

**A private women's wellness companion.**

Nivara is designed for everyday use, with clear navigation, screen-reader-friendly controls and written alternatives to visual information.

## Product principles

- **Privacy first:** personal health records are encrypted and kept on the device.
- **Accessible by design:** clear labels, structured headings, spoken date descriptions and written alternatives to calendar views.
- **Offline health tracking:** cycle estimates, records, guides and reminders work on the device.
- **No account or health-data cloud sync:** Nivara does not upload cycle, pregnancy, symptom, journal or profile records.
- **Optional contact form:** if you choose to contact the developer from inside the app, the message is sent to FormSubmit for delivery to the support email. The app therefore requests internet access for this voluntary feature only.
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
- Optional biometric protection and password-based app lock.
- Encrypted backup and restore, individual record deletion and permanent deletion of personal records.
- In-app Privacy Policy, Terms and Conditions, About Nivara and a contact form.
- System-following Light/Dark themes and manual appearance settings.

## Sound and vibration

The sound assets are included in `app/src/main/res/raw/`:

- `secure_click.mp3` — gentle success-confirmation sound, played only after supported actions succeed; it is not a tap sound.
- `soft_mar_notification.mp3` — reminder notification sound for Period and Daily Check-in notifications.
- `gentle_reminder.mp3` — retained as an unused alternate asset; it is not played as an additional reminder sound.

The master sound switch controls app and reminder sounds. Touch vibration and reminder vibration have separate controls. Ordinary taps, navigation and cancellations use haptic feedback only.

## Privacy and safety

Personal wellness records and the profile are encrypted at rest using AES-GCM. The encryption key is protected by Android Keystore. Android automatic app-data backup is disabled. Health records are not sent to a server.

The optional in-app contact form sends only the message details that the user chooses to submit (such as name, reply email, subject and message) to FormSubmit over an encrypted connection. FormSubmit forwards the message to the developer's support email and states that submissions are retained for 30 days. Do not include health details in contact messages. See the [Privacy Policy](https://nivara-legal.vercel.app/privacy-policy.html).

Portable backups use a separate password-based encryption key, allowing restoration on another device. The password is not saved by Nivara and cannot be recovered by the developer. Restoring a backup replaces the records currently stored in the app.

Cycle, ovulation, fertile-window and pregnancy due-date calculations are approximate calendar estimates. They may be inaccurate and must not be used to avoid pregnancy, confirm pregnancy or make medical decisions. Pregnancy Mode does not assess maternal or fetal health. Nivara is not a medical device and does not diagnose or replace professional care.

## Accessibility status

The interface includes TalkBack-oriented labels, headings, status announcements, text-first controls and written alternatives to visual calendar information. However, real-device TalkBack testing with blind users has not yet been completed. Accessibility must not be described as fully verified until that manual testing and any resulting fixes are complete.

The sample testing profile and notification-delivery test are available only in Debug/testing builds. They are not included in the production build. Real-device notification delivery and TalkBack navigation remain part of the manual release checks.

## Public legal and information pages

The public website is hosted on Vercel:

- About Nivara: https://nivara-legal.vercel.app/
- Privacy Policy: https://nivara-legal.vercel.app/privacy-policy.html
- Terms and Conditions: https://nivara-legal.vercel.app/terms-and-conditions.html

Support email: kuldeepky538@gmail.com.

The website is a separate static deployment. Its current content is published from the repository's `docs/` folder. If legal text changes, publish the updated files again.

### Updating the website

The public pages are simple HTML and CSS files in `docs/`:

- `docs/index.html` — About Nivara and contact details.
- `docs/privacy-policy.html` — Privacy Policy.
- `docs/terms-and-conditions.html` — Terms and Conditions.
- `docs/styles.css` — colours, spacing, accessibility and light/dark appearance.

To edit a page from a phone, open the Nivara repository on GitHub, open the required file inside `docs/`, choose Edit, make the wording change and commit it to `main`. The current Vercel project is deployed directly and is not connected to automatic Git deployments, so a GitHub edit alone will not update the live website. After the edit, create a new Production deployment in Vercel using the four files above. You can also simply tell the developer what wording or change you want; the files can be updated and the website republished for you.


## Release and signing workflows

All GitHub Actions workflows are manual. A push or pull request does not start an Android build, test or release.

1. Add a strong, unique repository Actions secret named `NIVARA_KEYSTORE_PASSWORD`.
2. Run **Generate Nivara upload signing key** once from the Actions page. Download the `nivara-upload-key` artifact and keep it in a safe place. The workflow creates a password-protected PKCS12 upload key for Kuldeep Kumar Yadav, Independent Android Developer.
3. Note the signing-key workflow run ID. The release workflow uses that run ID to retrieve the artifact. The artifact expires after seven days.
4. Add `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` only if you want the release workflow to upload the AAB to Google Play.
5. Run **Release Nivara APK and publish to Google Play** with the next version code and version name. Google Play upload is disabled unless explicitly confirmed. Production publishing also requires a separate confirmation.
6. After the upload key has been downloaded and safely backed up elsewhere, delete the temporary key-generation workflow if it is no longer needed. Deleting the workflow file does not delete an existing Actions artifact.

The release workflow creates a signed APK and Android App Bundle (AAB), and attaches the APK to a GitHub Release. Google Play receives the AAB only when publishing is explicitly confirmed. New Play Store apps use Android App Bundles. Enrol in Play App Signing and keep the upload key and passwords backed up securely.

Before any Play upload, complete and review the store listing, public Privacy Policy URL, Data safety answers, content rating, Health Apps declaration and public contact details. Do not select production until those items have been reviewed in Play Console.

## Build and test policy

The **Build Nivara APK** workflow is manual-only and runs a debug APK build, unit tests and a release-source compilation check. Do not run it until the owner has completed the agreed manual review and explicitly chooses to run compilation and tests.

No APK build, compile test, unit test, device test or TalkBack test has been run as part of the current release-preparation work.

## Project contents

- Android application source: `app/`
- Public legal and About pages: `docs/`
- Manual GitHub Actions workflows: `.github/workflows/`
