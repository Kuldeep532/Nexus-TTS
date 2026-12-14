# Nexus TTS

Nexus TTS is an Android text-to-speech engine project.

## Current features
- Microsoft Edge Read Aloud neural voices (online; unofficial integration).
- Forwarding to another installed Android text-to-speech engine.
- Speech rate, pitch, and volume controls.
- Optional emoji and symbol filtering.
- Custom pronunciation replacements.

## Build an APK
1. Open the **Actions** tab in this repository.
2. Select **Build Nexus TTS APK**.
3. Press **Run workflow** on the `main` branch.
4. When the run finishes, open it and download the `Nexus-TTS-debug-apk` artifact.
5. Install the APK on your Android phone.

The workflow runs only when started manually. It does not run for every code change.

## Important notes
- Microsoft neural voice support uses an unofficial Edge Read Aloud connection. It requires internet access and may stop working if Microsoft changes that service. It is not an official Microsoft SDK or service integration.
- The installed-engine option depends on the text-to-speech engines already installed on the phone.
- The source project has not yet been verified on a physical Android device. A successful automated build does not replace device, voice, and accessibility testing.

## Android project
- Application ID: `com.nexus.tts`
- Minimum Android version: Android 7.0 (API 24)
