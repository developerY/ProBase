# Seaweed App: Security, Safety & Privacy Architecture

This document details the comprehensive security, safety, and privacy infrastructure engineered into the Seaweed financial application. The architecture strictly enforces a "local-first, least-privilege" approach to handling highly sensitive user financial data, transaction history, and document scans.

---

## 1. Local-First Storage (Data at Rest)

Seaweed ensures that all persistent financial data and document images are maintained securely on the local device, prioritizing absolute user sovereignty.

*   **Standard Room Database**: 
    *   The primary database utilizes standard Android Room for fast, offline, localized querying. The database is not uploaded to any central cloud sync servers.
*   **Per-File Image Encryption (Google Tink `StreamingAead`)**:
    *   Raw receipt/document bitmaps are encrypted using `AES256_GCM_HKDF_4KB` before being saved to local storage.
    *   **Cryptographic Binding (Associated Data)**: Each file encryption stream requires associated data. This prevents malicious local actors or compromised file systems from silently swapping one encrypted receipt image with another.

## 2. Privacy-Preserving AI & PII Redaction

To process financial documents without exposing sensitive personal identifiable information (PII) to cloud LLMs, Seaweed implements aggressive redaction gates before any data leaves the device.

*   **Local-First Preprocessing**: OCR and image resizing execute 100% on the local device hardware.
*   **Aggressive PII Redaction (`BundleTrimmer`)**: 
    *   Before sending any fallback chunk to the AI, the engine strips data matching explicit PII tags.
    *   A rigorous Regex pipeline scrubs all remaining free-text fields, masking sensitive sequences.
*   **Multi-Provider AI Isolation**: 
    *   **Hosted Cloud Proxy**: Cloud interactions route through an App Check-authenticated backend proxy. No raw Gemini API keys are embedded in the APK. The AI processing is ephemeral, happening in-memory without persistent cloud retention.
    *   **Bring Your Own Key (BYOK)**: If users supply their own Gemini key, it is transmitted securely via HTTP headers (`x-goog-api-key`) and not in the URL string, ensuring network safety.
    *   **Local AI (Gemini Nano)**: For supported devices, transactions route entirely through the local Edge TPU/NPU, guaranteeing zero network egress.

## 3. Ephemeral Architecture & Deletion Sovereignty

To comply with data minimization and stringent privacy policies, Seaweed enforces a strictly user-controlled data lifecycle.

*   **User-Initiated Deletion**: All data can be cleared instantly via the Settings clear-all protocol or per-transaction deletion, propagating CASCADE deletes across the Room relational tables.
*   **Ephemeral Processing Policy**: Because the system utilizes Ephemeral processing workflows, no intermediate server databases or S3 buckets are required to queue or cache user files. 
*   **Foreign-Key Event Safety**: Deleting a source document strictly cascades metadata deletion (`onDelete = ForeignKey.CASCADE`), but retains the finalized, ledger-reconciled financial event with a nullified document reference (`onDelete = ForeignKey.SET_NULL`). 

## 4. Mathematical Safety Gates

Seaweed enforces safety constraints to prevent silent financial corruption.

*   **Strict Non-Rounding Currency Math**: Decimal parsing strictly rejects precision mismatches instead of silently rounding (e.g., parsing `12.345`). It forces user review on edge cases.
*   **Minor-Unit Math Verification**: Computations happen strictly on integers (`Long` cents) and avoid Double/Float mutations across the transactional logic to prevent floating-point drift.

## 5. OS-Level Device Protections

*   **Android Backup Exclusions**: Configured `data_extraction_rules.xml` and `backup_rules.xml` to explicitly exclude the `.db` files, the encrypted image directory, and the Android Keystore-linked SharedPreferences from cloud backups and device-to-device ADB transfers.
*   **Hardware-Backed Android Keystore**: Tink primary keys are encrypted by an overarching Master Key rooted securely in the device's Trusted Execution Environment (TEE) or Secure Element (SE).
