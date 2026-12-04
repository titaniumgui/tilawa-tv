// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
package app.tilawa.tv

import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.grid.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import org.json.JSONObject

/** How the Children's Corner plays a surah. Read and Memorize move one verse at a time. */
enum class KidsMode { Listen, Read, Memorize }

class Kids(val mode: KidsMode, val repeat: Int, val recitePause: Boolean, val change: (repeat: Int, recitePause: Boolean) -> Unit)

val JUZ_AMMA = 78..114
val REPEATS = listOf(1, 3, 5, 10)

/**
 * Two-line reading screen. OK: play/pause. Left/right: previous/next verse.
 * Up or Menu: top bar. Back closes the bar. Playback pauses when the app leaves the screen.
 */
@Composable
fun Reader(
    repo: Repo, data: Catalog, reciter: Reciter, style: Style, start: Int,
    background: Int, setBackground: (Int) -> Unit, kids: Kids?, onBack: () -> Unit, onSurah: (Int) -> Unit,
) {
    val t = LocalStrings.current
    var menu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var presses by remember { mutableIntStateOf(0) }
    val surahsButton = remember { FocusRequester() }
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    var surah by remember { mutableIntStateOf(start) }
    var ayahs by remember { mutableStateOf(emptyList<Ayah>()) }
    var index by remember { mutableIntStateOf(0) }
    var position by remember { mutableLongStateOf(0L) }
    var page by remember { mutableStateOf<PageImage?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var paused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    // Surahs where this recitation says the isti'adha (found by transcribing each recording's opening).
    val recited = remember(style.id) {
        val list = JSONObject(context.assets.open("istiadha.json").bufferedReader().use { it.readText() }).optJSONArray("${style.id}")
        (0 until (list?.length() ?: 0)).map { list!!.getInt(it) }.toSet()
    }
    val istiadha = remember { context.assets.open("istiadha.png").use { BitmapFactory.decodeStream(it) }.asImageBitmap() }
    val order = remember { if (kids == null) style.surahs.sorted() else style.surahs.filter { it in JUZ_AMMA }.sorted() }
    val drill = kids != null && kids.mode != KidsMode.Listen
    var active by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(1) }
    var reciting by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    // The basmala comes before verse 1: it has no verse number, it is the audio ahead of the first verse.
    var intro by remember { mutableStateOf(false) }

    fun step(by: Int) {
        order.getOrNull(order.indexOf(surah) + by)?.let { surah = it }
    }

    DisposableEffect(Unit) {
        val window = (context as ComponentActivity).window
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED && !drill) step(1)
            }
            override fun onPlayerError(e: PlaybackException) {
                error = "${t.audioError} (${e.errorCodeName})"
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                paused = !playWhenReady
            }
        }
        player.addListener(listener)
        val lifecycle = (context as ComponentActivity).lifecycle
        val leaving = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) { active = false; player.pause() } }
        lifecycle.addObserver(leaving)
        onDispose {
            lifecycle.removeObserver(leaving)
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            player.release()
        }
    }
    LaunchedEffect(surah) {
        onSurah(surah)
        // The page image stays: the next surah may start on it, and it is only replaced when a verse needs another.
        ayahs = emptyList(); index = 0; position = 0; error = null
        active = false; finished = false; intro = false
        player.setMediaItem(MediaItem.fromUri(style.server + "%03d.mp3".format(java.util.Locale.US, surah)))
        player.prepare()
        if (!drill) player.play()
        runCatching { repo.timing(style, surah) }.onSuccess { intro = drill; ayahs = it; active = kids?.mode == KidsMode.Memorize }.onFailure { error = t.pageError }
    }
    LaunchedEffect(Unit) {
        while (true) {
            position = player.currentPosition
            if (!drill && style.timed && player.isPlaying) {
                val now = ayahs.indexOfLast { it.start <= position }
                if (now >= 0) index = now
            }
            delay(200)
        }
    }
    // Plays the current verse (several times when memorizing, then moves on).
    LaunchedEffect(ayahs, index, intro, active, kids?.repeat, kids?.recitePause) {
        reciting = false
        if (!drill) return@LaunchedEffect
        val verse = ayahs.getOrNull(index)
        if (!active || verse == null) { player.pause(); return@LaunchedEffect }
        val memorize = kids!!.mode == KidsMode.Memorize
        if (intro) {
            player.seekTo(0)
            player.play()
            while (player.playbackState != Player.STATE_ENDED && player.currentPosition < verse.start) delay(40)
            player.pause()
            delay(500)
            // Reading waits on the basmala; memorizing carries on to the first verse.
            if (memorize) intro = false else active = false
            return@LaunchedEffect
        }
        for (turn in 1..(if (memorize) kids.repeat else 1)) {
            round = turn
            player.seekTo(verse.start)
            player.play()
            while (player.playbackState != Player.STATE_ENDED && player.currentPosition < verse.end) delay(40)
            player.pause()
            if (memorize && kids.recitePause) {
                reciting = true
                delay(verse.end - verse.start + 1500)
                reciting = false
            } else delay(500)
        }
        when {
            !memorize -> active = false
            index < ayahs.lastIndex -> index++
            else -> { active = false; finished = true; index = 0; intro = true }
        }
    }
    val ayah = ayahs.getOrNull(index)
    LaunchedEffect(ayah?.page) {
        val number = ayah?.page ?: return@LaunchedEffect
        if (page?.number != number) {
            runCatching { repo.page(number) }.onSuccess { page = it }.onFailure { error = "${t.pageError} (${t.num(number)})" }
        }
    }

    fun seek(to: Int) {
        if (drill && ayahs.isNotEmpty()) {
            // The basmala is one step before verse 1.
            if (intro && to > index) { intro = false; finished = false; if (kids?.mode == KidsMode.Read) active = false; return }
            if (!intro && to < 0) { intro = true; if (kids?.mode == KidsMode.Read) active = false; return }
        }
        val target = ayahs.getOrNull(to) ?: return
        index = to
        finished = false
        if (drill) { if (kids?.mode == KidsMode.Read) active = false }
        else if (style.timed) player.seekTo(target.start)
    }

    fun toggle() {
        if (drill) { finished = false; active = !active }
        else if (player.playWhenReady) player.pause() else player.play()
    }

    // The screen holds focus while the bar is closed; the bar takes it while open.
    LaunchedEffect(menu) { if (!menu) focus.requestFocus() }
    LaunchedEffect(menu, picker, presses) {
        if (menu && !picker) { delay(8000); menu = false }
    }
    BackHandler(menu) { if (picker) picker = false else menu = false }
    LaunchedEffect(picker) { if (!picker && menu) runCatching { surahsButton.requestFocus() } }

    Box(
        Modifier.fillMaxSize().focusRequester(focus).onPreviewKeyEvent { event ->
            presses++
            // Handled here because Compose otherwise spends the first Back press on moving focus.
            if (!menu || event.key != Key.Back) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) { if (picker) picker = false else menu = false }
            true
        }.onKeyEvent { event ->
            if (menu || event.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (event.key) {
                Key.DirectionCenter, Key.Enter, Key.MediaPlayPause -> toggle()
                Key.DirectionRight, Key.MediaFastForward -> seek(index + 1)
                Key.DirectionLeft, Key.MediaRewind -> seek(index - 1)
                Key.DirectionUp, Key.Menu -> menu = true
                Key.MediaPrevious -> step(-1)
                Key.MediaNext -> step(1)
                else -> return@onKeyEvent false
            }
            true
        }.focusable()
    ) {
        val image = page
        // While the opening is recited the isti'adha (only if this recording has it) and the mushaf's own
        // basmala line, above verse 1, are shown and marked.
        // Al-Fatihah's basmala is its first verse, and At-Tawbah has none.
        val opening = ayah != null && index == 0 && if (drill) intro else position < ayah.start
        if (image != null && ayah != null && image.number == ayah.page) {
            TwoLines(image, ayah, style.timed, position, Modifier.align(Alignment.Center), if (kids == null) 0.86f else 0.94f,
                opening && surah != 1 && surah != 9, istiadha.takeIf { opening && surah in recited })
        } else {
            Text(error ?: t.loading, Modifier.align(Alignment.Center), color = Color.White, fontSize = 20.sp)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(110.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))))
        val info = Modifier.padding(horizontal = 36.dp, vertical = 22.dp)
        Column(info.align(Alignment.BottomStart)) {
            Text(data.surahs[surah - 1].name, color = Color.White, fontSize = 15.sp)
            if (ayah != null) Text("${t.page} ${t.num(ayah.page)}", color = Soft, fontSize = 12.sp)
        }
        Text("${reciter.name}  |  ${style.narration}", info.align(Alignment.BottomCenter), color = Soft, fontSize = 12.sp, maxLines = 1)
        Column(info.align(Alignment.BottomEnd), horizontalAlignment = Alignment.End) {
            val s = position / 1000
            Text(t.num("%02d:%02d:%02d".format(java.util.Locale.US, s / 3600, s / 60 % 60, s % 60)), color = Color.White, fontSize = 14.sp)
            if (ayah != null) Text("${t.ayah} ${t.num(ayah.number)} ${t.of} ${t.num(ayahs.last().number)}", color = Soft, fontSize = 12.sp)
        }
        if (paused && !menu && !drill) Text("❚❚ ${t.paused}", Modifier.align(Alignment.TopCenter).padding(24.dp), color = Gold, fontSize = 18.sp)
        val hint = when {
            !drill || menu || ayahs.isEmpty() -> null
            finished -> t.pressToRepeat
            reciting -> t.yourTurn
            intro && active -> null
            kids?.mode == KidsMode.Read -> if (active) null else t.pressToHear
            active -> "${t.repeat} ${t.num(round)} ${t.of} ${t.num(kids!!.repeat)}"
            else -> "❚❚ ${t.paused}"
        }
        if (hint != null) Text(hint, Modifier.align(Alignment.TopCenter).padding(40.dp), color = Gold, fontSize = 28.sp)
        if (error != null && image != null) Text(error!!, Modifier.align(Alignment.TopStart).padding(24.dp), color = Color.White)
        if (menu) Column(Modifier.align(Alignment.TopCenter)) {
            TopBar {
                Pill(t.back, onClick = onBack)
                Pill(t.surahs, Modifier.focusRequester(surahsButton), selected = picker) { picker = !picker }
                Pill(t.background) { setBackground((background + 1) % BACKGROUNDS) }
                Spacer(Modifier.width(20.dp))
                Pill(t.previous) { step(-1) }
                Pill(if (if (drill) !active else paused) t.play else t.pause, first = true) { toggle() }
                Pill(t.next) { step(1) }
                if (kids?.mode == KidsMode.Memorize) {
                    Spacer(Modifier.width(20.dp))
                    Pill("${t.repeat} ×${t.num(kids.repeat)}") { kids.change(REPEATS[(REPEATS.indexOf(kids.repeat) + 1) % REPEATS.size], kids.recitePause) }
                    Pill("${t.recitePause}: ${if (kids.recitePause) t.on else t.off}") { kids.change(kids.repeat, !kids.recitePause) }
                }
            }
            if (picker) LazyVerticalGrid(
                GridCells.Fixed(5),
                Modifier.padding(horizontal = 28.dp).heightIn(max = 340.dp).clip(RoundedCornerShape(18.dp)).background(Night),
                state = rememberLazyGridState(order.indexOf(surah).coerceAtLeast(0)),
                contentPadding = PaddingValues(8.dp),
            ) {
                items(order, key = { it }) { id ->
                    Pill("${t.num(id)}. ${data.surahs[id - 1].name}", Modifier.fillMaxWidth(), first = id == surah, selected = id == surah) {
                        surah = id; picker = false; menu = false
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoLines(page: PageImage, ayah: Ayah, timed: Boolean, position: Long, modifier: Modifier, width: Float, basmala: Boolean, istiadha: ImageBitmap?) {
    val parts = remember(page.number, ayah) { segments(page, ayah.polygon) }
    if (parts.isEmpty()) return
    // MP3Quran times whole verses, so the line within a long verse is estimated from text width.
    val total = parts.sumOf { (it.right - it.left).toDouble() }
    var done = if (timed) total * ((position - ayah.start).toDouble() / (ayah.end - ayah.start).coerceAtLeast(1)).coerceIn(0.0, 1.0) else 0.0
    var current = parts.first()
    for (part in parts) {
        current = part
        done -= part.right - part.left
        if (done <= 0) break
    }
    val above = if (basmala) parts.first().line - 1 else null
    val first = above ?: (current.line / 2 * 2)
    val bitmap = remember(page.number) { page.bitmap.asImageBitmap() }
    BoxWithConstraints(modifier.fillMaxWidth(width)) {
        val height = maxWidth * (page.lineHeight * (if (istiadha != null) 3 else 2) / page.width)
        Canvas(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xF2FBF8EE)).padding(horizontal = 12.dp, vertical = 14.dp).height(height)) {
            val unit = size.width / page.width
            // The isti'adha takes an extra row above the two printed lines.
            val row = if (istiadha != null) page.lineHeight * unit else 0f
            if (istiadha != null) {
                drawRect(Color(0x55D9A93A), Offset(size.width * 0.2f, 0f), Size(size.width * 0.6f, row))
                val w = size.width * 0.51f
                val h = w * istiadha.height / istiadha.width
                drawImage(istiadha, dstOffset = IntOffset(((size.width - w) / 2).toInt(), ((row - h) / 2).toInt()),
                    dstSize = IntSize(w.toInt(), h.toInt()))
            }
            translate(top = row) {
            if (above != null) drawRect(Color(0x55D9A93A), Offset(size.width * 0.2f, 0f), Size(size.width * 0.6f, page.lineHeight * unit))
            else if (timed && istiadha == null) parts.filter { it.line in first..first + 1 }.forEach {
                drawRect(Color(0x55D9A93A), Offset(it.left * unit, (it.line - first) * page.lineHeight * unit),
                    Size((it.right - it.left) * unit, page.lineHeight * unit))
            }
            val top = ((page.lineTop + first * page.lineHeight) * page.scale).toInt()
            val wanted = (page.lineHeight * 2 * page.scale).toInt()
            val available = minOf(wanted, bitmap.height - top)
            if (available > 0) drawImage(bitmap, IntOffset(0, top), IntSize(bitmap.width, available),
                dstSize = IntSize(size.width.toInt(), ((size.height - row) * available / wanted).toInt()))
            }
        }
    }
}
