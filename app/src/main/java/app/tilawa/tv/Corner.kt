// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
package app.tilawa.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Clear, unhurried Hafs recitations that have verse timing: Al-Hussary, Al-Minshawi, Alafasy. */
private val CHILD_READINGS = listOf(118, 112, 123)

private val cardColors = listOf(Color(0xE6103C3E), Color(0xE60E3430), Color(0xE617294A))

private val AYAH_COUNTS = intArrayOf(40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5,
    8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6)

/** One surah panel: Arabic title, name and verse count, with an open book. Golden when focused. */
@Composable
private fun SurahCard(id: Int, name: String, arabic: String, first: Boolean, onClick: () -> Unit) {
    val t = LocalStrings.current
    var focused by remember { mutableStateOf(false) }
    val zoom by animateFloatAsState(if (focused) 1.06f else 1f, label = "surah")
    val shape = RoundedCornerShape(16.dp)
    val count = AYAH_COUNTS[id - JUZ_AMMA.first]
    val unit = if (!t.rtl) "Ayahs" else if (count <= 10) "آيات" else "آية"
    Box(
        Modifier.width(230.dp).height(126.dp).scale(zoom).onFocusChanged { focused = it.isFocused }.clip(shape)
            .background(if (focused) Brush.linearGradient(listOf(Color(0xFF7A5423), Color(0xFF3D2A14)))
                else SolidColor(cardColors[id % cardColors.size]))
            .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFD9A24A) else Color(0x2EFFFFFF), shape)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
    ) {
        Column(Modifier.align(Alignment.CenterStart).width(140.dp)) {
            Text(if (t.rtl) "سورة" else "سورة $arabic", color = Color(0xB3FFFFFF), fontSize = 13.sp, maxLines = 1)
            Text(name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text("${t.num(count)} $unit", color = Color(0xB3FFFFFF), fontSize = 12.sp)
        }
        OpenBook(Modifier.align(Alignment.CenterEnd).size(46.dp, 36.dp))
    }
}

@Composable
private fun OpenBook(modifier: Modifier) = Canvas(modifier) {
    val w = size.width; val h = size.height
    val ink = Color(0xFFE9E4D6)
    val line = Stroke(w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (side in listOf(-1f, 1f)) {
        val edge = w / 2 + side * w * 0.46f
        drawPath(Path().apply {
            moveTo(w / 2, h * 0.2f)
            quadraticTo(w / 2 + side * w * 0.22f, 0f, edge, h * 0.1f)
            lineTo(edge, h * 0.82f)
            quadraticTo(w / 2 + side * w * 0.22f, h * 0.72f, w / 2, h * 0.94f)
            close()
        }, ink, style = line)
        for (row in 0..2) {
            val y = h * (0.31f + row * 0.16f)
            drawLine(ink, Offset(w / 2 + side * w * 0.12f, y + h * 0.02f), Offset(w / 2 + side * w * 0.34f, y - h * 0.02f),
                w * 0.045f, StrokeCap.Round)
        }
    }
}

/** Juz Amma only: large surah cards to listen, read or memorize. */
@Composable
fun ChildrensCorner(
    data: Catalog, repeat: Int, recitePause: Boolean, change: (Int, Boolean) -> Unit,
    open: (Reciter, Style, Int, KidsMode) -> Unit,
) {
    val t = LocalStrings.current
    val prefs = LocalContext.current.getSharedPreferences("kids", 0)
    val readings = remember(data) {
        CHILD_READINGS.mapNotNull { id ->
            data.reciters.firstNotNullOfOrNull { r -> r.styles.firstOrNull { it.id == id && it.timed }?.let { r to it } }
        }
    }
    var chosen by rememberSaveable { mutableIntStateOf(prefs.getInt("style", CHILD_READINGS.first())) }
    var mode by rememberSaveable { mutableStateOf(KidsMode.Listen) }
    val (reciter, style) = readings.firstOrNull { it.second.id == chosen } ?: readings.firstOrNull() ?: return

    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp)) {
        Spacer(Modifier.weight(1f))
        Text(t.kidsTitle, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(t.kidsSubtitle, color = Color(0xCCFFFFFF), fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        Row {
            listOf(KidsMode.Listen to t.listen, KidsMode.Read to t.read, KidsMode.Memorize to t.memorize).forEach { (m, label) ->
                Pill(label, selected = mode == m) { mode = m }
            }
            Spacer(Modifier.width(32.dp))
            readings.forEach { (r, s) ->
                Pill(r.name, selected = s.id == style.id) { chosen = s.id; prefs.edit().putInt("style", s.id).apply() }
            }
        }
        if (mode == KidsMode.Memorize) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t.repeat, color = Color.White, fontSize = 14.sp)
            REPEATS.forEach { n -> Pill("×${t.num(n)}", selected = repeat == n) { change(n, recitePause) } }
            Spacer(Modifier.width(32.dp))
            Pill("${t.recitePause}: ${if (recitePause) t.on else t.off}", selected = recitePause) { change(repeat, !recitePause) }
        }
        Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(3.dp, 18.dp).background(Color(0xFF6FA8DC)))
            Spacer(Modifier.width(10.dp))
            Text(t.chooseSurah, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(data.surahs.filter { it.id in JUZ_AMMA && it.id in style.surahs }, key = { it.id }) { surah ->
                SurahCard(surah.id, surah.name, data.arabic[surah.id - 1], false) { open(reciter, style, surah.id, mode) }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
