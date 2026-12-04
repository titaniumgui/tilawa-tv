// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Hassan Khallaf
package app.tilawa.tv

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloatAsState
import org.json.JSONArray
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Night = Color(0xFF000000)
val Panel = Color(0xB3161618)
val Gold = Color(0xFFE8C872)
val Soft = Color(0xFFA1A1A6)
/** Plain black plus however many images are bundled, numbered from 1. */
var BACKGROUNDS = 1
    private set

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BACKGROUNDS = 1 + assets.list("backgrounds").orEmpty().size
        val repo = Repo(applicationContext)
        setContent { App(repo) }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data object Reciters : Screen
    data object Corner : Screen
    data class Learning(val reciter: Reciter, val style: Style, val surah: Int, val mode: KidsMode) : Screen
    data object Settings : Screen
    data class Detail(val reciter: Reciter) : Screen
    data class Reading(val reciter: Reciter, val style: Style, val surah: Int) : Screen
}

@Composable
private fun App(repo: Repo) {
    val settings = LocalContext.current.getSharedPreferences("settings", 0)
    var language by remember { mutableStateOf(settings.getString("language", java.util.Locale.getDefault().language) ?: "en") }
    var background by remember { mutableIntStateOf(settings.getInt("background", 1).coerceIn(0, BACKGROUNDS - 1)) }
    val strings = if (language == "ar") Arabic else English
    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides if (strings.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(Modifier.fillMaxSize().background(Night)) {
            Backdrop(background, Modifier.fillMaxSize())
            Content(repo, background, { background = it; settings.edit().putInt("background", it).apply() }) {
                language = if (strings.rtl) "en" else "ar"
                settings.edit().putString("language", language).apply()
            }
        }
    }
}

/** Background 0 is plain black (pixels off on AMOLED); the others are bundled artwork. */
@Composable
fun Backdrop(index: Int, modifier: Modifier, sample: Int = 1) {
    if (index == 0) { Box(modifier.background(Night)); return }
    val assets = LocalContext.current.assets
    val image = remember(index) { assets.open("backgrounds/$index.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })!!.asImageBitmap() } }
    Image(image, null, modifier, contentScale = ContentScale.Crop)
}

@Composable
private fun Content(repo: Repo, background: Int, setBackground: (Int) -> Unit, switchLanguage: () -> Unit) {
    val t = LocalStrings.current
    var catalog by remember { mutableStateOf<Catalog?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val saved = rememberSaveableStateHolder()
    val prefs = LocalContext.current.getSharedPreferences("last", 0)
    LaunchedEffect(attempt, t.code) {
        error = null
        runCatching { repo.catalog(t.api) }.onSuccess { catalog = it }.onFailure { error = t.networkError }
    }
    BackHandler(stack.size > 1) { stack.removeAt(stack.lastIndex) }
    val data = catalog
    if (data == null) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error ?: t.loading, color = Color.White, fontSize = 20.sp)
                if (error != null) Pill(t.retry, first = true) { attempt++ }
            }
        }
        return
    }
    val screen = stack.last()
    val kidsPrefs = LocalContext.current.getSharedPreferences("kids", 0)
    var repeat by remember { mutableIntStateOf(kidsPrefs.getInt("repeat", 3)) }
    var recitePause by remember { mutableStateOf(kidsPrefs.getBoolean("pause", true)) }
    fun drill(times: Int, pause: Boolean) {
        repeat = times; recitePause = pause
        kidsPrefs.edit().putInt("repeat", times).putBoolean("pause", pause).apply()
    }
    fun go(target: Screen) {
        if (stack.last() == target) return
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        if (target != Screen.Home) stack.add(target)
    }

    @Composable
    fun page(content: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) {
        TopBar {
            Pill(t.home, selected = screen == Screen.Home, first = screen == Screen.Home) { go(Screen.Home) }
            Pill(t.reciters, selected = screen == Screen.Reciters, first = screen == Screen.Reciters) { go(Screen.Reciters) }
            Pill(t.kids, selected = screen == Screen.Corner, first = screen == Screen.Corner) { go(Screen.Corner) }
            Pill(t.settings, selected = screen == Screen.Settings, first = screen == Screen.Settings) { go(Screen.Settings) }
        }
        content()
    }

    saved.SaveableStateProvider(screen.toString()) {
        when (screen) {
            Screen.Home -> page {
                Home(data, prefs.getInt("style", -1), prefs.getInt("surah", 1), { stack.add(Screen.Detail(it)) }) { r, st, s ->
                    stack.add(Screen.Reading(r, st, s))
                }
            }
            Screen.Reciters -> page { Reciters(data) { stack.add(Screen.Detail(it)) } }
            Screen.Settings -> page { Settings(background, setBackground, switchLanguage) }
            Screen.Corner -> page {
                ChildrensCorner(data, repeat, recitePause, ::drill) { r, st, s, mode -> stack.add(Screen.Learning(r, st, s, mode)) }
            }
            is Screen.Learning -> Reader(repo, data, screen.reciter, screen.style, screen.surah, background, setBackground,
                Kids(screen.mode, repeat, recitePause, ::drill), { stack.removeAt(stack.lastIndex) }) {}
            // Looked up again so the names follow a language change.
            is Screen.Detail -> {
                val reciter = data.reciters.firstOrNull { it.id == screen.reciter.id } ?: screen.reciter
                Detail(data, reciter) { style, s -> stack.add(Screen.Reading(reciter, style, s)) }
            }
            is Screen.Reading -> Reader(repo, data, screen.reciter, screen.style, screen.surah, background, setBackground, null,
                { stack.removeAt(stack.lastIndex) }) { s ->
                prefs.edit().putInt("style", screen.style.id).putInt("surah", s).apply()
            }
        }
    }
}

/** A focusable card that lifts and gains a white outline when the remote is on it. */
@Composable
fun Focusable(modifier: Modifier = Modifier, first: Boolean = false, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    if (first) LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }
    val zoom by animateFloatAsState(if (focused) 1.04f else 1f, label = "card")
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.scale(zoom).focusRequester(requester).onFocusChanged { focused = it.isFocused }.clip(shape)
            .background(if (focused) Color(0xF22C2C2E) else Panel)
            .border(2.dp, if (focused) Color.White else Color(0x1FFFFFFF), shape).clickable(onClick = onClick),
        content = content,
    )
}

/** Where the focused tab of a top bar is, in root coordinates. */
class Lens { var target by mutableStateOf<Rect?>(null) }

private val LocalLens = compositionLocalOf<Lens?> { null }

/** A tab or button. Inside a [TopBar] the bar's glass lens marks focus; elsewhere it turns white. */
@Composable
fun Pill(label: String, modifier: Modifier = Modifier, first: Boolean = false, selected: Boolean = false, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val requester = remember { FocusRequester() }
    val lens = LocalLens.current
    if (first) LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }
    val zoom by animateFloatAsState(if (focused) 1.1f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "pill")
    LaunchedEffect(focused, bounds) { if (focused && lens != null) lens.target = bounds }
    DisposableEffect(Unit) { onDispose { if (focused) lens?.target = null } }
    val fill = when {
        focused && lens == null -> Color.White
        focused -> Color.Transparent
        selected -> Color(0x33FFFFFF)
        else -> Color.Transparent
    }
    Box(
        modifier.padding(horizontal = 2.dp)
            .onGloballyPositioned { bounds = Rect(it.positionInRoot(), it.size.toSize()) }
            .scale(zoom).focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (!it.isFocused && lens != null && lens.target == bounds) lens.target = null
            }
            .clip(CircleShape).background(fill).clickable(interactionSource = null, indication = null, onClick = onClick),
    ) {
        Text(label, Modifier.padding(horizontal = 18.dp, vertical = 7.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium,
            color = if (focused && lens == null) Color.Black else Color.White, maxLines = 1)
    }
}

/** Floating glass dock centred at the top of the screen. */
@Composable
fun TopBar(content: @Composable RowScope.() -> Unit) {
    val lens = remember { Lens() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val left = remember { Animatable(0f) }
    val width = remember { Animatable(0f) }
    val alpha by animateFloatAsState(if (lens.target == null) 0f else 1f, label = "lens")
    var last by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(lens.target) {
        val to = lens.target ?: return@LaunchedEffect
        val first = last == null
        last = to
        val bounce = spring<Float>(dampingRatio = 0.62f, stiffness = 420f)
        if (first) { left.snapTo(to.left); width.snapTo(to.width) }
        else {
            launch { left.animateTo(to.left, bounce) }
            width.animateTo(to.width, bounce)
        }
    }
    Box(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalLens provides lens) {
            Row(
                Modifier.background(Color(0x59303034), CircleShape).border(1.dp, Color(0x38FFFFFF), CircleShape)
                    .onGloballyPositioned { origin = it.positionInRoot() }
                    .drawBehind {
                        val at = last ?: return@drawBehind
                        val grow = 3.dp.toPx()
                        val topLeft = Offset(left.value - origin.x - grow, at.top - origin.y - grow)
                        val size = Size(width.value + grow * 2, at.height + grow * 2)
                        val round = CornerRadius(size.height / 2)
                        // soft glow, tinted glass, bright rim
                        for (i in 3 downTo 1) drawRoundRect(Color.White, topLeft - Offset(i * 2f, i * 2f),
                            Size(size.width + i * 4f, size.height + i * 4f), CornerRadius(size.height / 2 + i * 2f),
                            alpha = 0.05f * alpha, style = Stroke(3f))
                        drawRoundRect(Brush.verticalGradient(listOf(Color(0x8CFFFFFF), Color(0x33FFFFFF)), topLeft.y, topLeft.y + size.height),
                            topLeft, size, round, alpha = alpha)
                        drawRoundRect(Color.White, topLeft, size, round, alpha = 0.85f * alpha, style = Stroke(1.5.dp.toPx()))
                    }
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically, content = content,
            )
        }
    }
}

@Composable
private fun ReciterCard(data: Catalog, reciter: Reciter, modifier: Modifier, first: Boolean = false, onClick: () -> Unit) {
    val t = LocalStrings.current
    Focusable(modifier.height(116.dp), first, onClick) {
        Photo(data, reciter, Modifier.align(Alignment.BottomStart).size(112.dp))
        Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.56f).padding(end = 12.dp), horizontalAlignment = Alignment.End) {
            Text(reciter.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            val only = reciter.styles.singleOrNull()
            Text(only?.narration ?: "${t.styles}: ${t.num(reciter.styles.size)}", color = Soft, fontSize = 10.sp, maxLines = 2)
        }
    }
}

@Composable
private fun Photo(data: Catalog, reciter: Reciter, modifier: Modifier) {
    val assets = LocalContext.current.assets
    val path = data.photos[reciter.id]
    val image = remember(path) { path?.let { p -> assets.open(p).use { BitmapFactory.decodeStream(it).asImageBitmap() } } }
    if (image != null) Image(image, reciter.name, modifier.padding(start = 4.dp).clip(RoundedCornerShape(10.dp)),
        contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter)
    else Box(modifier, contentAlignment = Alignment.Center) {
        Text(reciter.name.split(' ').take(2).joinToString(" ") { it.take(1) }, color = Gold, fontSize = 30.sp)
    }
}

@Composable
private fun Home(data: Catalog, lastStyle: Int, lastSurah: Int, open: (Reciter) -> Unit, resume: (Reciter, Style, Int) -> Unit) {
    val t = LocalStrings.current
    val last = data.reciters.firstNotNullOfOrNull { r -> r.styles.firstOrNull { it.id == lastStyle }?.let { r to it } }
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 24.dp)) {
        Spacer(Modifier.weight(1f))
        if (last != null) {
            Text(t.continueListening, color = Color.White, fontSize = 20.sp)
            Focusable(Modifier.padding(vertical = 8.dp), onClick = { resume(last.first, last.second, lastSurah) }) {
                Text("▶  ${data.surahs[lastSurah - 1].name}  ·  ${last.first.name}", Modifier.padding(16.dp), color = Color.White, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(t.reciters, color = Color.White, fontSize = 18.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(8.dp)) {
            items(data.reciters.take(20), key = { it.id }) { r -> ReciterCard(data, r, Modifier.width(270.dp)) { open(r) } }
        }
    }
}

@Composable
private fun Reciters(data: Catalog, open: (Reciter) -> Unit) {
    LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(horizontal = 32.dp),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(data.reciters, key = { it.id }) { r -> ReciterCard(data, r, Modifier.fillMaxWidth()) { open(r) } }
    }
}

@Composable
private fun Search(value: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(
        value, onChange, singleLine = true, textStyle = TextStyle(Color.White, 16.sp), cursorBrush = SolidColor(Gold),
        modifier = Modifier.width(360.dp).clip(CircleShape).background(Panel).padding(horizontal = 18.dp, vertical = 10.dp),
        decorationBox = { field -> if (value.isEmpty()) Text(hint, color = Soft, fontSize = 16.sp); field() },
    )
}

@Composable
private fun Detail(data: Catalog, reciter: Reciter, play: (Style, Int) -> Unit) {
    val t = LocalStrings.current
    var styleId by rememberSaveable { mutableIntStateOf(reciter.styles.first().id) }
    var query by rememberSaveable { mutableStateOf("") }
    val style = reciter.styles.firstOrNull { it.id == styleId } ?: reciter.styles.first()
    val available = data.surahs.filter { it.id in style.surahs }
    val q = searchKey(query)
    val shown = available.filter { q.isEmpty() || q in searchKey(it.name) || it.id.toString() == q }
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 20.dp)) {
        Column(Modifier.weight(1f)) {
            Text(reciter.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(style.narration + "  ·  " + if (style.timed) t.sync else t.noSync, color = Soft, fontSize = 13.sp)
            if (reciter.styles.size > 1) LazyRow(contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
                items(reciter.styles, key = { it.id }) { s -> Pill(s.narration, selected = s.id == style.id) { styleId = s.id } }
            }
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                available.firstOrNull()?.let { s -> Pill("▶  ${t.play}", first = true, selected = true) { play(style, s.id) } }
                Spacer(Modifier.width(12.dp))
                Search(query, t.searchSurahs) { query = it }
            }
            LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.id }) { s ->
                    Focusable(Modifier.fillMaxWidth(), onClick = { play(style, s.id) }) {
                        Text("${t.num(s.id)}.  ${s.name}", Modifier.padding(14.dp), color = Color.White, fontSize = 15.sp, maxLines = 1)
                    }
                }
            }
        }
        Photo(data, reciter, Modifier.width(240.dp).fillMaxHeight())
    }
}

@Composable
private fun Backgrounds(current: Int, choose: (Int) -> Unit) {
    val t = LocalStrings.current
    LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(horizontal = 32.dp), contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        items((0 until BACKGROUNDS).toList()) { i ->
            Focusable(Modifier.fillMaxWidth().aspectRatio(16f / 9f), onClick = { choose(i) }) {
                Backdrop(i, Modifier.fillMaxSize(), sample = 4)
                val label = if (i == 0) t.black else "${t.background} ${t.num(i)}"
                Text(if (i == current) "✓  $label" else label, Modifier.align(Alignment.TopStart).padding(10.dp),
                    color = if (i == current) Gold else Color.White, fontSize = 13.sp)
            }
        }
    }
}

private class Credit(val title: String, val detail: String)

/** Backgrounds, language, about and licences in one place. */
@Composable
private fun Settings(background: Int, setBackground: (Int) -> Unit, switchLanguage: () -> Unit) {
    val t = LocalStrings.current
    var section by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.padding(bottom = 8.dp)) {
            listOf(t.backgrounds, t.language, t.about, t.licences).forEachIndexed { i, label ->
                Pill(label, selected = section == i) { section = i }
            }
        }
        when (section) {
            0 -> Backgrounds(background, setBackground)
            1 -> Row(Modifier.padding(top = 40.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                listOf("en" to "English", "ar" to "العربية").forEach { (code, name) ->
                    Focusable(Modifier.width(220.dp).height(96.dp), onClick = { if (t.code != code) switchLanguage() }) {
                        Text(if (t.code == code) "✓  $name" else name, Modifier.align(Alignment.Center),
                            color = if (t.code == code) Gold else Color.White, fontSize = 22.sp)
                    }
                }
            }
            else -> About(licences = section == 3)
        }
    }
}

@Composable
private fun About(licences: Boolean) {
    val t = LocalStrings.current
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val credits = remember {
        listOf("background-credits.json", "credits.json").flatMap { file ->
            val list = JSONArray(context.assets.open(file).bufferedReader().use { it.readText() })
            (0 until list.length()).map { list.getJSONObject(it) }.map {
                Credit(it.getString("name").substringBeforeLast(".jpg").substringBeforeLast(".JPG"),
                    "${it.getString("author")} · ${it.getString("license")} · ${it.getString("change")}")
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Every card can take focus so that the remote can scroll.
        if (licences) LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(credits) { c ->
                Focusable(Modifier.fillMaxWidth().height(58.dp), onClick = {}) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(c.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(c.detail, color = Soft, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Focusable(Modifier.fillMaxWidth(), onClick = {}) {
                    Text("Wikimedia Commons: commons.wikimedia.org  ·  creativecommons.org/licenses", Modifier.padding(10.dp),
                        color = Soft, fontSize = 11.sp)
                }
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${t.developer}: ${t.developerName}", color = Gold, fontSize = 22.sp)
            Text("${t.version} ${t.num(version)}", color = Soft, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(t.sources, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            listOf(t.sourceAudio, t.sourceArt, t.sourceWiki).forEach { Text(it, color = Color.White, fontSize = 14.sp) }
        }
    }
}
