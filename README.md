# Nexus TTS

Nexus TTS is an Android text-to-speech engine focused on screen-reader speech.

## Current implementation

- Piper offline voice catalog from the official sherpa-onnx model release.
- On-demand Piper model download and safe extraction into app-private storage.
- Piper speech synthesis through the official Sherpa-ONNX Android library and Piper phonemizer.
- Piper voice choices are grouped by language. Selecting a voice downloads it if needed and activates it automatically.
- Online Edge Read Aloud voices (unofficial integration; requires internet).
- Forwarding to another installed Android text-to-speech engine.
- Speech rate, pitch, volume, emoji/symbol filtering, and pronunciation replacements.

## Build an APK

1. Open the **Actions** tab in this repository.
2. Select **Build Nexus TTS APK**.
3. Press **Run workflow** on the `main` branch.
4. When the run finishes, open it and download the `Nexus-TTS-debug-apk` artifact.
5. Install the APK on your Android phone.

The workflow runs only when started manually. It downloads the official Sherpa-ONNX Android library during that build; the library is not committed into this repository. The APK currently packages 64-bit and 32-bit ARM native libraries.

## Piper offline voice notes

- The voice list and model packages are downloaded from the official sherpa-onnx release.
- Voice models are downloaded only when selected; they are not bundled into the APK.
- Model packages are stored privately inside the app and can be removed by clearing the app's data or uninstalling the app.
- The downloader checks package size, available storage, archive paths, and required model/token files before marking a voice installed.
- Each voice model has its own license. Check the individual model license before using or redistributing a model; the Sherpa-ONNX code license does not automatically apply to every voice model.
- Piper's native pitch control is not currently available. Speech rate and volume are applied by the Piper provider.

## Microsoft voice compliance

The Edge Read Aloud option is an unofficial online integration. It is not Microsoft's supported offline SDK and is not presented as an official Microsoft product integration.

Microsoft Embedded Speech access is limited and model packages are provided through Microsoft's approval and licensing process. Nexus TTS must use the official SDK and approved model files only. No Microsoft offline model is bundled or redistributed in this project.

## Verification status

The new Piper downloader, native runtime connection, and Android service routing have been added to the source. However, an APK build and physical-device/TalkBack test have not yet been run. Do not treat the feature as verified until the manual GitHub Actions build succeeds and the installed engine is tested on an Android phone.

## Android project

- Application ID: `com.nexus.tts`
- Minimum Android version: Android 7.0 (API 24)
