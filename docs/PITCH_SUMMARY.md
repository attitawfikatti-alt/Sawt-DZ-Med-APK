# ملخصات الترشح — Sawt-DZ-Med (`com.sawtdz.med`)

## 1. ملخص قصير جداً (حوالي 50 كلمة)
**العربية:**
Sawt-DZ-Med مساعد استقبال وفرز طبي يعمل محلياً بالكامل دون إنترنت (`Offline-First`) للعيادات منخفضة الموارد. يحوّل المكالمات بالدارجة الجزائرية إلى نص، ويصنّف الحالات عبر **33 فئة** لتنظيم المواعيد مع التصدير إلى `SQLite` و`CSV`، مدعوماً بتفريغ بيانات بالدارجة عبر عدة ولايات لحماية الخصوصية وتقليل التكاليف السحابية.

**English:**
Sawt-DZ-Med is an offline-first medical reception and triage assistant built for low-resource clinics. It transcribes Algerian Darja calls locally on Android, classifies requests across **33 categories** for appointment scheduling with `SQLite` and `CSV` export, and is backed by multi-dialect Algerian Darja transcription data—cutting cloud costs and protecting patient privacy.

## 2. ملخص قياسي لنماذج الترشح (حوالي 100 كلمة)
**العربية:**
تواجه العيادات والمراكز الصحية منخفضة الموارد ضغطاً في استقبال المكالمات وتنظيم المواعيد مع تعدد اللهجات الجزائرية وضعف الاتصال السحابي وحساسية البيانات الطبية. يعالج Sawt-DZ-Med (`com.sawtdz.med`) ذلك عبر تطبيق أندرويد مستقل يعمل محلياً دون إنترنت بنماذج Whisper المكمّاة لتفريغ الدارجة الجزائرية وفرز الحالات عبر **33 فئة** وتنظيم المواعيد مع التصدير إلى `SQLite` و`CSV`. استند التطوير إلى `1.82` ساعة موثّقة من البيانات الصوتية و`793` نصاً فريداً عبر ولايات متعددة، والإصدار التجريبي `v1.0.6` (`~43MB`) مختبر محلياً.

**English:**
Low-resource clinics face call-handling and scheduling bottlenecks amid Algerian dialect diversity, weak connectivity, and sensitive patient data. Sawt-DZ-Med (`com.sawtdz.med`) provides a standalone offline-first Android app using quantized Whisper models to transcribe Algerian Darja locally, organize triage across **33 categories**, and manage appointments with `SQLite` and `CSV` export. Development draws on `1.82` hours of documented speech rows and `793` unique transcripts across multiple wilayas, with prototype `v1.0.6` (`~43MB`) tested locally.

## 3. زاوية الخصوصية والعدالة اللغوية (English)
Sawt-DZ-Med advances linguistic equity and privacy-preserving healthcare workflows by running on-device speech transcription and appointment triage (`Offline-First`) for Algerian Darja across multiple regional dialects. Built without cloud servers or recurring API fees, the `v1.0.6` Android prototype (`~43MB`) organizes requests across **33 categories** with local `SQLite` storage and `CSV` export, supported by `1.82` hours of documented speech rows and `793` unique transcripts while keeping patient data on-device.
