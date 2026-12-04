// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
package app.tilawa.tv

import androidx.compose.runtime.staticCompositionLocalOf

/** UI text. The language is switched inside the app, independently of the TV's setting. */
class Strings(
    val code: String, val api: String, val appName: String, val home: String, val reciters: String, val otherLanguage: String,
    val loading: String, val networkError: String, val retry: String, val continueListening: String, 
    val searchSurahs: String, val play: String, val pause: String, val sync: String, val noSync: String,
    val page: String, val ayah: String, val of: String, val paused: String, val back: String, val surahs: String,
    val previous: String, val next: String, val audioError: String, val pageError: String,
    val backgrounds: String, val background: String, val black: String, val about: String, val developer: String,
    val developerName: String, val version: String, val sources: String, val sourceAudio: String, val licences: String,
    val sourceWiki: String, val sourceArt: String, val styles: String,
    val kids: String, val listen: String, val read: String, val memorize: String, val repeat: String,
    val recitePause: String, val on: String, val off: String, val yourTurn: String, val pressToHear: String,
    val pressToRepeat: String,
    val settings: String, val language: String, val kidsTitle: String, val kidsSubtitle: String, val chooseSurah: String,
) {
    /** Uses Arabic-Indic digits in Arabic. */
    fun num(value: Any): String =
        if (code != "ar") value.toString() else value.toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")

    val rtl get() = code == "ar"
}

val English = Strings(
    "en", "eng", "Tilawa TV", "Home", "Reciters", "العربية", "Loading…", "Network error", "Try again", "Continue listening",
    "Search surah name or number", "Play", "Pause", "verse sync",
    "no verse sync", "Page", "Ayah", "of", "Paused", "Back", "Surahs", "Previous surah", "Next surah",
    "Audio could not be played", "Page could not be loaded",
    "Backgrounds", "Background", "Pure black", "About", "Developer", "Hassan Khallaf", "Version", "Sources",
    "Recitations, mushaf page graphics, verse timing, and reciter and surah names: MP3Quran (mp3quran.net).",
    "Licences",
    "Some reciter photos and backgrounds come from Wikimedia Commons. See Licences.",
    "The illustrated backgrounds are original artwork made for this app.", "Recitation",
    "Children's Corner", "Listen", "Read", "Memorize", "Repeat", "Pause to recite", "On", "Off",
    "Your turn, recite", "Press OK to listen", "Well done! Press OK to start again",
    "Settings", "Language", "Quran for Kids", "Learn, listen and memorize Juz Amma step by step", "Choose a Surah",
)

val Arabic = Strings(
    "ar", "ar", "تلاوة TV", "الرئيسية", "القراء", "English", "جارٍ التحميل…", "خطأ في الشبكة", "أعد المحاولة", "متابعة الاستماع",
    "ابحث باسم السورة أو رقمها", "تشغيل", "إيقاف مؤقت", "تتبع الآيات",
    "بدون تتبع الآيات", "صفحة", "آية", "من", "متوقف مؤقتًا", "رجوع", "السور", "السورة السابقة", "السورة التالية",
    "تعذر تشغيل الصوت", "تعذر تحميل الصفحة",
    "الخلفيات", "الخلفية", "أسود خالص", "حول التطبيق", "المطوّر", "حسن خلّاف", "الإصدار", "المصادر",
    "التلاوات وصور صفحات المصحف وتوقيت الآيات وأسماء القراء والسور: موقع MP3Quran (mp3quran.net).",
    "التراخيص",
    "بعض صور القراء والخلفيات من ويكيميديا كومنز. راجع التراخيص.",
    "الخلفيات المرسومة أعمال أصلية صُممت لهذا التطبيق.", "التلاوة",
    "ركن الأطفال", "استماع", "قراءة", "حفظ", "التكرار", "وقفة للترديد", "تعمل", "متوقفة",
    "دورك، ردّد الآية", "اضغط OK للاستماع", "أحسنت! اضغط OK للبدء من جديد",
    "الإعدادات", "اللغة", "القرآن للأطفال", "تعلّم واستمع واحفظ جزء عمّ خطوة بخطوة", "اختر سورة",
)

val LocalStrings = staticCompositionLocalOf { English }

private val marks = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

/** Lets Arabic names be found without diacritics or exact hamza forms. */
fun searchKey(text: String) = text.trim().lowercase().replace(marks, "")
    .map { if (it in '٠'..'٩') '0' + (it - '٠') else it }.joinToString("")
    .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')
