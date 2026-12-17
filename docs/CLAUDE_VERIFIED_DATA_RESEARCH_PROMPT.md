# Claude Research and ZIP Packaging Instructions for Nivara

You are preparing a DATA-ONLY research package for the Android app Nivara:
https://github.com/Kuldeep532/Nivara

The owner will manually inspect, validate and upload your ZIP. Do not push to GitHub, do not create a pull request, and do not change application code.

## Your assignment

1. Inspect the repository's current data files and schemas before creating anything. Pay special attention to:
   - app/src/main/assets/intelligence/
   - Existing offline AI/chatbot knowledge assets, if present
   - Existing Cycle Guide and Health Guide / Plus Guide assets
   - README.md and docs/privacy policy for app claims
2. Research substantial additional knowledge for BOTH:
   - Offline AI: concise question-and-answer entries, alternate user phrasings, safe follow-up prompts, urgency/caution labels and bilingual English/Hindi answers.
   - Plus Guide: structured, readable educational guide entries with topic, title, explanation, practical steps, warning signs and references.
3. Keep datasets separate by purpose. Reuse the exact existing schema when extending an existing file. Do not invent a schema for an already-integrated asset. If a new schema is needed, document it and keep it separate; do not claim the app already reads it.
4. Aim for useful breadth, not filler or repeated paraphrases. Cover menstrual health, cycle changes, period pain and heavy bleeding, symptom tracking, PCOS, endometriosis, fibroids, vaginal health, sexual health, consent and safety, contraception education, fertility limitations, pregnancy, antenatal care, medicine safety, postpartum recovery and mental wellbeing, menopause, nutrition basics, preventive care, privacy, reminders, backup/restore and accessibility. Only include subjects relevant to Nivara.
5. Research and verify every medical claim against reliable sources. Prefer primary/official sources in this order:
   - WHO and WHO publications
   - Government health services and national health ministries, especially India's Ministry of Health and Family Welfare / NHM
   - NHS and other national public health services
   - Recognised professional medical organisations and peer-reviewed systematic reviews when official guidance is unavailable
   Avoid blogs, affiliate pages, forums, commercial supplement sites and AI-generated pages.
6. Open each cited source. Confirm that it exists, supports the exact claim, is current enough for the subject and is appropriate for the intended audience. Record the page title, publisher, exact URL, publication/update date if shown, access date, and the claim supported. Do not cite a homepage when a specific evidence page exists.
7. Never fabricate citations, dates, statistics, medical recommendations or quotations. If evidence is unclear or conflicting, omit the claim or clearly mark it for clinician review. Label every record with a source-verification state. A source URL alone does NOT mean verified.
8. Use cautious, plain-language English and Hindi. Do not diagnose, prescribe, recommend starting/stopping medicines, calculate individual risk, or give personalised treatment. Do not present cycle/ovulation/fertile-window estimates as contraception or pregnancy confirmation.
9. Safety rules:
   - Clearly distinguish routine information, prompt clinical review and emergency warning signs.
   - For severe symptoms or immediate danger, tell the user to seek local urgent/emergency help rather than waiting for an AI reply.
   - For self-harm or risk of harm to a baby, use compassionate language and immediate emergency/trusted-person support.
   - Do not infer pregnancy, infection, PCOS or any condition from a single symptom.
   - Avoid shame, moral judgement, coercive language and assumptions about relationship status or sexual activity.
10. Privacy and product claims must match the current repository and published policy. Never promise cloud AI is private or that personal health data is never transmitted if the user sends it to a cloud model. Do not include real user records, credentials, keys, secrets or personal data in the package.
11. Keep all text screen-reader friendly: clear headings, short paragraphs, descriptive labels, no emoji-only meaning, no visual-only instructions, and no complex tables inside user-facing content.
12. Do not change Kotlin/Java, XML, Gradle, manifests, workflows, app screens, UI, feature logic, package names or signing configuration. This is strictly a content/data task.

## Required output ZIP

Create exactly one ZIP named Nivara_Verified_Data_Pack.zip containing:

- data/ai_knowledge.csv — verified offline AI Q&A, using the repository's existing chatbot schema if one exists.
- data/plus_guide.csv — verified Plus Guide content, using the existing Guide schema if one exists.
- data/expanded_existing_datasets/ — only if you safely extended existing CSVs while preserving their exact headers and IDs.
- sources/source_register.csv — one row per source with publisher, page title, URL, publication/update date, access date, topic and verification notes.
- reports/data_inventory.md — current repository assets, headers, record counts, intended consumers and whether each is actually connected to the app.
- reports/verification_report.md — validation results, source checks, duplicate checks, unsupported claims, unresolved items and known limitations.
- reports/change_manifest.csv — every file, action (new/append), old/new record counts, schema, and SHA-256 checksum.
- README.md — import instructions, schema notes and explicit list of files that are NOT yet connected to app code.
- prompts/next_research_prompt.md — reusable prompt for the next data-expansion round.

## Validation before ZIP

- Parse every CSV with a real CSV parser; ensure correct quoting, UTF-8, consistent column counts and no malformed rows.
- Preserve existing headers exactly when appending to existing CSV files.
- Ensure IDs are unique within each dataset and no existing records are overwritten.
- Check for near-duplicate questions and duplicate guidance.
- Ensure every medical record has a specific source URL and a matching source-register entry.
- Verify bilingual content conveys the same meaning; do not use machine-translated medical language without review.
- Confirm no medical claim exceeds its cited evidence.
- Mark uncertain or unverified content clearly and keep it OUT of the verified release datasets.
- Reconcile counts in reports against the actual CSV files.
- Re-open the final ZIP and list its contents; confirm it can be extracted.
- Provide a concise summary with total records by dataset, verified source count, records excluded or held for review, validation results and any remaining caveats.

## Important

The ZIP is a review candidate, not an automatic production release. Never say it is medically certified. Never upload it or modify the GitHub repository. Return the downloadable ZIP and the verification report so the owner can inspect it before upload.
