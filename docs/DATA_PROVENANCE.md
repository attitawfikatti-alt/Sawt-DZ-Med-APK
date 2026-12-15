# إثبات البيانات الصوتية وتغطية اللهجات — Sawt-DZ-Med

توضح هذه الوثيقة منهجية بناء وتفريغ رصيد البيانات الصوتية والنصية بالدارجة الجزائرية الذي استُخدم في تطوير واختبار **Sawt-DZ-Med (`com.sawtdz.med`)**، مع الحفاظ على فصل ملفات الصوت الخام عن مستودع حزمة `APK`.

## 1. الأرقام الموثّقة للرصيد الصوتي والنصي
* **المدة الزمنية الموثّقة في جداول `CSV`:** `1.82` ساعة (`109.5` دقيقة) موزعة على `1,239` صفاً مسجّل المدة.
* **إجمالي النصوص المفرّغة:** `1,766` سطراً نصياً عبر ملفات البيانات (`793` نصاً فريداً بعد إزالة التكرار عبر تقسيمات التدريب والاختبار).
* **رصيد التسجيلات المجمّعة محلياً:** أكثر من `2,587` ملفاً صوتياً في بيئة التطوير والتدريب.
* **التغطية الجغرافية واللهجات:** يشمل الرصيد عينات من عدة ولايات ومناطق جزائرية، من بينها: سيدي بلعباس، البيض (بوقطب)، الجلفة، سكيكدة، عنابة، تيزي وزو، بشار، باتنة، تبسة، ووهران.

## 2. روابط التحقق والاختبار المباشر للجان التحكيم
* **مستودع البيانات والمعجم والقياس (`GitHub`):** [attitawfikatti-alt/Sawt-DZ-Algerian-Darja-ASR](https://github.com/attitawfikatti-alt/Sawt-DZ-Algerian-Darja-ASR)
* **التجربة التفاعلية المباشرة للنموذج (`Hugging Face Space`):** [Termuxphone/Sawt-DZ-Live](https://huggingface.co/spaces/Termuxphone/Sawt-DZ-Live)
* **حزمة البيانات المجمّعة (`Hugging Face Dataset`):** [Termuxphone/sawt-dz-combined](https://huggingface.co/datasets/Termuxphone/sawt-dz-combined)

## 3. لماذا فُصلت الملفات الصوتية عن مستودع `Sawt-DZ-Med-APK`؟
1. **نظافة الهندسة البرمجية:** إبقاء مستودع `Sawt-DZ-Med-APK` خفيفاً ومخصصاً لكود الأندرويد، بناء `APK` عبر GitHub Actions، والواجهات التوثيقية.
2. **حماية الخصوصية:** عدم تضمين تسجيلات صوتية خام قد تحمل بيانات تعريفية داخل مستودع التطبيق، والاكتفاء بعينات منظّفة ومجهّلة الهوية في مستودعات البيانات المخصصة.

---

## English Summary for Evaluation Committees
To keep `Sawt-DZ-Med-APK` lightweight and focused on Android source code and CI/CD builds, raw audio files are maintained separately in dedicated dataset and model repositories. Development and validation are backed by **1.82 hours (109.5 minutes)** of duration-logged Algerian Darja speech across **1,239 rows**, **793 unique cleaned transcripts** (from 1,766 CSV rows), and multi-wilaya dialect coverage (including Sidi Bel Abbes, El Bayadh/Bougtob, Djelfa, Skikda, Annaba, Tizi Ouzou, Bechar, Batna, Tebessa, and Oran). Judges can inspect the lexicon, benchmarks, and live demo via the links above.
