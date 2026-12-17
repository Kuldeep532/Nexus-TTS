# Nivara — Verified Private-Health Data Expansion

Date: 2026-12-17

This update extends only existing app CSV datasets. It does not create a parallel AI or Plus Guide data file.

## Final additions retained after overlap cleanup

- `offline_chatbot.csv`: 6 new private, high-priority question-and-answer intents.
- `health_knowledge.csv`: 6 new reference records.
- `pregnancy_knowledge.csv`: 10 new pregnancy and postpartum safety records.
- `symptom_intelligence.csv`: no net additions; 10 initial candidates were removed because they overlapped existing symptom records.
- `cycle_insights.csv`: no net additions; 8 initial candidates were removed because the existing file already covered those insights.
- `wellness_messages.csv`: unchanged.

**Net new records retained: 22.** The smaller total is intentional: duplicate or overlapping candidates were removed rather than counted as growth.

## Sources consulted

1. National AIDS Control Organisation, Government of India, *National HIV Counselling and Testing Guidelines 2024*: https://naco.mohfw.gov.in/wp-content/uploads/2026/11/NACO_HCTS-Guideline-2024_02.11.2026.pdf
2. National Health Mission, Government of India, Maternal Health / MTP Amendment Act summary: https://www.nhm.gov.in/index1.php?lang=1&level=2&lid=218&sublinkid=822
3. Ministry of Health and Family Welfare, Government of India, *Comprehensive Abortion Care: Training and Service Delivery Guidelines*, third edition, 2023: https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/CAC_Training_%26_Service_Guidelines_2023.pdf
4. Ministry of Women and Child Development, Government of India, Women Helpline 181: https://www.wcd.gov.in/public/women/help
5. Government of India, One Stop Centre scheme: https://transformingindia.mygov.in/scheme/one-stop-centre/
6. World Health Organization, *Endometriosis*, 15 October 2025: https://www.who.int/news-room/fact-sheets/detail/endometriosis
7. World Health Organization, *Polycystic ovary syndrome*, 22 January 2026: https://www.who.int/news-room/fact-sheets/detail/polycystic-ovary-syndrome
8. NHS, *Ectopic pregnancy*: https://www.nhs.uk/conditions/Ectopic-pregnancy/
9. NHS, *Postpartum psychosis*: https://www.nhs.uk/mental-health/conditions/post-partum-psychosis/
10. NHS, *Your baby's movements*: https://www.nhs.uk/pregnancy/keeping-well/your-babys-movements/
11. NHS, *Pre-eclampsia*: https://www.nhs.uk/conditions/pre-eclampsia/
12. NHS, *Miscarriage*: https://www.nhs.uk/conditions/miscarriage/
13. WHO, *Depressive disorder (depression)*: https://www.who.int/news-room/fact-sheets/detail/depression/

## Record-to-source map

### offline_chatbot.csv
- `sexual_assault_care` — WCD Women Helpline 181 and One Stop Centre scheme.
- `hiv_pep_after_assault` — NACO 2024 HIV Counselling and Testing Guidelines.
- `abortion_privacy_india` — NHM summary of the MTP Amendment Act.
- `abortion_consent_adult` — NHM Comprehensive Abortion Care Guidelines, 2023.
- `partner_reproductive_coercion` — One Stop Centre support and Women Helpline signposting.
- `miscarriage_grief` — NHS miscarriage information.

### health_knowledge.csv
- `one_stop_centre_services` — One Stop Centre scheme.
- `women_helpline_anonymity` — Women Helpline 181 official FAQ.
- `mtp_provider_qualification` — NHM Comprehensive Abortion Care Guidelines, 2023.
- `endometriosis_outside_pelvis` — WHO Endometriosis fact sheet.
- `pcos_endometrial_risk` — WHO PCOS fact sheet.
- `pcos_metabolic_screening` — WHO PCOS fact sheet.

### pregnancy_knowledge.csv
- `ectopic_one_sided_pain`, `ectopic_collapse` — NHS Ectopic pregnancy.
- `pregnancy_bleeding_triage` — NHS Miscarriage guidance.
- `preeclampsia_headache`, `postpartum_preeclampsia` — NHS Pre-eclampsia.
- `reduced_fetal_movement_now`, `no_fetal_movement_by_24w` — NHS Your baby's movements.
- `postpartum_psychosis_signs`, `postpartum_psychosis_onset` — NHS Postpartum psychosis.
- `postpartum_depression_support` — WHO Depression fact sheet.

## Validation and limitations

- Existing headers and column order were preserved.
- All retained additions use unique IDs within their destination CSV.
- Hindi and English fields are present for all retained chatbot, health and pregnancy records.
- Health and pregnancy records include source URLs in their existing source_url columns.
- The chatbot schema has no source_url column; its record-level provenance is mapped above rather than adding a new column.
- Duplicate candidates in symptom and cycle files were removed after inspecting existing IDs and topics.
- A full clinician-led review and a final semantic comparison of every sentence against all historical rows are still required before public release. No claim of medical certification is made.
- This batch deliberately prioritises sensitive and safety-critical topics and does not add generic small-talk or broad everyday FAQ content.


## Next batch — 14 additional health knowledge records (2026-12-17)

The existing `health_knowledge.csv` was extended; no new dataset or schema was created.

| Record ID | Verified source |
|---|---|
| `infertility_male_factors` | WHO Infertility fact sheet, 28 Nov 2025 |
| `infertility_secondary_definition` | WHO Infertility fact sheet, 28 Nov 2025 |
| `infertility_unexplained_factor` | WHO Infertility fact sheet, 28 Nov 2025 |
| `infertility_sti_tubal_damage` | WHO Infertility fact sheet, 28 Nov 2025 |
| `infertility_cancer_survivors` | WHO Infertility fact sheet, 28 Nov 2025 |
| `infertility_impact_stigma` | WHO Infertility fact sheet, 28 Nov 2025 |
| `emergency_contraception_120_hours` | WHO Emergency contraception fact sheet |
| `emergency_contraception_copper_iud` | WHO Emergency contraception fact sheet |
| `emergency_contraception_future_fertility` | WHO Emergency contraception fact sheet |
| `emergency_contraception_weight_stigma` | WHO Emergency contraception fact sheet |
| `hiv_pep_72_hour_limit` | WHO Guidelines for HIV post-exposure prophylaxis, 22 Jul 2024 |
| `sexual_assault_care_late_presentation` | WHO Clinical management of rape and intimate partner violence survivors (2020 protocol) |
| `sexual_assault_forensic_choice` | WHO sexual-violence care training curriculum, 7 Apr 2025 |
| `sexual_assault_first_line_support` | WHO sexual-violence care training curriculum, 7 Apr 2025 |

Additional source URLs:
- WHO Infertility: https://www.who.int/news-room/fact-sheets/detail/infertility
- WHO Emergency contraception: https://www.who.int/news-room/fact-sheets/detail/emergency-contraception
- WHO HIV PEP guidelines: https://www.who.int/india/publications/i/item/9789240095137
- WHO Clinical management of rape and intimate partner violence survivors: https://www.who.int/publications/i/item/9789240001411
- WHO 2025 sexual-violence care training curriculum: https://www.who.int/publications/i/item/9789240100213

The additions focus on under-discussed but decision-relevant details: male-factor and secondary infertility, infertility after cancer treatment, emergency contraception timing and eligibility nuances, HIV PEP time limits, and survivor-centred care. They are educational summaries, not diagnosis or individual treatment instructions. Medical and local legal review is still required before release.
