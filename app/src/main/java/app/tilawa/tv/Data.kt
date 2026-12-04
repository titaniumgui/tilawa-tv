// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
package app.tilawa.tv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import com.caverock.androidsvg.SVG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Style(val id: Int, val narration: String, val server: String, val surahs: Set<Int>, val timed: Boolean)
data class Reciter(val id: Int, val name: String, val styles: List<Style>)
data class Surah(val id: Int, val name: String, val startPage: Int)
data class Pt(val x: Float, val y: Float)
data class Ayah(val number: Int, val start: Long, val end: Long, val page: Int, val polygon: List<Pt>)
data class Catalog(val reciters: List<Reciter>, val surahs: List<Surah>, val photos: Map<Int, String>, val arabic: List<String>)

/** MP3Quran (mp3quran.net) client with a simple disk cache. */
class Repo(private val context: Context) {
    private val api = "https://mp3quran.net/api/v3"

    private fun cached(key: String, url: String): File {
        val file = File(context.cacheDir, key)
        if (file.length() > 0) return file
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        try {
            check(connection.responseCode == 200) { "Server returned ${connection.responseCode}" }
            val part = File(context.cacheDir, "$key.part")
            connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
            check(part.renameTo(file)) { "Could not save $key" }
        } finally {
            connection.disconnect()
        }
        return file
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    suspend fun catalog(language: String): Catalog = withContext(Dispatchers.IO) {
        val timed = JSONArray(cached("reads.json", "$api/ayat_timing/reads").readText()).objects().map { it.getInt("id") }.toSet()
        val files = context.assets.list("photos").orEmpty().associateBy { it.substringBefore('.') }
        val photos = mutableMapOf<Int, String>()
        // With an assets file named "curated", only reciters that have a photo are listed.
        val curated = "curated" in context.assets.list("").orEmpty()
        val reciters = JSONObject(cached("reciters-$language.json", "$api/reciters?language=$language").readText())
            .getJSONArray("reciters").objects().map { r ->
                val styles = r.getJSONArray("moshaf").objects().map { m ->
                    val id = m.getInt("id")
                    Style(id, m.getString("name").removePrefix("Rewayat ").removePrefix("رواية ").trim(), m.getString("server"),
                        m.getString("surah_list").split(',').mapNotNull { it.trim().toIntOrNull() }.toSet(), id in timed)
                }
                val reciter = Reciter(r.getInt("id"), r.getString("name").trim(),
                    styles.sortedWith(compareByDescending<Style> { it.timed }.thenByDescending { it.surahs.size }))
                (styles.firstNotNullOfOrNull { files["${it.id}"] } ?: files["r${reciter.id}"])?.let { photos[reciter.id] = "photos/$it" }
                reciter
            }.filter { it.styles.isNotEmpty() && (!curated || it.id in photos) }.sortedBy { it.name }
        val surahs = JSONObject(cached("suwar-$language.json", "$api/suwar?language=$language").readText())
            .getJSONArray("suwar").objects().map { Surah(it.getInt("id"), it.getString("name").trim(), it.getInt("start_page")) }
        val arabic = JSONObject(cached("suwar-ar.json", "$api/suwar?language=ar").readText())
            .getJSONArray("suwar").objects().map { it.getString("name").trim() }
        Catalog(reciters, surahs, photos, arabic)
    }

    /** Verse times and page positions. Reciters without timing borrow positions from read 5, without sync. */
    suspend fun timing(style: Style, surah: Int): List<Ayah> = withContext(Dispatchers.IO) {
        val read = if (style.timed) style.id else 5
        val text = cached("timing-$read-$surah.json", "$api/ayat_timing?surah=$surah&read=$read").readText()
        JSONArray(text).objects().mapNotNull { a ->
            val page = a.optString("page").substringAfterLast('/').substringBefore(".svg").toIntOrNull() ?: return@mapNotNull null
            val points = a.optString("polygon").trim().split(' ').mapNotNull { p ->
                val xy = p.split(',')
                if (xy.size == 2) Pt(xy[0].toFloat(), xy[1].toFloat()) else null
            }
            Ayah(a.getInt("ayah"), a.getLong("start_time"), a.getLong("end_time"), page, points)
        }.filter { it.number > 0 && it.polygon.size > 2 }
    }

    /** Renders a mushaf page; returns the bitmap and the page width in SVG units. */
    suspend fun page(number: Int): PageImage = withContext(Dispatchers.Default) {
        val name = "%03d.svg".format(java.util.Locale.US, number)
        val file = withContext(Dispatchers.IO) { cached("page-$name", "https://www.mp3quran.net/api/quran_pages_svg/$name") }
        val svg = file.inputStream().use { SVG.getFromInputStream(it) }
        val box = svg.documentViewBox
        val scale = 1700f / box.width()
        val bitmap = Bitmap.createBitmap(1700, (box.height() * scale).toInt(), Bitmap.Config.ARGB_8888)
        svg.setDocumentWidth(bitmap.width.toFloat())
        svg.setDocumentHeight(bitmap.height.toFloat())
        svg.renderToCanvas(Canvas(bitmap))
        PageImage(number, bitmap, box.width(), box.height(), scale)
    }
}

class PageImage(val number: Int, val bitmap: Bitmap, val width: Float, val height: Float, val scale: Float) {
    // Pages 1 and 2 use a smaller decorated layout; the rest have 15 lines of 36 units.
    private val small = width < 300
    val lineTop = if (number == 1) 20f else if (small) 44f else 10f
    val lineHeight = if (number == 1) 28f else if (small) 29f else 36f
    val lines = if (small) ((height - lineTop) / lineHeight).toInt() else 15
}

/** The part of one printed line that belongs to a verse. */
data class Segment(val line: Int, val left: Float, val right: Float)

fun segments(page: PageImage, polygon: List<Pt>): List<Segment> = (0 until page.lines).mapNotNull { line ->
    val y = page.lineTop + page.lineHeight * (line + 0.5f)
    var left = Float.MAX_VALUE
    var right = -1f
    var x = 0.5f
    while (x < page.width) {
        if (inside(polygon, x, y)) { left = minOf(left, x); right = maxOf(right, x) }
        x += 1f
    }
    if (right - left > 3f) Segment(line, left, right) else null
}

private fun inside(p: List<Pt>, x: Float, y: Float): Boolean {
    var result = false
    var j = p.size - 1
    for (i in p.indices) {
        if ((p[i].y > y) != (p[j].y > y) && x < (p[j].x - p[i].x) * (y - p[i].y) / (p[j].y - p[i].y) + p[i].x) result = !result
        j = i
    }
    return result
}
