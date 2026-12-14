# Voice model and provider notes

This document records why the current voice choices are included.

## Kokoro

- Model: Kokoro-82M.
- Published model license: Apache License 2.0.
- Model source: https://huggingface.co/litert-community/Kokoro-82M
- The app uses the model locally after the user downloads it.
- The LiteRT package includes the model, voice assets and language front-ends; its model card lists Apache-2.0 for the weights and bundled lexicons, and Apache-2.0 for the MediaPipe/LiteRT runtime. See the model card for component-level notices.

## Kitten Nano 0.2

- Model: Kitten Nano 0.2.
- Published model license: Apache License 2.0.
- Model source: https://huggingface.co/KittenML/kitten-tts-nano-0.2
- The model provides eight built-in English speakers.
- The model license applies to the published model repository. Review runtime and dependency notices separately.

## Installed Android speech engines

- These are supplied by the speech engine installed on the user's device.
- Each provider controls its own voice availability, terms, and privacy practices.
- Nexus TTS does not claim ownership of third-party phone voices.

## Voice sources not currently offered

- Piper: removed from the selectable library because individual voice packages can have different licenses and the current catalog does not provide enough license verification for every downloadable voice.
- Supertonic 3: removed from the selectable library because its published model uses OpenRAIL-M terms, which include use restrictions.
- Pocket TTS custom voice creation: removed from the app's current voice choices. Its model and individual reference voices have separate attribution and usage terms; this release avoids offering a voice-cloning path until those rights and notices can be handled clearly.
- Unofficial Microsoft/Edge endpoints: not used. Microsoft voices are available only when supplied by an officially installed and authorized Android speech engine.

## Important

This is a record of the published model-license information checked for this release, not legal advice. Keep the original license files and required notices with any redistributed model or runtime. Check the current upstream license before each new release because model and voice terms can change.
