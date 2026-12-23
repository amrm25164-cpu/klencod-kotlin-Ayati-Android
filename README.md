# آياتي (Ayati) — مشروع Android أصلي

تطبيق Android أصلي بلغة **Kotlin + Jetpack Compose** يحوّل تلاوات القرآن الكريم إلى فيديو رأسي جاهز للنشر (TikTok / YouTube Shorts / Reels) بواجهة عربية RTL داكنة باللونين الأخضر والذهبي.

> صدقة جارية على روح منه وإسراء
> التطبيق ده صدقة جارية على روح أختيّ منه وإسراء. اللهم اغفر لهم وارحمهم واجعل قبورهم روضة من رياض الجنة.

## ما يتضمنه المشروع
- **محرك فيديو حقيقي**: `dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.9` (نسخة LGPL v3 متوافقة مع SDK 35 و16KB pages).
  - تستخدم الترميز العتادي `h264_mediacodec` ثم تسقط تلقائياً إلى `libopenh264` أو `mpeg4` عند الحاجة.
  - تنتج ملف MP4 بـ `-movflags +faststart` (`moov` قبل `mdat`).
  - للتبديل إلى `libx264` البرمجي، غيّر الاعتماد في `app/build.gradle.kts` إلى `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9` (رخصة GPL-3.0).
- **معاينة متزامنة**: `androidx.media3:media3-exoplayer:1.11.2`.
- **رسم عربي أصلي (HarfBuzz/Skia)**: يستخدم `StaticLayout` و`Typeface` مباشرةً على Android لتجنب مشاكل WebView و`.mjs` و`document.fonts.ready`.
- **إعدادات دائمة**: مفتاح تخزين واحد `ayati_settings_v1` مع ترحيل تلقائي من أي مفاتيح قديمة.
- **جميع السور (114)** مع نطاق آيات (من X إلى Y)، قراء `EveryAyah.com` (ملف MP3 لكل آية = مدة حقيقية بدون تخمين)، تفسير الميسر والجلالين، 11 خطاً عربياً مفتوح الترخيص، علامة المصحف المثمنة، قوالب محفوظة، مكتبة الفيديوهات، وشاشة إهداء ثابتة.

## خطوات التشغيل والبناء

1. **تنزيل ملفات جزء عم (أوفلاين) والخطوط الـ 11**:
   ```bash
   python3 scripts/fetch_assets.py
   # أو مع تحميل ملفات الصوت لجزء عم بصوت العفاسي:
   python3 scripts/fetch_assets.py --with-audio
   ```
   السكربت يجلب نص **KFGQPC Uthmani Hafs** وتفسيري **الميسر** و**الجلالين** من `api.alquran.cloud` والخطوط الـ 11 (SIL OFL 1.1) ويضعها داخل `app/src/main/assets/`.

2. **فتح المشروع في Android Studio وبناء APK**:
   - افتح مجلد `Ayati` في Android Studio (JDK 17 / Android SDK 35).
   - نفّذ Gradle Sync ثم `Build > Build APK(s)` (أو `./gradlew assembleDebug` بعد توفر Gradle wrapper).

3. **فحص الفيديو المصدّر**:
   ```bash
   python3 scripts/verify_export.py path/to/output.mp4
   ```
   يتحقق السكربت من:
   - ترميز الفيديو والصوت والأبعاد وfps.
   - وجود `moov` قبل `mdat`.
   - فرق المدة بين الصوت والفيديو.
   - عدد الإطارات الفارغة (يجب أن يكون `0`).

## ملاحظة صدق مهمة
- تم إنشاء الكود الكامل وهيكل المشروع في بيئة لا تحتوي على Android SDK أو اتصال إنترنت داخل الطرفية، لذلك **لم يُبنَ ملف APK فعلياً ولم تُختبر ملفات الصوت/النصوص أو التصدير على جهاز Android حقيقي بعد**.
- لا يحتوي المشروع على أي آيات مكتوبة يدوياً أو بيانات وهمية؛ النص والتفسير والصوت تُحمّل حصرياً من المصادر الموثقة عبر `scripts/fetch_assets.py` أو الشبكة أثناء التشغيل.
