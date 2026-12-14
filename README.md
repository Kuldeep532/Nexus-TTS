# Nexus TTS

Nexus TTS is an Android text-to-speech app designed for clear, accessible speech.

## Available voice sources

- **Kokoro:** 54 voice choices across supported languages. Download the model once and use it offline.
- **Piper:** Official Piper voice packages from the sherpa-onnx model catalogue. Download a voice once and use it offline. Each package must include its official MODEL_CARD and pass the app's license check before it is kept or activated.
- **Kitten Nano 0.2:** Eight built-in English voices. Download the model once and use it offline.
- **Supertonic:** Multilingual offline voice pack for its supported 31 languages.
- **Pocket TTS personal voice:** Personal voice workflow, subject to its recording and model preparation requirements.
- **Installed Android speech engines:** Voices supplied by an engine already installed on the phone. Availability and terms remain with that provider.

### Reading preferences
- Language detection can be turned on or off. Mixed Language behaves like Auto TTS Dual Languages: Latin-script words use English and Devanagari words use Hindi, switching inside a sentence. Other writing systems use the selected preferred language. Auto Language behaves like Auto TTS Automatic Language Detect: it chooses one language for the complete text based on the dominant Hindi or English script; ties use the preferred language.
- When Android sends the special "no linguistic content" locale (zxx), Nexus TTS performs mixed-script detection even if the in-app detection switch is off, matching the Auto TTS compatibility behavior.
- Preferred language is Hindi or English. Other detected languages can fall back to the preferred language.
- Symbol processing offers None, Some, Most and All. Emoji processing can be enabled to speak names for common emoji.
- Number processing can be turned off. Numbers up to five digits and longer numbers have separate Full number, Individual digits and Pairs of digits choices.
- Nexus TTS output sample rate can be selected from 16, 22.05, 24, 44.1 and 48 kHz. These output and reading controls apply to Nexus TTS generated speech; installed engines may manage their own audio behavior.

Microsoft Edge Read Aloud / unofficial online voice endpoints are not part of the app. Nexus TTS does not connect to a Microsoft online voice catalogue or use unofficial Microsoft voice endpoints. A Microsoft voice can appear only if it is supplied by an officially installed Android speech engine on the device.

## Voice licensing

- Kokoro model: [official model card](https://huggingface.co/litert-community/Kokoro-82M) — Apache-2.0.
- Kitten Nano 0.2 model: [official model card](https://huggingface.co/KittenML/kitten-tts-nano-0.2) — Apache-2.0.
- Piper engine and voice licensing are separate. The Piper project states that each voice has its own MODEL_CARD and that its license comes from the voice's training data. Nexus TTS keeps only Piper packages whose included MODEL_CARD states a recognized permissive license (CC0, CC BY 3.0/4.0, MIT, Apache-2.0 or BSD-3-Clause) and does not identify the known Lessac non-commercial lineage. Missing, unclear, non-commercial or restricted voice packages are rejected.
- Full notes: [VOICE_LICENSES.md](VOICE_LICENSES.md).

A license check is a conservative software filter, not a legal opinion or a guarantee of zero legal risk. Keep required attribution and original notices with each voice package. Recheck upstream terms before each release.

**Important Piper runtime notice:** The Android Piper phonemizer dependency (`piper-phonemize` 1.6.1) is GPL-3.0-or-later because it depends on eSpeak NG. Its license text is included at [licenses/PIPER-PHONEMIZE-GPL-3.0.txt](licenses/PIPER-PHONEMIZE-GPL-3.0.txt). This is a material distribution obligation: do not publish an APK until the app's source-availability and license notices have been reviewed for GPL compliance. If the app must remain proprietary/closed-source, this dependency may need to be replaced before release.

## Simple app experience

- Configure presents speech engine, language and voice selection in that order. Engine, language and voice choices open dedicated selection windows with clear loading and retry messages where a phone engine or online voice catalogue is still loading.
- For Piper, Kokoro, Supertonic and Kitten, the selected voice can be downloaded directly below the voice selector. Once its model is installed, the same place shows **Use This Voice**. There is no separate Voice Library screen.
- Kokoro and Supertonic use shared model packs. Downloading the pack once makes the voices in that pack available; choosing another voice in the pack does not require another download.
- Installed Android phone engines show only languages and voices reported by that engine. If Android has not returned the list, the selection window provides a retry action.
- My Voices is a single bottom tab for downloaded voice management, voice optimization and deletion. It is not duplicated in Settings.
- Generate Voice guides the user through importing a short WAV reference and preparing the offline Pocket TTS personal voice.
- Settings contains speech and reading preferences plus App Information. App Information opens the About Us, Privacy Policy and Terms and Conditions pages.
- Configure includes a voice preview and per-voice speech-rate and pitch controls. Downloaded voice models remain on the phone until the user deletes them.
- Voice previews do not use embedded web pages.

## Set up Nexus TTS with TalkBack and Android

1. Open Nexus TTS and choose the speech engine you want to use.
2. Set up a Hindi voice and an English voice for that engine. For offline engines, download each voice/model first, then use the voice preview in Configure or My Voices to check it.
3. In Settings, turn Language Detection on and choose Mixed Language for word-by-word Hindi/English switching, or Auto Language for one language per complete text.
4. Open Android Settings, then Accessibility (or General management on some Samsung phones), then Text-to-speech output.
5. Set Preferred engine to Nexus TTS. Open its settings to return to Nexus TTS configuration.
6. In TalkBack, use its text-to-speech settings and test reading a sentence that contains both Devanagari Hindi and Latin English.
7. If speech stops after changing engines, return to Android Text-to-speech output and select Nexus TTS again.

Nexus TTS is the Android TTS engine itself. Do not select Auto TTS and Nexus TTS as the default engine at the same time; Android can use only one preferred engine at once. If you are using the separate Auto TTS app for comparison, configure its language voices there, then switch the preferred engine back to Nexus TTS to test Nexus.

## Build an APK

APK builds are manual only. A push to the repository does not start a build.

1. Open the Actions page.
2. Select **Build Nexus TTS APK**.
3. Choose **Run workflow** on the main branch.
4. When the run finishes, download the APK artifact.

The latest source changes still need a successful manual APK build and a physical-phone accessibility test. Please test with TalkBack after the build completes.

## App details

- Application ID: `com.nexus.tts`
- Minimum Android version: Android 9.0 (API 28)
- Developer: Kuldeep Kumar Yadav
- Operated by: Kuldeep Digital Services
