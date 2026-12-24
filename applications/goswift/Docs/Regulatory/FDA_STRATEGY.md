# GoSwift FDA Regulatory Strategy & Pathway

- **Last Updated:** 2026-12-23
- **Product Version:** `0.1.0-alpha01` (Open Testing)

## 1. Classification
GoSwift logs user-entered caffeine and hydration intake and computes mathematical decay estimates based on standard first-order pharmacokinetic formulas.

Pursuant to the **21st Century Cures Act (Section 3060)** and the **FDA Guidance on General Wellness: Policy for Low Risk Devices**, GoSwift operates strictly as a **General Wellness Product** and is not a regulated medical device.

## 2. Rationale
* **Intended Use**: GoSwift is intended solely to encourage general healthy lifestyle choices—specifically mindful daily caffeine pacing, hydration habits, and sleep-hygiene awareness.
* **Prohibited Claims & Uses**: GoSwift makes zero claims regarding the diagnosis, cure, mitigation, treatment, or prevention of any disease or medical condition. Automated CI checks (`scripts/test_goswift_e2e.sh` GSP-050) statically block clinical terminology from entering production source code or Play Store documentation.
* **Low Risk**: GoSwift is non-invasive, does not interface with regulated medical sensors (such as CGMs or clinical ECG monitors), and clearly informs users that values are mathematical estimates rather than physiological measurements.

## 3. Compliance Traceability
* **Transparent UI Labeling**: The primary dashboard explicitly labels decay outputs as `"Estimated caffeine remaining"` alongside `"Your configured daily limit"`.
* **In-App & Legal Disclaimers**: A first-launch General Wellness Disclaimer banner on `Home`, a persistent disclosure section in `Settings`, and dedicated [MEDICAL_DISCLAIMER.md](../PlayStore/Legal/MEDICAL_DISCLAIMER.md) and [TERMS_OF_SERVICE.md](../PlayStore/Legal/TERMS_OF_SERVICE.md) documents reinforce non-medical boundaries.
* **Risk Management**: Potential software and UX hazards are tracked and mitigated in [RISK_MANAGEMENT_PLAN.md](RISK_MANAGEMENT_PLAN.md).

## 4. Future Boundary Guardrail
If any future product expansion proposes clinical arrhythmia screening, medical biomarker interpretation, or therapeutic dosing prescriptions:
* That capability must not be shipped inside the General Wellness GoSwift track without formal FDA Q-Submission (Pre-Sub) review and Software as a Medical Device (SaMD / IEC 62304) lifecycle controls.
