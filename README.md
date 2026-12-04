# Tilawa TV

[العربية](README.ar.md)

A Quran listening and reading app for Android TV, made to be used with a TV remote. Developed by Hassan Khallaf.

Licensed under the **GNU General Public License v3.0 or later**. Some content has its own terms: see [CREDITS.md](CREDITS.md).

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

There are no translations, Tafsir or Adhkar.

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

The release build is signed with the **debug key**. Use your own key before distributing an APK.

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

## How الاستعاذة was detected

`tools/scan_istiadha.py` transcribed the opening of 5,179 recordings (49 recitations) with the speech recognition model *faster-whisper small*. It was detected in 463 recordings, one of them added by hand. The result is `assets/istiadha.json`.

**These results are automatic and have not all been checked by ear.** Some may be wrong or missing. If you find a mistake, please open an issue with the reciter, recitation and surah.

Recitations without verse timing use another reading's page positions, so how long the opening stays on screen is only an estimate.

## Licence

Copyright (C) 2026 Hassan Khallaf

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. It is distributed WITHOUT ANY WARRANTY. See [LICENSE](LICENSE).
