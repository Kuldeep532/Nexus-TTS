# Nivara

**Private by nature. Designed around you.**

Nivara is being rebuilt as a gender-inclusive personal wellness companion. The experience is intended for adults of all genders, with optional cycle tracking for people who want it.

## Product principles

- **Privacy first:** personal information should remain on the device by default.
- **Offline by design:** core features, reminders and calculations are intended to work without an account or cloud service.
- **No AI:** calculations will use transparent, deterministic rules rather than AI or machine learning.
- **User control:** entries should be editable and exportable by the person who created them.
- **Inclusive by design:** cycle-related tools are optional and do not define the rest of the app.
- **Accessible:** clear labels, readable layouts, TalkBack support and system-aware light/dark appearance.

## Current foundation

This branch replaces the previous text-to-speech application with a new Nivara Compose foundation.

Currently included:
- New Nivara app identity and Android application ID.
- A redesigned Material 3 interface with Today, Journal, Calendar and Settings sections.
- Automatic light/dark appearance following the device setting, with optional Light and Dark overrides.
- No TTS engines, voice models, speech services or TTS-specific permissions.
- No internet permission, sign-in, analytics or cloud integration.
- A manual-only GitHub Actions workflow for building a debug APK.

The wellness tracking, encrypted data store, reminders, cycle calculations, export/import and app lock are not implemented yet. They will be added only after their privacy and safety behavior is designed and tested. Do not use this foundation to store real health information yet.

## Privacy and safety commitments

The intended design is local-first: no personal wellness information should be sent to the developer or a third-party service. Sensitive records must be encrypted at rest before real tracking features are enabled. Backups, if added, should be user-initiated and clearly explained.

Nivara is not a medical device and will not diagnose conditions or replace professional medical care. Cycle and wellness estimates must be clearly described as estimates, not medical advice.

## Build an APK

APK builds are manual only. A push to the repository does not start a build.

1. Open the Actions page.
2. Select **Build Nivara APK**.
3. Choose **Run workflow** on the nivara-foundation branch.
4. When the run finishes, download the Nivara-debug-apk artifact.

## App details

- App name: Nivara
- Android application ID: com.nexus.nivara
- Minimum Android version: Android 9 (API 28)
- Developer: Kuldeep Kumar Yadav
- Operated by: Kuldeep Digital Services
