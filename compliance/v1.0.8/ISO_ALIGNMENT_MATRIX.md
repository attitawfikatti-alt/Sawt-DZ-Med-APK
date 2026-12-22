# ISO Alignment Matrix — Sawt-DZ Med (v1.0.8)

- **Package:** `com.sawtdz.med` (`versionCode=108`, signature `dbc6f22c`)
- **APK SHA-256:** `f449cd6f5870e8bb66a1f79930134752342824f3821178534eacda2eb764927e`
- **Date:** 2026-12-22 (Preliminary self-assessment, not formal certification)

## ISO/IEC 27001
- **A.5.1 / A.5.24 (Governance & Incident Handling):** `AUDIT_GATE.md` thresholds & quarantine (`ADB_V02_0094`) — Partial.
- **A.5.29 / A.8.13 (Continuity & Backup):** `rclone` sync to `gdrive:Sawt-DZ-Med/v1.0.8/` (`0 differences`) — Aligned.
- **A.8.1 / A.8.9 (Endpoint & Config):** GitHub Actions CI + Robolectric + signed APK — Aligned.
- **A.8.10 / A.8.11 (Privacy):** On-device inference + `PRIVACY_ETHICS.md`; DB encryption pending — Partial.
- **A.8.24 (Cryptography):** SHA-256 manifests & `rclone --checksum` — Aligned.

## ISO/IEC 42001
- **6.1 / Annex A.6 (AI Risk):** Dialect drift & SMS abuse tracking; needs `AI_RISK_REGISTER.md` — Partial.
- **7.5 / Annex A.7 (Lineage):** `ggml-whisper-sawt-dz-v4-q5_1.bin`, `med_normalizer_v05.1`, `sawt-dz-combined` — Aligned.
- **8.2 / Annex A.8 (Guardrails):** `SmsCooldownGuard` (120s repeat cooldown) & scoped `AutoAnswerAccessibilityService` — Aligned.
- **9.1 / Annex A.9 (Monitoring):** `NEEDS_HUMAN_REVIEW` fallback; pilot KPI logging pending — Partial.
- **10.1 (Improvement):** Branch-isolated releases & zero-diff checks — Aligned.
