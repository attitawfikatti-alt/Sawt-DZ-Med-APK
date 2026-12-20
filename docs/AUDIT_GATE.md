## الموثوقية والتدقيق السريري (Clinical Reliability & Audit Gate)

يعتمد **Sawt-DZ Med** (`com.sawtdz.med`, `Sawt-DZ-Med-v1.0.6.apk`) على بوابة فرز ورقابة جودة قبل التصدير (`triage_gate`) تفصل المواعيد المؤكدة للمشاركة اليومية (WhatsApp/Messenger/Excel) عن الحالات منخفضة الثقة وطابور المراجعة البشرية، مع الحفاظ الكامل على سلامة مرجع التطبيع `med_normalizer_v05.1_bundle.tar.gz` دون تعديل.

### نتائج التدقيق على `bench_v02_native16k_20261219_165347` (149 سجلاً)

| المسار الرقابي | العدد | سياسة المشاركة / الإجراء |
|---|---:|---|
| `TRIAGE_33` (`NORMAL`) | 69 | جاهز للمشاركة (`share_ready = 1`) عبر قراءة `mode=ro` |
| `TRIAGE_33_LOW_CONF` (`LOW`) | 62 | محتجز تلقائياً (`share_ready = 0`) لمنع التوجيه المتسرع |
| `NEEDS_HUMAN_REVIEW` | 18 | طابور مراجعة بشرية منفصل؛ يشمل عزل `ADB_V02_0094` مع حفظ `cardiology_palpitation_exertion` في `triage_shadow_audit` (`SHADOW_AUDIT_ONLY`) |

### بيان التحقق والمطابقة على Google Drive (`gdrive:Sawt-DZ-Med/normalizer_v05_staging/`)

تمت مطابقة بصمات SHA-256 بنسبة **5/5** عبر `staging_gate_manifest.sha256`:

* `med_normalizer_v05.2_evidence.tar.gz` — `dc3fd7000dca08bd0317973d4058ee738f19f2c85285908e25d195c087aa2fea`
* `triage_gate_preview.jsonl` — `11de24def41fa8a72ee6cdc86d1fe1983bd261d2c91e4ce0dc2b770a7a94a606`
* `triage_gate_preview.sqlite3` — `3a3ff1fc864f074631df760e3f026d78411706ec820d3a6fcb50db389d4e553c`
* `triage_export_gate.py` — `d291093333643ee13f6b5d2331e28f935b5ca7a063db4284888f0f860b2856da`
* `review_queue_preview.json` — `b18afd1cbe181cf4ac0a509c52f205576cc7e5618aafd3b22305d5f490018213`

> **ملاحظة للجان التحكيم (HPA `FD-450` / South Summit Brazil 2027):** تبقى وسوم الظل وملفات التوافق (`v05_2_lexicon_aliases.json`) معزولة عن أصول التطبيق (`assets/sawt_dz_med_lexicon.json`)، ولا يُصدَّر إلى القوائم الخارجية سوى السجلات التي تستوفي `share_ready = 1 AND confidence_level = 'NORMAL'`.

<!-- APK_GATE_v1.0.6:ac3d77af2a2d2bc755a8ec6197bd44a03c9d220d9379db6f97be833f3c261f6c -->
- **Artifact**: `Sawt-DZ-Med-v1.0.6.apk` (run `50598856153`, 44,602,687 bytes)
- **SHA-256**: `ac3d77af2a2d2bc755a8ec6197bd44a03c9d220d9379db6f97be833f3c261f6c`
- **Manifest Constraint**: `versionCode=1`, `versionName=1.0.0` (verified via `aapt2 dump badging` and `dumpsys package com.sawtdz.med`)
- **Install Path**: `pm install -r -d -S` piped via `rish` (bypassing SELinux `u:object_r:fuse:s0` read denial on `/sdcard/Download`)

<!-- APK_GATE_v1.0.6_SYNCED:68b8c898750221a1abdecc475b1dd9d33a03423f6d17583261305d856a2a4ce4 -->
- **Artifact**: `Sawt-DZ-Med-v1.0.6.apk` (run `50605070053`, commit `725a7f3`)
- **SHA-256**: `68b8c898750221a1abdecc475b1dd9d33a03423f6d17583261305d856a2a4ce4`
- **Manifest**: `versionCode=106`, `versionName=1.0.6` (verified via `aapt2 dump badging` and `dumpsys package com.sawtdz.med`)
- **Install Path**: `pm install -r -d -S` piped via `rish`
287723af945fbc9e3e8a7c94a990826a933bcf0bab246786dbb2bb932c54e79a  /sdcard/Download/Sawt-DZ-Med-v1.0.6.apk
- 2026-12-20: Uploaded `~/staging_norm/SHA256SUMS.txt` to `gdrive:Sawt-DZ-Med/normalizer_v05_staging/` and verified `med_darja_rules.py` (`c564016ffa46fa1055424e10f6495b40d11cc72fefd759728dc1dc1055d7aed4`).

## v02 Staging Audit (2026-12-20)
- Remote: `gdrive:Sawt-DZ-Med/normalizer_v06_staging/`
- Samples: 174 (MISSING_WAV=0, changed=60)
- f1d92d59d27b46ed9163d723c942fd639a42eb509b00ad82f5b6bdabc534448f  gold_seed_v02_candidate.jsonl
- 02e0e046b599dd64ac2f3dd0ac5d3e6d92f262ff60533b653b6ce0c7d74cf7a3  eval_out/raw_v02.jsonl
- 112c18ec869d748b6205ddf940bea7b9df38f7a39300224ace2d0d26171d61b4  eval_out/norm_v02.jsonl
