# Nivara

**A private women's wellness companion, designed with blind women in mind.**

Nivara is being developed for women, with a particular focus on blind and low-vision users. Each feature has its own clearly titled screen. The interface prioritizes meaningful spoken labels, predictable navigation, large touch targets, text-first controls and information that does not rely on color or visual charts alone.

## Product principles

- **For women:** cycle and menstrual wellness are central features, not optional extras in a gender-neutral tracker.
- **Designed for blind women:** TalkBack-first navigation, clear headings, descriptive button names, labeled form fields and readable chronological alternatives to visual calendars.
- **Privacy first:** personal information stays on the device.
- **Offline:** no account, cloud sync or internet permission.
- **No AI:** calculations use transparent, deterministic rules.
- **User control:** records can be reviewed and deleted.
- **Accessible appearance:** system-following Light/Dark themes with manual overrides.

## Current development build

- Android application ID: `com.nexus.nivara`.
- Dedicated screens for Home, Daily Check-in, Cycle Tracking, Symptoms, Calendar, Journal, Reminders, Reports and Settings.
- Encrypted on-device storage using AES-GCM and an Android Keystore-protected key.
- Period start and end records, flow intensity and personal notes.
- A simple next-period estimate based on the median gap between recent recorded period starts. It is an estimate only, not medical advice or contraception guidance.
- Symptom records with selectable symptoms and severity.
- Chronological cycle and symptom history designed as an accessible alternative to visual-only calendar layouts.
- Legacy daily check-in and journal records remain supported.
- No TTS engines, speech services, voice models, internet permission, sign-in, analytics or cloud integration.

## Important: development status

This is an early development build, not a finished or clinically validated health product. Reminder scheduling, a fully interactive calendar, accessible date selection, encrypted export and restore, app lock, full TalkBack testing and automated tests still need implementation.

The interface includes screen-reader-oriented labels and headings, but it has not yet been tested with blind women using TalkBack. Do not describe it as fully accessible until real-user testing and fixes are complete.

## Privacy and safety

Records are encrypted at rest using AES-GCM. The encryption key is created and held by Android Keystore. Android backup is disabled. The app has no internet permission and does not send health records to a server.

If the phone is reset, the app is uninstalled, or the protected key becomes unavailable, records may become unrecoverable. Encrypted export and restore are planned but not yet available. Do not use this development build as the only place to keep important health records.

Cycle estimates can be inaccurate, especially when cycles are irregular or there are few recorded dates. They must not be used to avoid pregnancy or make medical decisions. Nivara is not a medical device and does not diagnose or replace professional care.

## Build an APK

APK builds are manual only.

1. Open the repository's Actions page.
2. Select **Build Nivara APK**.
3. Choose **Run workflow** on the main branch.
4. When the run finishes, download the **Nivara-debug-apk** artifact.

## App details

- App name: Nivara
- Android application ID: `com.nexus.nivara`
- Minimum Android version: Android 9 (API 28)
- Developer: Kuldeep Kumar Yadav
- Operated by: Kuldeep Digital Services
