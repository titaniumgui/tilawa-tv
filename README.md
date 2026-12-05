# Tilawa TV

[العربية](#arabic)

A Quran listening and reading app for Android TV, made to be used with a TV remote. Developed by Hassan Khallaf.

Licensed under the **GNU General Public License v3.0 or later**. Some content has its own terms: see [CREDITS.md](CREDITS.md).

## Install on your TV

In the **Downloader** app by AFTVnews, enter the code **`9130517`**. It opens the [latest release](https://github.com/titaniumgui/tilawa-tv/releases/latest); choose the `.apk` file there. Your TV may ask you to allow Downloader to install apps.

## Screenshots

| | |
|:---:|:---:|
| ![Home](docs/screenshots/en/home.jpg)<br>Home | ![Reciters](docs/screenshots/en/reciters.jpg)<br>Reciters |
| ![Reciter and surahs](docs/screenshots/en/reciter.jpg)<br>Reciter and surahs | ![Reading screen](docs/screenshots/en/reading.jpg)<br>Reading screen |
| ![Children's Corner](docs/screenshots/en/children.jpg)<br>Children's Corner | ![Settings](docs/screenshots/en/settings.jpg)<br>Settings |

## Features

- **Recitations** from [MP3Quran](https://mp3quran.net), with a portrait card for each reciter. Surah search by name or number.
- **Two-line reading screen** showing the mushaf pages. Where MP3Quran provides verse timing, the current verse is highlighted. The line within a long verse is estimated from its width.
- **Opening of each surah**: the basmala line is shown as printed in the mushaf. الاستعاذة is shown only for the recordings where it was detected.
- **Children's Corner** (Juz Amma), with three modes:
  - *Listen*: plays the surah.
  - *Read*: one verse at a time; press OK to hear it.
  - *Memorize*: repeats each verse 1, 3, 5 or 10 times, with an optional pause to recite.
- **Settings**: backgrounds (including pure black), language, about and licences.
- **English and Arabic** interface, with right-to-left layout and Arabic-Indic digits in Arabic.
- Playback stops advancing and pauses when you leave the app.

## Remote control (reading screen)

| Button | Action |
|---|---|
| OK / Play-Pause | Play or pause |
| Right / Fast forward | Next verse |
| Left / Rewind | Previous verse |
| Up / Menu | Open the top bar |
| Previous / Next (media keys) | Previous or next surah |
| Back | Close the bar, or leave the screen |

## Requirements

- Android 7.0 (API 24) or later. Tested on one TV running Android 14 at 1920x1080.
- An internet connection. Audio, pages and timing are downloaded from MP3Quran; pages and timing are cached.

## Build

You need JDK 17 or later and the Android SDK (API 36). Set `sdk.dir` in `local.properties`, or set `ANDROID_HOME`.

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

If `keystore.properties` exists, the release build is signed with your key; otherwise with the **debug key**. `tools/make_release_key.ps1` creates both the key and that file.

## Project layout

| Path | Contents |
|---|---|
| `app/src/main/java/app/tilawa/tv/MainActivity.kt` | Navigation, home, reciters, settings |
| `.../Reader.kt` | Reading screen and playback |
| `.../Corner.kt` | Children's Corner |
| `.../Data.kt` | MP3Quran API client, cache, page rendering |
| `.../Strings.kt` | English and Arabic text |
| `app/src/main/assets/` | Portraits, backgrounds, credits, الاستعاذة data and image |
| `backgrounds.py` | Draws backgrounds 1–4 |
| `photos.py` | Resizes source portraits (the source folders are not in this repository) |
| `tools/` | Scripts that produced the الاستعاذة data and image |

If the file `app/src/main/assets/curated` exists, only reciters with a portrait in `assets/photos` are listed. Delete it to list every MP3Quran reciter. Portraits are named `<moshafId>.webp` or `r<reciterId>.webp`.

## Licence

Copyright (C) 2026 Hassan Khallaf

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. It is distributed WITHOUT ANY WARRANTY. See [LICENSE](LICENSE).

---

<a id="arabic"></a>

<div dir="rtl">

# تلاوة TV

تطبيق للاستماع إلى القرآن الكريم وقراءته على Android TV، صُمِّم للاستخدام بجهاز التحكم عن بُعد. المطوّر: Hassan Khallaf.

مرخَّص بموجب **رخصة جنو العمومية GPL الإصدار 3.0 أو ما بعده**. لبعض المحتويات شروطها الخاصة: انظر [CREDITS.md](CREDITS.md#arabic).

## التثبيت على التلفاز

في تطبيق **Downloader** من AFTVnews أدخل الرمز **`9130517`**. يفتح الرمز [أحدث إصدار](https://github.com/titaniumgui/tilawa-tv/releases/latest)، فاختر منه ملف `.apk`. قد يطلب منك التلفاز السماح لتطبيق Downloader بتثبيت التطبيقات.

## لقطات من التطبيق

| | |
|:---:|:---:|
| ![الرئيسية](docs/screenshots/ar/home.jpg)<br>الرئيسية | ![القراء](docs/screenshots/ar/reciters.jpg)<br>القراء |
| ![القارئ والسور](docs/screenshots/ar/reciter.jpg)<br>القارئ والسور | ![شاشة القراءة](docs/screenshots/ar/reading.jpg)<br>شاشة القراءة |
| ![ركن الأطفال](docs/screenshots/ar/children.jpg)<br>ركن الأطفال | ![الإعدادات](docs/screenshots/ar/settings.jpg)<br>الإعدادات |

## المزايا

- **تلاوات** من [MP3Quran](https://mp3quran.net) مع بطاقة بصورة لكل قارئ، وبحث عن السورة بالاسم أو الرقم.
- **شاشة قراءة من سطرين** تعرض صفحات المصحف. عند توفر توقيت الآيات من MP3Quran تُظلَّل الآية الحالية، ويُقدَّر السطر داخل الآية الطويلة من عرض النص.
- **افتتاح السورة**: يظهر سطر البسملة كما هو مطبوع في المصحف، ولا تظهر الاستعاذة إلا في التسجيلات التي رُصدت فيها.
- **ركن الأطفال** (جزء عمّ) بثلاثة أوضاع:
  - *استماع*: تشغيل السورة.
  - *قراءة*: آية بآية، واضغط OK لسماعها.
  - *حفظ*: تكرار كل آية ١ أو ٣ أو ٥ أو ١٠ مرات، مع خيار التوقف للترديد.
- **الإعدادات**: الخلفيات (ومنها الأسود الخالص)، واللغة، وحول التطبيق، والتراخيص.
- **واجهة عربية وإنجليزية**، مع تخطيط من اليمين إلى اليسار وأرقام عربية مشرقية في العربية.
- يتوقف التشغيل مؤقتًا عند الخروج من التطبيق.

## أزرار التحكم (شاشة القراءة)

| الزر | الوظيفة |
|---|---|
| OK / تشغيل-إيقاف | تشغيل أو إيقاف مؤقت |
| يمين / تقديم | الآية التالية |
| يسار / ترجيع | الآية السابقة |
| أعلى / القائمة | فتح الشريط العلوي |
| السابق / التالي (أزرار الوسائط) | السورة السابقة أو التالية |
| رجوع | إغلاق الشريط أو الخروج من الشاشة |

## المتطلبات

- Android 7.0 ‏(API 24) أو أحدث. جُرِّب على تلفاز واحد بنظام Android 14 بدقة 1920x1080.
- اتصال بالإنترنت. تُنزَّل التلاوات والصفحات والتوقيت من MP3Quran، وتُحفظ الصفحات والتوقيت مؤقتًا.

## البناء

تحتاج إلى JDK 17 أو أحدث وإلى Android SDK ‏(API 36). حدِّد `sdk.dir` في `local.properties` أو اضبط المتغير `ANDROID_HOME`.

<div dir="ltr">

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

</div>

إذا وُجد الملف `keystore.properties` تُوقَّع نسخة الإصدار بمفتاحك، وإلا فبـ**مفتاح التطوير**. وينشئ `tools/make_release_key.ps1` المفتاح وهذا الملف.

## بنية المشروع

| المسار | المحتوى |
|---|---|
| `app/src/main/java/app/tilawa/tv/MainActivity.kt` | التنقل والرئيسية والقراء والإعدادات |
| `.../Reader.kt` | شاشة القراءة والتشغيل |
| `.../Corner.kt` | ركن الأطفال |
| `.../Data.kt` | الاتصال بـ MP3Quran والتخزين المؤقت ورسم الصفحات |
| `.../Strings.kt` | النصوص العربية والإنجليزية |
| `app/src/main/assets/` | الصور والخلفيات والحقوق وبيانات الاستعاذة وصورتها |
| `backgrounds.py` | يرسم الخلفيات من ١ إلى ٤ |
| `photos.py` | يصغّر صور القراء الأصلية (مجلدات الأصل غير موجودة في هذا المستودع) |
| `tools/` | السكربتات التي أنتجت بيانات الاستعاذة وصورتها |

إذا وُجد الملف `app/src/main/assets/curated` فلا يُعرض إلا القراء الذين لهم صورة في `assets/photos`. احذفه لعرض جميع قراء MP3Quran. تُسمّى الصور `<moshafId>.webp` أو `r<reciterId>.webp`.

## الرخصة

Copyright (C) 2026 Hassan Khallaf

هذا البرنامج حر: يمكنك إعادة توزيعه و/أو تعديله وفق شروط رخصة جنو العمومية كما نشرتها مؤسسة البرمجيات الحرة، الإصدار الثالث من الرخصة أو (باختيارك) أي إصدار لاحق. ويُوزَّع دون أي ضمان. النص القانوني المعتمد هو النص الإنجليزي في [LICENSE](LICENSE).

</div>
