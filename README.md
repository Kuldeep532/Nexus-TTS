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
## Piper voice package downloads

- Added an on-demand downloader for the official sherpa-onnx Piper release packages (`.tar.bz2`).
- Downloads are stored in app-private storage and are not included in the APK.
- The downloader checks the secure download address, available storage, package size, archive paths, and extracted size.
- Extraction occurs in a temporary folder. The voice is moved into its final location only after a compatible ONNX model and token data are found.
- A failed download or extraction is cleaned up rather than being shown as an installed voice.
- The download manager exposes progress updates for a future accessible download screen.

**Current limitation:** this adds model-package download and storage only. The sherpa-onnx native runtime, Piper phonemizer, model initialization, speech output, and screen-reader voice selection are not yet connected.

## Official Sherpa Piper catalog

- Added discovery of the official sherpa-onnx `tts-models` release catalog.
- The catalog lists Piper bundles in sherpa-onnx's expected model format, including locale, voice name, quality tier, quantization, and archive size.
- This is catalog discovery only. Archive download/extraction, model loading, playback, voice selection, and TalkBack verification are still pending.
- Individual model licenses must be checked before redistribution or bundling.

## Offline voice library foundation

- Added an on-demand Piper catalog reader backed by the upstream Piper voice catalog.
- Added private on-device storage for downloaded voice model and configuration files.
- Downloads are saved only after their MD5 checksums match the upstream catalog.
- Voice files are downloaded when requested instead of bundling every language in the APK.

**Integration status:** this is the download foundation only. The voice picker, download-on-first-selection flow, and Sherpa-ONNX synthesis runtime still need to be connected before Piper voices can be selected or spoken by the screen reader. Do not treat the current APK as having offline Piper playback yet.

## Planned screen-reader engine work

1. Integrate the Sherpa-ONNX Android runtime and Piper phonemization support.
2. Connect downloaded models to the Android screen-reader speech service.
3. Add language and voice discovery, first-selection download, automatic voice activation, and voice preview.
4. Add speech modes, symbol pronunciation controls, audio boost, and accessible speech controls.
5. Add Microsoft Embedded Speech only if Microsoft grants the required access and the Android package/model terms allow distribution. Microsoft Edge Read Aloud remains online-only in this project.

## Microsoft speech compliance

The existing Edge Read Aloud provider is an unofficial integration and must not be described as Microsoft's supported offline SDK. It is online-only and is not a substitute for Microsoft Embedded Speech.

Microsoft Embedded Speech is the supported on-device route. Microsoft currently limits access and provides downloadable voice packages and model licensing details only after access approval. The app must not redistribute Microsoft voice packages without the applicable permission and license. Until access and the official model package are provided, Microsoft offline synthesis cannot honestly be marked complete.

For a compliant release:
- Use Microsoft's official Speech SDK and documented Embedded Speech model-loading APIs only.
- Keep Microsoft voice/model downloads behind the approved Microsoft distribution and licensing process.
- Keep Microsoft online speech as a separate, explicitly online option requiring the user's own authorized Speech resource.
- Never scrape, reverse-engineer, or redistribute Edge Read Aloud internals as an offline voice pack.
