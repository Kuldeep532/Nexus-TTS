# Microsoft voices and offline speech

Nexus TTS does not use unofficial Microsoft Edge Read Aloud endpoints, remote Microsoft voice catalogues, or online Microsoft voice download services.

## What remains available

1. Nexus TTS can use a Microsoft voice only if it is supplied by an official Microsoft product or another verified Microsoft-published engine that the user has already installed on the Android device and Android exposes through its public TextToSpeech service list.
2. Offline model downloads provided by Nexus TTS are separate open-source options: Kokoro, Piper (subject to its per-voice license check), and Kitten Nano 0.2.

## What is not included

- Azure cloud TTS or any remote Microsoft speech endpoint.
- Unofficial Edge Read Aloud connections.
- Downloading or redistributing Microsoft voice models without Microsoft's express authorization.
- Any claim that Microsoft Embedded Speech is installed or enabled in Nexus TTS.

## Official Microsoft Embedded Speech

Microsoft documents Embedded Speech as an on-device speech feature with limited access. Access requires Microsoft's registration and approval process, and model distribution is subject to Microsoft's terms.

Official documentation:
- https://learn.microsoft.com/en-us/azure/ai-services/speech-service/embedded-speech
- https://learn.microsoft.com/en-us/legal/cognitive-services/speech-service/embedded-speech/limited-access-embedded-speech

Nexus TTS will not integrate or distribute Microsoft Embedded Speech unless the required approval, official Android SDK and model distribution permissions are obtained.
