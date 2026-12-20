@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.beatstrumental.app

import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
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
const val APP_ID = "beatstrumental.myapp"
const val PLAY_WEB = "https://play.google.com/store/apps/details?id=$APP_ID"
const val YOUTUBE_URL = "https://youtube.com/@chiefofstaffz"
const val MAIL = "BEATstrumentalvilla@gmail.com"
const val PER = 6
val GENRES = listOf("Afrobeat", "RnB", "Pop", "Drill", "Emo Rap", "Hip Hop", "Dance", "Reggae", "EDM", "Amapiano", "Dancehall", "Afropop", "Jazz", "Rock", "Country", "Gospel", "Classical")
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
    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) { sp.edit().putBoolean("onboarded", v).apply() }
    var notify: Boolean
        get() = sp.getBoolean("notify", false)
        set(v) { sp.edit().putBoolean("notify", v).apply() }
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

/* ---------- weekly "new beats" notification (Fridays, 6 PM) ---------- */
class WeeklyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        try {
            val allowed = Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (Prefs(c).notify && allowed) {
                val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
                val since = fmt.format(java.util.Date(System.currentTimeMillis() - 7L * 24 * 3600 * 1000))
                val (text, _) = withContext(Dispatchers.IO) { http("/rest/v1/beats?select=title&status=eq.active&order=created_at.desc&limit=20&created_at=gte." + enc(since)) }
                val arr = JSONArray(text)
                if (arr.length() > 0) {
                    val names = (0 until arr.length()).joinToString(", ") { arr.getJSONObject(it).getString("title") }
                    val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.createNotificationChannel(NotificationChannel("weekly", "Weekly new beats", NotificationManager.IMPORTANCE_DEFAULT))
                    val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    val n = NotificationCompat.Builder(c, "weekly")
                        .setSmallIcon(android.R.drawable.ic_media_play)
                        .setContentTitle("New beats this week")
                        .setContentText(names)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(names))
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build()
                    nm.notify(1001, n)
                }
            }
        } catch (e: Exception) { }
        return Result.success()
    }
}

fun scheduleWeekly(ctx: Context) {
    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.HOUR_OF_DAY, 18)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    while (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.FRIDAY || cal.timeInMillis <= System.currentTimeMillis() + 60000) {
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
    }
    val delay = cal.timeInMillis - System.currentTimeMillis()
    val req = PeriodicWorkRequestBuilder<WeeklyWorker>(7, java.util.concurrent.TimeUnit.DAYS)
        .setInitialDelay(delay, java.util.concurrent.TimeUnit.MILLISECONDS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("weekly-drops", ExistingPeriodicWorkPolicy.KEEP, req)
}

fun cancelWeekly(ctx: Context) {
    WorkManager.getInstance(ctx).cancelUniqueWork("weekly-drops")
}

/* ---------- share and rate ---------- */
fun shareApp(ctx: Context) {
    val i = Intent(Intent.ACTION_SEND)
    i.type = "text/plain"
    i.putExtra(Intent.EXTRA_SUBJECT, "BEATstrumental")
    i.putExtra(Intent.EXTRA_TEXT, "Check out BEATstrumental, The Beats Villa: free and exclusive beats for artists. $PLAY_WEB")
    ctx.startActivity(Intent.createChooser(i, "Share BEATstrumental"))
}

fun rateApp(ctx: Context) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$APP_ID"))) } catch (e: Exception) { openUrl(ctx, PLAY_WEB) }
}

/* ---------- splash and onboarding ---------- */
@Composable
fun Splash(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "splash")
    val pulse by inf.animateFloat(1f, 1.09f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.splash_icon), null, Modifier.size(210.dp).scale(pulse))
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
                Text("BEAT", style = TextStyle(brush = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, RED)), fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 46.sp, letterSpacing = (-0.5).sp))
                Text("strumental", fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 27.sp, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            }
            Text("THE BEATS VILLA", fontSize = 12.sp, letterSpacing = 3.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(30.dp))
            Equalizer()
        }
    }
}

@Composable
fun Equalizer() {
    val inf = rememberInfiniteTransition(label = "eq")
    val durations = listOf(420, 560, 350, 620, 480, 390, 540)
    Row(Modifier.height(38.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
        durations.forEachIndexed { i, d ->
            val h by inf.animateFloat(0.2f, 1f, infiniteRepeatable(tween(d, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
            val c = if (i < 3) GOLD else if (i < 5) RED else BLUE
            Box(Modifier.width(6.dp).fillMaxHeight(h).clip(RoundedCornerShape(3.dp)).background(c))
        }
    }
}

@Composable
fun Onboarding(onEnable: () -> Unit, onFinish: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val titles = listOf("Welcome to BEATstrumental", "Play, save and download", "Never miss a drop")
    val bodies = listOf(
        "The Beats Villa. Discover free and exclusive instrumentals made for rappers, singers and artists.",
        "Preview any beat instantly, save your favourites from the ⋮ menu, and download free beats in one tap.",
        "Turn on notifications to get a short list of the new beats every Friday at 6 PM. You can switch this off any time in Settings."
    )
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (step < 2) TextButton(onFinish) { Text("Skip") }
        }
        Spacer(Modifier.weight(1f))
        Image(painterResource(R.mipmap.ic_launcher), null, Modifier.size(112.dp).clip(RoundedCornerShape(28.dp)))
        Text(titles[step], fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 30.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 28.dp))
        Text(bodies[step], fontSize = 16.sp, textAlign = TextAlign.Center, color = muted, modifier = Modifier.padding(top = 14.dp))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(Modifier.size(if (i == step) 10.dp else 8.dp).clip(CircleShape).background(if (i == step) MaterialTheme.colorScheme.primary else muted.copy(alpha = 0.4f)))
            }
        }
        Spacer(Modifier.height(24.dp))
        if (step < 2) {
            Button({ step = step + 1 }, Modifier.fillMaxWidth()) { Text("Next") }
        } else {
            Button(onEnable, Modifier.fillMaxWidth()) { Text("Enable notifications") }
            TextButton(onFinish) { Text("Maybe later") }
        }
    }
}

@Composable
fun YouTubeIcon() {
    Canvas(Modifier.size(34.dp, 24.dp)) {
        drawRoundRect(Color(0xFFFF0000), cornerRadius = CornerRadius(size.height * 0.3f))
        val p = androidx.compose.ui.graphics.Path()
        p.moveTo(size.width * 0.40f, size.height * 0.28f)
        p.lineTo(size.width * 0.40f, size.height * 0.72f)
        p.lineTo(size.width * 0.68f, size.height * 0.50f)
        p.close()
        drawPath(p, Color.White)
    }
}

/* ---------- activity ---------- */
class MainActivity : ComponentActivity() {
    private var keepSplash = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val sp = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sp.setKeepOnScreenCondition { keepSplash }
        setContent { App { keepSplash = false } }
    }
}

@Composable
fun App(onReady: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var theme by remember { mutableStateOf(prefs.theme) }
    var onboarded by remember { mutableStateOf(prefs.onboarded) }
    var notify by remember { mutableStateOf(prefs.notify) }
    var loaded by remember { mutableStateOf(false) }
    var minTime by remember { mutableStateOf(false) }
    val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val scheme = if (dark) darkColorScheme(
        primary = GOLD, onPrimary = INK, background = Color(0xFF14101F), surface = Color(0xFF1F1833),
        onBackground = Color(0xFFF3EEFF), onSurface = Color(0xFFF3EEFF), onSurfaceVariant = Color(0xFFA59CC2)
    ) else lightColorScheme(
        primary = Color(0xFFB86A00), onPrimary = Color.White, background = Color(0xFFF1EEF8), surface = Color.White,
        onBackground = INK, onSurface = INK, onSurfaceVariant = Color(0xFF6C6486)
    )
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        prefs.notify = granted
        notify = granted
        if (granted) scheduleWeekly(ctx) else cancelWeekly(ctx)
    }
    val enableNotify: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            prefs.notify = true; notify = true; scheduleWeekly(ctx)
        }
    }
    val disableNotify: () -> Unit = { prefs.notify = false; notify = false; cancelWeekly(ctx) }
    LaunchedEffect(Unit) {
        onReady()
        if (prefs.notify) scheduleWeekly(ctx)
        delay(1500)
        minTime = true
        delay(8500)
        loaded = true
    }
    val showSplash = !(minTime && (loaded || !onboarded))
    val splashAlpha by animateFloatAsState(if (showSplash) 1f else 0f, tween(350), label = "splashAlpha")
    MaterialTheme(colorScheme = scheme) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Surface(Modifier.fillMaxSize().systemBarsPadding().imePadding(), color = MaterialTheme.colorScheme.background) {
                if (!onboarded) {
                    Onboarding(
                        onEnable = { enableNotify(); prefs.onboarded = true; onboarded = true },
                        onFinish = { prefs.onboarded = true; onboarded = true }
                    )
                } else {
                    Root(prefs, theme, { theme = it; prefs.theme = it }, notify, enableNotify, disableNotify) { loaded = true }
                }
            }
            if (splashAlpha > 0f) Splash(Modifier.alpha(splashAlpha))
        }
    }
}

@Composable
fun Root(prefs: Prefs, theme: String, setTheme: (String) -> Unit, notify: Boolean, enableNotify: () -> Unit, disableNotify: () -> Unit, onLoaded: () -> Unit) {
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
        onLoaded()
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
                is Screen.Settings -> SettingsScreen(theme, setTheme, auto, { auto = it; prefs.auto = it }, notify, { if (it) enableNotify() else disableNotify() }, favs.size, { favs = emptySet(); prefs.favs = emptySet() }) { screen = Screen.Home }
                is Screen.Free -> FreeScreen(s.b, { screen = Screen.Home }, { download(ctx, s.b); screen = Screen.Home }, prefs)
                is Screen.Excl -> ExclScreen(s.b, { screen = Screen.Home }, prefs)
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
            val label = if (error != null) error else if (loading) "Loading beats..." else ""
            if (label.isNotEmpty()) Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("Page ${page + 1}", fontSize = 13.sp)
                    TextButton({ onPage(page + 1) }, enabled = page < pages - 1) { Text("Next →") }
                }
            }
        }
        item {
            Image(painterResource(R.drawable.banner), null, Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.FillWidth)
        }
        item {
            val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f).fillMaxHeight().clickable { openUrl(ctx, "https://www.instagram.com/jizzyent") }, colors = cardColors, border = cardBorder) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        InstaIcon(MaterialTheme.colorScheme.primary)
                        Text("Promote on Spotify", Modifier.padding(top = 10.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
                }
                Card(Modifier.weight(1f).fillMaxHeight().clickable { openUrl(ctx, YOUTUBE_URL) }, colors = cardColors, border = cardBorder) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        YouTubeIcon()
                        Text("More Free Beats", Modifier.padding(top = 10.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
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
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton({ shareApp(ctx) }) { Text("Share app", fontSize = 12.sp) }
                TextButton({ rateApp(ctx) }) { Text("Rate app", fontSize = 12.sp) }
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
                    if (ex) DropdownMenuItem({ Text("Ask about exclusive rights") }, { menu = false; onExcl() })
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
fun FreeScreen(b: Beat, onBack: () -> Unit, onBasic: () -> Unit, prefs: Prefs) {
    Page(b.title, onBack) {
        Text(b.producer, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Option("BASIC (FREE DOWNLOAD)", "Download the MP3 and use it for free on all platforms including Spotify & Apple Music. Production credit must be given to ChiefOfStaffz. Free use is limited: once your song hits 100k streams on any one platform (Spotify, Apple Music, or YouTube Music), you must get a lease from the producer.", false, onBasic)
        Text("Need the WAV file or an unlimited lease?", fontWeight = FontWeight.Bold)
        Text("Send the producer a message and you will get a reply.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MessageForm(b, prefs, "Message to the producer")
    }
}

@Composable
fun ExclScreen(b: Beat, onBack: () -> Unit, prefs: Prefs) {
    Page(b.title, onBack) {
        Text(b.producer, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("This is an exclusive beat. Send the producer a message to ask about exclusive rights.")
        Text("Message the producer", fontWeight = FontWeight.Bold)
        MessageForm(b, prefs, "Message to the producer")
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
fun SettingsScreen(theme: String, setTheme: (String) -> Unit, auto: Boolean, setAuto: (Boolean) -> Unit, notify: Boolean, setNotify: (Boolean) -> Unit, favCount: Int, clearFavs: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Page("Settings", onBack) {
        Text("Theme", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (k, v) ->
                FilterChip(theme == k, { setTheme(k) }, { Text(v) })
            }
        }
        Text("System follows your phone’s light or dark mode.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Notifications", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("New beats every Friday, 6 PM", Modifier.weight(1f))
            Switch(notify, setNotify)
        }
        Text("Playback", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Autoplay next beat", Modifier.weight(1f))
            Switch(auto, setAuto)
        }
        Text("Favourites", fontWeight = FontWeight.Bold)
        OutlinedButton({ if (favCount > 0) { clearFavs(); Toast.makeText(ctx, "Favourites cleared", Toast.LENGTH_SHORT).show() } }) { Text("Clear my favourites ($favCount)") }
        Text("Support us", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ shareApp(ctx) }) { Text("Share app") }
            OutlinedButton({ rateApp(ctx) }) { Text("Rate app") }
        }
        Text("Settings are saved on this device.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
