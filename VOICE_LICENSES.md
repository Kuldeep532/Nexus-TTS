# Voice model and provider notes

This document records the voice sources offered by Nexus TTS and the checks applied before use.

## Kokoro

- Model: Kokoro-82M.
- Published model license: Apache License 2.0.
- Model source: https://huggingface.co/litert-community/Kokoro-82M
- The app downloads the model to app-private storage and uses it locally.
- Keep the upstream license and notices with any redistributed model/runtime components.

## Piper

- Voice catalogue/runtime source: official sherpa-onnx Piper model releases, converted from the official Piper voice collection.
- Catalogue: https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models
- Upstream voice collection: https://huggingface.co/rhasspy/piper-voices
- Official licensing guidance: https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/LICENSING.md
- Piper engine code and individual voice models have separate licenses. The Piper project states that every voice has its own MODEL_CARD and that the MODEL_CARD's License line describes the training dataset license, not a blanket license for all Piper voices.
- Nexus TTS requires the downloaded archive to contain an official MODEL_CARD. It keeps a voice only when the card identifies CC0, CC BY 3.0/4.0, MIT, Apache-2.0 or BSD-3-Clause and does not identify the known Lessac non-commercial training lineage.
- Missing, unknown, non-commercial or otherwise restricted voice packages are rejected and are not activated.
- The MODEL_CARD is retained inside the downloaded voice folder. CC BY voices require attribution; preserve the original card and notices.
- The Piper project specifically warns that many voices fine-tuned from Lessac/Blizzard 2013 are not cleared for commercial use. The app therefore blocks Lessac-derived packages under this conservative policy.

The licence filter is intentionally conservative. A permissive dataset label is not a universal legal guarantee about model derivatives or every dependency.

## Kitten Nano 0.2

- Model: Kitten Nano 0.2.
- Published model license: Apache License 2.0.
- Model source: https://huggingface.co/KittenML/kitten-tts-nano-0.2
- The model provides eight built-in English speakers.
- Review runtime and dependency notices separately.

## Installed Android speech engines

- These are supplied by a speech engine already installed on the user's device.
- Each provider controls its own voice availability, terms, and privacy practices.
- Nexus TTS does not claim ownership of third-party phone voices.

## Removed voice sources

- Unofficial Microsoft Edge Read Aloud / remote voice endpoints are not used.
- Microsoft online voice catalogues are not queried or exposed by Nexus TTS.
- Microsoft voices can be used only when supplied by an officially installed Android speech engine on the device.
- Supertonic 3 is not offered because its published model uses OpenRAIL-M terms with use restrictions.
- Pocket TTS personal voice creation is not offered in the current release.

## Important

This is a record of the published license information and the app's conservative checks, not legal advice. Check the current upstream license and all bundled dependency notices before each release.
