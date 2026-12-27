package com.devcoderama.clipincome

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.max

// Palet tema. Warna dibaca lewat state global supaya ganti tema langsung
// me-recompose semua layar tanpa refactor besar.
data class Palette(
    val name: String,
    val primary: Color,
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val dark: Boolean,
)

val Themes = listOf(
    Palette("Biru iSpend", Color(0xFF0A6CFF), Color(0xFFD6E7FF), Color(0xFFF0F6FF), Color(0xFF0B1E3A), Color(0xFF4A6488), false),
    Palette("Gelap", Color(0xFF4D9FFF), Color(0xFF0E1116), Color(0xFF1A1F27), Color(0xFFF2F5F9), Color(0xFF9AA4B2), true),
    Palette("Sakura", Color(0xFFFF4D8D), Color(0xFFFFD3E4), Color(0xFFFFEFF5), Color(0xFF3A0F22), Color(0xFF8F5570), false),
    Palette("Ungu", Color(0xFF7C3AED), Color(0xFFE2D4FF), Color(0xFFF2EBFF), Color(0xFF241047), Color(0xFF65548C), false),
    Palette("Emerald", Color(0xFF059669), Color(0xFFC6F0DC), Color(0xFFE9F8F0), Color(0xFF07301F), Color(0xFF4E7A63), false),
    Palette("Sunset", Color(0xFFF97316), Color(0xFFFFDFC2), Color(0xFFFFF0E0), Color(0xFF3A1D05), Color(0xFF8F6A4A), false),
    Palette("Merah", Color(0xFFDC2626), Color(0xFFF9CDCD), Color(0xFFFFECEC), Color(0xFF3A0D0D), Color(0xFF8F5A5A), false),
    Palette("Hitam Emas", Color(0xFFD4AF37), Color(0xFF0A0A0A), Color(0xFF1C1C1C), Color(0xFFF5EFE0), Color(0xFFA39B8A), true),
)

var currentPalette by mutableStateOf(Themes[0])
var wallpaperBitmap by mutableStateOf<android.graphics.Bitmap?>(null)
/** Wallpaper gelap? Teks otomatis putih; wallpaper terang -> teks hitam. */
var wallpaperDark by mutableStateOf(true)

/** Hitung rata-rata kecerahan wallpaper (sampling grid) buat warna teks. */
fun setWallpaper(bitmap: android.graphics.Bitmap?) {
    wallpaperBitmap = bitmap
    if (bitmap == null) return
    var sum = 0.0
    var count = 0
    val stepX = maxOf(1, bitmap.width / 24)
    val stepY = maxOf(1, bitmap.height / 24)
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            val px = bitmap.getPixel(x, y)
            sum += 0.2126 * android.graphics.Color.red(px) +
                0.7152 * android.graphics.Color.green(px) +
                0.0722 * android.graphics.Color.blue(px)
            count++
            x += stepX
        }
        y += stepY
    }
    wallpaperDark = count == 0 || (sum / count) < 128.0
}
var useWallpaper by mutableStateOf(false)
data class TargetItem(
    val id: String,
    var name: String,
    var price: Long,
    var dateText: String,
    var manual: Long,
    var imageFile: String?,
)

var targets by mutableStateOf<List<TargetItem>>(emptyList())

fun saveTargets(context: android.content.Context) {
    val arr = org.json.JSONArray()
    for (t in targets) {
        arr.put(org.json.JSONObject().apply {
            put("id", t.id); put("name", t.name); put("price", t.price)
            put("date", t.dateText); put("manual", t.manual)
            put("image", t.imageFile ?: org.json.JSONObject.NULL)
        })
    }
    context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
        .edit().putString("targets_json", arr.toString()).apply()
    // Tersimpan per user lewat API/database (cache lokal tetap jalan
    // bila tabel belum dibuat / offline).
    Thread { runCatching { Api.saveTargets(arr) } }.start()
}

/** Refresh data sesudah video dihapus dari popup detail; di-set root ke load(). */
private var onVideoDeletedRefresh: (() -> Unit)? = null

// Mode tandai (pilih beberapa buat hapus massal, Rams 27 Des 2026):
// tekan lama satu video -> mode aktif + video itu tercentang; tap
// baris lain = centang/lepas. State global seperti palet tema
// supaya semua daftar video (Beranda/Belum Submit/detail Channel)
// berbagi mode yang sama tanpa refactor parameter ke mana-mana.
private var selectionMode by mutableStateOf(false)
private var selectedVideoKeys by mutableStateOf<Set<String>>(emptySet())
/** Kunci video yang sedang tampil di layar aktif (buat Pilih semua). */
private var selectionVisibleKeys by mutableStateOf<List<String>>(emptyList())

/** Kunci hapus satu baris: videoId, cadangan URL (server parse ID). */
private fun ReportRow.deleteKey(): String =
    (videoId ?: videoUrl).trim()

private fun exitSelectionMode() {
    selectionMode = false
    selectedVideoKeys = emptySet()
}

private fun toggleSelected(key: String) {
    if (key.isBlank()) return
    selectedVideoKeys =
        if (key in selectedVideoKeys) selectedVideoKeys - key
        else selectedVideoKeys + key
}

/** Tekan lama: masuk mode tandai (langsung centang) / keluar mode. */
private fun longPressSelection(key: String) {
    if (selectionMode) {
        exitSelectionMode()
    } else if (key.isNotBlank()) {
        selectionMode = true
        selectedVideoKeys = setOf(key)
    }
}

private val Blue get() = currentPalette.primary
private val Bg get() = if (useWallpaper && wallpaperBitmap != null) Color.Transparent else currentPalette.bg
private val Ink
    get() = if (GlassActive) {
        if (wallpaperDark) Color.White else Color(0xFF101418)
    } else {
        currentPalette.ink
    }
private val Muted
    get() = if (GlassActive) {
        if (wallpaperDark) Color.White.copy(alpha = 0.78f)
        else Color(0xFF101418).copy(alpha = 0.68f)
    } else {
        currentPalette.muted
    }
private val Green = Color(0xFF12B76A)
private val Amber = Color(0xFFF79009)
private val CardWhite
    get() = if (useWallpaper && wallpaperBitmap != null) {
        if (wallpaperDark) Color.Black.copy(alpha = 0.38f)
        else Color.White.copy(alpha = 0.45f)
    } else {
        currentPalette.surface
    }

/** Efek kaca: aktif hanya saat wallpaper custom menyala (Rams 25 Des 2026). */
private val GlassActive get() = useWallpaper && wallpaperBitmap != null
/** Kartu hero biru jadi kaca transparan di atas wallpaper. */
private val HeroCard get() = if (GlassActive) Blue.copy(alpha = 0.38f) else Blue
/** Garis tepi kaca tipis supaya kartu tetap terbaca di wallpaper ramai. */
private val GlassBorder
    get() = if (GlassActive) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
    } else {
        null
    }

/** Warna popup/dialog: gelap saat wallpaper gelap / tema gelap (Rams 25 Des). */
private val DialogSurface
    get() = if ((GlassActive && wallpaperDark) || (!GlassActive && currentPalette.dark)) {
        Color(0xFF1A1F27)
    } else {
        currentPalette.surface
    }

private val CategoryColors = listOf(
    Color(0xFF0A6CFF), Color(0xFF12B76A), Color(0xFFF79009), Color(0xFF9B5DE5),
    Color(0xFFF15BB5), Color(0xFF00BBF9), Color(0xFFFEE440), Color(0xFFEF476F),
    Color(0xFF06D6A0), Color(0xFF118AB2),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Report crash otomatis ke /api/crash (antre offline bila perlu).
        CrashReporter.install(applicationContext)
        // Tema fullscreen edge-to-edge: latar/wallpaper memenuhi layar,
        // konten memakai inset aman dari Scaffold.
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = currentPalette.primary,
                    background = currentPalette.bg,
                    surface = currentPalette.surface,
                    onBackground = Ink,
                    onSurface = Ink,
                    onSurfaceVariant = Muted,
                    onPrimary = Color.White,
                    surfaceContainer = DialogSurface,
                    surfaceContainerHigh = DialogSurface,
                    surfaceContainerHighest = DialogSurface,
                    surfaceVariant = DialogSurface,
                )
            ) {
                // Teks tanpa warna eksplisit ikut warna ink tema (putih di tema gelap).
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides Ink
                ) {
                    ClipIncomeApp()
                }
            }
        }
    }
}

/** Decode gambar wallpaper dengan downsample (maks ~1440px) anti-OOM. */
fun decodeWallpaper(bytes: ByteArray): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 2560) sample *= 2
    return BitmapFactory.decodeByteArray(
        bytes, 0, bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    )
}

val Platforms = listOf(
    Triple("konten.com", "https://konten.com/clipper-analytic", "Analitik + pendapatan konten.com"),
    Triple("Ternak Klip", "https://app.ternakklip.com", "Campaign Ternak Klip"),
)

/** WebView platform dengan sesi cookie persisten (tidak pernah di-clear). */
fun makePlatformWebView(context: android.content.Context): android.webkit.WebView {
    val wv = android.webkit.WebView(context)
    return wv.apply {
        setBackgroundColor(android.graphics.Color.WHITE)
        setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.setSupportMultipleWindows(true)
        // Viewport mobile nyata: tanpa ini SPA bisa render layout desktop
        // ter-zoom-out / kartu lazy tidak pernah masuk viewport.
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.textZoom = 100
        settings.setSupportZoom(true)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        // Matikan force-dark: halaman tampil apa adanya, tidak gelap/blur
        // karena darkening otomatis WebView.
        runCatching {
            if (androidx.webkit.WebViewFeature.isFeatureSupported(
                    androidx.webkit.WebViewFeature.FORCE_DARK)) {
                androidx.webkit.WebSettingsCompat.setForceDark(
                    settings, androidx.webkit.WebSettingsCompat.FORCE_DARK_OFF)
            }
            if (androidx.webkit.WebViewFeature.isFeatureSupported(
                    androidx.webkit.WebViewFeature.ALGORITHMIC_DARKENING)) {
                androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(
                    settings, false)
            }
        }
        android.webkit.CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, true)
        }
        webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onCreateWindow(
                view: android.webkit.WebView?, isDialog: Boolean,
                isUserGesture: Boolean, resultMsg: android.os.Message?,
            ): Boolean {
                // Popup OAuth dibuka di WebView yang sama.
                val transport = resultMsg?.obj as?
                    android.webkit.WebView.WebViewTransport ?: return false
                transport.webView = wv
                resultMsg.sendToTarget()
                return true
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipIncomeApp() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
        currentPalette = Themes.firstOrNull { it.name == prefs.getString("theme", null) } ?: Themes[0]
        useWallpaper = prefs.getBoolean("use_wallpaper", false)
        val targetsJson = prefs.getString("targets_json", null)
        targets = if (targetsJson != null) {
            val arr = org.json.JSONArray(targetsJson)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TargetItem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    price = o.getLong("price"),
                    dateText = o.getString("date"),
                    manual = o.optLong("manual", 0L),
                    imageFile = if (o.isNull("image")) null else o.getString("image"),
                )
            }
        } else {
            // User baru: target kosong. Tidak ada target bawaan.
            emptyList()
        }
        val file = java.io.File(context.filesDir, "wallpaper.jpg")
        if (file.exists()) {
            setWallpaper(runCatching { decodeWallpaper(file.readBytes()) }.getOrNull())
        }
    }
    var data by remember { mutableStateOf<ClipData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    // Gerbang token (perintah Rams): token divalidasi ke API saat aplikasi
    // dibuka dan saat disimpan. Belum ada token / token salah (401) ->
    // aplikasi dikunci di halaman simpan token, tab lain tidak ditampilkan.
    // Token benar -> masuk Beranda.
    val hasToken = remember {
        !context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
            .getString("api_token", "").isNullOrBlank()
    }
    // null = belum terverifikasi, true = token benar, false = terkunci.
    var tokenValid by remember { mutableStateOf<Boolean?>(if (hasToken) null else false) }
    var tokenError by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var selectedChannel by remember { mutableStateOf<String?>(null) }
    // Sub-halaman di dalam tab Lainnya: null = menu, "target", "pengaturan", "akun".
    var lainnyaPage by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true
        error = null
        // Tampilkan data cache terakhir dulu (bila ada) sambil fetch
        // data terbaru di background — UI tidak menunggu jaringan.
        if (data == null) {
            val prefs0 = context.getSharedPreferences(
                "clipincome", android.content.Context.MODE_PRIVATE)
            val cached = prefs0.getString("data_cache_json", null)
            if (!cached.isNullOrBlank() &&
                !prefs0.getString("api_token", "").isNullOrBlank()
            ) {
                runCatching { data = Api.parse(cached) }
            }
        }
        Thread {
            try {
                Api.token = context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE).getString("api_token", "") ?: ""
                if (Api.token.isBlank()) throw TokenInvalidException()
                val fetched = Api.fetch()
                // Simpan body terakhir buat cache tampilan berikutnya.
                Api.lastRawBody?.let { raw ->
                    context.getSharedPreferences("clipincome",
                        android.content.Context.MODE_PRIVATE)
                        .edit().putString("data_cache_json", raw).apply()
                }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    // Target dari database per user menimpa cache lokal.
                    fetched.targetsJson?.let { tj ->
                        runCatching {
                            val arr = org.json.JSONArray(tj)
                            targets = List(arr.length()) { i ->
                                val o = arr.getJSONObject(i)
                                TargetItem(o.getString("id"), o.getString("name"),
                                    o.getLong("price"), o.getString("date"),
                                    o.optLong("manual", 0L),
                                    if (o.isNull("image")) null else o.optString("image").ifBlank { null })
                            }
                            context.getSharedPreferences("clipincome",
                                android.content.Context.MODE_PRIVATE)
                                .edit().putString("targets_json", tj).apply()
                        }
                    }
                    data = fetched
                    loading = false
                    if (tokenValid != true) {
                        // Baru lolos validasi: masuk Beranda.
                        tab = 0
                        selectedChannel = null
                        lainnyaPage = null
                    }
                    tokenValid = true
                    tokenError = null
                }
            } catch (e: TokenInvalidException) {
                val blank = Api.token.isBlank()
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    loading = false
                    data = null
                    context.getSharedPreferences("clipincome",
                        android.content.Context.MODE_PRIVATE)
                        .edit().remove("data_cache_json").apply()
                    tokenValid = false
                    // Token kosong = belum diisi, bukan "salah".
                    tokenError = if (blank) null else "Token akses salah"
                }
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    error = e.message ?: "Gagal memuat data"
                    loading = false
                    // Gagal jaringan/server bukan token salah: bila token
                    // belum pernah terverifikasi, tetap di halaman token
                    // dengan pesan gagal + tombol coba lagi.
                    if (tokenValid == null) {
                        tokenValid = false
                        tokenError = "Gagal memeriksa token: ${e.message ?: "tidak ada koneksi"}"
                    }
                }
            }
        }.start()
    }

    LaunchedEffect(Unit) { load() }
    // Popup detail video (dari layar mana pun) refresh lewat sini
    // sesudah video berhasil dihapus dari aplikasi.
    onVideoDeletedRefresh = { load() }
    // Popup update + izin notifikasi hanya sesudah token valid.
    UpdateCheckPopup(enabled = tokenValid == true)
    if (tokenValid == true) NotificationSetup()
    LaunchedEffect(data) {
        data?.let { d ->
            if (tokenValid == true) {
                Thread { checkSubmitReadyNotifications(context, d) }.start()
            }
        }
    }

    // ---- Mesin sinkron platform (konten.com / Ternak Klip) ----
    // WebView per platform dipakai bersama login + sinkron tersembunyi;
    // sesi cookie persisten di storage aplikasi (bertahan sesudah update,
    // signer sama; tidak pernah clear cookie/cache).
    val prefs = remember {
        context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    }
    val webViews = remember { mutableMapOf<String, android.webkit.WebView>() }
    var syncing by remember { mutableStateOf<Set<String>>(emptySet()) }
    var syncQueue by remember { mutableStateOf<List<String>>(emptyList()) }
    var syncStatus by remember { mutableStateOf<String?>(null) }
    // Progres sinkron buat overlay persenan: target tahap nyata +
    // label tahap; angka tampil dianimasikan naik di antara tahap,
    // mentok 99% sampai benar-benar selesai lalu 100%.
    var syncTarget by remember { mutableIntStateOf(0) }
    var syncStage by remember { mutableStateOf("") }
    var syncBackground by remember { mutableStateOf(true) }
    // Sinkron gagal terakhir (platform + pesan) buat banner + coba lagi.
    var syncFailed by remember { mutableStateOf<Pair<String, String>?>(null) }
    var connectedTick by remember { mutableIntStateOf(0) }
    // Referensi maju: finishSync (antrean) memanggil syncPlatform yang
    // didefinisikan sesudahnya.
    var startSync: (String) -> Unit = {}

    fun finishSync(name: String, msg: String, ok: Boolean) {
        syncing = syncing - name
        syncStatus = msg
        syncFailed = if (ok) null else name to msg
        if (ok) load()
        // Antrean: satu platform sekali jalan supaya WebView sinkron
        // selalu ukuran layar nyata (tidak bertumpuk/rebutan parent).
        val next = syncQueue.firstOrNull()
        if (next != null) {
            syncQueue = syncQueue.drop(1)
            startSync(next)
        }
    }

    // Sinkron selalu di background: UI tetap bisa dipakai, progres
    // tampil sebagai banner animasi loading di bawah, bukan overlay
    // layar penuh yang memblokir.
    fun syncPlatform(name: String, background: Boolean = true) {
        if (name in syncing || name in syncQueue) return
        if (syncing.isNotEmpty()) {
            syncQueue = syncQueue + name
            return
        }
        val url = Platforms.first { it.first == name }.second
        syncBackground = true
        syncFailed = null
        syncing = syncing + name
        syncTarget = 5
        syncStage = "Menyiapkan sesi…"
        syncStatus = "Menyinkronkan $name…"
        // WebView sinkron ukuran layar nyata di belakang overlay loading
        // (lihat bawah) — BUKAN 1dp: SPA + IntersectionObserver butuh
        // viewport sungguhan supaya kartu lazy ter-render.
        // Polling scrape + scroll bertahap maks 45 detik.
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var deadline = System.currentTimeMillis() + 45_000
        var payoutPhase = false
        var apiPhase = name == "konten.com" || name == "Ternak Klip"
        var apiStarted = false
        var tokenTries = 0
        var tokenHuntInFlight = false
        var scrapePolls = 0
        var analyticResult: ScrapeResult? = null
        var lastDebug = "belum ada hasil scrape"
        var bestScrape: ScrapeResult? = null
        var stablePolls = 0
        var apiError: String? = null
        var finished = false
        // Watchdog keras: apa pun yang macet (callback JS tidak pernah
        // balik, WebView tidak load, API menggantung), overlay WAJIB
        // tertutup maks 80 detik dengan error jelas + bisa coba lagi.
        val watchdog = Runnable {
            if (!finished && name in syncing) {
                finished = true
                finishSync(name,
                    "Sinkron $name gagal: timeout. " +
                        (apiError?.let { "API: $it. " } ?: "") +
                        "Scrape: $lastDebug. Tekan Sinkron buat coba lagi.", false)
            }
        }
        handler.postDelayed(watchdog, 80_000)
        fun finishOnce(msg: String, ok: Boolean) {
            if (finished) return
            finished = true
            handler.removeCallbacks(watchdog)
            if (ok) {
                syncTarget = 100
                syncStage = "Selesai"
                handler.postDelayed({ finishSync(name, msg, ok) }, 700)
                return
            }
            if (!ok) {
                // Log error sinkron buat dibaca FufUkAfa di pub_crash.
                CrashReporter.report(
                    context, "sync_error", name,
                    apiError?.substringBefore(":") ?: "sync", msg,
                    apiError,
                )
            }
            finishSync(name, msg, ok)
        }
        fun ingestAndFinish(result: ScrapeResult) {
            syncTarget = 90
            syncStage = "Menyimpan data…"
            Thread {
                val msg = runCatching {
                    Api.token = prefs.getString("api_token", "") ?: ""
                    val savedMsg = Api.ingest(result.payload)
                    check(!savedMsg.contains("belum siap", true) &&
                        !Regex("""(^|\D)0 laporan""").containsMatchIn(savedMsg)) {
                        "data tidak tersimpan di server ($savedMsg)"
                    }
                    "Sinkron $name berhasil: ${result.videoCount} video" +
                        (result.payoutText?.let { " • $it" } ?: "")
                }.getOrElse { "Sinkron $name gagal: ${it.message}" }
                handler.post { finishOnce(msg, !msg.contains("gagal")) }
            }.start()
        }
        // Sesudah API konten.com: baca kartu analitik buat koreksi
        // Budget Habis (label + est aman hanya ada di kartu itu),
        // gabung, baru ingest. Gagal/timeout membaca analitik bukan
        // alasan menggagalkan sinkron: ingest hasil API apa adanya.
        fun analyticMergeThenIngest(apiResult: ScrapeResult) {
            val wv = webViews[name]
            if (wv == null) { ingestAndFinish(apiResult); return }
            syncTarget = 70
            syncStage = "Memeriksa Budget Habis…"
            CrashReporter.report(context, "sync_debug", name, "api_shape",
                apiResult.debugText, null)
            wv.loadUrl("https://konten.com/clipper-analytic")
            var tries = 0
            var best: ScrapeResult? = null
            fun tryScrape() {
                if (finished || name !in syncing) return
                tries++
                wv.evaluateJavascript(
                    "window.scrollBy(0, Math.floor(window.innerHeight*0.8));'ok'", null)
                var cbDone = false
                handler.postDelayed({
                    if (!cbDone && !finished) {
                        if (tries >= 6) {
                            ingestAndFinish(mergeBudgetHabis(apiResult, best))
                        } else tryScrape()
                    }
                }, 3_500)
                wv.evaluateJavascript("($SCRAPE_JS)('$name')") { raw ->
                    if (cbDone || finished) return@evaluateJavascript
                    cbDone = true
                    val r = runCatching {
                        buildIngestPayload(name, raw ?: "null")
                    }.getOrNull()
                    fun habisCount(x: ScrapeResult?): Int =
                        x?.payload?.optJSONArray("reports")?.let { arr ->
                            (0 until arr.length()).count {
                                arr.getJSONObject(it).optBoolean("budget_habis", false)
                            }
                        } ?: 0
                    // Terbaik = kartu Budget Habis terbanyak (bukan
                    // videoCount: kartu syn_* dulu dibuang sehingga
                    // best selalu null dan merge tidak pernah jalan).
                    if (r != null && (habisCount(r) > habisCount(best) ||
                            (habisCount(r) == habisCount(best) &&
                                r.videoCount > (best?.videoCount ?: 0)))) best = r
                    val habis = best?.payload?.optJSONArray("reports")?.let { arr ->
                        (0 until arr.length()).any {
                            arr.getJSONObject(it).optBoolean("budget_habis", false)
                        }
                    } ?: false
                    if (tries >= 6 || (habis && tries >= 3)) {
                        CrashReporter.report(context, "sync_debug", name,
                            "analytic_shape",
                            "tries=$tries best=${best?.debugText} " +
                                "videoCount=${best?.videoCount}", null)
                        ingestAndFinish(mergeBudgetHabis(apiResult, best))
                    } else {
                        handler.postDelayed({ tryScrape() }, 1_500)
                    }
                }
            }
            handler.postDelayed({ tryScrape() }, 3_000)
        }
        fun payoutInBackground(platform: String, wv: android.webkit.WebView) {
            if (platform != "konten.com") return
            handler.postDelayed({
                if (platform in syncing) return@postDelayed
                wv.loadUrl("https://konten.com/clipper-earnings")
                var tries = 0
                fun tryPayout() {
                    if (platform in syncing || tries++ > 4) return
                    wv.evaluateJavascript("($SCRAPE_JS)('$platform')") { raw ->
                        val r = runCatching {
                            buildIngestPayload(platform, raw ?: "null")
                        }.getOrNull()
                        val payout = r?.payload?.optJSONObject("payout")
                        if (payout != null) {
                            Thread {
                                runCatching {
                                    Api.token = prefs.getString("api_token", "") ?: ""
                                    Api.ingest(org.json.JSONObject()
                                        .put("reports", org.json.JSONArray())
                                        .put("payout", payout))
                                }
                                handler.post { load() }
                            }.start()
                        } else handler.postDelayed({ tryPayout() }, 2_000)
                    }
                }
                handler.postDelayed({ tryPayout() }, 2_500)
            }, 1_500)
        }
        fun poll() {
            val wv = webViews[name]
            if (name !in syncing || finished) return
            if (wv == null) {
                finishOnce("Sinkron $name gagal: WebView tidak siap. " +
                    "Tekan Sinkron buat coba lagi.", false)
                return
            }
            // Jalur utama konten.com: API langsung pakai token sesi
            // WebView (cepat, tanpa baca halaman). Gagal/401 -> fallback
            // scraping halaman di bawah.
            if (apiPhase) {
                if (apiStarted || tokenHuntInFlight) return
                syncTarget = 30
                syncStage = "Mengambil token sesi…"
                // Hunt token TIDAK boleh sekali tembak 300 ms sesudah
                // loadUrl: halaman belum jadi (about:blank), localStorage
                // kena SecurityError, token kosong, API pasti 401 dan
                // sinkron jatuh ke scrape halaman ~45 dtk (nyangkut
                // 70-80%). Ulangi hunt tiap 1 dtk maks 12x sampai token
                // beneran ketemu di origin platform; SPA sekalian punya
                // waktu refresh sesi kalau access token kedaluwarsa.
                tokenHuntInFlight = true
                tokenTries++
                var huntCallbackDone = false
                handler.postDelayed({
                    if (!huntCallbackDone && !finished) {
                        huntCallbackDone = true
                        tokenHuntInFlight = false
                        if (tokenTries < 12) {
                            handler.postDelayed({ poll() }, 1_000)
                        } else {
                            apiError = "tahap token: callback hunt tidak balik"
                            apiPhase = false
                            deadline = System.currentTimeMillis() + 30_000
                            wv.loadUrl(url)
                            handler.postDelayed({ poll() }, 4_000)
                        }
                    }
                }, 3_500)
                wv.evaluateJavascript(TOKEN_HUNT_JS) { raw ->
                    if (huntCallbackDone || finished) return@evaluateJavascript
                    huntCallbackDone = true
                    tokenHuntInFlight = false
                    val hunt = runCatching {
                        org.json.JSONObject(
                            org.json.JSONArray("[$raw]").getString(0))
                    }.getOrNull()
                    // optString("token") pada JSON null menghasilkan teks
                    // "null" yang lolos ifBlank lalu terkirim sebagai
                    // Bearer null -> 401. Cek isNull eksplisit.
                    val token = if (hunt == null || hunt.isNull("token")) null
                        else hunt.optString("token")
                            .takeIf { it.isNotBlank() && it != "null" }
                    val href = hunt?.optString("href") ?: ""
                    val hostOk = if (name == "konten.com")
                        href.contains("konten.com")
                    else href.contains("ternakklip.com")
                    if (token == null || !hostOk) {
                        if (tokenTries < 12) {
                            handler.postDelayed({ poll() }, 1_000)
                            return@evaluateJavascript
                        }
                        apiError = "tahap token: access_token tidak ditemukan " +
                            "sesudah $tokenTries percobaan (href: $href)"
                        apiPhase = false
                        deadline = System.currentTimeMillis() + 30_000
                        wv.loadUrl(url)
                        handler.postDelayed({ poll() }, 4_000)
                        return@evaluateJavascript
                    }
                    apiStarted = true
                    val huntDebug = hunt?.optJSONObject("debug")?.toString() ?: "tanpa debug"
                    val cookieHeader = android.webkit.CookieManager.getInstance()
                        .getCookie(url)
                    // Tahap API maks ~20 dtk native (tanpa CORS WebView).
                    syncTarget = 55
                    syncStage = "Memanggil API $name…"
                    Thread {
                        val fetched = fetchPlatformApi(name, token, cookieHeader)
                        handler.post {
                            if (finished) return@post
                            val apiResult = fetched.result
                            when {
                                apiResult != null && apiResult.videoCount > 0 &&
                                    name != "konten.com" -> ingestAndFinish(apiResult)
                                apiResult != null && apiResult.videoCount > 0 -> {
                                    // Koreksi Budget Habis dari kartu
                                    // analitik dulu, baru simpan; payout
                                    // menyusul di latar.
                                    analyticMergeThenIngest(apiResult)
                                }
                                else -> {
                                    apiError = (fetched.errorText ?: "API gagal") +
                                        " (token: $huntDebug)"
                                    apiPhase = false
                                    deadline = System.currentTimeMillis() + 30_000
                                    wv.loadUrl(url)
                                    handler.postDelayed({ poll() }, 4_000)
                                }
                            }
                        }
                    }.start()
                }
                return
            }
            if (!payoutPhase) {
                // Target naik bertahap per poll biar persen tidak
                // diam di satu angka selama scrape halaman.
                scrapePolls++
                syncTarget = maxOf(syncTarget, minOf(74, 64 + scrapePolls))
                syncStage = "Membaca halaman…"
            }
            // Scroll bertahap memicu lazy-load kartu di bawah fold.
            wv.evaluateJavascript(
                "window.scrollBy(0, Math.floor(window.innerHeight*0.8));'ok'", null)
            var scrapeCallbackDone = false
            handler.postDelayed({
                if (!scrapeCallbackDone && !finished) {
                    if (System.currentTimeMillis() > deadline) {
                        val base = analyticResult
                        if (payoutPhase && base != null) ingestAndFinish(base)
                        else finishOnce(
                            "Sinkron $name gagal: timeout membaca halaman. " +
                                (apiError?.let { "API: $it. " } ?: "") +
                                "Scrape: $lastDebug. Tekan Sinkron buat coba lagi.", false)
                    } else poll()
                }
            }, 3_500)
            wv.evaluateJavascript("($SCRAPE_JS)('$name')") { raw ->
                if (scrapeCallbackDone || finished) return@evaluateJavascript
                scrapeCallbackDone = true
                val result = runCatching { buildIngestPayload(name, raw ?: "null") }.getOrNull()
                if (result != null) lastDebug = result.debugText
                when {
                    result != null && result.loginWall && !payoutPhase -> {
                        prefs.edit().putBoolean("connected_$name", false).apply()
                        connectedTick++
                        finishOnce(
                            "Sesi $name kedaluwarsa. Login lagi di Akun Campaign.", false)
                    }
                    payoutPhase && result != null && result.payoutText != null -> {
                        // Gabung payout dari clipper-earnings ke payload analitik.
                        val base = analyticResult!!
                        result.payload.optJSONObject("payout")?.let {
                            base.payload.put("payout", it)
                        }
                        ingestAndFinish(ScrapeResult(
                            base.payload, base.videoCount, result.payoutText,
                            false, base.debugText))
                    }
                    !payoutPhase && result != null && result.videoCount > 0 &&
                        System.currentTimeMillis() < deadline &&
                        run {
                            if (result.videoCount > (bestScrape?.videoCount ?: 0)) {
                                bestScrape = result; stablePolls = 0
                            } else stablePolls++
                            stablePolls < 1
                        } -> handler.postDelayed({ poll() }, 2_000)
                    !payoutPhase && result != null &&
                        (result.videoCount > 0 || result.payoutText != null) -> {
                        val result = if ((bestScrape?.videoCount ?: 0) > result.videoCount)
                            bestScrape!! else result
                        // konten.com: payout (Bisa Dicairkan) ada di halaman
                        // earnings, bukan analitik. Ambil sekalian.
                        if (name == "konten.com" && result.videoCount > 0 &&
                            result.payload.optJSONObject("payout") == null) {
                            payoutPhase = true
                            analyticResult = result
                            deadline = System.currentTimeMillis() + 8_000
                            syncTarget = 75
                            syncStage = "Mengambil payout…"
                            syncStatus = "Menyinkronkan $name… mengambil payout…"
                            wv.loadUrl("https://konten.com/clipper-earnings")
                            handler.postDelayed({ poll() }, 3_000)
                        } else {
                            ingestAndFinish(result)
                        }
                    }
                    System.currentTimeMillis() > deadline -> {
                        val base = analyticResult
                        if (payoutPhase && base != null) {
                            // Payout gagal diambil bukan alasan menggagalkan
                            // sinkron video yang sudah terbaca.
                            ingestAndFinish(base)
                        } else {
                            finishOnce(
                                "Sinkron $name gagal: " +
                                    (apiError?.let { "API: $it. " } ?: "") +
                                    "Halaman analitik tidak terbaca (0 video). " +
                                    "$lastDebug. Tekan Sinkron buat coba lagi, " +
                                    "atau Hapus sesi lalu login ulang.", false)
                        }
                    }
                    else -> handler.postDelayed({ poll() }, 2_000)
                }
            }
        }
        handler.postDelayed({
            val wv = webViews[name]
            if (wv == null) {
                finishOnce("Sinkron $name gagal: WebView tidak siap.", false)
            } else {
                wv.onResume()
                syncTarget = 15
                syncStage = "Membuka halaman $name…"
                wv.loadUrl(url)
                handler.postDelayed({ poll() }, 300)
            }
        }, 300)
    }

    startSync = { syncPlatform(it) }

    fun syncAllConnected() {
        val connected = Platforms.map { it.first }
            .filter { prefs.getBoolean("connected_$it", false) }
        if (connected.isEmpty()) {
            syncStatus = "Belum ada platform tersambung. Sambungkan di Lainnya → Akun Campaign."
            load()
            return
        }
        connected.forEach { syncPlatform(it, background = true) }
        load()
    }

    // Buka aplikasi = baca database saja (load() di atas, cepat).
    // Sinkron konten.com/Ternak Klip HANYA saat user klik tombol
    // refresh (syncAllConnected) atau tombol Sinkron per platform —
    // perintah Rams 15 Des 2026, auto-sinkron saat buka dihapus
    // karena loading-nya lama/nyangkut di 70-80%.

    // Edge-to-edge: bar sistem transparan mengikuti tema/wallpaper,
    // ikon bar terang/gelap sesuai tema.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !currentPalette.dark
            isAppearanceLightNavigationBars = !currentPalette.dark
        }
    }

    Box(Modifier.fillMaxSize().background(currentPalette.bg)) {
        if (useWallpaper && wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        if (wallpaperDark) Color.Black.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.12f)
                    )
            )
        }
    if (tokenValid != true) {
        TokenGateScreen(
            checking = tokenValid == null || loading,
            message = tokenError,
            onSave = { load() },
        )
        return@Box
    }
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            selectedChannel != null -> selectedChannel!!
                            tab == 0 -> "Cincome"
                            tab == 1 -> "Grafik"
                            tab == 2 -> "Channel"
                            tab == 3 -> "Belum Submit"
                            lainnyaPage == "target" -> "Target"
                            lainnyaPage == "pengaturan" -> "Pengaturan"
                            lainnyaPage == "akun" -> "Akun Campaign"
                            else -> "Lainnya"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    if (selectedChannel != null) {
                        IconButton(onClick = { selectedChannel = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    } else if (tab == 4 && lainnyaPage != null) {
                        IconButton(onClick = { lainnyaPage = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                },
                actions = {
                    // Ikon refresh = sinkron semua platform tersambung
                    // (scrape analitik sesi tersimpan) + muat ulang API.
                    IconButton(onClick = { syncAllConnected() }) {
                        if (syncing.isNotEmpty() || loading) {
                            CircularProgressIndicator(
                                Modifier.size(22.dp), color = Blue, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Sinkron + muat ulang")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Bg,
                    titleContentColor = Ink,
                    actionIconContentColor = Ink,
                ),
            )
        },
        bottomBar = {
            Column {
                // Bilah mode tandai di atas navigasi, selalu kelihatan.
                SelectionActionBar()
                NavigationBar(containerColor = CardWhite) {
                NavigationBarItem(
                    selected = tab == 0 && selectedChannel == null,
                    onClick = { tab = 0; selectedChannel = null },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("Beranda") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.22f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                )
                NavigationBarItem(
                    selected = tab == 1 && selectedChannel == null,
                    onClick = { tab = 1; selectedChannel = null },
                    icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                    label = { Text("Grafik") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.22f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                )
                NavigationBarItem(
                    selected = tab == 2 || selectedChannel != null,
                    onClick = { tab = 2; selectedChannel = null },
                    icon = { Icon(Icons.Filled.SmartDisplay, contentDescription = null) },
                    label = { Text("Channel") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.22f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                )
                NavigationBarItem(
                    selected = tab == 3 && selectedChannel == null,
                    onClick = { tab = 3; selectedChannel = null },
                    icon = { Icon(Icons.Filled.HourglassEmpty, contentDescription = null) },
                    label = { Text("Submit") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.22f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                )
                NavigationBarItem(
                    selected = tab == 4 && selectedChannel == null,
                    onClick = { tab = 4; selectedChannel = null; lainnyaPage = null },
                    icon = { Icon(Icons.Filled.Menu, contentDescription = null) },
                    label = { Text("Lainnya") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.22f),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                        ),
                )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Bg)
        ) {
            when {
                // Tab Lainnya harus selalu bisa dibuka walau data belum
                // termuat: token akses, tema, dan wallpaper ada di
                // Pengaturan. Tanpa ini user baru terkunci di layar error.
                tab == 4 && selectedChannel == null -> {
                    val d = data ?: ClipData(emptyList(), emptyList(), 0L)
                    when (lainnyaPage) {
                        "target" -> TargetScreen(d)
                        "akun" -> AkunScreen(webViews, syncing, syncStatus, connectedTick, { syncPlatform(it) }) { name ->
                            connectedTick++
                            syncPlatform(name, background = true)
                        }
                        "pengaturan" -> SettingsScreen(d, loading, error, data != null) { load() }
                        else -> LainnyaScreen { lainnyaPage = it }
                    }
                }
                loading && data == null -> Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = Blue)
                    Spacer(Modifier.height(12.dp))
                    Text("Mengambil data konten.com…", color = Muted)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Data terakhir tampil begitu selesai diambil.",
                        color = Muted, fontSize = 12.sp,
                    )
                }
                error != null && data == null -> Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Gagal memuat data", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = Muted)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Isi token akses di Lainnya → Pengaturan, lalu muat ulang.",
                        color = Muted, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { load() }) { Text("Coba lagi") }
                }
                data != null -> {
                    val d = data!!
                    when {
                        selectedChannel != null ->
                            ChannelDetailScreen(d, selectedChannel!!)
                        tab == 0 -> HomeScreen(d)
                        tab == 1 -> ChartsScreen(d)
                        tab == 2 -> ChannelsScreen(d) { selectedChannel = it }
                        tab == 3 -> BelumSubmitScreen(d) { load() }
                        lainnyaPage == "target" -> TargetScreen(d)
                        lainnyaPage == "akun" -> AkunScreen(webViews, syncing, syncStatus, connectedTick, { syncPlatform(it) }) { name ->
                            connectedTick++
                            syncPlatform(name, background = true)
                        }
                        lainnyaPage == "pengaturan" -> SettingsScreen(d, loading, error, data != null) { load() }
                        else -> LainnyaScreen { lainnyaPage = it }
                    }
                }
            }
        }
    }
        // WebView sinkron UKURAN LAYAR NYATA tapi transparan (alpha 0)
        // di background: SPA butuh viewport sungguhan untuk me-render
        // kartu lazy (1dp terbukti 0 kartu di HP Rams v0.1.4), tapi UI
        // aplikasi tetap tampil + bisa dipakai selama sinkron jalan.
        syncing.forEach { name ->
            AndroidView(
                factory = { ctx ->
                    val wv = webViews[name] ?: makePlatformWebView(ctx)
                        .also { webViews[name] = it }
                    (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                    // Transparan + tidak menangkap sentuhan: UI di
                    // belakangnya tetap bisa dipakai selama sinkron.
                    wv.alpha = 0f
                    wv.isClickable = false
                    wv.isFocusable = false
                    wv
                },
                update = {
                    it.alpha = 0f
                    it.isClickable = false
                    it.isFocusable = false
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Banner loading background: animasi spinner + bar progres +
        // teks tahap. Data lama/cache tetap tampil di belakangnya.
        // Gagal: pesan jelas + tombol Coba lagi, bukan diam.
        val bannerSyncing = syncing.firstOrNull()
        if (bannerSyncing != null || syncFailed != null ||
            (loading && data != null) || (error != null && data != null)
        ) {
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardWhite)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                when {
                    bannerSyncing != null -> {
                        // Persen dianimasikan halus menuju target tahap,
                        // merayap di antara tahap (mentok 99%).
                        var shown by remember(bannerSyncing) {
                            mutableFloatStateOf(1f)
                        }
                        LaunchedEffect(syncTarget, bannerSyncing) {
                            val goal = syncTarget.toFloat()
                            while (shown < goal) {
                                shown = minOf(goal, shown + 1f)
                                kotlinx.coroutines.delay(30)
                            }
                            val creepCap = minOf(99f, goal + 12f)
                            while (syncTarget < 100 && shown < creepCap) {
                                kotlinx.coroutines.delay(900)
                                if (shown < creepCap) shown += 1f
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                Modifier.size(20.dp), color = Blue,
                                strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Mengambil data $bannerSyncing… ${shown.toInt()}%",
                                    fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                )
                                Text(
                                    syncStage.ifBlank { "Menyinkronkan di background…" },
                                    color = Muted, fontSize = 12.sp,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { shown / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Blue,
                            trackColor = Blue.copy(alpha = 0.15f),
                        )
                    }
                    syncFailed != null -> {
                        Text(
                            syncFailed!!.second,
                            fontSize = 13.sp, color = Ink,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { syncPlatform(syncFailed!!.first) }) {
                                Text("Coba lagi")
                            }
                            TextButton(onClick = {
                                syncFailed = null
                                syncStatus = null
                            }) { Text("Tutup") }
                        }
                    }
                    error != null && data != null -> {
                        Text(
                            "Gagal mengambil data terbaru: $error",
                            fontSize = 13.sp, color = Ink,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { load() }) { Text("Coba lagi") }
                            TextButton(onClick = { error = null }) {
                                Text("Tutup")
                            }
                        }
                    }
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp), color = Blue,
                            strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Mengambil data terbaru…",
                            fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        )
                    }
                }
            }
        } else if (syncStatus != null) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardWhite)
                    .clickable { syncStatus = null }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(syncStatus ?: "", fontSize = 13.sp, color = Ink)
            }
        }

    }
}

/** Halaman simpan token akses — satu-satunya layar bila token belum benar. */
@Composable
private fun TokenGateScreen(checking: Boolean, message: String?, onSave: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    }
    var tokenText by remember { mutableStateOf(prefs.getString("api_token", "") ?: "") }
    Box(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Cincome", fontWeight = FontWeight.Bold, fontSize = 26.sp, color = Ink)
            Spacer(Modifier.height(8.dp))
            Text(
                "Masukkan token akses kamu untuk memakai aplikasi ini.",
                color = Muted, fontSize = 14.sp,
            )
            Spacer(Modifier.height(20.dp))
            WhiteCard {
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it },
                    label = { Text("Token akses") },
                    singleLine = true,
                    visualTransformation =
                        androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    isError = message == "Token akses salah",
                    modifier = Modifier.fillMaxWidth(),
                )
                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(message, color = Color(0xFFD32F2F), fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = !checking && tokenText.isNotBlank(),
                    onClick = {
                        prefs.edit().putString("api_token", tokenText.trim()).apply()
                        onSave()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (checking) "Memeriksa token…" else "Simpan token")
                }
            }
        }
    }
}

/** ---------- Update aplikasi + notifikasi ambang submit (Rams 25 Des 2026) ---------- */

/** Bandingkan versi "0.2.30" > "0.2.29" per segmen angka. */
private fun isNewerVersion(latest: String, current: String): Boolean {
    fun parts(v: String) = v.filter { it.isDigit() || it == '.' }
        .split('.').mapNotNull { it.toIntOrNull() }
    val a = parts(latest); val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

private fun currentAppVersion(context: android.content.Context): String =
    runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"
    }.getOrDefault("0")

/** Ambil JSON kecil dari URL (cek update); null bila gagal. */
private fun fetchJson(url: String): org.json.JSONObject? = runCatching {
    val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    conn.setRequestProperty("User-Agent", "ClipIncome-Android")
    conn.setRequestProperty("Accept", "application/vnd.github+json")
    try {
        if (conn.responseCode !in 200..299) return@runCatching null
        org.json.JSONObject(conn.inputStream.bufferedReader().readText())
    } finally { conn.disconnect() }
}.getOrNull()

/**
 * Notifikasi video Belum Submit yang views-nya sudah mencapai ambang
 * submit (800, atau min CPM campaign bila lebih kecil). Satu video
 * hanya dinotifikasi sekali (dicatat di prefs).
 */
fun checkSubmitReadyNotifications(context: android.content.Context, data: ClipData) {
    val prefs = context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    val notified = prefs.getStringSet("notified_submit_ids", emptySet())!!.toMutableSet()
    val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE)
        as android.app.NotificationManager
    if (android.os.Build.VERSION.SDK_INT >= 26) {
        nm.createNotificationChannel(
            android.app.NotificationChannel(
                "submit_ready", "Siap submit",
                android.app.NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = "Video mencapai ambang views untuk di-submit" }
        )
    }
    var changed = false
    for (row in data.belumSubmit) {
        val id = row.videoId ?: row.videoUrl
        if (id.isBlank()) continue
        if (id in notified) continue
        val views = maxOf((row.views ?: 0).toLong(), data.ytViewsOf(row) ?: 0L)
        val threshold = minOf(800, row.minCpm ?: 800).toLong()
        if (views < threshold) continue
        val intent = android.content.Intent(
            context, MainActivity::class.java,
        ).apply { flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
            android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP }
        val pending = android.app.PendingIntent.getActivity(
            context, id.hashCode(), intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = androidx.core.app.NotificationCompat.Builder(context, "submit_ready")
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle("Siap submit: ${row.channel}")
            .setContentText(
                "${row.campaign} sudah ${formatCount(views)} views " +
                    "(ambang ${formatCount(threshold)}). Submit sekarang bre!"
            )
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(
                "${row.title}\n${row.campaign} • ${row.channel} sudah " +
                    "${formatCount(views)} views (ambang submit " +
                    "${formatCount(threshold)})."
            ))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { nm.notify(id.hashCode(), notif) }
        notified.add(id)
        changed = true
    }
    if (changed) prefs.edit().putStringSet("notified_submit_ids", notified).apply()
}

/** Cek berkala di background (30 menit) walau aplikasi tertutup. */
class SubmitCheckWorker(
    context: android.content.Context,
    params: androidx.work.WorkerParameters,
) : androidx.work.Worker(context, params) {
    override fun doWork(): Result {
        return try {
            val data = run {
                val prefs = applicationContext.getSharedPreferences(
                    "clipincome", android.content.Context.MODE_PRIVATE)
                Api.token = prefs.getString("api_token", "") ?: ""
                if (Api.token.isBlank()) throw IllegalStateException("token kosong")
                Api.fetch()
            }
            checkSubmitReadyNotifications(applicationContext, data)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

fun scheduleSubmitCheck(context: android.content.Context) {
    val request = androidx.work.PeriodicWorkRequestBuilder<SubmitCheckWorker>(
        30, java.util.concurrent.TimeUnit.MINUTES,
    ).setConstraints(
        androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()
    ).build()
    androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "submit-ready-check",
        androidx.work.ExistingPeriodicWorkPolicy.KEEP,
        request,
    )
}

/**
 * Popup "Update tersedia": cek release latest sekali per buka aplikasi.
 * Klik Update membuka browser ke halaman releases latest.
 */
@Composable
private fun UpdateCheckPopup(enabled: Boolean) {
    val context = LocalContext.current
    var update by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        Thread {
            val found = run {
                val json = fetchJson(
                    "https://api.github.com/repos/devcoderama/" +
                        "clipincome-public/releases/latest"
                )
                val latest = json?.optString("tag_name").orEmpty().removePrefix("v")
                val url = json?.optString("html_url").orEmpty().ifBlank {
                    "https://github.com/devcoderama/clipincome-public/releases/latest"
                }
                if (latest.isNotBlank() &&
                    isNewerVersion(latest, currentAppVersion(context))
                ) latest to url else null
            }
            if (found != null) {
                val prefs = context.getSharedPreferences(
                    "clipincome", android.content.Context.MODE_PRIVATE)
                val dismissed = prefs.getString("dismissed_update_version", "")
                if (found.first != dismissed) {
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        update = found
                    }
                }
            }
        }.start()
    }
    update?.let { (version, url) ->
        AlertDialog(
            onDismissRequest = { update = null },
            title = { Text("Update tersedia") },
            text = {
                Text(
                    "Versi $version sudah rilis (kamu pakai " +
                        "${currentAppVersion(context)}). Update sekarang?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    update = null
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(url),
                            )
                        )
                    }
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = {
                    context.getSharedPreferences(
                        "clipincome", android.content.Context.MODE_PRIVATE)
                        .edit().putString("dismissed_update_version", version).apply()
                    update = null
                }) { Text("Nanti") }
            },
        )
    }
}

/** Minta izin notifikasi (Android 13+) + jadwalkan cek background. */
@Composable
private fun NotificationSetup() {
    val context = LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        scheduleSubmitCheck(context)
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
    )
}

@Composable
private fun WhiteCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = GlassBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
private fun StatusChip(status: String) {
    val (bg, fg) = when {
        status.equals("Approved", true) -> Color(0xFFE6F7EE) to Color(0xFF067647)
        status.equals("Pending", true) -> Color(0xFFFFF3E0) to Color(0xFFB54708)
        status.contains("Rejected", true) || status.contains("Ditolak", true) ->
            Color(0xFFFEE4E2) to Color(0xFFB42318)
        status.contains("Ditinjau", true) -> Color(0xFFF4EBFF) to Color(0xFF6941C6)
        else -> Color(0xFFEEF1F6) to Color(0xFF344054)
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(status, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Bilah aksi mode tandai, nempel di atas navigasi bawah supaya
 * selalu kelihatan: "X dipilih" + Pilih semua + Batal + Hapus (X).
 */
@Composable
private fun SelectionActionBar() {
    if (!selectionMode) return
    val context = LocalContext.current
    var showConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val count = selectedVideoKeys.size
    BackHandler(enabled = !deleting && !showConfirm) { exitSelectionMode() }
    Column(
        Modifier
            .fillMaxWidth()
            .background(CardWhite)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$count dipilih",
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            Spacer(Modifier.weight(1f))
            TextButton(
                enabled = !deleting && selectionVisibleKeys.isNotEmpty(),
                onClick = {
                    selectedVideoKeys =
                        selectedVideoKeys + selectionVisibleKeys
                },
            ) { Text("Pilih semua") }
            TextButton(
                enabled = !deleting,
                onClick = { exitSelectionMode() },
            ) { Text("Batal") }
            Button(
                enabled = count > 0 && !deleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF04438),
                    contentColor = Color.White,
                ),
                onClick = { showConfirm = true },
            ) {
                if (deleting) {
                    CircularProgressIndicator(
                        Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Menghapus…")
                } else {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus ($count)")
                }
            }
        }
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { if (!deleting) showConfirm = false },
            title = { Text("Hapus $count video dari aplikasi?") },
            text = {
                Text(
                    "$count video akan hilang dari daftar dan tidak " +
                        "muncul lagi walau sinkron ulang. Ini tidak " +
                        "menghapus apa pun di YouTube atau konten.com."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        val keys = selectedVideoKeys.toList()
                        Thread {
                            try {
                                Api.token = context.getSharedPreferences(
                                    "clipincome",
                                    android.content.Context.MODE_PRIVATE,
                                ).getString("api_token", "") ?: ""
                                val deleted = Api.deleteReports(keys)
                                android.os.Handler(
                                    android.os.Looper.getMainLooper()
                                ).post {
                                    deleting = false
                                    showConfirm = false
                                    exitSelectionMode()
                                    android.widget.Toast.makeText(
                                        context,
                                        "$deleted video dihapus dari aplikasi",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                    onVideoDeletedRefresh?.invoke()
                                }
                            } catch (e: Exception) {
                                android.os.Handler(
                                    android.os.Looper.getMainLooper()
                                ).post {
                                    // Gagal: mode tandai + centang tetap,
                                    // biar bisa coba lagi.
                                    deleting = false
                                    showConfirm = false
                                    android.widget.Toast.makeText(
                                        context,
                                        e.message ?: "Gagal menghapus video",
                                        android.widget.Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        }.start()
                    },
                ) {
                    Text(
                        if (deleting) "Menghapus…" else "Hapus",
                        color = Color(0xFFF04438),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { showConfirm = false },
                ) { Text("Batal") }
            },
        )
    }
}

/** Centang di kiri baris video, hanya tampil saat mode tandai. */
@Composable
private fun SelectionCheckbox(row: ReportRow) {
    if (!selectionMode) return
    val key = row.deleteKey()
    Checkbox(
        checked = key.isNotBlank() && key in selectedVideoKeys,
        onCheckedChange = { toggleSelected(key) },
        colors = CheckboxDefaults.colors(checkedColor = Blue),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IncomeRow(row: ReportRow, colorIndex: Int, ytViews: Long? = null) {
    var showDetail by remember { mutableStateOf(false) }
    if (showDetail) VideoDetailDialog(row, ytViews) { showDetail = false }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    if (selectionMode) toggleSelected(row.deleteKey())
                    else showDetail = true
                },
                onLongClick = { longPressSelection(row.deleteKey()) },
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheckbox(row)
        VideoThumbnail(row)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                shortCampaign(row.campaign),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${row.channel} • cair ${formatDateShort(row.payoutDate)}",
                color = Muted,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.uploadStamp.isNotBlank()) {
                Text(
                    formatUploadStamp(row),
                    color = Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (ytViews != null || row.views != null) {
                val platformViews = row.views?.toLong()
                val delta = if (ytViews != null && platformViews != null) ytViews - platformViews else null
                Text(
                    buildString {
                        append("YT ${formatCount(ytViews)}")
                        append(" • ${row.platform.ifBlank { "platform" }} ${formatCount(platformViews)}")
                        if (delta != null && delta != 0L) {
                            append(if (delta > 0) " (+${formatCount(delta)})" else " (${formatCount(delta)})")
                        }
                        val projected = ytViews?.let { row.projectedPayout(it) }
                        if (projected != null && projected != (row.estPayout ?: 0L)) {
                            append(" → ${formatRupiah(projected)}")
                        }
                    },
                    color = Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.title.isNotBlank()) {
                Text(
                    row.title,
                    color = Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "+" + formatRupiah(row.estPayout ?: 0),
                color = Green,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            StatusChip(row.status)
            if (row.budgetHabis) {
                Spacer(Modifier.height(4.dp))
                StatusChip("Budget Habis")
            }
        }
    }
}

/**
 * Satu baris video sebagai item LazyColumn sendiri (lazy beneran,
 * key stabil di pemanggil) dengan tampilan menyatu seperti satu
 * WhiteCard: sudut membulat hanya baris pertama/terakhir.
 */
@Composable
private fun IncomeRowCard(
    row: ReportRow,
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    ytViews: Long?,
) {
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 20.dp else 0.dp,
        topEnd = if (isFirst) 20.dp else 0.dp,
        bottomStart = if (isLast) 20.dp else 0.dp,
        bottomEnd = if (isLast) 20.dp else 0.dp,
    )
    Box(
        Modifier
            .fillMaxWidth()
            .background(CardWhite, shape)
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = if (isFirst) 8.dp else 0.dp,
                bottom = if (isLast) 8.dp else 0.dp,
            )
    ) {
        IncomeRow(row, index, ytViews)
    }
}

@Composable
private fun HomeScreen(data: ClipData) {
    // Hitungan jumlah = semua Approved; uang/grafik = approved berbayar.
    val approvedCount = data.approved.size
    // approvedPaid sudah upload terbaru di atas (visibleReports);
    // agregat di-remember(data) supaya tidak filter/group ulang
    // tiap recomposition saat scroll.
    val approved = data.approvedPaid
    val today = LocalDate.now()
    val upcoming = remember(data) {
        approved.filter { (it.payoutDate ?: LocalDate.MIN) >= today }
    }
    val nextPayoutDate = remember(data) {
        upcoming.mapNotNull { it.payoutDate }.minOrNull()
    }
    val nextPayoutTotal = remember(data) {
        upcoming.filter { it.payoutDate == nextPayoutDate }
            .sumOf { it.estPayout ?: 0 }
    }
    val thisMonthComputed = remember(data) {
        approved.filter {
            val d = it.incomeDate
            d != null && d.year == today.year && d.month == today.month
        }.sumOf { it.estPayout ?: 0 }
    }
    // Bulan ini dari earnings/summary thisMonth; cadangan hitungan
    // approved bulan berjalan; jangan Rp0 bila ada data approved.
    val thisMonth = data.payout?.bulanIni?.takeIf { it > 0 }
        ?: thisMonthComputed.takeIf { it > 0 }
        ?: data.totalApproved
    // Pendapatan hari ini / minggu ini (Senin-Minggu berjalan) dari
    // tanggal status approved (cadangan tanggal laporan), bukan tanggal
    // cair yang masih di masa depan. Permintaan Rams 25 Des 2026.
    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val weekEnd = weekStart.plusDays(6)
    // Selisih proyeksi views YT yang belum masuk konten.com dihitung
    // sebagai pendapatan hari ini/minggu ini (Rams 25 Des 2026: proyeksi
    // +Rp2.633 tapi Hari ini masih Rp0).
    val projectedDelta = remember(data) {
        maxOf(0L, data.totalProjectedApproved - data.totalApproved)
    }
    val todayIncome = remember(data) {
        approved.filter { (it.statusDate ?: it.reportDate) == today }
            .sumOf { it.estPayout ?: 0 } + projectedDelta
    }
    val weekIncome = remember(data) {
        approved.filter {
            val d = it.statusDate ?: it.reportDate
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }.sumOf { it.estPayout ?: 0 } + projectedDelta
    }
    val byPlatform = remember(data) {
        approved.groupBy { it.platform.ifBlank { "lainnya" } }
            .mapValues { (_, rows) -> rows.sumOf { it.estPayout ?: 0 } }
            .entries.sortedByDescending { it.value }
    }
    val topApproved = remember(data) { approved.take(20) }
    // Video yang tampil di Beranda (semua section) buat Pilih semua.
    LaunchedEffect(data) {
        selectionVisibleKeys = (
            data.appeal.take(20) + data.pending.take(20) +
                data.rejected.take(20) + topApproved
            ).map { it.deleteKey() }.filter { it.isNotBlank() }.distinct()
    }
    val greeting = when (LocalTime.now().hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..18 -> "Selamat sore"
        else -> "Selamat malam"
    }

    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            Text(greeting, color = Muted, fontSize = 14.sp)
            Text("Penghasilan clipping", fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.height(14.dp))
            if (data.databaseBelumSiap) {
                WhiteCard {
                    Text("Database belum siap", fontWeight = FontWeight.Bold)
                    Text(
                        "Server sudah jalan, tapi database Supabase khusus " +
                            "Cincome belum dibuat, jadi data masih kosong. " +
                            "Login akun campaign tetap bisa di Lainnya → Akun Campaign.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = HeroCard),
                border = GlassBorder,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("Total approved", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Text(
                        formatRupiah(data.totalApproved),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp,
                    )
                    Text(
                        "$approvedCount video approved • ${data.pending.size} pending",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                    Text(
                        "Total views konten.com: ${formatCount(data.totalViewsKonten)}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                    if (data.totalYtViewsSubmitted > 0) {
                        val delta = data.totalYtViewsSubmitted - data.totalViewsSubmitted
                        Text(
                            "View YouTube realtime: ${formatCount(data.totalYtViewsSubmitted)}" +
                                if (delta != 0L) {
                                    " (selisih ${if (delta > 0) "+" else ""}${formatCount(delta)})"
                                } else "",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                        )
                        val projectedDelta = data.totalProjectedApproved - data.totalApproved
                        if (projectedDelta != 0L) {
                            Text(
                                "Proyeksi total (view YT masuk): " +
                                    "${formatRupiah(data.totalProjectedApproved)} " +
                                    "(${if (projectedDelta > 0) "+" else ""}${formatRupiah(projectedDelta)})",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    if (nextPayoutDate != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Cair berikutnya ${formatDate(nextPayoutDate)}: ${formatRupiah(nextPayoutTotal)}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            // Kartu pendapatan hari ini / minggu ini / total (Rams 25 Des 2026).
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Hari ini", color = Muted, fontSize = 12.sp)
                        Text(formatRupiah(todayIncome), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Minggu ini", color = Muted, fontSize = 12.sp)
                        Text(formatRupiah(weekIncome), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Bulan ini", color = Muted, fontSize = 12.sp)
                        Text(formatRupiah(thisMonth), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Total pendapatan", color = Muted, fontSize = 13.sp)
                        Text(
                            formatRupiah(data.totalApproved),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Green,
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Menunggu review", color = Muted, fontSize = 13.sp)
                        Text(
                            "${data.pending.size} video",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Menunggu banding", color = Muted, fontSize = 13.sp)
                        Text(
                            "${data.appeal.size} video",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = GlassBorder,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Video ditolak", color = Muted, fontSize = 13.sp)
                        Text(
                            "${data.rejected.size} video",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFFF04438),
                        )
                    }
                }
            }
            // Kartu bisa dicairkan (konten.com clipper-earnings) — posisi
            // permintaan Rams 13 Des: di antara kartu Bulan ini/Menunggu
            // review dan Sumber penghasilan. Data kosong -> kartu sembunyi.
            data.payout?.let { payout ->
                Spacer(Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Bisa dicairkan", color = Muted, fontSize = 13.sp)
                        Text(
                            formatRupiah(payout.bisaDicairkan),
                            color = Green,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        )
                        if (payout.sedangDiproses != null) {
                            Text(
                                "Sedang diproses ${formatRupiah(payout.sedangDiproses)} • konten.com",
                                color = Muted,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
            if (byPlatform.isNotEmpty()) {
                SectionTitle("Sumber penghasilan")
                WhiteCard {
                    val maxValue = max(1L, byPlatform.maxOf { it.value })
                    byPlatform.forEachIndexed { index, (platform, total) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(platform, fontWeight = FontWeight.SemiBold)
                            Text(formatRupiah(total), fontWeight = FontWeight.Bold, color = Green)
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEEF1F6))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(total.toFloat() / maxValue)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(CategoryColors[index % CategoryColors.size])
                            )
                        }
                        if (index < byPlatform.lastIndex) Spacer(Modifier.height(14.dp))
                    }
                }
            }
            if (data.appeal.isNotEmpty()) {
                SectionTitle("Menunggu banding (${data.appeal.size})")
                data.appeal.take(20).forEachIndexed { index, row ->
                    IncomeRowCard(
                        row, index,
                        isFirst = index == 0,
                        isLast = index == minOf(19, data.appeal.lastIndex),
                        ytViews = data.ytViewsOf(row),
                    )
                }
            }
            if (data.pending.isNotEmpty()) {
                SectionTitle("Video pending (${data.pending.size})")
                data.pending.take(20).forEachIndexed { index, row ->
                    IncomeRowCard(
                        row, index,
                        isFirst = index == 0,
                        isLast = index == minOf(19, data.pending.lastIndex),
                        ytViews = data.ytViewsOf(row),
                    )
                }
            }
            if (data.rejected.isNotEmpty()) {
                SectionTitle("Video ditolak (${data.rejected.size})")
                data.rejected.take(20).forEachIndexed { index, row ->
                    IncomeRowCard(
                        row, index,
                        isFirst = index == 0,
                        isLast = index == minOf(19, data.rejected.lastIndex),
                        ytViews = data.ytViewsOf(row),
                    )
                }
            }
            SectionTitle("Penghasilan terbaru")
        }
        if (approved.isEmpty()) {
            item {
                WhiteCard {
                    Text("Belum ada penghasilan approved", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Video yang lolos review campaign akan muncul di sini.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
            }
        } else {
            itemsIndexed(
                topApproved,
                key = { _, row -> row.videoUrl.ifBlank { row.title + row.uploadStamp } },
                contentType = { _, _ -> "income" },
            ) { index, row ->
                IncomeRowCard(
                    row, index,
                    isFirst = index == 0,
                    isLast = index == topApproved.lastIndex,
                    ytViews = data.ytViewsOf(row),
                )
            }
        }
        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun DonutChart(values: List<Pair<String, Long>>) {
    val total = values.sumOf { it.second }.coerceAtLeast(1)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(190.dp)) {
            val stroke = 34.dp.toPx()
            var start = -90f
            values.forEachIndexed { index, (_, value) ->
                val sweep = 360f * value / total
                drawArc(
                    color = CategoryColors[index % CategoryColors.size],
                    startAngle = start,
                    sweepAngle = sweep.coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Proyeksi YT realtime", color = Muted, fontSize = 12.sp)
            Text(formatRupiah(total), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        }
    }
}

@Composable
private fun ChartsScreen(data: ClipData) {
    LaunchedEffect(Unit) { selectionVisibleKeys = emptyList() }
    // Grafik uang: approved berbayar saja (est Rp0 tidak bikin
    // campaign/tanggal cair Rp0 palsu).
    val approved = data.approvedPaid
    // Pasangan (sekarang di platform, proyeksi view YT realtime).
    fun pair(rows: List<ReportRow>) =
        rows.sumOf { it.estPayout ?: 0 } to rows.sumOf { data.projectedOf(it) }
    val byCampaign = remember(data) {
        approved.groupBy { shortCampaign(it.campaign) }
            .mapValues { (_, rows) -> pair(rows) }
            .entries.sortedByDescending { it.value.second }
    }
    // Per tanggal cair: payout_date bila ada, cadangan approved_at
    // (status_date) lalu tanggal submit — jangan kosong bila ada approved.
    val byPayout = remember(data) {
        approved.map { row ->
                (row.payoutDate ?: row.statusDate ?: row.reportDate
                    ?: java.time.LocalDate.now()) to row
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, rows) -> pair(rows) }
            .entries.sortedBy { it.key }
            .takeLast(7)
    }
    val byChannel = remember(data) {
        approved.groupBy { it.channel }
            .mapValues { (_, rows) -> pair(rows) }
            .entries.sortedByDescending { it.value.second }
    }

    @Composable
    fun AmountPair(current: Long, projected: Long) {
        Column(horizontalAlignment = Alignment.End) {
            Text(formatRupiah(current), fontWeight = FontWeight.Bold)
            if (projected != current) {
                Text(
                    "→ ${formatRupiah(projected)} (${if (projected > current) "+" else ""}${formatRupiah(projected - current)})",
                    color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    var showAllCampaigns by remember { mutableStateOf(false) }
    var showAllChannels by remember { mutableStateOf(false) }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            SectionTitle("Per campaign")
            WhiteCard {
                if (byCampaign.isEmpty()) {
                    Text("Belum ada data approved", color = Muted)
                } else {
                    DonutChart(byCampaign.map { it.key to it.value.second })
                    Spacer(Modifier.height(16.dp))
                    val total = byCampaign.sumOf { it.value.second }.coerceAtLeast(1)
                    (if (showAllCampaigns) byCampaign else byCampaign.take(5))
                        .forEachIndexed { index, (campaign, values) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(CategoryColors[index % CategoryColors.size])
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "${campaignEmoji(campaign)} $campaign",
                                Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${values.second * 100 / total}%",
                                color = Muted,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            AmountPair(values.first, values.second)
                        }
                    }
                }
            }
            if (byCampaign.size > 5) {
                TextButton(onClick = { showAllCampaigns = !showAllCampaigns }) {
                    Text(
                        if (showAllCampaigns) "Sembunyikan"
                        else "Lihat selengkapnya (${byCampaign.size - 5} lainnya)"
                    )
                }
            }
            SectionTitle("Per tanggal cair (7 terakhir)")
            WhiteCard {
                if (byPayout.isEmpty()) {
                    Text("Belum ada jadwal cair", color = Muted)
                } else {
                    val maxValue = max(1L, byPayout.maxOf { it.value.second })
                    byPayout.forEach { (date, values) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(formatDate(date), fontWeight = FontWeight.SemiBold)
                            AmountPair(values.first, values.second)
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEEF1F6))
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(values.second.toFloat() / maxValue)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Blue)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }
            SectionTitle("Channel teratas")
            WhiteCard {
                if (byChannel.isEmpty()) {
                    Text("Belum ada data approved", color = Muted)
                } else {
                    (if (showAllChannels) byChannel else byChannel.take(5))
                        .forEachIndexed { index, (channel, values) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${index + 1}", color = Muted, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(12.dp))
                            Text(channel.removePrefix("@"), Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            AmountPair(values.first, values.second)
                        }
                    }
                }
            }
            if (byChannel.size > 5) {
                TextButton(onClick = { showAllChannels = !showAllChannels }) {
                    Text(
                        if (showAllChannels) "Sembunyikan"
                        else "Lihat selengkapnya (${byChannel.size - 5} lainnya)"
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PendingProgress(row: ReportRow, ytViews: Long?) {
    // Bar persenan video pending: views vs ambang min, kayak Belum Submit.
    val ambang = row.minCpm ?: return
    if (ambang <= 0) return
    val views = ytViews ?: (row.views ?: 0).toLong()
    val progress = (views.toFloat() / ambang).coerceIn(0f, 1f)
    Spacer(Modifier.height(6.dp))
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        color = Blue,
        trackColor = Blue.copy(alpha = 0.15f),
    )
    Text(
        "${formatCount(views)} / ${formatCount(ambang.toLong())} views • ${(progress * 100).toInt()}% dari ambang",
        color = Muted, fontSize = 12.sp,
    )
}

/** Muat bitmap dari daftar URL cadangan (thumbnail: hq -> mq -> default).
 *  Rams 25 Des 2026: thumbnail tidak muncul karena satu URL gagal =
 *  placeholder selamanya. Sekarang tiap URL dicoba 2x dengan UA browser,
 *  redirect diikuti, status HTTP dicek, decode dari byte array. */
private fun loadBitmapFrom(urls: List<String>): android.graphics.Bitmap? {
    for (url in urls.distinct().filter { it.isNotBlank() }) {
        repeat(2) {
            val bmp = runCatching {
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 15_000
                conn.readTimeout = 20_000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                        "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
                )
                conn.setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.isEmpty()) null
                    else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (bmp != null) return bmp
        }
    }
    return null
}

/** URL thumbnail cadangan dari yang paling tajam ke paling aman. */
private fun thumbnailUrls(videoId: String): List<String> = listOf(
    "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
    "https://i.ytimg.com/vi/$videoId/mqdefault.jpg",
    "https://i.ytimg.com/vi/$videoId/sddefault.jpg",
    "https://i.ytimg.com/vi/$videoId/default.jpg",
)

@Composable
private fun VideoThumbnail(
    row: ReportRow,
    modifier: Modifier = Modifier.size(width = 54.dp, height = 72.dp),
) {
    // Thumbnail video: ytimg dari video_id, cadangan emoji campaign.
    var bitmap by remember(row.videoId) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(row.videoId, row.thumbnailUrl) {
        val id = row.videoId ?: return@LaunchedEffect
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadBitmapFrom(listOf(row.thumbnailUrl) + thumbnailUrls(id))
        }
    }
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Blue.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Thumbnail video",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        } else {
            Text(campaignEmoji(row.campaign), fontSize = 22.sp)
        }
    }
}

/** Bitmap dari URL lazy; null selama loading/gagal. */
@Composable
private fun rememberBitmap(url: String?): android.graphics.Bitmap? {
    var bitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNullOrBlank()) return@LaunchedEffect
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadBitmapFrom(listOf(url))
        }
    }
    return bitmap
}

/** Detail video lazy per videoId (cache di data.kt); null selama loading/gagal. */
@Composable
private fun rememberVideoDetail(videoId: String?): Pair<VideoDetail?, Boolean> {
    var detail by remember(videoId) { mutableStateOf<VideoDetail?>(null) }
    var loading by remember(videoId) { mutableStateOf(videoId != null) }
    LaunchedEffect(videoId) {
        if (videoId == null) {
            loading = false
            return@LaunchedEffect
        }
        Thread {
            val fetched = runCatching { fetchVideoDetail(videoId) }.getOrNull()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                detail = fetched
                loading = false
            }
        }.start()
    }
    return detail to loading
}

/** Komentar video lazy per videoId; null selama loading/gagal. */
@Composable
private fun rememberVideoComments(videoId: String?): Pair<List<VideoComment>?, Boolean> {
    var comments by remember(videoId) { mutableStateOf<List<VideoComment>?>(null) }
    var loading by remember(videoId) { mutableStateOf(videoId != null) }
    LaunchedEffect(videoId) {
        if (videoId == null) {
            loading = false
            return@LaunchedEffect
        }
        Thread {
            val fetched = runCatching { fetchVideoComments(videoId) }.getOrNull()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                comments = fetched
                loading = false
            }
        }.start()
    }
    return comments to loading
}

/**
 * Satu baris komentar: avatar, penulis (+badge Channel), waktu, teks,
 * like/reply. Balasan (isReply) avatarnya lebih kecil; indent diatur
 * pemanggil supaya menjorok di bawah komentar induk.
 */
@Composable
private fun CommentRow(comment: VideoComment, isReply: Boolean = false) {
    val bitmap = rememberBitmap(comment.avatarUrl)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = if (isReply) 6.dp else 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(if (isReply) 24.dp else 32.dp)
                .clip(CircleShape)
                .background(Blue.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    comment.author.trim().removePrefix("@")
                        .firstOrNull()?.uppercase() ?: "?",
                    color = Blue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    comment.author,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (comment.isCreator) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Blue.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "Channel",
                            color = Blue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (comment.publishedTime.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(comment.publishedTime, color = Muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(comment.text, fontSize = 13.sp)
            val meta = listOfNotNull(
                comment.likeText?.let { "👍 $it" },
                if (isReply) null else comment.replyText?.let { "💬 $it" },
            )
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(meta.joinToString("  •  "), color = Muted, fontSize = 11.sp)
            }
        }
    }
}

/**
 * Blok info popup detail: baris views YT vs platform + selisih +
 * proyeksi (sama persis format daftar, tapi TANPA ellipsis — di daftar
 * baris ini kepotong), est payout, dan tanggal cair. Rams 15 Des:
 * info yang kepotong di daftar harus kelihatan penuh di popup.
 */
@Composable
private fun VideoInfoBlock(row: ReportRow, ytViews: Long?) {
    if (ytViews != null || row.views != null) {
        val platformViews = row.views?.toLong()
        val delta = if (ytViews != null && platformViews != null) {
            ytViews - platformViews
        } else {
            null
        }
        Spacer(Modifier.height(6.dp))
        Text(
            buildString {
                append("YT ${formatCount(ytViews)}")
                append(" • ${row.platform.ifBlank { "platform" }} ${formatCount(platformViews)}")
                if (delta != null && delta != 0L) {
                    append(
                        if (delta > 0) " (+${formatCount(delta)})"
                        else " (${formatCount(delta)})"
                    )
                }
                val projected = ytViews?.let { row.projectedPayout(it) }
                if (projected != null && projected != (row.estPayout ?: 0L)) {
                    append(" → ${formatRupiah(projected)}")
                }
            },
            color = Muted,
            fontSize = 13.sp,
        )
    }
    val meta = listOfNotNull(
        (row.estPayout ?: 0).takeIf { it > 0 }?.let { "+" + formatRupiah(it) },
        row.payoutDate?.let { "cair ${formatDateShort(it)}" },
    )
    if (meta.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(meta.joinToString(" • "), color = Green, fontSize = 13.sp)
    }
}

/**
 * Popup detail video seperti ClipIncome private: thumbnail, avatar +
 * channel, judul, info views/payout, deskripsi, hashtag, tag,
 * komentar + reply bersarang.
 * Detail diambil dari InnerTube di background; selama loading judul +
 * thumbnail dari data laporan tetap tampil.
 */
@Composable
private fun VideoDetailDialog(
    row: ReportRow,
    ytViews: Long? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val (detail, loading) = rememberVideoDetail(row.videoId)
    val description = detail?.description?.ifBlank { null }
        ?: row.description.ifBlank { null }
    val hashtags = detail?.hashtags?.takeIf { it.isNotEmpty() }
        ?: Regex("#[\\p{L}\\p{N}_]+").findAll(description ?: "")
            .map { it.value }.distinct().toList()
    val avatarBitmap = rememberBitmap(detail?.avatarUrl)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            if (row.videoUrl.isNotBlank()) {
                Button(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(row.videoUrl))
                        )
                    }
                }) { Text("Buka di YouTube") }
            }
        },
        dismissButton = {
            // Hapus di baris tombol bawah, sebelah kiri Tutup, supaya
            // selalu kelihatan tanpa scroll komentar (Rams 27 Des 2026).
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !deleting,
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = Color(0xFFF04438),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (deleting) "Menghapus…" else "Hapus",
                        color = Color(0xFFF04438),
                    )
                }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        title = null,
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                VideoThumbnail(
                    row,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Blue.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                row.channel.trim().removePrefix("@")
                                    .firstOrNull()?.uppercase() ?: "?",
                                color = Blue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            detail?.channelTitle?.ifBlank { null } ?: row.channel,
                            color = Ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${shortCampaign(row.campaign)} • ${formatUploadDateTime(row)}",
                            color = Muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusChip(row.status)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    row.title.ifBlank { row.campaign },
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                VideoInfoBlock(row, ytViews)
                if (row.isPending) PendingProgress(row, ytViews)
                if (row.status.contains("Rejected", true) ||
                    row.status.contains("Ditolak", true) ||
                    row.status.contains("Need Action", true) ||
                    row.status.contains("Ditinjau", true)
                ) {
                    Spacer(Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFF04438).copy(alpha = 0.14f)
                        ),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                "Alasan ditolak",
                                color = Color(0xFFF04438),
                                fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                row.reason.ifBlank {
                                    "Alasan tidak ditampilkan di data aplikasi — " +
                                        "cek detail video ini di konten.com, " +
                                        "lalu sinkron ulang."
                                },
                                color = Ink, fontSize = 13.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                when {
                    loading && description == null ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                Modifier.size(18.dp), color = Blue,
                                strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Memuat detail video…",
                                color = Muted, fontSize = 13.sp,
                            )
                        }
                    description != null -> {
                        Text(
                            "Deskripsi",
                            color = Ink,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(description, color = Ink, fontSize = 13.sp)
                    }
                    row.videoId == null -> Text(
                        "Deskripsi belum ada — sinkron ulang buat mengambilnya.",
                        color = Muted, fontSize = 13.sp,
                    )
                    else -> Text(
                        "Detail gagal dimuat. Judul dan thumbnail tetap bisa " +
                            "dibuka lewat tombol Buka di YouTube.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
                if (hashtags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Hashtag",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hashtags.joinToString(" "),
                        color = Blue, fontSize = 13.sp,
                    )
                }
                // Tag dari keywords InnerTube player; kosong (bot-check /
                // video memang tanpa tag) -> bagian tag disembunyikan,
                // hashtag di atas tetap tampil.
                val displayTags = detail?.tags
                    ?.joinToString(", ")?.takeIf { it.isNotBlank() }
                if (displayTags != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Tag",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(displayTags, color = Muted, fontSize = 13.sp)
                }
                if (row.videoId != null) {
                    Spacer(Modifier.height(16.dp))
                    val (comments, commentsLoading) =
                        rememberVideoComments(row.videoId)
                    Text(
                        "Komentar" + if (!comments.isNullOrEmpty()) {
                            " (${comments.size})"
                        } else {
                            ""
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    when {
                        commentsLoading ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    Modifier.size(16.dp), color = Blue,
                                    strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Memuat komentar…",
                                    color = Muted, fontSize = 13.sp,
                                )
                            }
                        comments == null -> Text(
                            "Komentar gagal dimuat.",
                            color = Muted, fontSize = 13.sp,
                        )
                        comments.isEmpty() -> Text(
                            "Belum ada komentar.",
                            color = Muted, fontSize = 13.sp,
                        )
                        else -> comments.forEach { comment ->
                            CommentRow(comment)
                            comment.replies.forEach { reply ->
                                Box(Modifier.padding(start = 40.dp)) {
                                    CommentRow(reply, isReply = true)
                                }
                            }
                        }
                    }
                }
            }
        },
    )
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteConfirm = false },
            title = { Text("Hapus video ini dari aplikasi?") },
            text = {
                Text(
                    "Video akan hilang dari daftar dan tidak muncul lagi " +
                        "walau sinkron ulang. Ini tidak menghapus apa pun " +
                        "di YouTube atau konten.com."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        Thread {
                            try {
                                Api.token = context.getSharedPreferences(
                                    "clipincome",
                                    android.content.Context.MODE_PRIVATE,
                                ).getString("api_token", "") ?: ""
                                Api.deleteReport(row.videoId ?: row.videoUrl)
                                android.os.Handler(
                                    android.os.Looper.getMainLooper()
                                ).post {
                                    deleting = false
                                    showDeleteConfirm = false
                                    android.widget.Toast.makeText(
                                        context,
                                        "Video dihapus dari aplikasi",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                    onDismiss()
                                    onVideoDeletedRefresh?.invoke()
                                }
                            } catch (e: Exception) {
                                android.os.Handler(
                                    android.os.Looper.getMainLooper()
                                ).post {
                                    deleting = false
                                    android.widget.Toast.makeText(
                                        context,
                                        e.message ?: "Gagal menghapus video",
                                        android.widget.Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        }.start()
                    },
                ) {
                    Text(
                        if (deleting) "Menghapus…" else "Hapus",
                        color = Color(0xFFF04438),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { showDeleteConfirm = false },
                ) { Text("Batal") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BelumSubmitScreen(data: ClipData, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val rows = data.belumSubmit
    LaunchedEffect(data) {
        selectionVisibleKeys =
            rows.map { it.deleteKey() }.filter { it.isNotBlank() }.distinct()
    }
    var showTrackPage by remember { mutableStateOf(false) }
    var trackMsg by remember { mutableStateOf<String?>(null) }
    var detailRow by remember { mutableStateOf<ReportRow?>(null) }
    detailRow?.let { VideoDetailDialog(it, data.ytViewsOf(it)) { detailRow = null } }
    if (showTrackPage) {
        TrackVideoPage(
            onBack = { showTrackPage = false },
            onDone = { msg ->
                showTrackPage = false
                trackMsg = msg
                if (msg.startsWith("Video dipantau")) onRefresh()
            },
        )
        return
    }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SectionTitle("Belum di-submit") }
                IconButton(onClick = { showTrackPage = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Pantau video via URL", tint = Blue)
                }
            }
            Text(
                "${rows.size} video sudah upload, menunggu views mencapai ambang submit",
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (rows.isEmpty()) {
            item {
                WhiteCard {
                    Text(
                        "Semua video sudah di-submit",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tidak ada video yang menunggu submit saat ini.",
                        color = Muted,
                        fontSize = 13.sp,
                    )
                }
            }
        }
        items(
            rows,
            key = { it.videoUrl.ifBlank { it.title + it.uploadStamp } },
            contentType = { "belum-submit" },
        ) { row ->
            val ytViews = data.ytViewsOf(row)
            val views = ytViews ?: (row.views ?: 0).toLong()
            val ambang = row.minCpm
            val progress = if (ambang != null && ambang > 0) {
                (views.toFloat() / ambang).coerceIn(0f, 1f)
            } else null
            val siap = ambang != null && views >= ambang
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .combinedClickable(
                        onClick = {
                            if (selectionMode) toggleSelected(row.deleteKey())
                            else detailRow = row
                        },
                        onLongClick = { longPressSelection(row.deleteKey()) },
                    ),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SelectionCheckbox(row)
                        VideoThumbnail(row)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.title.ifBlank { row.campaign },
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${row.channel} • ${row.campaign}" +
                                    if (row.uploadStamp.isNotBlank()) {
                                        " • ${formatUploadStamp(row)}"
                                    } else "",
                                color = Muted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${formatCount(views)} views" +
                                if (ytViews != null) " (YT realtime)" else "",
                            fontWeight = FontWeight.ExtraBold,
                            color = if (siap) Green else Blue,
                        )
                        Text(
                            when {
                                ambang == null -> row.status
                                siap -> "Siap submit ✓"
                                ambang != null && views >= ambang * 0.8 -> "ambang ${formatCount(ambang.toLong())} • Early ≥80% ✓"
                                else -> "ambang ${formatCount(ambang.toLong())}"
                            },
                            color = if (siap || (ambang != null && views >= ambang * 0.8)) Green else Muted,
                            fontSize = 13.sp,
                            fontWeight = if (siap) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                    if (progress != null) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (siap) Green else Blue,
                            trackColor = Blue.copy(alpha = 0.15f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${(progress * 100).toInt()}% dari ambang submit",
                            color = Muted,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
        trackMsg?.let { msg ->
            item { Text(msg, color = Muted, fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)) }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TrackVideoPage(onBack: () -> Unit, onDone: (String) -> Unit) {
    val context = LocalContext.current
    var urlText by remember { mutableStateOf("") }
    var campaignText by remember { mutableStateOf("") }
    var minText by remember { mutableStateOf("1000") }
    var busy by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Text("Pantau video via URL", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Video yang belum di-submit dipantau views-nya sampai mencapai ambang.",
            color = Muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(urlText, { urlText = it }, label = { Text("URL YouTube") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(campaignText, { campaignText = it },
            label = { Text("Campaign") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(minText, { minText = it },
            label = { Text("Ambang min CPM (views)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Button(
            enabled = urlText.isNotBlank() && !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                busy = true
                val ctx = context
                Thread {
                    Api.token = ctx.getSharedPreferences("clipincome",
                        android.content.Context.MODE_PRIVATE)
                        .getString("api_token", "") ?: ""
                    val msg = runCatching {
                        Api.track(urlText.trim(), campaignText.trim(),
                            minText.toIntOrNull() ?: 1000)
                        "Video dipantau, muncul di daftar Belum Submit."
                    }.getOrElse { it.message ?: "Gagal memantau video" }
                    android.os.Handler(android.os.Looper.getMainLooper()).post { onDone(msg) }
                }.start()
            },
        ) { Text(if (busy) "Memantau…" else "Pantau") }
    }
}

@Composable
private fun LainnyaScreen(onOpen: (String) -> Unit) {
    LaunchedEffect(Unit) { selectionVisibleKeys = emptyList() }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        SectionTitle("Lainnya")
        listOf(
            Triple("target", "Target", "Target tabungan & progresnya"),
            Triple("akun", "Akun Campaign", "Sambungkan akun konten.com + Ternak Klip"),
            Triple("pengaturan", "Pengaturan", "Tema, wallpaper, dan data aplikasi"),
        ).forEach { (page, title, subtitle) ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onOpen(page) },
            ) {
                Row(
                    Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Blue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (page) {
                                "target" -> Icons.Filled.Star
                                "akun" -> Icons.Filled.Person
                                else -> Icons.Filled.Settings
                            },
                            contentDescription = null,
                            tint = Blue,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold)
                        Text(subtitle, color = Muted, fontSize = 13.sp)
                    }
                    Text("›", color = Muted, fontSize = 22.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ChannelAvatar(data: ClipData, handle: String) {
    val url = data.channelAvatarOf(handle)
    var bitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                java.net.URL(url).openStream()
                    .use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(Blue.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Foto profil channel",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        } else {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Blue)
        }
    }
}

@Composable
private fun ChannelsScreen(data: ClipData, onOpen: (String) -> Unit) {
    LaunchedEffect(Unit) { selectionVisibleKeys = emptyList() }
    val totals = remember(data) {
        data.approved.groupBy { it.channel }
            .mapValues { (_, rows) -> rows.sumOf { it.estPayout ?: 0 } }
    }
    val pendingByChannel = remember(data) { data.pending.groupBy { it.channel } }
    // Semua channel dari laporan tampil (termasuk yang videonya baru
    // Belum Submit/Rejected atau channel-nya fallback) — dulu hanya
    // approved+pending, channel lain tidak muncul di daftar.
    val names = remember(data) {
        (data.channels.map { it.name } +
            data.visibleReports.map { it.channel }).distinct()
            .sortedByDescending { totals[it] ?: 0 }
    }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            SectionTitle("Semua channel")
            Text(
                "Total views video submit: ${formatCount(data.totalViewsSubmitted)} • " +
                    "Total subs: ${formatCount(
                        data.totalSubs.takeIf { it > 0 }
                            ?: data.channels.sumOf { (it.totalSubs ?: 0).toLong() })}",
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        items(names, key = { it }, contentType = { "channel" }) { name ->
            val channel = data.channels.firstOrNull { it.name == name }
            val videos = data.videoCountByChannel[name] ?: 0
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onOpen(name) },
            ) {
                Row(
                    Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelAvatar(data, name)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (name == CHANNEL_TIDAK_DIKETAHUI) name
                            else data.channelNameOf(name) + " • @" +
                                name.removePrefix("@"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOfNotNull(
                                "$videos video tercatat",
                                pendingByChannel[name]?.size?.let { "$it pending" },
                                (data.channelSubsOf(name)
                                    ?: channel?.totalSubs?.toLong())
                                    ?.let { "${formatCount(it)} subs" },
                                data.viewsSubmittedOf(name).takeIf { it > 0 }
                                    ?.let { "${formatCount(it)} views" },
                            ).joinToString(" • "),
                            color = Muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            formatRupiah(totals[name] ?: 0),
                            fontWeight = FontWeight.ExtraBold,
                            color = if ((totals[name] ?: 0) > 0) Green else Muted,
                        )
                        // Label jujur: channel pending-saja/Rp0 jangan
                        // dilabeli "approved".
                        val approvedHere = data.approvedCountByChannel[name] ?: 0
                        val pendingHere = pendingByChannel[name]?.size ?: 0
                        Text(
                            when {
                                approvedHere > 0 && pendingHere > 0 ->
                                    "approved • $pendingHere pending"
                                approvedHere > 0 -> "approved"
                                pendingHere > 0 -> "$pendingHere pending"
                                else -> "belum submit"
                            },
                            color = if (pendingHere > 0 && approvedHere == 0) {
                                Amber
                            } else if (pendingHere > 0) Amber else Muted,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelDetailScreen(data: ClipData, channelName: String) {
    var detailRow by remember { mutableStateOf<ReportRow?>(null) }
    detailRow?.let { VideoDetailDialog(it, data.ytViewsOf(it)) { detailRow = null } }
    // visibleReports sudah upload terbaru di atas; filter mewarisi.
    val rows = remember(data, channelName) { data.reportsOfChannel(channelName) }
    LaunchedEffect(rows) {
        selectionVisibleKeys =
            rows.map { it.deleteKey() }.filter { it.isNotBlank() }.distinct()
    }
    val approved = remember(rows) { rows.filter { it.isApproved } }
    val pendingHere = remember(rows) { rows.count { it.isPending } }
    val channel = data.channels.firstOrNull { it.name == channelName }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (GlassActive) Blue.copy(alpha = 0.38f) else Blue
                ),
                border = GlassBorder,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        channel?.handle?.ifBlank { channelName } ?: channelName,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                    )
                    Text(
                        formatRupiah(approved.sumOf { it.estPayout ?: 0 }),
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                    )
                    Text(
                        "${approved.size} approved • $pendingHere pending • ${rows.size} video tercatat",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                    val subsHere = data.channelSubsOf(channelName)
                        ?: channel?.totalSubs?.toLong()
                    if (subsHere != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Subs ${formatCount(subsHere)} • " +
                                "Views video submit ${formatCount(data.viewsSubmittedOf(channelName))}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            SectionTitle("Video di channel ini")
        }
        if (rows.isEmpty()) {
            item { WhiteCard { Text("Belum ada video tercatat", color = Muted) } }
        } else {
            itemsIndexed(
                rows,
                key = { _, row -> row.videoUrl.ifBlank { row.title + row.uploadStamp } },
                contentType = { _, _ -> "income" },
            ) { index, row ->
                val shape = RoundedCornerShape(
                    topStart = if (index == 0) 20.dp else 0.dp,
                    topEnd = if (index == 0) 20.dp else 0.dp,
                    bottomStart = if (index == rows.lastIndex) 20.dp else 0.dp,
                    bottomEnd = if (index == rows.lastIndex) 20.dp else 0.dp,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(CardWhite, shape)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = if (index == 0) 8.dp else 0.dp,
                            bottom = if (index == rows.lastIndex) 8.dp else 0.dp,
                        )
                ) {
                        if ((row.estPayout ?: 0) > 0) {
                            IncomeRow(row, index, data.ytViewsOf(row))
                        } else {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) {
                                                toggleSelected(row.deleteKey())
                                            } else {
                                                detailRow = row
                                            }
                                        },
                                        onLongClick = {
                                            longPressSelection(row.deleteKey())
                                        },
                                    )
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SelectionCheckbox(row)
                                VideoThumbnail(row)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(shortCampaign(row.campaign), fontWeight = FontWeight.SemiBold,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (row.uploadStamp.isNotBlank()) {
                                        Text(
                                            formatUploadStamp(row),
                                            color = Muted, fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        "${formatDateShort(row.reportDate)} • ${row.platform.ifBlank { "platform" }} ${formatCount(row.views?.toLong())}" +
                                            (data.ytViewsOf(row)?.let { " • YT ${formatCount(it)}" } ?: ""),
                                        color = Muted, fontSize = 13.sp,
                                    )
                                    if (row.isPending) {
                                        PendingProgress(row, data.ytViewsOf(row))
                                    }
                                }
                                StatusChip(row.status.ifBlank { "-" })
                            }
                        }
                }
            }
        }
        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun SettingsScreen(
    data: ClipData,
    loadLoading: Boolean,
    loadError: String?,
    hasData: Boolean,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    }
    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                if (bytes != null) {
                    val file = java.io.File(context.filesDir, "wallpaper.jpg")
                    file.writeBytes(bytes)
                    setWallpaper(decodeWallpaper(bytes))
                    useWallpaper = true
                    prefs.edit().putBoolean("use_wallpaper", true).apply()
                }
            }
        }
    }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            SectionTitle("Tema")
            WhiteCard {
                Themes.chunked(2).forEach { rowThemes ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowThemes.forEach { theme ->
                            val selected = currentPalette.name == theme.name
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(theme.bg)
                                    .clickable {
                                        currentPalette = theme
                                        prefs.edit().putString("theme", theme.name).apply()
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(theme.primary)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        theme.name,
                                        color = theme.ink,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                    )
                                    if (selected) {
                                        Spacer(Modifier.width(6.dp))
                                        Text("✓", color = theme.primary, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                        if (rowThemes.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            SectionTitle("Wallpaper custom")
            WhiteCard {
                Text(
                    "Pasang gambar apa pun dari galeri HP lu jadi latar aplikasi. " +
                        "Kartu dibuat agak transparan biar gambarnya tetap kelihatan.",
                    color = Muted, fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { wallpaperPicker.launch("image/*") }) {
                        Text(if (wallpaperBitmap == null) "Pilih gambar" else "Ganti gambar")
                    }
                    if (wallpaperBitmap != null) {
                        Button(onClick = {
                            useWallpaper = !useWallpaper
                            prefs.edit().putBoolean("use_wallpaper", useWallpaper).apply()
                        }) {
                            Text(if (useWallpaper) "Matikan" else "Nyalakan")
                        }
                        Button(onClick = {
                            java.io.File(context.filesDir, "wallpaper.jpg").delete()
                            setWallpaper(null)
                            useWallpaper = false
                            prefs.edit().putBoolean("use_wallpaper", false).apply()
                        }) {
                            Text("Hapus")
                        }
                    }
                }
                if (wallpaperBitmap != null) {
                    Spacer(Modifier.height(12.dp))
                    Image(
                        bitmap = wallpaperBitmap!!.asImageBitmap(),
                        contentDescription = "Wallpaper terpasang",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
            }
            SectionTitle("Data")
            WhiteCard {
                var tokenText by remember {
                    mutableStateOf(prefs.getString("api_token", "") ?: "")
                }
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it },
                    label = { Text("Token akses") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                var tokenSaved by remember { mutableStateOf(false) }
                Button(
                    enabled = !loadLoading && tokenText.isNotBlank(),
                    onClick = {
                        prefs.edit().putString("api_token", tokenText.trim()).apply()
                        tokenSaved = true
                        android.widget.Toast.makeText(
                            context, "Token tersimpan, memuat data…",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                        onRefresh()
                    },
                ) {
                    Text(if (loadLoading) "Memuat data…" else "Simpan token + muat ulang")
                }
                // Status muat WAJIB tampil di sini: tanpa ini klik tombol
                // tampak tidak berfungsi saat API gagal (mis. database
                // belum siap), karena layar error hanya ada di tab lain.
                when {
                    loadLoading -> {
                        Spacer(Modifier.height(8.dp))
                        Text("Memuat data dari server…", color = Muted, fontSize = 13.sp)
                    }
                    loadError != null -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Token tersimpan, tapi data gagal dimuat: $loadError",
                            color = Color(0xFFD32F2F), fontSize = 13.sp,
                        )
                    }
                    tokenSaved && hasData -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Token tersimpan, data berhasil dimuat.",
                            color = Color(0xFF2E7D32), fontSize = 13.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "${data.reports.size} baris laporan • ${data.channels.size} channel",
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Muat ulang data")
                }
            }
            SectionTitle("Tentang")
            WhiteCard {
                Text("Cincome ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                Text(
                    "Catatan penghasilan clipping konten.com + Ternak Klip. " +
                        "Tampilan mengikuti referensi iSpend; data dari API Cincome.",
                    color = Muted, fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}



@Composable
private fun TargetScreen(data: ClipData) {
    val context = LocalContext.current
    // null = daftar, "new" = tambah, selain itu id target yang diedit
    var editing by remember { mutableStateOf<String?>(null) }
    var addMoneyFor by remember { mutableStateOf<TargetItem?>(null) }
    var deleteFor by remember { mutableStateOf<TargetItem?>(null) }

    if (editing != null) {
        TargetFormScreen(
            existing = targets.firstOrNull { it.id == editing },
            onBack = { editing = null },
            onSaved = { editing = null },
        )
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Target tabungan", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            IconButton(onClick = { editing = "new" }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah target", tint = Blue)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (targets.isEmpty()) {
            WhiteCard {
                Text("Belum ada target. Ketuk ikon + buat nambah.", color = Muted)
            }
        }
        for (t in targets) {
            val collected = data.totalProjectedApproved + t.manual
            val remaining = (t.price - collected).coerceAtLeast(0)
            val targetDate = runCatching { LocalDate.parse(t.dateText) }
                .getOrDefault(LocalDate.of(2027, 3, 20))
            val daysLeft = java.time.temporal.ChronoUnit.DAYS
                .between(LocalDate.now(), targetDate).coerceAtLeast(1)
            val pct = if (t.price > 0) collected * 100.0 / t.price else 0.0
            val bmp = remember(t.imageFile, t.id) {
                t.imageFile?.let { name ->
                    val f = java.io.File(context.filesDir, name)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }
            }
            WhiteCard {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(200.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(t.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        String.format(java.util.Locale("in", "ID"), "%.1f%%", pct),
                        fontWeight = FontWeight.Bold, color = Green, fontSize = 18.sp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth().height(12.dp)
                        .clip(RoundedCornerShape(50)).background(Color(0xFFEEF1F6))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(
                                if (t.price > 0)
                                    (collected.toFloat() / t.price).coerceIn(0f, 1f)
                                else 0f
                            )
                            .height(12.dp).clip(RoundedCornerShape(50)).background(Green)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "${formatRupiah(collected)} dari ${formatRupiah(t.price)}",
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Kurang ${formatRupiah(remaining)}", color = Muted, fontSize = 13.sp)
                Text(
                    "Dari clipping ${formatRupiah(data.totalProjectedApproved)}" +
                        " + manual ${formatRupiah(t.manual)}",
                    color = Muted, fontSize = 13.sp,
                )
                Text(
                    "$daysLeft hari lagi (${t.dateText})" +
                        " • perlu ${formatRupiah(remaining / daysLeft)}/hari",
                    color = Muted, fontSize = 13.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { addMoneyFor = t }) {
                        Icon(
                            Icons.Filled.Savings,
                            contentDescription = "Tambah tabungan manual",
                            tint = Green,
                        )
                    }
                    IconButton(onClick = { editing = t.id }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit target", tint = Blue)
                    }
                    IconButton(onClick = { deleteFor = t }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Hapus target",
                            tint = Color(0xFFF04438),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(10.dp))
    }

    addMoneyFor?.let { t ->
        var amount by remember(t.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addMoneyFor = null },
            title = { Text("Tambah tabungan") },
            text = {
                Column {
                    Text(t.name, color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val add = amount.toLongOrNull() ?: 0L
                    if (add > 0) {
                        targets = targets.map {
                            if (it.id == t.id) it.copy(manual = it.manual + add) else it
                        }
                        saveTargets(context)
                    }
                    addMoneyFor = null
                }) { Text("Tambahkan") }
            },
            dismissButton = {
                TextButton(onClick = { addMoneyFor = null }) { Text("Batal") }
            },
        )
    }

    deleteFor?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            title = { Text("Hapus target?") },
            text = { Text("\"${t.name}\" akan dihapus dari daftar target.") },
            confirmButton = {
                TextButton(onClick = {
                    t.imageFile?.let { java.io.File(context.filesDir, it).delete() }
                    targets = targets.filter { it.id != t.id }
                    saveTargets(context)
                    deleteFor = null
                }) { Text("Hapus", color = Color(0xFFF04438)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteFor = null }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun TargetFormScreen(
    existing: TargetItem?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val id = remember { existing?.id ?: System.currentTimeMillis().toString() }
    var nameInput by remember { mutableStateOf(existing?.name ?: "") }
    var priceInput by remember {
        mutableStateOf(existing?.price?.toString() ?: "")
    }
    var dateInput by remember { mutableStateOf(existing?.dateText ?: "2027-03-20") }
    var manualInput by remember {
        mutableStateOf((existing?.manual ?: 0L).toString())
    }
    var imageFile by remember { mutableStateOf(existing?.imageFile) }
    var bmp by remember {
        mutableStateOf(
            existing?.imageFile?.let { name ->
                val f = java.io.File(context.filesDir, name)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
        )
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)!!.readBytes()
                val fileName = "target_$id.jpg"
                java.io.File(context.filesDir, fileName).writeBytes(bytes)
                imageFile = fileName
                bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                )
            }
            Text(
                if (existing == null) "Target baru" else "Edit target",
                fontWeight = FontWeight.Bold, fontSize = 18.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        WhiteCard {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.height(12.dp))
            }
            Row {
                IconButton(onClick = { imagePicker.launch("image/*") }) {
                    Icon(
                        Icons.Filled.Image,
                        contentDescription = "Pilih gambar",
                        tint = Blue,
                    )
                }
                if (bmp != null) {
                    IconButton(onClick = {
                        imageFile?.let { java.io.File(context.filesDir, it).delete() }
                        imageFile = null
                        bmp = null
                    }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Hapus gambar",
                            tint = Color(0xFFF04438),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Nama target") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = priceInput,
                onValueChange = { priceInput = it.filter { c -> c.isDigit() } },
                label = { Text("Harga target (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                label = { Text("Tanggal target (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = manualInput,
                onValueChange = { manualInput = it.filter { c -> c.isDigit() } },
                label = { Text("Tabungan manual terkumpul (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val item = TargetItem(
                        id = id,
                        name = nameInput.ifBlank { "Target" },
                        price = priceInput.toLongOrNull()?.takeIf { it > 0 } ?: 0L,
                        dateText = if (runCatching { LocalDate.parse(dateInput) }.isSuccess)
                            dateInput else "2027-03-20",
                        manual = manualInput.toLongOrNull() ?: 0L,
                        imageFile = imageFile,
                    )
                    targets = if (existing == null) targets + item
                    else targets.map { if (it.id == id) item else it }
                    saveTargets(context)
                    onSaved()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Simpan") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// Deteksi login berhasil dari URL akhir WebView. Halaman OAuth perantara
// (Google/Apple) bukan sukses. Aturan konservatif per platform; pola
// Ternak Klip pola umum dashboard.
private fun isLoginSuccess(platform: String, url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val u = url.lowercase()
    if (u.contains("accounts.google.com") || u.contains("appleid.apple.com")) return false
    val uri = runCatching { android.net.Uri.parse(u) }.getOrNull() ?: return false
    val host = uri.host ?: return false
    val path = uri.path ?: "/"
    val authPage = listOf("/login", "/signin", "/sign-in", "/signup", "/register", "/auth", "/masuk", "/daftar")
        .any { path.startsWith(it) }
    if (authPage) return false
    return when (platform) {
        "konten.com" -> host.endsWith("konten.com") &&
            (path.startsWith("/clipper-") || path.startsWith("/dashboard"))
        "Ternak Klip" -> host == "app.ternakklip.com" &&
            (path == "/" || listOf("/dashboard", "/campaign", "/connected", "/earning", "/profile", "/home")
                .any { path.startsWith(it) })
        else -> false
    }
}

@Composable
private fun AkunScreen(
    webViews: MutableMap<String, android.webkit.WebView>,
    syncing: Set<String>,
    syncStatus: String?,
    connectedTick: Int,
    onSync: (String) -> Unit,
    onConnected: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    }
    var platform by remember { mutableStateOf<String?>(null) }
    // Auto-close HANYA alur login pertama (belum tersambung -> berhasil).
    // Sudah tersambung + klik Buka: WebView tetap terbuka sampai ditutup user.
    var autoCloseOnLogin by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var localTick by remember { mutableIntStateOf(0) }

    // Hapus sesi platform ini saja: cookie domain platform + storage
    // origin platform. Cookie accounts.google.com TIDAK disentuh, jadi
    // login Google sekali tetap bisa dipakai konten.com + Ternak Klip
    // (satu cookie jar WebView aplikasi yang sama).
    fun clearSession(name: String, url: String) {
        val cm = android.webkit.CookieManager.getInstance()
        val domains = if (name == "konten.com")
            listOf("konten.com", ".konten.com", "gateway.konten.com", "auth.konten.com")
        else listOf("app.ternakklip.com", "ternakklip.com", ".ternakklip.com")
        val origins = if (name == "konten.com")
            listOf("https://konten.com", "https://gateway.konten.com")
        else listOf("https://app.ternakklip.com")
        origins.forEach { origin ->
            val cookieHeader = cm.getCookie(origin)
            cookieHeader?.split(";")?.forEach { part ->
                val cname = part.substringBefore("=").trim()
                if (cname.isNotEmpty()) {
                    domains.forEach { d ->
                        cm.setCookie(origin,
                            "$cname=; Domain=$d; Path=/; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
                    }
                    cm.setCookie(origin,
                        "$cname=; Path=/; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
                }
            }
            android.webkit.WebStorage.getInstance().deleteOrigin(origin)
        }
        // Bersihkan localStorage/sessionStorage origin platform di WebView.
        webViews[name]?.let { wv ->
            wv.loadUrl(url)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                wv.evaluateJavascript(
                    "try{localStorage.clear()}catch(e){};" +
                        "try{sessionStorage.clear()}catch(e){};'ok'", null)
                wv.stopLoading()
            }, 2_500)
        }
        cm.flush()
        prefs.edit().putBoolean("connected_$name", false).apply()
        localTick++
        status = "Sesi $name dihapus. Login lagi pakai Google yang sama " +
            "(sesi Google tidak ikut terhapus)."
    }

    fun markConnected(name: String) {
        prefs.edit().putBoolean("connected_$name", true).apply()
        android.webkit.CookieManager.getInstance().flush()
        status = "$name tersambung \u2713 Langsung sinkron otomatis\u2026"
        platform = null
        onConnected(name)
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        SectionTitle("Sambungkan akun")
        Text(
            "Login pakai akunmu sendiri di dalam aplikasi. Login dibuka " +
                "layar penuh seperti tab baru; sesudah login berhasil kamu " +
                "otomatis kembali ke sini dan data langsung sinkron sendiri. " +
                "Sesi tersimpan di HP ini (bertahan sesudah aplikasi update), " +
                "tidak dikirim ke server. Sinkron langsung ke API platform " +
                "pakai token sesi itu. Sesi Google dipakai bersama " +
                "konten.com + Ternak Klip. Hapus sesi hanya menghapus " +
                "sesi platform itu, bukan sesi Google.",
            color = Muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        Platforms.forEach { (name, url, desc) ->
            val connected = remember(connectedTick, localTick) { prefs.getBoolean("connected_$name", false) }
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (connected) Text("Tersambung \u2713", color = Green, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold)
                }
                Text(desc, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Buka dikunci saat sinkron: WebView yang sama tidak
                    // boleh direbut Dialog + overlay sinkron bersamaan
                    // (penyebab halaman gelap/blur + scrape 0 kartu).
                    Button(
                        enabled = name !in syncing,
                        onClick = {
                            autoCloseOnLogin = !connected
                            platform = name
                        },
                    ) {
                        Text(if (connected) "Buka" else "Login / Buka")
                    }
                    OutlinedButton(
                        enabled = name !in syncing,
                        onClick = { onSync(name) },
                    ) {
                        Text(if (name in syncing) "Menyinkronkan\u2026" else "Sinkron")
                    }
                    TextButton(
                        enabled = name !in syncing,
                        onClick = { clearSession(name, url) },
                    ) {
                        Text("Hapus sesi", color = Color(0xFFF04438))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        (status ?: syncStatus)?.let {
            WhiteCard { Text(it, fontSize = 13.sp) }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(16.dp))
    }

    // WebView layar penuh seperti tab aplikasi baru, tetap di aplikasi
    // yang sama. Login pertama berhasil -> otomatis kembali + sinkron.
    // Klik Buka saat sudah tersambung -> tetap terbuka sampai ditutup user.
    val open = Platforms.firstOrNull { it.first == platform }
    if (open != null) {
        val (name, url, _) = open
        Dialog(
            onDismissRequest = { platform = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(Modifier.fillMaxSize().background(CardWhite)) {
                Row(
                    Modifier.fillMaxWidth().background(Bg)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        val wv = webViews[name]
                        if (wv != null && wv.canGoBack()) wv.goBack() else platform = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Bold)
                        Text(
                            if (autoCloseOnLogin)
                                "Login di sini, sesudah berhasil otomatis kembali"
                            else "Halaman $name",
                            color = Muted, fontSize = 12.sp,
                        )
                    }
                    TextButton(onClick = { platform = null }) { Text("Tutup") }
                }
                AndroidView(
                    factory = { ctx ->
                        val wv = webViews[name] ?: makePlatformWebView(ctx)
                            .also { webViews[name] = it }
                        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                        wv.apply {
                            // WebView yang sama dipakai sinkron background
                            // (alpha 0): login manual harus terlihat lagi.
                            alpha = 1f
                            isClickable = true
                            isFocusable = true
                            webViewClient = object : android.webkit.WebViewClient() {
                                private fun check(u: String?) {
                                    if (autoCloseOnLogin && isLoginSuccess(name, u)) {
                                        android.os.Handler(android.os.Looper.getMainLooper())
                                            .postDelayed({
                                                if (platform == name) markConnected(name)
                                            }, 700)
                                    }
                                }
                                override fun onPageFinished(
                                    view: android.webkit.WebView?, u: String?,
                                ) {
                                    super.onPageFinished(view, u)
                                    android.webkit.CookieManager.getInstance().flush()
                                    check(u)
                                }
                                override fun doUpdateVisitedHistory(
                                    view: android.webkit.WebView?, u: String?,
                                    isReload: Boolean,
                                ) {
                                    super.doUpdateVisitedHistory(view, u, isReload)
                                    check(u)
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
        BackHandler {
            val wv = webViews[name]
            if (wv != null && wv.canGoBack()) wv.goBack() else platform = null
        }
    }
}
