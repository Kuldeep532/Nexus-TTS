# Nexus TTS

Nexus TTS is an Android text-to-speech app designed for clear, accessible speech.

## Available voices

Only these voice sources are currently shown in the app:

- **Kokoro:** 54 built-in voice choices across its supported languages. The model is downloaded once and runs on the phone.
- **Kitten Nano 0.2:** Eight built-in English voices. The model is downloaded once and runs on the phone.
- **Installed Android speech engines:** Voices supplied by a speech engine already installed on the phone. Their availability and terms are controlled by that provider.

The app no longer offers Piper, Supertonic 3, Pocket TTS voice cloning, or unofficial Microsoft/Edge connections. Older model downloads for those removed options are cleared when the updated app starts. Any previously saved personal voice recording remains in private app storage, but the current release no longer uses it.

## Voice licensing

Kokoro and Kitten Nano 0.2 are retained because their published model repositories identify the model weights as Apache License 2.0. Android speech engines remain subject to the terms of their own providers.

- Kokoro model: [official model card](https://huggingface.co/litert-community/Kokoro-82M)
- Kitten Nano 0.2 model: [official model card](https://huggingface.co/KittenML/kitten-tts-nano-0.2)
- Full voice notes: [VOICE_LICENSES.md](VOICE_LICENSES.md)

A model's license does not automatically cover every third-party dependency or a phone provider's voices. Review the relevant notices before redistributing model files or using them in a commercial product.

## Simple app experience

- Home shows Engine, Language and Voice selection in that order.
- The text-entry box has been removed from the Home screen.
- After a voice is selected, one small **Test Voice** button plays a fixed sample.
- Voice Library uses compact voice selectors instead of displaying dozens of large voice cards at once.
- Voice model downloads are optional and happen only when requested.
- Downloaded Kokoro and Kitten models can be deleted from Settings.
- The app keeps a simple bottom navigation for Home, Voice Library and Settings.
- The interface avoids embedded web pages for voice previews.

## Build an APK

APK builds are manual only. A push to the repository does not start a build.

1. Open the Actions page.
2. Select **Build Nexus TTS APK**.
3. Choose **Run workflow** on the main branch.
4. When the run finishes, download the APK artifact.

The latest source changes have not yet been confirmed by a successful APK build or a physical-phone accessibility test. The interface should be tested with TalkBack after the manual build completes.

## App details

- Application ID: `com.nexus.tts`
- Minimum Android version: Android 9.0 (API 28)
- Developer: Kuldeep Kumar Yadav
- Operated by: Kuldeep Digital Services
