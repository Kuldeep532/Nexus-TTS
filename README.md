# Nexus TTS

Nexus TTS is an Android text-to-speech engine focused on accessible screen-reader speech.

## Speech sources

- **Piper offline:** Sherpa-ONNX Piper voice packages are listed from the official Sherpa-ONNX model release. A selected voice is downloaded on demand into app-private storage and can then speak offline.
- **Installed Android engine:** Forwards speech to an installed Android TTS engine. This is the supported route for Microsoft voices when an official Microsoft Android TTS engine is installed and provides those voices on the device.
- **Microsoft Edge Read Aloud compatibility:** The current source contains an unofficial online Edge Read Aloud connection. It is not a Microsoft-supported SDK or product integration. It must not be described as an official Microsoft service, and it must not be used as a substitute for Microsoft Embedded Speech approval or licensed model access.

## Microsoft licensing and access

Microsoft Embedded Speech SDK access and model packages are subject to Microsoft's approval and licensing process. This repository does not include Microsoft Embedded Speech model files, credentials, or a bypass for restricted access. Only Microsoft SDKs and model packages obtained through Microsoft's authorized process may be added.

## Piper offline voice notes

- The catalog and model archives are obtained from the official sherpa-onnx release.
- Models are downloaded only after a user selects a voice; they are not bundled into the APK.
- Model packages are stored privately inside the app and can be removed by clearing app data or uninstalling the app.
- The downloader checks package size, available storage, archive paths, and required model/token files before marking a voice installed.
- Each voice model has its own license. Review the individual model license before using or redistributing a model.
- Piper's native pitch control is not currently available. Speech rate and volume are applied by the Piper provider.

## High-quality alternatives to Microsoft voices

Microsoft Embedded Speech remains a restricted-access option and is not bundled in this app. The following are legitimate alternatives; each has different online/offline and licensing conditions.

- **Offline candidate — Kokoro-82M through Google's MediaPipe Text-to-Speech / LiteRT:** Google's Android SDK supports on-device synthesis. The official model bundle includes 54 voices across nine locales, including Hindi, is about 295 MB, and is Apache-2.0 licensed. This is the strongest next candidate for a natural offline voice without Microsoft approval. Device speed and sound quality must still be tested on the target phone.
- **Google Cloud Text-to-Speech — Chirp 3 HD / Neural2:** Official cloud service with natural voices and language coverage. Chirp 3 HD currently includes a 1-million-character monthly free allowance; billing must be enabled and usage beyond the allowance is charged.
- **Amazon Polly Neural / Generative:** Official cloud alternative. Its Neural catalog includes Hindi and Indian English voices, and Neural is available in the Mumbai AWS region.
- **ElevenLabs:** A high-quality hosted voice provider with a free plan (10,000 credits/month shown on its pricing page). The free plan is limited; commercial rights are listed with the paid Starter plan, so do not assume free-plan output can be used commercially.

These services are not interchangeable: Google Cloud, Amazon Polly and ElevenLabs require internet access and provider accounts/credentials. Kokoro is on-device after the model is downloaded. No Microsoft voice cloning, unofficial Microsoft model download, or restricted-access bypass is part of this project.

## Build an APK

1. Open the Actions tab in this repository.
2. Select Build Nexus TTS APK.
3. Choose Run workflow on the main branch.
4. When the run finishes, download the Nexus-TTS-debug-apk artifact.

The workflow is manual-only and downloads the official Sherpa-ONNX Android library during the build. The library is not committed into this repository. The APK currently targets 64-bit and 32-bit ARM devices.

## Verification status

Source code is present for the Piper catalog, on-demand downloader, Sherpa-ONNX runtime integration, Android TTS service, installed-engine forwarding, and settings UI. A successful APK build and physical-device/TalkBack test have not been confirmed. Do not treat the implementation as production-verified until the manual GitHub Actions build succeeds and the installed engine is tested on a phone.

## Android project

- Application ID: com.nexus.tts
- Minimum Android version: Android 7.0 (API 24)

## Microsoft offline voice status

See [MICROSOFT_OFFLINE.md](MICROSOFT_OFFLINE.md) for the official Microsoft Embedded Speech option, its Android requirements, limited-access approval requirement, and the safe fallback plan. Remote TTS servers cannot provide offline synthesis, and unofficial Edge endpoints are not treated as an official Microsoft integration.
