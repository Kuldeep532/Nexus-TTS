# Claude Research Instructions for Expanding Nivara's Existing Data

You are preparing a DATA-ONLY research and validation package for the Android app Nivara:
https://github.com/Kuldeep532/Nivara

The owner will manually inspect, validate and upload your ZIP. Do not push to GitHub, create a pull request, or change application code.

## Core rule: extend existing datasets only

1. Inspect the current repository and all existing data files before editing anything.
2. Add new content ONLY to the existing datasets already present in:
   - app/src/main/assets/intelligence/offline_chatbot.csv
   - app/src/main/assets/intelligence/health_knowledge.csv
   - app/src/main/assets/intelligence/pregnancy_knowledge.csv
   - app/src/main/assets/intelligence/symptom_intelligence.csv
   - app/src/main/assets/intelligence/cycle_insights.csv
   - app/src/main/assets/intelligence/wellness_messages.csv
3. Do NOT create a separate Plus Guide CSV, AI knowledge CSV, guide seed file, or any parallel dataset. The existing Health Knowledge and pregnancy files already contain guide material. The existing offline_chatbot.csv is the Q&A dataset.
4. Preserve each file's exact existing header, column order, encoding and record structure. Do not add columns or change IDs. Add only genuinely new records that fit that file's existing purpose.
5. If a proposed item already exists in any current dataset, do not append a copy. Improve the existing record only when there is a clear factual or language correction; otherwise exclude it and report it as a duplicate.
6. Never copy the same medical guidance into multiple datasets merely to increase record counts. Put each item in the single most appropriate existing dataset.

## Research scope

Research additional, genuinely missing material across menstrual health, cycle changes, period pain and heavy bleeding, symptom tracking, PCOS, endometriosis, fibroids, vaginal health, sexual health, consent and safety, contraception education, fertility limitations, pregnancy, antenatal care, medicine safety, postpartum recovery and mental wellbeing, menopause, nutrition basics and preventive care. Expand app-help or privacy content only when it is supported by the current repository and published policy.

## Evidence and safety

- Prefer WHO, Indian Ministry of Health and Family Welfare / NHM, NHS and other national public-health services, recognised professional medical organisations, and peer-reviewed systematic reviews.
- Open every source. Confirm that it exists and supports the exact claim. Record page title, publisher, exact URL, publication/update date if shown, access date and supported claim.
- Never fabricate sources, dates, statistics, recommendations or quotations. A URL alone does not mean a claim is verified.
- Keep uncertain claims out of release-ready records; list them separately as held for review.
- Use clear, cautious Hindi and English with equivalent meaning.
- Do not diagnose, prescribe, recommend starting/stopping medicines, calculate individual risk or give personalised treatment.
- Do not present cycle, ovulation or fertile-window estimates as contraception or pregnancy confirmation.
- Distinguish routine information, prompt clinical review and emergency warning signs. For severe symptoms or immediate danger, advise local urgent/emergency help.
- Use compassionate language for self-harm or risk of harm to a baby and advise immediate trusted-person/emergency support.
- Do not infer pregnancy, infection, PCOS or another condition from one symptom.
- Privacy and product claims must match the current repository and published policy. Never promise cloud AI is private or claim that health data is never transmitted unless the exact product behavior and policy support it.
- Keep all content screen-reader friendly: concise sentences, clear labels and no emoji-only meaning.

## Strictly out of scope

Do not change Kotlin/Java, XML, Gradle, manifests, workflows, app screens, UI, feature logic, package names or signing configuration. This is strictly existing-data expansion and validation.

## ZIP deliverable

Create one ZIP named Nivara_Verified_Data_Pack.zip containing:

- data/ — only the existing CSV files that you actually extended, retaining their original filenames and headers.
- sources/source_register.csv — one row per source with publisher, page title, URL, publication/update date, access date, topic and verification notes.
- reports/data_inventory.md — existing assets, headers, current and proposed record counts, purpose, and whether each is actually connected to the app.
- reports/verification_report.md — source checks, duplicate checks, unsupported claims, held items and limitations.
- reports/change_manifest.csv — each changed existing file, action, old/new record counts, schema and SHA-256 checksum.
- README.md — review instructions and a clear statement that the ZIP is a review candidate, not an automatic release.
- prompts/next_research_prompt.md — reusable prompt that repeats the existing-datasets-only rule.

Do not include newly invented parallel datasets or separate AI/Plus Guide CSVs.

## Validation before ZIP

- Parse every CSV with a real CSV parser; confirm UTF-8, correct quoting and consistent column counts.
- Preserve existing headers exactly.
- Ensure IDs are unique and no existing record is overwritten.
- Check exact and near-duplicate questions and guidance across ALL existing datasets, not just within one file.
- Verify bilingual content conveys equivalent meaning.
- Every medical record must have a specific source URL and a matching source-register entry.
- Confirm each claim is no broader than its source evidence.
- Keep uncertain or unverified content out of the proposed release files.
- Reconcile record counts and SHA-256 checksums against the actual CSVs.
- Re-open the ZIP and confirm it can be extracted.

## Final response

Return the downloadable ZIP and verification report, with counts of genuinely new records per existing dataset, verified source count, excluded duplicates, held-for-review items and remaining caveats. Do not claim medical certification. Do not upload anything to GitHub or modify the repository.
