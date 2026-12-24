# 2BAC Limits — Full Offline Mental Strategy Trainer (v3.0 «Bac Arena»)

تطبيق Android أصلي (Kotlin + Jetpack Compose + Material 3 + OLED Black `#000000`) **مستقل تماماً عن أي سيرفر ويعمل 100% أوفلاين بدون أي صلاحية إنترنت**، يعتمد نسخة **Full** مع **Python 3.11 + SymPy CAS** مدمجين عبر Chaquopy.

## الفكرة الجوهرية
بدلاً من الكتابة على الورق وإدخال النتيجة النهائية، يتدرب عقلك مباشرةً بالنظر على **تشخيص خطة الحل وترتيب أدواتها**:
- تظهر النهاية بصيغة KaTeX فائقة الدقة (أوفلاين بالكامل).
- تختار الأدوات بالترتيب (`① ← ② ← ③`): تعميل فقط؟ مرافق فقط؟ إضافة وطرح أولاً ثم مرافق؟ أكبر حد فقط (فخ؟)؟
- **تحقّق DAG دقيق**: يميّز بين الخطة الصحيحة (`exact`)، الترتيب البديل السليم (`exact_alt`)، الأدوات الصحيحة بترتيب خاطئ (`wrong_order`)، والأدوات الناقصة أو الفخاخ (`missing` / `extra`).
- **تلميحات غير كاشفة** للحل، ثم **خارطة الحل + تنبيه الفخّ**، مع إمكانية توسيع **البرهان الجبري والنتيجة النهائية (SymPy)** اختيارياً.

## الخوارزمية محفوظة ومفعّلة بالكامل أوفلاين
- توليد إجرائي لا نهائي من `VanishingBricks` وتحقق رمزي وعددِي عبر SymPy (لا يعتمد على حفظ نهايات مشهورة).
- خوارزمية `adaptive.py` الكاملة محلياً داخل SQLite (`sub_pattern_mastery` + SM-2 Spaced Repetition + منحنى النسيان + مؤقت التعرّف الذهني السريع + قفل التركيز Focus Lock).
- محوران: **النهايات** (8 تقنيات، لوحة من 12 أداة) و**المتتاليات** (4 تقنيات، لوحة من 8 أدوات).

---

## ✨ ما الجديد في v3.0 «Bac Arena»

### 🏆 تبويب Bac Arena الجديد (6 تبويبات سفلية: Practice • Lab • Bac • Progress • History • Settings)

**1) محاكاة الامتحان (Exams)**
- **Bac Blanc**: 10 أسئلة مختلطة الصعوبة تغطي كل تقنيات الفصل، 20 دقيقة، تنقيط من 20.
- **Daily Challenge**: 5 أسئلة، ورقة موحّدة لكل الطلاب في نفس اليوم (UTC) مع عدّاد أيام متتالية.
- **Weakness Drill**: 8 أسئلة تُبنى من أضعف تقنياتك تلقائياً.
- مؤقت تنازلي يتغير لونه، تصحيح فوري لكل سؤال، إمكانية ترك سؤال فارغاً (0 نقطة)، ثم **ورقة نتيجة /20** فيها التقدير، الدقة، الزمن، **التفكيك حسب التقنية**، **قائمة الأخطاء** مع البذور والصيغ، وأفضل نتيجة شخصية.

**2) المراجعة الذكية (Review)**
- **طابور مراجعة مرتّب بالأولوية** من `sub_pattern_mastery` و`next_review_at`: متأخر جداً وضعيف، متأخر، خطأ حديث، تقنية ضعيفة.
- **موعد المراجعة القادم**، التقنيات الخمس الأضعف، وزر «Drill these weaknesses now».
- **تشريح الأخطاء (Mistake Autopsy)**: أكثر الأنماط تكراراً في الخطأ، الأدوات التي تخلط بينها، وأخطاء الترتيب.

**3) ورقة القوانين (Formulas)**
- **33 قانوناً بصيغة KaTeX** (نهايات مرجعية، مقارنات النمو، أدوات جبرية، فخاخ الإشارة، متتاليات) مع فلترة بالفصل وملاحظة عملية لكل قانون وتكبير بلمسة.

**4) التحفيز والتحليلات (Insights)**
- **XP ومستويات ورُتَب**: Rookie → Apprentice → Tactician → Strategist → Limit Master → Bac Legend.
- **14 وساماً (Achievements)** من First Steps إلى Two-Chapter Champion، مع شريط تقدّم لكل وسام.
- **وصفة اليوم**: نصيحة قصيرة تُبنى على أضعف تقنية، المراجعات المستحقة، والجاهزية.

### 🧩 الطبقة الهندسية
- وحدات Python جديدة: `engine/exam.py`، `engine/review.py`، `engine/insights.py`، `engine/formulas.py`.
- 6 نقاط وصول جديدة في `engine_bridge.py` (`generate_exam_json`، `summarize_exam_json`، `get_review_plan_json`، `get_autopsy_json`، `get_insights_json`، `get_formula_sheet_json`).
- `ExamModels.kt`، شاشة `ExamScreen.kt`، توسيع `OfflineLimitsEngine` و`FullPythonLimitsEngine` و`LimitsRepository` و`BacLimitsViewModel`.

### 🧪 الاختبارات
- 13 اختبار Python في `app-full/src/test/python/test_engine_v3.py` تُشغَّل تلقائياً في CI.

## ما بقي من v2.x (مُضمّن بالكامل)
- **سلسلة التحويل الذهني**، **التوائم المتعاكسة**، **مصفوفة اللّبس التشخيصية**، **إبراز المفجّر البصري**، **مقياس الجاهزية الحقيقي**، **سباق Blitz 60ث**، **الوحوش الهجينة ثلاثية الطبقات**، و**مختبر CAS التفاعلي (Lab)**.

## البناء
```bash
./gradlew :core:testReleaseUnitTest
./gradlew :app-full:assembleRelease
```
المخرج الموقّع (بنفس `keystore/release.jks` و`com.ayoub.baclimits.full`):
`app-full/build/outputs/apk/release/app-full-release.apk`

## الاختبارات المحلية لمحرّك Python
```bash
pip install "sympy>=1.13"
python3 -m unittest app-full/src/test/python/test_engine_v3.py -v
```
