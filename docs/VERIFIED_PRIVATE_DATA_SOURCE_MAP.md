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

## Next batch — 9 health records and 5 chatbot answers on post-abortion care (2026-12-17)

This batch extends only the existing app datasets. No new dataset, column, code, UI, or workflow was added.

### health_knowledge.csv
- `post_abortion_heavy_bleeding` — Government of India NHM Comprehensive Abortion Care Provider's Manual; WHO Clinical Practice Handbook.
- `post_abortion_fever_discharge` — Government of India NHM Comprehensive Abortion Care Provider's Manual.
- `post_abortion_severe_pain` — WHO Clinical Practice Handbook for Quality Abortion Care.
- `post_abortion_no_bleeding_mma` — Government of India NHM Comprehensive Abortion Care Trainer's Manual.
- `post_abortion_ongoing_pregnancy` — WHO Abortion Care Guideline, Recommendation 34.
- `post_abortion_followup_optional` — WHO Abortion Care Guideline, Recommendation 34.
- `post_abortion_confidential_care` — WHO Abortion Care Guideline, Recommendation 34, human-rights considerations.
- `post_abortion_fertility_return` — Government of India NHM Comprehensive Abortion Care Provider's Manual.
- `post_abortion_contraception_choice` — Government of India NHM Comprehensive Abortion Care Provider's Manual.

### offline_chatbot.csv
- `abortion_heavy_bleeding` — urgent assessment for heavy or increasing bleeding; NHM Provider's Manual.
- `abortion_no_bleeding` — contact the provider after no or minimal bleeding following medication abortion; NHM Trainer's Manual.
- `abortion_aftercare_infection` — fever, foul-smelling discharge and worsening pain need prompt assessment; NHM Provider's Manual.
- `abortion_followup_optional` — WHO guidance on routine versus optional follow-up.
- `abortion_contraception_pressure` — voluntary, informed contraceptive choice; NHM Provider's Manual.

### Sources consulted
- WHO, Clinical Practice Handbook for Quality Abortion Care (2023): https://cdn.who.int/media/docs/default-source/reproductive-health/clinical-practice-handbook-for-quality-abortion-care.pdf
- WHO, Abortion Care Guideline, Recommendation 34: https://srhr.org/abortioncare/chapter-3/post-abortion-3-5/clinical-services-recommendation-34-follow-up-care-or-additional-services-after-abortion-3-5-1/
- Government of India, NHM, Comprehensive Abortion Care Provider's Manual (April 2023): https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/CAC-Providers-Manual.pdf
- Government of India, NHM, Comprehensive Abortion Care Trainer's Manual: https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/CAC_Trainers_Manual.pdf

The chatbot answers do not prescribe or repeat medication doses. They direct users with warning signs to qualified care. These records are educational and still require clinician and local legal review before public release.

## Next batch — 8 health records and 4 chatbot answers on HPV and cervical health (2026-12-17)

This batch extends existing app datasets only. The general cervical-screening entry already present was retained; these additions cover distinct questions and follow-up situations.

### health_knowledge.csv
- `hpv_positive_not_cancer` — WHO cervical cancer fact sheet: a positive HPV result is not a cancer diagnosis; persistent high-risk infection needs appropriate follow-up.
- `hpv_common_not_infidelity` — WHO: HPV is common and often asymptomatic; a positive test cannot establish when or from whom infection was acquired.
- `hpv_screening_after_vaccine` — WHO: vaccination does not replace cervical screening.
- `hpv_self_sampling_option` — WHO: validated self-collected HPV samples can be as reliable as provider-collected samples; availability depends on the programme.
- `cervical_screening_general_age` — WHO: screening from age 30 for the general population; interval and test depend on national guidance.
- `cervical_screening_hiv_earlier` — WHO: screening from age 25 and every 3–5 years for women living with HIV.
- `cervical_cancer_symptom_screening` — WHO: unusual bleeding, discharge and persistent pelvic/back pain need assessment even after a recent normal screen.
- `hpv_vaccine_age_window` — WHO: girls aged 9–14 are the priority group; vaccination does not replace screening.

### offline_chatbot.csv
- `hpv_positive_meaning` — responds to fear that a positive HPV test means cancer.
- `hpv_infidelity_fear` — addresses blame and relationship concerns without inferring timing or source of infection.
- `hpv_self_sample_query` — explains validated self-sampling and cautions against unverified home kits.
- `cervical_symptoms_after_normal_test` — directs symptomatic users to assessment even after a normal screening result.

### Source
- WHO, Cervical cancer fact sheet, updated 10 November 2026: https://www.who.int/news-room/fact-sheets/detail/cervical-cancer
- WHO, Recommendations and good practice statements on screening and treatment to prevent cervical cancer: https://www.ncbi.nlm.nih.gov/books/NBK572318/

These entries are educational, not diagnostic. Screening ages and intervals must be reconciled with India's current national programme and individual clinical history before release. A positive HPV result requires follow-up according to the test and local clinical pathway; chatbot answers must not diagnose cancer.


## Next batch — 8 breast-health records and 4 chatbot answers (2026-12-17)

This batch adds distinct breast-health questions to the existing datasets. The existing breast-lump chatbot intent was retained; no duplicate intent was added.

### health_knowledge.csv
- `breast_awareness_changes` — Government of India MoHFW training module on breast awareness and prompt assessment of unusual changes.
- `breast_nipple_discharge` — NHS nipple discharge guidance; discharge has multiple causes and needs assessment.
- `breast_skin_nipple_warning` — WHO breast cancer fact sheet on skin, nipple and breast-shape changes.
- `breast_family_history_risk` — WHO breast cancer fact sheet on family history and the fact that many cases occur without known family history.
- `breast_screening_india_cbe` — Government of India NHM NCD training materials on clinical breast examination and referral.
- `breast_symptom_not_screening` — WHO distinction between early diagnosis of symptoms and population screening.
- `breast_lump_not_always_cancer` — NHS breast lump guidance; many lumps are benign but need assessment.
- `breast_changes_without_pain` — NHS breast cancer symptom guidance; changes may occur without pain.

### offline_chatbot.csv
- `breast_nipple_discharge` — unusual, spontaneous or blood-stained nipple discharge.
- `breast_skin_nipple_change` — new nipple inversion, skin dimpling or persistent nipple changes.
- `breast_family_history` — discussing close family history without implying a diagnosis.
- `breast_screening_question` — finding local government screening and separating screening from symptom assessment.

### Sources consulted
- WHO, Breast cancer fact sheet, 3 July 2026: https://www.who.int/news-room/fact-sheets/detail/breast-cancer
- Government of India, NHM, Training Modules for NCDs: https://nhm.gov.in/New-Update-2025-26/Whats-new/Training-Modules-NCDs.pdf
- Government of India, MoHFW, Training Module for Medical Officers for Prevention, Control and Population Level Screening of NCDs: https://www.mohfw.gov.in/sites/default/files/Training%20Module%20for%20Medical%20Officers%20for%20Prevention%2C%20Control%20and%20Population%20Level%20Screening%20of%20NCDs.pdf
- NHS, Symptoms of breast cancer: https://www.nhs.uk/conditions/breast-cancer-in-women/symptoms-of-breast-cancer-in-women/
- NHS, Nipple discharge: https://www.nhs.uk/symptoms/nipple-discharge/
- NHS, Breast lumps: https://www.nhs.uk/symptoms/breast-lump/

These are educational summaries, not a diagnosis. Local screening eligibility and intervals should be confirmed with the current state or district health programme. Any new symptom needs clinical assessment regardless of the last screening result.

## Next batch — 8 gestational-diabetes health records and 5 chatbot answers (2026-12-17)

This batch expands the existing gestational-diabetes screening entry in `pregnancy_knowledge.csv` without duplicating or changing it. New records cover symptom-free disease, stigma, monitoring, treatment choices, postpartum testing, future risk, breastfeeding and planning another pregnancy.

### health_knowledge.csv
- `gdm_often_no_symptoms` — NHM 2024 revised CEmONC curriculum: screening is needed even when symptoms are absent.
- `gdm_not_personal_failure` — WHO diabetes information: non-blaming explanation of diabetes risk factors and pregnancy-related context.
- `gdm_monitoring_plan` — NHM 2024 revised CEmONC curriculum: clinical monitoring and individualized follow-up.
- `gdm_treatment_not_only_diet` — NHM 2024 revised CEmONC curriculum: nutrition therapy and clinician-directed medication when needed.
- `gdm_after_birth_glucose_test` — ADA Standards of Care in Diabetes—2026: postpartum testing at 4–12 weeks and ongoing screening every 1–3 years.
- `gdm_future_diabetes_risk` — ADA Standards of Care in Diabetes—2026: elevated future type 2 diabetes risk and continued screening.
- `gdm_breastfeeding_support` — ADA Standards of Care in Diabetes—2026: breastfeeding benefits and medication review after delivery.
- `gdm_future_pregnancy` — NHM 2024 revised CEmONC curriculum: disclose previous GDM early and follow local testing protocol.

### offline_chatbot.csv
- `gdm_no_symptoms` — why screening matters without symptoms.
- `gdm_blame_guilt` — reduces blame and guilt after diagnosis.
- `gdm_insulin_fear` — addresses concerns about clinician-prescribed insulin without changing treatment.
- `gdm_after_delivery_test` — explains postpartum testing and continued follow-up.
- `gdm_future_risk` — discusses future pregnancy risk without implying certainty.

### Sources consulted
- Government of India, NHM, Revised CEmONC Curriculum 2024, gestational diabetes section: https://nhm.gov.in/pdf/2024/Revised_CEmONC_Curriculum-2024-Part-1.pdf
- Government of India, NHM, National Guidelines for Diagnosis & Management of Gestational Diabetes Mellitus: https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/National_Guidelines_for_Diagnosis_%26_Management_of_Gestational_Diabetes_Mellitus.pdf
- American Diabetes Association, Standards of Care in Diabetes—2026, Management of Diabetes in Pregnancy: https://pmc.ncbi.nlm.nih.gov/articles/PMC12690181/
- WHO, Diabetes fact sheet: https://www.who.int/news-room/fact-sheets/detail/diabetes

The existing `pregnancy_knowledge.csv` screening prompt remains unchanged. Indian screening pathways can vary by programme and clinical context; this educational content does not set diagnostic thresholds, prescribe medication or replace antenatal care. Confirm current local protocols with the treating maternity team.


## Next batch — 8 thyroid-health records and 5 chatbot answers (2026-12-17)

This batch expands existing datasets only. It adds pregnancy-related thyroid information and postpartum thyroiditis awareness; no new file or schema was created.

### health_knowledge.csv
- `preg_thyroid_hormones_pregnancy` — Indian Thyroid Society / FOGSI recommendations: thyroid hormone needs and test results change during pregnancy.
- `preg_thyroid_symptoms_overlap` — Indian Thyroid Society / FOGSI: symptoms can be nonspecific and overlap with normal pregnancy.
- `preg_thyroid_history_share` — Indian Thyroid Society / FOGSI: thyroid history and risk factors should be shared with the maternity team.
- `preg_thyroid_test_interpretation` — Indian Thyroid Society / FOGSI: pregnancy-specific interpretation of thyroid tests.
- `preg_hypothyroid_monitoring` — Indian Thyroid Society / FOGSI: follow-up testing and clinician-led monitoring.
- `preg_levothyroxine_do_not_stop` — Indian Thyroid Society / FOGSI: do not self-adjust prescribed thyroid treatment.
- `preg_hyperthyroid_specialist` — Indian Thyroid Society / FOGSI: pregnancy-specific assessment and management of hyperthyroidism.
- `postpartum_thyroiditis_awareness` — Indian Thyroid Society / FOGSI: postpartum thyroiditis can occur during the first year after childbirth.

### offline_chatbot.csv
- `preg_thyroid_diagnosed` — responds to an existing thyroid diagnosis during pregnancy.
- `preg_thyroid_symptoms` — explains why symptoms alone cannot diagnose thyroid disease.
- `preg_thyroid_medicine_safety` — discourages unsupervised medicine changes.
- `preg_thyroid_stop_medicine` — advises against stopping prescribed treatment and directs missed-dose questions to a clinician or pharmacist.
- `postpartum_thyroid_changes` — explains when postpartum thyroid changes may occur and when to seek assessment.

### Sources consulted
- Government of India, National Health Mission, *National Guidelines for Screening of Hypothyroidism during Pregnancy* (2014): https://nhm.gov.in/images/pdf/programmes/maternal-health/guidelines/National_Guidelines_for_Screening_of_Hypothyroidism_during_Pregnancy.pdf
- Indian Thyroid Society and FOGSI, *2019 Recommendations for the Management of Thyroid Dysfunction in Pregnancy*: https://www.indianthyroidsociety.in/assets/img/guidelines/ITS_FOGSI_Recommendations.pdf

The NHM document is an older programme guideline, while the Indian Thyroid Society / FOGSI document provides more detailed clinical recommendations. This batch deliberately avoids publishing fixed TSH cut-offs, medication doses, or self-treatment instructions because interpretation and treatment must be individualized by the treating clinician. The records are educational, not a diagnosis or a substitute for antenatal care.
