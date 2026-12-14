# GoSwift Documentation Directory

Welcome to the GoSwift product documentation root. This directory contains the complete specification, architecture, regulatory strategy, and verification records for the GoSwift application. 

This repository has been strictly structured for FDA Pre-Submission and Quality Management System (QMS) auditing, adhering to modern software lifecycle best practices. 

## Directory Structure

* **`Architecture/`**: Core software design documentation.
    * `SYSTEM_ARCHITECTURE.md`: High-level diagram and topological layout of the mobile, wear, data, and database modules.
    * `PHARMACOKINETICS_MODEL.md`: In-depth breakdown of the deterministic half-life decay engine math.
    * `DATA_PRIVACY_AND_SECURITY.md`: Outlines the "Local-First" architecture and the strict isolation boundaries for Google Health Connect data.
* **`Requirements/`**: Product specs.
    * `SOFTWARE_REQUIREMENTS.md`: Software Requirements Specification (SRS) listing explicit functional and non-functional requirements.
* **`Regulatory/`**: Compliance and pathway strategy.
    * `FDA_STRATEGY.md`: Rationale mapping the product strictly to the FDA's "General Wellness Product" guidance.
    * `RISK_MANAGEMENT_PLAN.md`: ISO 14971-aligned hazard analysis and mitigations (e.g. bounding the AI to prevent medical hallucinations).
    * `SOFTWARE_DEVELOPMENT_PLAN.md`: Traces our CI/CD gating and software lifecycle.
* **`QA/`**: Testing & Verification.
    * `VERIFICATION_AND_VALIDATION.md`: Links to the robust E2E test script and the Unit testing strategies for the core math engine.
* **`PlayStore/`**: Production assets & Compliance Documents.
    * `STORE_LISTING.md`: Core marketing copy.
    * `HEALTH_CONNECT_DECLARATION.md`: Google Play declaration of requested permissions and justifications.
    * `DATA_SAFETY_ANSWERS.md`: Standard answers for Play Store data transparency requirements.
    * `Legal/`: Contains web-facing documents linked from the Play Store.
        * `PRIVACY_POLICY.md`: Full end-user privacy agreement.
        * `TERMS_OF_SERVICE.md`: Legal terms and general wellness disclaimers.
        * `MEDICAL_DISCLAIMER.md`: Strong liability boundaries declaring GoSwift is not a medical device.
        * `DATA_DELETION.md`: Comprehensive local and Health Connect data deletion instructions.
    * `Graphics/`: Feature graphics and App Icons.
* **`Archive/`**: Historical artifacts.
    * `GenAI/`, `Dev/`, `MetaMuse/`, and `AGENT_BUILD_SPEC.md` containing old task logs and legacy migration instructions.

## Release Readiness
* **`PUNCHLIST.md`**: The master task list successfully completed for GoSwift v1.
* **`READINESS.md`**: The final sign-off document outlining binary sizes, R8 mapping, and Health Connect isolation parity.
