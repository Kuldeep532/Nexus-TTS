# Nivara Verified Private-Health Data Source Map

Date: 2026-12-17

This batch extends existing app datasets only. No separate chatbot or guide dataset was created.

## Authoritative sources consulted

- NACO, Government of India, National HIV Counselling and Testing Guidelines 2024: https://naco.mohfw.gov.in/wp-content/uploads/2026/11/NACO_HCTS-Guideline-2024_02.11.2026.pdf
- National Health Mission, Government of India, Maternal Health / MTP Amendment Act summary: https://www.nhm.gov.in/index1.php?lang=1&level=2&lid=218&sublinkid=822
- Ministry of Health and Family Welfare, Government of India, Comprehensive Abortion Care Training and Service Delivery Guidelines, 3rd edition (2023): https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/CAC_Training_%26_Service_Guidelines_2023.pdf
- Ministry of Women and Child Development, Government of India, Women Helpline 181: https://www.wcd.gov.in/public/women/help
- Government of India, One Stop Centre scheme: https://transformingindia.mygov.in/scheme/one-stop-centre/
- WHO, Endometriosis fact sheet (15 October 2025): https://www.who.int/news-room/fact-sheets/detail/endometriosis
- WHO, PCOS fact sheet (22 January 2026): https://www.who.int/news-room/fact-sheets/detail/polycystic-ovary-syndrome
- NHS, Ectopic pregnancy: https://www.nhs.uk/conditions/Ectopic-pregnancy/
- NHS, Postpartum psychosis: https://www.nhs.uk/mental-health/conditions/post-partum-psychosis/
- NHS, Your baby's movements: https://www.nhs.uk/pregnancy/keeping-well/your-babys-movements/
- NHS, Pre-eclampsia: https://www.nhs.uk/conditions/pre-eclampsia/
- NHS, Miscarriage: https://www.nhs.uk/conditions/miscarriage/
- WHO, Depression: https://www.who.int/news-room/fact-sheets/detail/depression/

## Added record IDs and source mapping

### offline_chatbot.csv
- sexual_assault_care — WCD-181, OSC
- hiv_pep_after_assault — NACO-2024
- abortion_privacy_india — NHM-MTP
- abortion_consent_adult — NHM-CAC-2023
- partner_reproductive_coercion — WCD-181, OSC (support signposting)
- postpartum_psychosis_help — NHS-PP
- ectopic_pregnancy_warning — NHS-ECTOPIC
- preeclampsia_warning — NHS-PRE-E
- reduced_fetal_movement — NHS-MOVEMENT
- miscarriage_grief — NHS-MISC

### health_knowledge.csv
- one_stop_centre_services — OSC
- women_helpline_anonymity — WCD-181
- mtp_privacy_protection — NHM-MTP
- mtp_provider_qualification — NHM-CAC-2023
- sexual_assault_exam_consent — NACO sexual violence care guidance
- hiv_pep_no_test_delay — NACO-2024
- hiv_pep_followup_course — NACO-2024
- endometriosis_bowel_bladder — WHO-ENDO-2025
- endometriosis_outside_pelvis — WHO-ENDO-2025
- pcos_endometrial_risk — WHO-PCOS-2026
- pcos_metabolic_screening — WHO-PCOS-2026

### pregnancy_knowledge.csv
- ectopic_one_sided_pain — NHS-ECTOPIC
- ectopic_collapse — NHS-ECTOPIC
- pregnancy_bleeding_triage — NHS-MISC
- preeclampsia_headache — NHS-PRE-E
- postpartum_preeclampsia — NHS-PRE-E
- reduced_fetal_movement_now — NHS-MOVEMENT
- no_fetal_movement_by_24w — NHS-MOVEMENT
- postpartum_psychosis_signs — NHS-PP
- postpartum_psychosis_onset — NHS-PP
- postpartum_depression_support — WHO-DEP

### symptom_intelligence.csv
- ectopic_one_sided_pain — NHS-ECTOPIC
- ectopic_shoulder_pain — NHS-ECTOPIC
- ectopic_faintness — NHS-ECTOPIC
- preeclampsia_visual — NHS-PRE-E
- preeclampsia_headache — NHS-PRE-E
- reduced_fetal_movement — NHS-MOVEMENT
- postpartum_hallucinations — NHS-PP
- postpartum_confusion — NHS-PP
- endometriosis_bowel_pain — WHO-ENDO-2025
- endometriosis_urinary — WHO-ENDO-2025

### cycle_insights.csv
- cycle_endo_bowel_pattern — WHO-ENDO-2025
- cycle_endo_urinary_pattern — WHO-ENDO-2025
- cycle_endo_nonpelvic — WHO-ENDO-2025
- cycle_pcos_metabolic_followup — WHO-PCOS-2026
- cycle_pcos_long_gap — WHO-PCOS-2026
- cycle_postpartum_mood_redflag — NHS-PP
- cycle_fetal_movement_change — NHS-MOVEMENT
- cycle_preeclampsia_cluster — NHS-PRE-E

## Review limitations

The CSV schemas do not provide a source column in offline_chatbot.csv or cycle_insights.csv; record-level provenance is mapped here instead. Existing source_url columns were retained in health, pregnancy and symptom files. This is a high-priority reviewed batch, not a 500–600-record release. It deliberately excludes filler and generic FAQ content. A full semantic duplicate review across every historical row and clinician review remain necessary before public release. This content is not medical certification or personalised treatment advice.
