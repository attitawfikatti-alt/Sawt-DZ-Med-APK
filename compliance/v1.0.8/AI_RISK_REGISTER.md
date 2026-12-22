# AI Risk Register — Sawt-DZ Med (v1.0.8)

- **Package:** `com.sawtdz.med` (`versionCode=108`, signature `dbc6f22c`)
- **APK SHA-256:** `f449cd6f5870e8bb66a1f79930134752342824f3821178534eacda2eb764927e`
- **Date:** 2026-12-22

| ID | Risk | Component | Severity | Mitigation / Control | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| R-01 | Dialect drift & low-confidence triage | `whisper.cpp` v4/q5_1 + 33-cat triage | High | `AUDIT_GATE.md` thresholds & `NEEDS_HUMAN_REVIEW` fallback (`ADB_V02_0094`) | Active |
| R-02 | Duplicate/abusive outbound SMS | `SmsCooldownGuard` / relay | High | Single-SMS-per-call guard & 120s Algerian recipient cooldown (`SmsCooldownGuardTest`) | Mitigated |
| R-03 | Unintended call pickup / UI hijack | `AutoAnswerAccessibilityService` | Medium | Scoped clinic reception binding & Infinix X6812 (`PID=13994`) verification | Monitored |
| R-04 | Local patient DB exposure | SQLite / Excel logs | Medium | Offline-only inference + `PRIVACY_ETHICS.md`; SQLCipher planned for pilot | Pending |
| R-05 | Bundle tampering or sync drift | Release & compliance files | Low | SHA-256 manifests + `rclone --checksum` & `--one-way` (`0 differences`) | Verified |
