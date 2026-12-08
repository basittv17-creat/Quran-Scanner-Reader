# انٹرنیٹ رسائی کا تازہ آڈٹ — 8 دسمبر 2026

موجودہ `main` سورس میں انٹرنیٹ پہلے سے فعال ہے؛ اسے دوبارہ فعال کرنے کے لیے نئی permission شامل کرنے کی ضرورت نہیں ملی۔ `app/src/main/AndroidManifest.xml` میں `android.permission.INTERNET` ایک مرتبہ موجود ہے، جبکہ `android:usesCleartextTraffic="false"` غیر محفوظ HTTP ٹریفک بند رکھتا ہے۔

- منتخب سورت/آیت کی اختیاری آن لائن متن تصدیق Al Quran Cloud کے HTTPS endpoint سے ہوتی ہے۔ صرف آیت کا عددی حوالہ جاتا ہے؛ کیمرے کی تصویر اور OCR متن اپ لوڈ نہیں ہوتے۔
- منتخب قاری کی آیت کی آڈیو پہلی مرتبہ HTTPS سے اسٹریم/ڈاؤن لوڈ ہو سکتی ہے اور فون کی نجی اسٹوریج میں محفوظ ہو کر بعد میں آف لائن چل سکتی ہے۔
- کیمرہ، گیلری، OCR، اور مقامی 6,236 آیات کا ذخیرہ ڈیوائس پر ہی کام کرتے ہیں۔ نیٹ ورک ناکام ہو تو مقامی قرآن میچنگ اور پہلے سے محفوظ آڈیو بند نہیں ہوتے۔
- ان درخواستوں کے لیے `ACCESS_NETWORK_STATE` کی الگ اجازت لازمی نہیں؛ نیٹ ورک دستیاب نہ ہو تو موجودہ کلائنٹس failure/fallback سنبھالتے ہیں۔

تفصیلی راستے، حفاظتی حدود، CI رنز اور فون پر باقی عملی ٹیسٹ: [Network Access Audit](docs/NETWORK_ACCESS_AUDIT_2026-12-08.md)۔

یہ آڈٹ سورس کوڈ اور Manifest پر مبنی ہے؛ حقیقی Android فون پر Wi-Fi، موبائل ڈیٹا اور Airplane mode کی حتمی جانچ ابھی باقی ہے۔

---

# مکمل قرآنی لفظ میچنگ اور آن لائن تصدیق — 30 نومبر 2026

[Pull Request #5](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/5) کامیابی سے `main` میں Merge ہو گئی؛ Merge commit: `c2272ff4910cbe5fd9f1e6db156c1869f64c3432`۔

## نئی سہولیات

- آف لائن مقامی 6,236 آیات کے ذخیرے میں ایک عربی لفظ یا مسلسل جزوی عبارت تلاش کی جا سکتی ہے۔ اب ایک لفظ کے لیے بھی زیادہ سے زیادہ آٹھ محدود امیدوار دکھائے جاتے ہیں؛ ایک لفظ کئی آیات میں آ سکتا ہے، اس لیے صرف ایک لفظ پر خودکار تلاوت نہیں ہوتی۔ صارف آیت منتخب کرے یا مزید الفاظ اسکین کرے۔
- منتخب آیت کا اصل تنزیل متن دکھایا جاتا ہے اور اسکین سے ملنے والے الفاظ کو نمایاں کیا جاتا ہے۔
- پوری آیت کی تلاوت موجودہ Mishary Alafasy آڈیو سے چلتی ہے؛ پہلی بار آن لائن اسٹریم کے ساتھ فون کی نجی اسٹوریج میں محفوظ ہوتی ہے، پھر دستیاب محفوظ آڈیو آف لائن چلتی ہے۔
- اسکین شدہ الفاظ کی الگ تلاوت کا بٹن صرف اس وقت دکھتا ہے جب اسی آیت اور ریکارڈنگ کے لیے مقامی، درآمد شدہ اور جانچ شدہ لفظی اوقات دستیاب ہوں۔ ورنہ پوری آیت چلائی جا سکتی ہے؛ OCR سے خودساختہ آڈیو ٹائمنگ نہیں بنائی جاتی۔
- منتخب آیت کے لیے Al Quran Cloud کے عوامی Uthmani endpoint سے اختیاری آن لائن متن کی دوسری جانچ ہوتی ہے۔ صرف عددی آیت حوالہ بھیجا جاتا ہے؛ تصویر اور OCR عبارت فون سے باہر نہیں بھیجی جاتیں۔ آن لائن ناکامی سے آف لائن قرآن یا محفوظ آڈیو متاثر نہیں ہوتی۔
- Quran.com پر اسی منتخب آیت کو کھولنے کا لنک بھی شامل ہے۔

تفصیلی تکنیکی وضاحت: [Unified Ayah Matching and Online Verification](docs/UNIFIED_AYAH_MATCHING_AND_ONLINE_VERIFICATION.md)۔

## CI کی تصدیق

PR #5 کے آخری سورس رن [46486262228](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/46486262228) میں Android compilation، resources، **92 JVM ٹیسٹ** اور lint کامیاب ہوئے؛ lint میں **0 errors / 27 warnings** تھیں۔ سورس ویلیڈیشن رن نے APK/AAB بنانے کی تصدیق نہیں کی؛ پیکج الگ workflow بناتا ہے۔ Merge کے بعد `main` کے نئے سورس اور APK/AAB workflow رنز بھی الگ سے چیک کیے جائیں۔

## تمام برانچز کا آڈٹ

- `build-artifacts/apk-aab-zip-workflow`: main سے 24 commits پیچھے، کوئی منفرد commit نہیں؛ اس کی OCR اور APK/AAB تبدیلیاں PR #4 کے ذریعے main میں آ چکی ہیں۔
- `feature/streaming-offline-ayah-audio`: 5 منفرد پرانے commits دکھاتی ہے، مگر اس کے آڈیو cache، URL اور player کے اہم سورس فائلز main میں پہلے سے موجود ہیں۔ برانچ کے Live/Gallery/Reader کوڈ اور ترجمہ شدہ strings main کے تازہ کوڈ سے پرانے ہیں؛ انہیں دوبارہ merge کرنا regressions لا سکتا ہے۔
- `hardening/audio-pack-input-validation-20261119`: 3 منفرد commits دکھاتی ہے، لیکن audio-pack builder اور اس کے tests کے موجودہ مواد main سے عین یکساں ہیں؛ کوئی نیا حفاظتی کوڈ باقی نہیں۔
- `work/live-camera-crop-v25`: main سے 98 commits پیچھے اور صفر منفرد commits؛ merge کرنے کے لیے کوئی اضافی کام نہیں۔

پرانے برانچز کو حذف نہیں کیا گیا؛ ان کا مفید کوڈ main میں ہے اور پرانا کوڈ دوبارہ merge نہیں کیا گیا۔

## باقی لازمی عملی جانچ

عمومی عربی Tesseract ماڈل ہر فونٹ، نستعلیق، ہر پاکستانی 15 لائن یا مدنی طباعت کی 100 فیصد شناخت کی ضمانت نہیں دیتا۔ اس کے لیے اجازت یافتہ حقیقی مصاحف کی انسانی لیبل شدہ تصاویر، الگ ماڈل تربیت/فائن ٹیوننگ اور CER/WER و آیت شناخت کے benchmark درکار ہیں۔ حقیقی Android فون پر کیمرہ فوکس، مختلف روشنی، آڈیو ڈاؤن لوڈ کے درمیان رکاوٹ، مکمل آف لائن دوبارہ پلے اور تلاوت کے تلفظ/ٹائمنگ کی جانچ بھی باقی ہے۔

Quran Foundation کا authenticated Content API براہ راست Android APK میں client secret رکھنے کے لیے نہیں ہے؛ اس کے لیے الگ محفوظ backend اور منظور شدہ credentials درکار ہیں۔ اس build میں Al Quran Cloud کی public text verification اور Quran.com کا external link شامل ہے، Quran Foundation کا authenticated backend نہیں۔

---

# عربی OCR کی بہتری — 29 نومبر 2026

آپ کے فراہم کردہ Live Scan اسکرین شاٹ میں **خودکار اسکین دوبارہ چلائیں** کا بٹن نظر آ رہا ہے۔ اس کا مطلب ہے کہ اس وقت خودکار اسکین موقوف تھا؛ اس حالت میں کیمرے کے مسلسل فریم OCR تک نہیں پہنچتے۔ دستی **تصویر اسکین کریں** بٹن پھر بھی ایک تصویر اسکین کر سکتا ہے۔ اب موقوف ہونے کی واضح اطلاع دکھائی جائے گی، اور خودکار شناخت کے بعد تلاوت اسکرین سے واپس آنے پر لائیو اسکین خود دوبارہ شروع ہوگا۔ صارف کی اپنی منتخب کردہ Pause برقرار رہے گی۔

OCR کے لیے ایک ہی عمومی عربی ماڈل کے ساتھ مزید کوششیں شامل کی گئی ہیں: اصل تصویر، کنٹراسٹ بہتر کی ہوئی گرے اسکیل تصویر، Otsu بلیک/وائٹ تصویر، صفحے کی دو یا تین اوورلیپ والی پٹیاں، مختلف Page Segmentation Modes، اور کم اعتماد پر 90/180/270 درجے کی اضافی کوشش۔ لائیو کیمرے کے خودکار فریم کی مطلوبہ ریزولوشن 960×720 سے بڑھا کر 1280×960 کی گئی ہے۔ گیلری اور لائیو دونوں میں اصل OCR اور sparse-text نتیجہ ملا کر مکمل آیت کی تلاش کی جاتی ہے۔

**فونٹ کی حد:** AUTO، انڈو پاک اور مدنی پروفائل الگ تربیت یافتہ فونٹ ماڈل نہیں؛ وہ اسی `tessdata_fast/ara.traineddata` عمومی عربی ماڈل کے لیے مختلف ترتیب آزماتے ہیں۔ اس لیے ہر عربی فونٹ کی 100 فیصد شناخت کا دعویٰ نہیں۔ اس کے لیے اجازت یافتہ، انسانی طور پر لیبل شدہ مختلف مصاحف کی تصاویر اور الگ ماڈل تربیت/فائن ٹیوننگ کے بعد حقیقی Accuracy Benchmark ضروری ہے۔

قرآنی متن کی حفاظت برقرار ہے: OCR کو مستند متن نہیں سمجھا جاتا، آیت کو اصل 6,236 آیات کے ذخیرے سے ملایا جاتا ہے، اور غیر واضح نتائج میں صارف کی تصدیق ضروری ہے۔ نئے کام کی تفصیل: [OCR Multi-pass Improvements](docs/OCR_MULTIPASS_IMPROVEMENTS.md)۔ GitHub Actions اور حقیقی فون پر جانچ مکمل ہونے تک اسے حتمی درستگی کی ضمانت نہ سمجھیں۔

---

# تازہ تصدیق شدہ ترقیاتی حیثیت — 22 نومبر 2026

## 22 نومبر 2026 — خودکار اسکین اور آیت کی شناخت

تازہ Source-only `main` Commit [`e7ab8b6`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/e7ab8b661d06f8d469b8722950f99618b895348e)، اور [Actions 45021739029](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/45021739029) **کامیاب**: 72 JVM ٹیسٹ، 22 Python OCR ٹیسٹ، Kotlin/Resources، اصل 6,236 آیات اور Digest Checks پاس، Lint 0 غلطیاں / 14 تنبیہات؛ آخری Source-only Run میں **کوئی APK/AAB نہیں بنی**۔

فون کی تصویر/اسکرین شاٹ منتخب کرتے ہی خودکار آف لائن اسکین، اور Live/Gallery میں پورے صفحے کی متعدد مکمل آیات کا مستند متن/حوالہ دکھانے کی سہولت شامل ہے۔ واحد، طویل، واضح اور یکتا مکمل آیت پر Reader خود کھل سکتا ہے؛ آڈیو صرف اسی آیت کی موجود اور SHA-Verified مقامی ریکارڈنگ پر چلتی ہے۔ غیر واضح/متعدد نتائج میں صارف سے انتخاب لیا جاتا ہے۔ مکمل ہدایات [Master Workflow](docs/AUTOMATIC_QURAN_SCAN_REQUIREMENTS_2026-11-22.md) میں موجود ہیں۔

**ابھی نامکمل:** پاکستانی 15 لائن/سعودی مدنی قرآنی صفحات کی حقیقی OCR Accuracy، مستند اجازت یافتہ آڈیو، تصدیق شدہ Word Timings، اہل علم کی جانچ اور فون/ایمولیٹر QA۔ پرانے GitHub Workflow میں APK بنانے کے Steps موجود تھے؛ ان کو تازہ `main` سے ہٹا دیا گیا، تاہم پہلے سے چلنے والے Runs نے پرانے Workflow کے تحت APK artifacts بنائے۔ ان پرانے نتائج کو نئی Source-only پابندی کی کامیابی نہ سمجھیں۔


## تازہ حفاظتی Milestone — 19 نومبر 2026

[Pull Request #2](https://github.com/basittv17-creat/Quran-Scanner-Reader/pull/2) کو [`f197db1`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/f197db1a16ac518613958d7104004aa749d556b8) پر `main` میں Merge کیا گیا۔ [GitHub Actions 44580417501](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44580417501) کامیاب ہوا: 64 JVM ٹیسٹ، 22 Python OCR ٹیسٹ، Kotlin اور وسائل کی Compilation پاس؛ Lint میں **0 Errors اور 13 Warnings**؛ **کوئی APK/AAB تیار نہیں ہوئی**۔

آڈیو پیک بنانے والے ٹول میں غلط آیت حوالہ، سائز، نام اور Metadata کے Control Characters اب Python `-O` موڈ میں بھی مسترد ہوتے ہیں؛ متعلقہ Regression Tests شامل ہیں۔ اصل قرآنی متن، آڈیو اور لفظی اوقات تبدیل نہیں کیے گئے۔ حقیقی 15 لائن/مدنی تصویری معیار، اجازت یافتہ تلاوت، انسانی تصدیق شدہ Timings، اہلِ علم کا جائزہ اور فون پر مکمل QA ابھی باقی ہیں۔


## ورک 10 کی تصدیق — 19 نومبر 2026

[سورس `b620057`](https://github.com/basittv17-creat/Quran-Scanner-Reader/commit/b620057949f54cfe67533fc542e956bcc9845d33) کے [Actions run 44537951392](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44537951392) میں 64 JVM اور 21 Python OCR ٹیسٹ پاس ہوئے۔ دونوں میں ناکام، خرابی والے یا چھوڑے گئے ٹیسٹ صفر تھے۔ Lint میں صفر errors اور 13 warnings آئیں۔ مقامی Python کے 41 ٹیسٹ بھی پاس ہوئے۔ کوئی APK/AAB تیار نہیں ہوا۔

کیمرہ کراپ اور گیلری بحالی، مقامی آڈیو پیک اور درآمد کی بحالی، دستی تصدیق کے بعد تلاوت، عین ریکارڈنگ اور متن سے منسلک لفظی اوقات، اور انگریزی و اردو وسائل سورس میں موجود ہیں۔ تنزیل عثمانی v1.1 کی 6,236 آیات، حرکات، ناشر کا انتساب اور دونوں اصل SHA-256 قدریں تصدیق شدہ ہیں۔

پاکستانی 15 سطری اور مدنی صفحات کی مجاز تصاویر، انسانی تصدیق شدہ OCR حوالہ جات، مجاز مستند آڈیو، اسی آڈیو کے انسانی جانچے گئے لفظی اوقات، اہلِ علم کا جائزہ اور حقیقی Android فون پر جانچ زیرِ التوا ہیں۔ مکمل Gradle dependency checksum enforcement بھی باقی ہے۔

تازہ جانچ میں کیمرے کی پوری تصویر اسکین کرنے کا اختیار اور ترتیبات، مدد اور تعارف کے انگریزی اور اردو وسائل شامل ہوئے۔ [GitHub Actions 44527849953](https://github.com/basittv17-creat/Quran-Scanner-Reader/actions/runs/44527849953) میں 29 JVM ٹیسٹ کامیاب ہوئے، کوئی ٹیسٹ ناکام یا چھوڑا نہیں گیا۔ Lint میں صفر خامیاں اور 42 تنبیہات ہیں۔ APK یا AAB نہیں بنائی گئی۔ اصل فون پر کیمرے، آڈیو اور رسائی کی جانچ ابھی باقی ہے۔

## حالیہ سورس اور تصدیق

[تازہ ترقیاتی ہینڈ آف](docs/NEXT_STEPS.md) میں لائیو کراپ، گیلری کی بحالی، آڈیو کی سالمیت، اردو اور انگریزی نیویگیشن، OCR جانچ اور باقی شرائط درج ہیں۔ اس کے بعد کی تفصیل سابقہ مراحل کا ریکارڈ ہے۔

- آخری Application Source: `e53b8a2aa4547d58605d38178bd1174800d727c0`۔ Run 44506883081 کامیاب ہے۔
- 20 JVM Tests، صفر failures/errors/skips؛ Lint صفر Errors اور 46 Warnings۔ Python، اصل قرآنی متن، Audio Format، Kotlin اور Resources کی جانچ کامیاب۔ کوئی Test بند یا Warning suppress نہیں کی۔
- بڑی Camera JPEG کو Bitmap بنانے سے پہلے محدود Decode، قابلِ Scroll آیت Review، آڈیو/ٹائمنگ Import کی interruption recovery اور درآمد کے دوران Playback کی حفاظت شامل ہے۔
- تلاوت کے تین محفوظ مقامی موڈ، Replay، Rotation کے بعد آیت/لفظ کا انتخاب بحال؛ Playback خود شروع نہیں ہوتی۔ ہر نئی آیت پر مکمل متن اور حوالہ ملانے کی تازہ تصدیق مطلوب ہے۔ مقامی ڈیٹا Background میں پڑھا جاتا ہے۔
- آٹھ تک الگ آڈیو پیک محفوظ، قاری/پیک کا انتخاب اور غیر فعال پیک حذف کرنے کی سہولت شامل ہے؛ پرانا آڈیو محفوظ رہتا ہے۔ ٹائمنگ کے آڈیو/متن ہیش اور ریکارڈنگ کے دورانیے کی جانچ برقرار ہے۔
- اصل 6,236 آیات، اعراب، ہیش، Attribution اور تمام بنیادی فائلیں محفوظ ہیں۔ نئے اجازت یافتہ آڈیو یا حقیقی OCR نمونے شامل نہیں کیے گئے۔
- Live Camera Crop Mapping، روشنی/Blur کی calibrated رہنمائی، مکمل ترجمہ/Accessibility، باقی Screens کی State Restoration، Dependency byte verification اور Storage/Performance کی مزید جانچ باقی ہے۔ یہ کام صرف بیرونی Assets کی رکاوٹ نہیں ہیں۔
- حقیقی پاکستانی/مدنی صفحات کی جائز reviewed تصاویر، مستند اجازت یافتہ ریکارڈنگ، انسانی جانچے لفظی اوقات، علمی/Display جائزہ اور Android Device QA باقی ہیں۔ APK کی ممانعت کے تحت Package پر منحصر Device QA ملتوی ہے۔

**یہ جزوی ترقیاتی سورس ہے؛ مکمل یا Release-ready ایپ کا دعویٰ نہیں۔ کوئی APK/AAB نہیں بنایا گیا۔**

تفصیلی Checkpoints، CI، Backups اور بحالی کی ہدایات PROGRESS_REPORT.md اور docs/DEVELOPMENT_HANDOFF_2026-11-19.md میں ہیں۔ نیچے سابقہ تاریخ محفوظ ہے۔

---

# قرآن اسکین ریڈر — موجودہ حیثیت

19 نومبر 2026۔ یہ قابلِ ترقی سورس ہے؛ مکمل، حقیقی فون پر آزمودہ ایپ نہیں۔

- GitHub main پر source محفوظ اور CI compilation کی خرابیاں درست ہیں۔
- Tanzil کے اصل سرور سے تمام 6,236 آیات، اصل الفاظ/اعراب، لائسنس نوٹس اور SHA-256 سمیت شامل ہیں۔ الگ علمی اور فون پر نمائش کی جانچ باقی ہے۔
- Kotlin compilation، Android resources، سات JVM unit tests اور Python validations پاس ہیں۔ آخری source run 44466055230 میں lint errors صفر اور warnings 36 ہیں؛ سات unit tests میں کوئی failure یا skipped test نہیں۔
- Native splash، sidebar، settings، CameraX، gallery orientation اور محفوظ آف لائن WebView کا سورس موجود ہے؛ حقیقی فون پر QA باقی ہے۔
- مستند، redistribution کی اجازت والی مکمل آڈیو اور انسانی طور پر جانچے گئے لفظی اوقات شامل نہیں۔ موجودہ importer/player/highlighting سورس ان کا متبادل نہیں۔
- پاکستانی 15 لائن یا مدنی طباعت کی OCR درستگی کی ضمانت نہیں دی گئی۔ مشکوک OCR پر خودکار تلاوت نہیں ہوتی۔
- سورس ZIP، Drive backups اور Gmail links دستیاب ہیں۔ تفصیل، ہر مرحلے کی حیثیت اور commit/run links: `PROGRESS_REPORT.md`۔

**کوئی APK یا AAB نہیں بنایا گیا۔**

## تازہ ترقیاتی چیک پوائنٹ

کیمرہ foreground recovery، Tap focus، Exposure controls، Auto Scan preference اور پرانے OCR نتائج کو روکنے کی اصلاحات شامل ہیں۔ Runs 44481527823 اور 44481771624 کامیاب: آٹھ JVM Tests، صفر failures، Lint صفر Errors اور 39 Warnings؛ کوئی APK/AAB نہیں۔ Native Help/Exit، Settings، Insets اور Gallery navigation کی اگلی اصلاحات الگ CI کی منتظر ہیں۔ حقیقی قرآن صفحات، مستند اجازت یافتہ آڈیو، انسانی طور پر جانچے اوقات، علمی جائزہ اور Device QA ابھی باقی ہیں۔ مکمل ایپ کا دعویٰ نہیں۔

Gallery میں OCR سے پہلے منتخب حصے کو Crop کرنے کا سورس شامل ہے۔ Run 44482560224 کامیاب: نو JVM Tests، صفر failures/errors/skips، Lint صفر Errors/40 Warnings۔ آخری follow-up میں Custom View constructor، کم camera still resolution کی درخواست اور concurrent OCR model extraction کی حفاظت شامل ہے؛ اس کی CI الگ ہوگی۔ اسکرین، اشاروں، Memory اور حقیقی OCR accuracy کی فون پر تصدیق باقی ہے۔

## آخری تصدیق شدہ سورس

Commit `5e5506695b8876e4c76ae13d6eb9c26e22d0015a` کی Run 44482901626 کامیاب ہے: Kotlin، Resources، Python checks، نو JVM Tests، صفر failures/errors/skips؛ Lint صفر Errors اور 39 Warnings۔ کوئی APK/AAB نہیں بنا۔ Constructor Warning درست ہے۔ نئے سورس میں Camera lifecycle/focus/exposure، Gallery Crop، Help/Exit، Settings/privacy اور Insets کی اصلاحات شامل ہیں۔ تمام اصل 59 فائلیں اور Corpus محفوظ ہیں۔ Live Camera Crop، Blur calibration، مکمل Audio Pack management/localization اور فون QA ابھی باقی ہیں؛ مستند آڈیو، لفظی اوقات اور حقیقی صفحات کی benchmark جانچ بھی مطلوب ہے۔

## آف لائن قرآنی متن کی جانچ — 19 نومبر 2026

تمام 114 سورتوں کی 6,236 آیات اصل Tanzil ماخذ سے بائٹ بہ بائٹ ملیں۔ لوڈر درست اور منفرد آیت نمبروں کی مکمل تعداد پہلی بار لوڈ کرتے وقت جانچتا ہے۔ بعد کی جانچیں محفوظ شدہ مکمل فہرست کا شمار استعمال کرتی ہیں۔ آزاد علمی اور Android پر متن کی نمائش کی جانچ باقی ہے۔
