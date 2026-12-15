# Nivara

**Private by nature. Designed around you.**

Nivara is a gender-inclusive personal wellness companion for adults, with optional cycle tracking planned as a separate, user-controlled feature.

## Product principles

- **Privacy first:** personal information stays on the device by default.
- **Offline by design:** core features are designed to work without an account or cloud service.
- **No AI:** calculations use transparent, deterministic rules.
- **User control:** entries can be reviewed, edited and deleted by the person who created them.
- **Inclusive by design:** cycle-related tools are optional and do not define the rest of the app.
- **Accessible:** clear labels, readable layouts, TalkBack-friendly controls and system-aware light/dark appearance.

## Implemented foundation

- Nivara app identity and Android application ID: `com.nexus.nivara`.
- Material 3 interface with Today, Journal, Calendar and Settings sections.
- System-following Light/Dark appearance with manual overrides.
- Daily wellness check-in for mood, energy, sleep duration and notes.
- Journal and history views for saved entries.
- Daily entries encrypted using AES-GCM with an Android Keystore-protected key.
- Atomic file updates to reduce the risk of partial writes.
- No TTS engines, speech services, voice models, internet permission, sign-in, analytics or cloud integration.
- Manual-only GitHub Actions workflow for building a debug APK.
- One workflow for changing the app name, Android package name, tagline and repository name.

## Still planned

The following features are not implemented yet:
- Optional cycle tracking and transparent cycle estimates.
- Local reminders and notification controls.
- App lock and stronger access controls for opening the wellness area.
- User-initiated encrypted export and restore.
- More detailed wellness history and accessible insights.
- Automated tests and a verified release build.

Do not treat this foundation as a finished health tracker. It is an early development build. Sensitive health records should only be added after the remaining privacy and safety features have been implemented and tested.

## Privacy and safety

Wellness entries are encrypted at rest using AES-GCM. The encryption key is created and held by Android Keystore and is not stored in the app's data file. Android app backup is disabled. The app has no internet permission and does not send personal wellness information to the developer or a third-party service.

If the device is reset, the app is uninstalled, or its protected key is invalidated, saved information may become unrecoverable. An encrypted, user-controlled backup and restore feature is planned but is not available yet.

Nivara is not a medical device and will not diagnose conditions or replace professional medical care. Cycle and wellness estimates will be clearly described as estimates, not medical advice.

## Build an APK

APK builds are manual only. A push to the repository does not start a build.

1. Open the Actions page.
2. Select **Build Nivara APK**.
3. Choose **Run workflow** on the main branch.
4. When the run finishes, download the **Nivara-debug-apk** artifact.

## App details

- App name: Nivara
- Android application ID: `com.nexus.nivara`
- Minimum Android version: Android 9 (API 28)
- Developer: Kuldeep Kumar Yadav
- Operated by: Kuldeep Digital Services
