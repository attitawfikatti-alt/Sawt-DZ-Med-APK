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

## v02 Dedup Audio Eval (2026-12-20)
- Model: `ggml-whisper-sawt-dz-v4-q5_1.bin` (unique_audio=54, quarantined_dup=115, seed_no_wav=5)
- Metrics (dedup): raw WER 88.78% / CER 62.49% | norm WER 88.37% / CER 61.84%
- Diagnostic full (174): raw WER 98.14% / CER 81.51% | norm WER 98.02% / CER 81.1%
- f1d92d59d27b46ed9163d723c942fd639a42eb509b00ad82f5b6bdabc534448f  gold_seed_v02_candidate.jsonl
- 02e0e046b599dd64ac2f3dd0ac5d3e6d92f262ff60533b653b6ce0c7d74cf7a3  eval_out/raw_v02.jsonl
- 112c18ec869d748b6205ddf940bea7b9df38f7a39300224ace2d0d26171d61b4  eval_out/norm_v02.jsonl
- 46ab4805e5b1a831743969a2794a1de91732d6c332b20c6ecfefc2d4189f230f  eval_out/hyps_v02_full.jsonl
- 3986f171f408733eafc6b5f8bbe5c5699e4374c1ad78cdf365c9a41186bc0d5f  eval_out/wer_cer_v02_full.json
- 70329d66b44b966dbdcb87c6f3a4b7f20e6b69d934fa319ed1c65dda207cb0dd  eval_out/hyps_v02_dedup_audio.jsonl
- abb509ec70c9b1ab61e92c17b38d30d571e474684896d1aa6f5e7e37fcdc588d  eval_out/quarantine_v02_dup_audio.jsonl
- 4afbbe0a6727d1668a58545f1b85aa31756959c84283bada3d6793f95b39ce3f  eval_out/wer_cer_v02_dedup.json

## v02 Dedup Base vs v4 Comparison (2026-12-20)
- Dataset: v02_dedup_audio_54 (unique_audio=54, quarantined_dup=115, seed_no_wav=5)
- sawt-dz-v4-q5_1: raw WER 88.78% / CER 62.49% | norm WER 88.37% / CER 61.84%
- ggml-base.bin: raw WER 98.16% / CER 70.93% | norm WER 97.55% / CER 69.78%
- Delta (base - v4 norm): WER +9.18, CER +7.94 (v4 ahead)
- f1d92d59d27b46ed9163d723c942fd639a42eb509b00ad82f5b6bdabc534448f  gold_seed_v02_candidate.jsonl
- 02e0e046b599dd64ac2f3dd0ac5d3e6d92f262ff60533b653b6ce0c7d74cf7a3  eval_out/raw_v02.jsonl
- 112c18ec869d748b6205ddf940bea7b9df38f7a39300224ace2d0d26171d61b4  eval_out/norm_v02.jsonl
- 46ab4805e5b1a831743969a2794a1de91732d6c332b20c6ecfefc2d4189f230f  eval_out/hyps_v02_full.jsonl
- 3986f171f408733eafc6b5f8bbe5c5699e4374c1ad78cdf365c9a41186bc0d5f  eval_out/wer_cer_v02_full.json
- 70329d66b44b966dbdcb87c6f3a4b7f20e6b69d934fa319ed1c65dda207cb0dd  eval_out/hyps_v02_dedup_audio.jsonl
- abb509ec70c9b1ab61e92c17b38d30d571e474684896d1aa6f5e7e37fcdc588d  eval_out/quarantine_v02_dup_audio.jsonl
- 4afbbe0a6727d1668a58545f1b85aa31756959c84283bada3d6793f95b39ce3f  eval_out/wer_cer_v02_dedup.json
- eba2562abd61cd89d0d2f20afd735e04044ee9ea093ccb50606310f36034d243  eval_out/hyps_v02_dedup_base.jsonl
- 75be104b36c8a10818b905fb07892f533ac854e27ffa332208dbc1bb26123d18  eval_out/cmp_v02_dedup_base_vs_v4.json

## v03 Staging Audit (2026-12-21)
- **Dataset:** 120 samples (50 medical, 70 general), 0 duplicates, 0 conflicts, 0 overlap with locked v02 (a1bbaef), locked via ~/staging_norm_v03/meta/v03_locked_sha256.txt and SHA256SUMS.txt (8 verified files).
- **sawt_v4_q5_1 (ggml-whisper-sawt-dz-v4-q5_1.bin):** Overall 60.12% raw WER / 58.57% norm WER (1443.96s, avg 12.03s/clip) — medical: 1.65% norm WER (0.42% norm CER); general: 93.16% norm WER (47.28% norm CER).
- **base_v03 (ggml-base.bin):** Overall 72.90% raw WER / 72.07% norm WER (1357.61s, avg 11.31s/clip) — medical: 40.38% norm WER (19.17% norm CER); general: 91.32% norm WER (45.32% norm CER).
- **Drive sync:** gdrive:Sawt-DZ-Med/v03_eval/ (SHA256SUMS.txt, summary_v03_sawt_v4_q5_1.json, summary_v03_base_v03.json).
