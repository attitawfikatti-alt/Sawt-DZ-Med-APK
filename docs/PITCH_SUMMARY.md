# ملخصات الترشح — Sawt-DZ-Med (`com.sawtdz.med`)

## 1. ملخص قصير جداً (حوالي 50 كلمة)
**العربية:**
Sawt-DZ-Med مساعد استقبال وفرز طبي يعمل محلياً بالكامل دون إنترنت (`Offline-First`) للعيادات منخفضة الموارد. يحوّل المكالمات بالدارجة الجزائرية إلى نص، ويصنّف الحالات عبر **33 فئة طبية**، وينظّم المواعيد مع التصدير إلى `SQLite` و`CSV`، مما يقلّل التكاليف السحابية ويحمي خصوصية المرضى في البيئات محدودة الاتصال.

**English:**
Sawt-DZ-Med is an offline-first medical reception and triage assistant built for low-resource clinics. It transcribes Algerian Darja calls locally on Android, classifies cases across **33 medical categories**, and manages appointments with `SQLite` and `CSV` export—reducing cloud costs while protecting patient privacy in low-connectivity settings.

## 2. ملخص قياسي لنماذج الترشح (حوالي 100 كلمة)
**العربية:**
تواجه العيادات والمراكز الصحية منخفضة الموارد ضغطاً كبيراً في استقبال المكالمات وتنظيم المواعيد، في ظل تعدد اللهجات الجزائرية وضعف الاتصال السحابي وحساسية البيانات الطبية. يعالج Sawt-DZ-Med (`com.sawtdz.med`) هذه الفجوة عبر تطبيق أندرويد مستقل يعمل محلياً دون إنترنت باستخدام نماذج Whisper المكمّاة، ليحوّل كلام المرضى بالدارجة الجزائرية إلى نص، ويصنّف الحالات أولياً ضمن **33 فئة طبية**، وينظّم الحصص والمواعيد مع التصدير إلى `SQLite` و`CSV`. الإصدار التجريبي `v1.0.6` (`~43MB`) مبني ومختبر محلياً، ويقدّم حلاً عملياً منخفض التكلفة يحافظ على خصوصية البيانات.

**English:**
Low-resource clinics face heavy call volumes and scheduling bottlenecks compounded by Algerian dialect diversity, unreliable internet connectivity, and sensitive patient data. Sawt-DZ-Med (`com.sawtdz.med`) addresses this challenge through a standalone Android application that operates completely offline (`Offline-First`) using quantized Whisper models. It transcribes Algerian Darja speech locally, performs preliminary triage across **33 medical categories**, and manages daily appointment quotas with `SQLite` and `CSV` export. Currently at tested prototype `v1.0.6` (`~43MB`), the system lowers recurring cloud costs while keeping sensitive patient interactions securely on-device.

## 3. زاوية الخصوصية والعدالة اللغوية (English)
Sawt-DZ-Med advances linguistic equity and privacy-preserving AI in healthcare by running speech recognition and medical appointment triage entirely on-device (`Offline-First`) for Algerian Darja—an underserved spoken dialect. Built around local processing without external cloud servers or recurring API fees, the `v1.0.6` Android prototype (`~43MB`) classifies requests across **33 medical categories** and stores schedules locally in `SQLite` with `CSV` export, empowering low-resource clinics to adopt practical voice AI without compromising patient data sovereignty.
