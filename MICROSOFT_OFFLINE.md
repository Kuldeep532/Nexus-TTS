# Microsoft voices and offline speech

Nexus TTS must only describe a voice as a Microsoft voice when it is provided by an official Microsoft product or by an installed engine whose publisher and licensing can be verified.

## Official offline option: Microsoft Embedded Speech

Microsoft documents Embedded Speech as an on-device speech feature for Android and other supported platforms. Android support requires Android 8.0 (API 26) or later and a supported ARM device.

This is a gated, limited-access feature. Microsoft requires registration and approval. The embedded voice/model files and setup instructions are supplied after successful access review. Do not scrape, mirror, redistribute, or silently bundle these files.

Official documentation:
- https://learn.microsoft.com/en-us/azure/ai-services/speech-service/embedded-speech
- https://learn.microsoft.com/en-us/legal/cognitive-services/speech-service/embedded-speech/limited-access-embedded-speech

## What Nexus TTS can do before approval

1. Allow the user to choose an officially installed Android text-to-speech engine. If Microsoft provides an engine/voice package for the user's device and it appears in Android's installed-engine list, Nexus TTS can use it through Android's public TextToSpeech APIs.
2. Provide Piper/Sherpa-ONNX voices as the app-managed offline fallback.
3. Keep Microsoft Embedded Speech as an optional integration that is enabled only after the required Microsoft access and model distribution terms are satisfied.

## What must not be represented as offline Microsoft speech

- Azure cloud TTS and other remote speech servers require a network connection; caching audio is not the same as offline synthesis.
- Unofficial Edge Read Aloud endpoints are not an official Microsoft SDK integration and must not be marketed as one or treated as a compliant offline backup.
- A Microsoft voice name in a remote endpoint's catalogue does not grant permission to download or redistribute its model.

## Integration gate

Before enabling Microsoft Embedded Speech in the app, obtain written Microsoft approval for the intended product/use case, the official Android embedded SDK package, and the permitted voice/model files. Then implement the official Java/Android embedded SDK path, local model installation, model integrity checks, offline synthesis, and deletion/update controls. Until then, show Microsoft only when a verified Microsoft engine is installed on the user's phone; otherwise explain that the official offline feature requires Microsoft approval.

The app must never claim that Microsoft Embedded Speech is installed, available, or tested unless the required official files are present and synthesis has been verified on a supported Android device.
