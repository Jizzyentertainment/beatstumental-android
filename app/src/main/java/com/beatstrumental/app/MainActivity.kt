@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.beatstrumental.app

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

const val SUPA = "https://goysulsxicfcmpuqqvvb.supabase.co"
const val KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImdveXN1bHN4aWNmY21wdXFxdnZiIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTU0NzUwMTIsImV4cCI6MjExMTA1MTAxMn0.zuK4PWPxpSMD-D9EWZ5kZ2zQ6pty1xlUOJYpt1gyTDk"
const val SITE = "https://beatstrumental.netlify.app"
const val WALLET = "0x471bc4010f7363c49536d2a671869128208ada83"
const val MAIL = "BEATstrumentalvilla@gmail.com"
const val PER = 6
const val LEASE = 20
const val EXCL = 50
val GENRES = listOf("Afrobeat", "RnB", "Pop", "Drill", "Emo Rap", "Hip Hop", "Dance", "Reggae", "EDM", "Amapiano", "Dancehall", "Afropop")
val GOLD = Color(0xFFFFB547)
val GOLD_DK = Color(0xFFC98B0A)
val INK = Color(0xFF1A1330)
val RED = Color(0xFFFF5A4D)
val BLUE = Color(0xFF7B8AFF)
val Display = FontFamily(Font(R.font.bricolage_regular, FontWeight.Normal), Font(R.font.bricolage_bold, FontWeight.Bold))

data class Beat(val id: String, val title: String, val producer: String, val bpm: Int?, val genres: List<String>, val kind: String, val mp3: String)

sealed class Screen {
    object Home : Screen()
    object Settings : Screen()
    data class Free(val b: Beat) : Screen()
    data class Excl(val b: Beat) : Screen()
    data class Pay(val b: Beat, val title: String, val price: Int, val back: Screen) : Screen()
}

/* ---------- data ---------- */
fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

fun http(path: String, method: String = "GET", body: String? = null): Pair<String, String?> {
    val c = URL(SUPA + path).openConnection() as HttpURLConnection
    c.requestMethod = method
    c.connectTimeout = 15000
    c.readTimeout = 30000
    c.setRequestProperty("apikey", KEY)
    c.setRequestProperty("Authorization", "Bearer $KEY")
    if (method == "GET") {
        c.setRequestProperty("Prefer", "count=exact")
    } else {
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Prefer", "return=minimal")
        c.doOutput = true
        c.outputStream.use { it.write((body ?: "").toByteArray()) }
    }
    if (c.responseCode >= 400) throw Exception("HTTP ${c.responseCode}")
    val text = c.inputStream.bufferedReader().use { it.readText() }
    return Pair(text, c.getHeaderField("Content-Range"))
}

fun fetchBeats(page: Int, kind: String?, genre: String?, q: String, favs: List<String>?): Pair<List<Beat>, Int> {
    var p = "/rest/v1/beats?select=id,title,producer,bpm,genre,genres,kind,mp3_path&status=eq.active&order=created_at.desc&limit=$PER&offset=${page * PER}"
    if (kind != null) p += "&kind=eq.$kind"
    if (genre != null) p += "&genres=cs." + enc("{\"$genre\"}")
    val s = q.replace(Regex("[,()*%]"), " ").trim()
    if (s.isNotEmpty()) p += "&or=" + enc("(title.ilike.*$s*,producer.ilike.*$s*,genre.ilike.*$s*)")
    if (favs != null) p += "&id=in.(" + favs.joinToString(",") + ")"
    val (text, range) = http(p)
    val arr = JSONArray(text)
    val list = ArrayList<Beat>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val g = ArrayList<String>()
        val ga = o.optJSONArray("genres")
        if (ga != null) for (j in 0 until ga.length()) g.add(ga.getString(j))
        if (g.isEmpty() && !o.isNull("genre")) g.add(o.getString("genre"))
        list.add(Beat(o.getString("id"), o.getString("title"), o.getString("producer"), if (o.isNull("bpm")) null else o.getInt("bpm"), g, o.getString("kind"), o.getString("mp3_path")))
    }
    val total = range?.substringAfter("/", "")?.toIntOrNull() ?: list.size
    return Pair(list, total)
}

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("beats", Context.MODE_PRIVATE)
    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(v) { sp.edit().putString("theme", v).apply() }
    var auto: Boolean
        get() = sp.getBoolean("auto", false)
        set(v) { sp.edit().putBoolean("auto", v).apply() }
    var favs: Set<String>
        get() = sp.getStringSet("favs", emptySet())?.toSet() ?: emptySet()
        set(v) { sp.edit().putStringSet("favs", v).apply() }
    var lastMsg: Long
        get() = sp.getLong("lastmsg", 0L)
        set(v) { sp.edit().putLong("lastmsg", v).apply() }
}

/* ---------- player ---------- */
class PlayerState {
    private var mp: MediaPlayer? = null
    var current by mutableStateOf<Beat?>(null)
    var playing by mutableStateOf(false)
    var progress by mutableStateOf(0f)
    var onEnd: () -> Unit = {}

    fun toggle(b: Beat) {
        if (current?.id == b.id) {
            val m = mp ?: return
            if (m.isPlaying) { m.pause(); playing = false } else { m.start(); playing = true }
        } else play(b)
    }

    fun play(b: Beat) {
        mp?.release()
        current = b
        progress = 0f
        val m = MediaPlayer()
        mp = m
        m.setAudioAttributes(AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).setUsage(AudioAttributes.USAGE_MEDIA).build())
        m.setDataSource("$SUPA/storage/v1/object/public/beats-public/${b.mp3}")
        m.setOnPreparedListener { it.start(); playing = true }
        m.setOnCompletionListener { playing = false; progress = 0f; onEnd() }
        m.setOnErrorListener { _, _, _ -> playing = false; true }
        m.prepareAsync()
    }

    fun seek(f: Float) {
        val m = mp ?: return
        try { m.seekTo((m.duration * f).toInt()) } catch (e: Exception) { }
    }

    fun tick() {
        val m = mp ?: return
        try { if (m.duration > 0) progress = m.currentPosition.toFloat() / m.duration } catch (e: Exception) { }
    }

    fun stop() {
        mp?.release(); mp = null; current = null; playing = false; progress = 0f
    }
}

fun download(ctx: Context, b: Beat) {
    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val name = b.title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifEmpty { "beat" } + ".mp3"
    val r = DownloadManager.Request(Uri.parse("$SUPA/storage/v1/object/public/beats-public/${b.mp3}"))
        .setTitle(name)
        .setDescription("BEATstrumental")
        .setMimeType("audio/mpeg")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
    dm.enqueue(r)
    Toast.makeText(ctx, "Download started...", Toast.LENGTH_SHORT).show()
}

fun copy(ctx: Context, text: String, msg: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("text", text))
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

fun openUrl(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: Exception) { }
}

/* ---------- activity ---------- */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var theme by remember { mutableStateOf(prefs.theme) }
    val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val scheme = if (dark) darkColorScheme(
        primary = GOLD, onPrimary = INK, background = Color(0xFF14101F), surface = Color(0xFF1F1833),
        onBackground = Color(0xFFF3EEFF), onSurface = Color(0xFFF3EEFF), onSurfaceVariant = Color(0xFFA59CC2)
    ) else lightColorScheme(
        primary = Color(0xFFB86A00), onPrimary = Color.White, background = Color(0xFFF1EEF8), surface = Color.White,
        onBackground = INK, onSurface = INK, onSurfaceVariant = Color(0xFF6C6486)
    )
    MaterialTheme(colorScheme = scheme) {
        Surface(Modifier.fillMaxSize().systemBarsPadding().imePadding(), color = MaterialTheme.colorScheme.background) {
            Root(prefs, theme) { theme = it; prefs.theme = it }
        }
    }
}

@Composable
fun Root(prefs: Prefs, theme: String, setTheme: (String) -> Unit) {
    val ctx = LocalContext.current
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var page by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf("all") }
    var genre by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var beats by remember { mutableStateOf<List<Beat>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var favs by remember { mutableStateOf(prefs.favs) }
    var auto by remember { mutableStateOf(prefs.auto) }
    val player = remember { PlayerState() }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }
    DisposableEffect(Unit) { onDispose { player.stop() } }
    DisposableEffect(Unit) {
        val rc = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                Toast.makeText(c, "✅ Download complete. Check your Downloads folder.", Toast.LENGTH_LONG).show()
            }
        }
        ContextCompat.registerReceiver(ctx, rc, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_EXPORTED)
        onDispose { ctx.unregisterReceiver(rc) }
    }
    SideEffect {
        player.onEnd = {
            if (auto) {
                val i = beats.indexOfFirst { it.id == player.current?.id }
                if (i >= 0 && i + 1 < beats.size) player.play(beats[i + 1])
            }
        }
    }
    LaunchedEffect(player.playing) { while (player.playing) { player.tick(); delay(400) } }
    LaunchedEffect(page, tab, genre, query, if (tab == "fav") favs.size else -1) {
        if (tab == "fav" && favs.isEmpty()) { beats = emptyList(); total = 0; loading = false; error = null; return@LaunchedEffect }
        if (query.isNotEmpty()) delay(350)
        loading = true; error = null
        try {
            val r = withContext(Dispatchers.IO) {
                fetchBeats(page, if (tab == "exclusive") "exclusive" else null, genre, query, if (tab == "fav") favs.toList() else null)
            }
            beats = r.first; total = r.second
        } catch (e: Exception) { error = "Could not load beats. Check your connection and try again." }
        loading = false
    }

    fun toggleFav(b: Beat) {
        favs = if (favs.contains(b.id)) favs - b.id else favs + b.id
        prefs.favs = favs
        Toast.makeText(ctx, if (favs.contains(b.id)) "Added to favourites" else "Removed from favourites", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (val s = screen) {
                is Screen.Home -> HomeScreen(
                    beats, total, loading, error, page, tab, genre, query, favs, player,
                    onPage = { page = it },
                    onTab = { t -> tab = if (tab == t) "all" else t; genre = null; page = 0 },
                    onHome = { tab = "all"; genre = null; query = ""; page = 0 },
                    onGenre = { g -> genre = g; page = 0 },
                    onQuery = { query = it; page = 0 },
                    onFav = { toggleFav(it) },
                    onFree = { screen = Screen.Free(it) },
                    onExcl = { screen = Screen.Excl(it) },
                    onSettings = { screen = Screen.Settings }
                )
                is Screen.Settings -> SettingsScreen(theme, setTheme, auto, { auto = it; prefs.auto = it }, favs.size, { favs = emptySet(); prefs.favs = emptySet() }) { screen = Screen.Home }
                is Screen.Free -> FreeScreen(s.b, { screen = Screen.Home }, { download(ctx, s.b); screen = Screen.Home }, { screen = Screen.Pay(s.b, "Unlimited lease", LEASE, s) }, prefs)
                is Screen.Excl -> ExclScreen(s.b, { screen = Screen.Home }, { screen = Screen.Pay(s.b, "Exclusive rights", EXCL, s) }, prefs)
                is Screen.Pay -> PayScreen(s, prefs) { screen = s.back }
            }
        }
        NowPlaying(player)
    }
}

/* ---------- home ---------- */
@Composable
fun HomeScreen(
    beats: List<Beat>, total: Int, loading: Boolean, error: String?, page: Int, tab: String, genre: String?, query: String,
    favs: Set<String>, player: PlayerState, onPage: (Int) -> Unit, onTab: (String) -> Unit, onHome: () -> Unit,
    onGenre: (String?) -> Unit, onQuery: (String) -> Unit, onFav: (Beat) -> Unit, onFree: (Beat) -> Unit,
    onExcl: (Beat) -> Unit, onSettings: () -> Unit
) {
    val ctx = LocalContext.current
    val pages = maxOf(1, (total + PER - 1) / PER)
    var genreMenu by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("BEAT", style = TextStyle(brush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, RED)), fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp))
                        Text("strumental", fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 19.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                    }
                    Text("THE BEATS VILLA", fontSize = 11.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onSettings) { Text("⚙") }
            }
        }
        item {
            OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search beats or producers") })
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChipTab("Home", tab == "all" && genre == null && query.isEmpty(), Modifier.weight(0.8f), onHome)
                Box(Modifier.weight(1f)) {
                    ChipTab("Genre ▾", genre != null, Modifier.fillMaxWidth()) { genreMenu = true }
                    DropdownMenu(genreMenu, { genreMenu = false }) {
                        DropdownMenuItem({ Text("All genres") }, { genreMenu = false; onGenre(null) })
                        GENRES.forEach { g -> DropdownMenuItem({ Text(g) }, { genreMenu = false; onGenre(g) }) }
                    }
                }
                ChipTab("Exclusive Beats", tab == "exclusive", Modifier.weight(1.6f)) { onTab("exclusive") }
                ChipTab("Favourites", tab == "fav", Modifier.weight(1.2f)) { onTab("fav") }
            }
        }
        item {
            val label = if (error != null) error else if (loading) "Loading beats..." else if (total > 0) "$total ${if (tab == "exclusive") "exclusive " else if (tab == "fav") "favourite " else ""}${genre?.let { "$it " } ?: ""}${if (total == 1) "beat" else "beats"}" else ""
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!loading && error == null && beats.isEmpty()) {
            item { Text(if (tab == "fav") "No favourites yet. Tap ⋮ on a beat to add one." else "No beats found.", Modifier.fillMaxWidth().padding(vertical = 32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(beats, key = { it.id }) { b ->
            BeatRow(b, player, favs.contains(b.id), { onFav(b) }, { onFree(b) }, { onExcl(b) })
        }
        if (pages > 1) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ onPage(page - 1) }, enabled = page > 0) { Text("← Prev") }
                    Text("Page ${page + 1} of $pages", fontSize = 13.sp)
                    TextButton({ onPage(page + 1) }, enabled = page < pages - 1) { Text("Next →") }
                }
            }
        }
        item {
            Image(painterResource(R.drawable.banner), null, Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.FillWidth)
        }
        item {
            Card(Modifier.fillMaxWidth().clickable { openUrl(ctx, "https://www.instagram.com/jizzyent") }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    InstaIcon(MaterialTheme.colorScheme.primary)
                    Text("Visit here to promote your Spotify song with Jizzy Entertainment", Modifier.padding(start = 12.dp), fontSize = 13.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton({ openUrl(ctx, "$SITE/about.html") }) { Text("About us", fontSize = 12.sp) }
                TextButton({ openUrl(ctx, "$SITE/terms.html") }) { Text("Terms", fontSize = 12.sp) }
                TextButton({ openUrl(ctx, "$SITE/privacy.html") }) { Text("Privacy", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
fun RoundBtn(label: String, color: Color, size: Dp = 40.dp, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(color).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = INK, fontSize = (size.value * 0.35f).sp)
    }
}

@Composable
fun InstaIcon(color: Color) {
    Canvas(Modifier.size(26.dp)) {
        val w = size.width
        val sw = w * 0.075f
        drawRoundRect(color, topLeft = Offset(w * 0.125f, w * 0.125f), size = Size(w * 0.75f, w * 0.75f), cornerRadius = CornerRadius(w * 0.21f), style = Stroke(sw))
        drawCircle(color, radius = w * 0.165f, center = Offset(w / 2f, w / 2f), style = Stroke(sw))
        drawCircle(color, radius = w * 0.04f, center = Offset(w * 0.73f, w * 0.27f))
    }
}

@Composable
fun ChipTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(34.dp).clip(shape)
            .background(if (selected) primary else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Wave(id: String, progress: Float) {
    val heights = remember(id) {
        var h = 0L
        for (c in id) h = (h * 31 + c.code) and 0xFFFFFFFFL
        List(40) { h = (h * 1103515245L + 12345L) and 0xFFFFFFFFL; 0.2f + ((h shr 8) % 80).toInt() / 100f }
    }
    val idle = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val filled = (progress * 40).toInt()
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).height(22.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        heights.forEachIndexed { i, hf ->
            val c = if (i >= filled) idle else if (i < 17) GOLD else if (i < 34) RED else BLUE
            Box(Modifier.weight(1f).fillMaxHeight(hf).clip(RoundedCornerShape(2.dp)).background(c))
        }
    }
}

@Composable
fun BeatRow(b: Beat, p: PlayerState, isFav: Boolean, onFav: () -> Unit, onFree: () -> Unit, onExcl: () -> Unit) {
    val ex = b.kind == "exclusive"
    val playingThis = p.current?.id == b.id && p.playing
    var menu by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(if (playingThis) "❚❚" else "▶", if (ex) GOLD_DK else MaterialTheme.colorScheme.primary) { p.toggle(b) }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(if (ex) b.title + "  👑" else b.title, fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val meta = b.producer + (b.bpm?.let { " · $it BPM" } ?: "") + (if (b.genres.isNotEmpty()) " · " + b.genres.joinToString(", ") else "") + (if (ex) " · Exclusive" else "") + (if (isFav) " · ♥" else "")
                Text(meta, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Wave(b.id, if (p.current?.id == b.id) p.progress else 0f)
            }
            Box {
                TextButton({ menu = true }) { Text("⋮", fontSize = 20.sp) }
                DropdownMenu(menu, { menu = false }) {
                    if (!ex) DropdownMenuItem({ Text("Download") }, { menu = false; onFree() })
                    DropdownMenuItem({ Text(if (isFav) "Remove from favourites" else "Add to favourites") }, { menu = false; onFav() })
                    if (ex) DropdownMenuItem({ Text("Buy exclusive rights") }, { menu = false; onExcl() })
                }
            }
        }
    }
}

@Composable
fun NowPlaying(p: PlayerState) {
    val b = p.current ?: return
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(if (p.playing) "❚❚" else "▶", MaterialTheme.colorScheme.primary, 34.dp) { p.toggle(b) }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(b.title, fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text("  " + b.producer, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = muted)
                }
                Box(
                    Modifier.fillMaxWidth().height(16.dp).pointerInput(b.id) {
                        detectTapGestures { off -> val f = (off.x / size.width).coerceIn(0f, 1f); p.seek(f); p.progress = f }
                    },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(muted.copy(alpha = 0.25f)))
                    Box(Modifier.fillMaxWidth(p.progress.coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(GOLD, RED, BLUE))))
                }
            }
            Box(Modifier.size(32.dp).clickable { p.stop() }, contentAlignment = Alignment.Center) { Text("✕", fontSize = 14.sp, color = muted) }
        }
    }
}

/* ---------- pages ---------- */
@Composable
fun Page(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onBack) { Text("← Back") }
        Text(title, fontFamily = Display, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
fun Option(title: String, note: String, pro: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, if (pro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(note, fontSize = 11.5.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
fun FreeScreen(b: Beat, onBack: () -> Unit, onBasic: () -> Unit, onLease: () -> Unit, prefs: Prefs) {
    Page(b.title, onBack) {
        Text(b.producer, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Option("BASIC (FREE DOWNLOAD)", "Download the MP3 and use it for free on all platforms including Spotify & Apple Music. Production credit must be given to ChiefOfStaffz. Free use is limited: once your song hits 100k streams on any one platform (Spotify, Apple Music, or YouTube Music), you must purchase a lease.", false, onBasic)
        Option("UNLIMITED LEASE ($$LEASE)", "Get an unlimited lease to this beat + the WAV file. No limitations. Keep 100% royalties but production credit must be given to ChiefOfStaffz.", true, onLease)
    }
}

@Composable
fun ExclScreen(b: Beat, onBack: () -> Unit, onBuy: () -> Unit, prefs: Prefs) {
    Page(b.title, onBack) {
        Text(b.producer, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$$EXCL", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text("Payment is by USDT (ERC20). We’ll send the licence and WAV file to your email and take the beat off the platform upon payment.")
        Button(onBuy, Modifier.fillMaxWidth()) { Text("Buy exclusive rights · $$EXCL") }
        Text("Message the producer", fontWeight = FontWeight.Bold)
        MessageForm(b, prefs, "Message to the producer")
    }
}

@Composable
fun PayScreen(s: Screen.Pay, prefs: Prefs, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Page(s.title, onBack) {
        Text("${s.b.title} · ${s.b.producer}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$${s.price}", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text("Payment is by USDT (ERC20). After paying, send us a message below with your email and the transaction hash (TXID) from your wallet. We’ll confirm your payment and email you the WAV file and licence.")
        Text("Pay with USDT (ERC20)", fontWeight = FontWeight.Bold)
        Text("Send $${s.price} in USDT on the ERC20 (Ethereum) network to this wallet address:")
        SelectionContainer { Text(WALLET, fontSize = 13.sp) }
        OutlinedButton({ copy(ctx, WALLET, "Wallet address copied") }) { Text("Copy wallet address") }
        Text("Double-check the network before sending. USDT sent on a different network can be lost.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Message the producer", fontWeight = FontWeight.Bold)
        MessageForm(s.b, prefs, "Include your email and your transaction hash (TXID).")
    }
}

@Composable
fun MessageForm(b: Beat, prefs: Prefs, hint: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var showMail by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Your name") })
        OutlinedTextField(contact, { contact = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Your email or phone") })
        OutlinedTextField(body, { body = it.take(500) }, Modifier.fillMaxWidth(), minLines = 3, label = { Text(hint) })
        Button(onClick = {
            if (name.isBlank() || contact.isBlank() || body.isBlank()) { status = "Please fill in your name, email or phone, and message."; return@Button }
            if (System.currentTimeMillis() - prefs.lastMsg < 30000) { status = "Please wait a few seconds before sending another message."; return@Button }
            sending = true; status = "Sending..."
            scope.launch {
                try {
                    val json = JSONObject().put("beat_id", b.id).put("beat_title", b.title).put("name", name.trim()).put("contact", contact.trim()).put("body", body.trim()).toString()
                    withContext(Dispatchers.IO) { http("/rest/v1/messages", "POST", json) }
                    prefs.lastMsg = System.currentTimeMillis()
                    name = ""; contact = ""; body = ""; status = "Sent. The producer will get back to you."
                } catch (e: Exception) { status = "Could not send. Please try again or email us directly." }
                sending = false
            }
        }, enabled = !sending, modifier = Modifier.fillMaxWidth()) { Text("Send message") }
        if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton({ showMail = !showMail }, Modifier.fillMaxWidth()) { Text("Or email us directly") }
        if (showMail) {
            SelectionContainer { Text(MAIL) }
            OutlinedButton({ copy(ctx, MAIL, "Email address copied") }) { Text("Copy email address") }
        }
    }
}

@Composable
fun SettingsScreen(theme: String, setTheme: (String) -> Unit, auto: Boolean, setAuto: (Boolean) -> Unit, favCount: Int, clearFavs: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Page("Settings", onBack) {
        Text("Theme", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (k, v) ->
                FilterChip(theme == k, { setTheme(k) }, { Text(v) })
            }
        }
        Text("System follows your phone’s light or dark mode.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Playback", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Autoplay next beat", Modifier.weight(1f))
            Switch(auto, setAuto)
        }
        Text("Favourites", fontWeight = FontWeight.Bold)
        OutlinedButton({ if (favCount > 0) { clearFavs(); Toast.makeText(ctx, "Favourites cleared", Toast.LENGTH_SHORT).show() } }) { Text("Clear my favourites ($favCount)") }
        Text("Settings are saved on this device.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
