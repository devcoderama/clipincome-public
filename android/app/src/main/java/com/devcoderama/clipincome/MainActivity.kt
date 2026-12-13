package com.devcoderama.clipincome

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
}

private val Blue get() = currentPalette.primary
private val Bg get() = if (useWallpaper && wallpaperBitmap != null) Color.Transparent else currentPalette.bg
private val Ink get() = currentPalette.ink
private val Muted get() = currentPalette.muted
private val Green = Color(0xFF12B76A)
private val Amber = Color(0xFFF79009)
private val CardWhite
    get() = if (useWallpaper && wallpaperBitmap != null) {
        currentPalette.surface.copy(alpha = 0.92f)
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
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = currentPalette.primary,
                    background = currentPalette.bg,
                    surface = currentPalette.surface,
                    onBackground = currentPalette.ink,
                    onSurface = currentPalette.ink,
                    onPrimary = Color.White,
                )
            ) {
                // Teks tanpa warna eksplisit ikut warna ink tema (putih di tema gelap).
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides currentPalette.ink
                ) {
                    ClipIncomeApp()
                }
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
            listOf(
                TargetItem(
                    id = "motor",
                    name = prefs.getString("target_name", "Omoway OMO X Smart")
                        ?: "Omoway OMO X Smart",
                    price = prefs.getLong("target_price", 46_900_000L),
                    dateText = prefs.getString("target_date", "2027-03-20") ?: "2027-03-20",
                    manual = prefs.getLong("target_manual", 0L),
                    imageFile = if (java.io.File(context.filesDir, "target.jpg").exists())
                        "target.jpg" else null,
                )
            ).also { targets = it; saveTargets(context) }
        }
        val file = java.io.File(context.filesDir, "wallpaper.jpg")
        if (file.exists()) {
            wallpaperBitmap = BitmapFactory.decodeFile(file.absolutePath)
        }
    }
    var data by remember { mutableStateOf<ClipData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    // Gerbang token (perintah Rams): belum ada token tersimpan -> langsung
    // halaman simpan token; sudah ada -> langsung Beranda.
    val hasToken = remember {
        !context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
            .getString("api_token", "").isNullOrBlank()
    }
    var tab by remember { mutableIntStateOf(if (hasToken) 0 else 4) }
    var selectedChannel by remember { mutableStateOf<String?>(null) }
    // Sub-halaman di dalam tab Lainnya: null = menu, "target", "pengaturan", "akun".
    var lainnyaPage by remember { mutableStateOf<String?>(if (hasToken) null else "pengaturan") }

    fun load() {
        loading = true
        error = null
        Thread {
            try {
                Api.token = context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE).getString("api_token", "") ?: ""
                val fetched = Api.fetch()
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    data = fetched
                    loading = false
                }
            } catch (e: Exception) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    error = e.message ?: "Gagal memuat data"
                    loading = false
                }
            }
        }.start()
    }

    LaunchedEffect(Unit) { load() }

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
                        if (currentPalette.dark) Color.Black.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.35f)
                    )
            )
        }
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            selectedChannel != null -> selectedChannel!!
                            tab == 0 -> "ClipIncome"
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
                    IconButton(onClick = { load() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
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
                        "akun" -> AkunScreen { load() }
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
                    Text("Memuat penghasilan clipping…", color = Muted)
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
                        lainnyaPage == "akun" -> AkunScreen { load() }
                        lainnyaPage == "pengaturan" -> SettingsScreen(d, loading, error, data != null) { load() }
                        else -> LainnyaScreen { lainnyaPage = it }
                    }
                }
            }
        }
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
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
private fun StatusChip(status: String) {
    val (bg, fg) = when {
        status.equals("Approved", true) -> Color(0xFFE6F7EE) to Green
        status.equals("Pending", true) -> Color(0xFFFFF3E0) to Amber
        else -> Color(0xFFEEF1F6) to Muted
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

@Composable
private fun IncomeRow(row: ReportRow, colorIndex: Int, ytViews: Long? = null) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                if (row.videoUrl.isNotBlank()) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(row.videoUrl)))
                    }
                }
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(CategoryColors[colorIndex % CategoryColors.size].copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(campaignEmoji(row.campaign), fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                row.campaign,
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
        }
    }
}

@Composable
private fun HomeScreen(data: ClipData) {
    val approved = data.approved.sortedByDescending { it.incomeDate ?: LocalDate.MIN }
    val today = LocalDate.now()
    val upcoming = approved.filter { (it.payoutDate ?: LocalDate.MIN) >= today }
    val nextPayoutDate = upcoming.mapNotNull { it.payoutDate }.minOrNull()
    val nextPayoutTotal = upcoming.filter { it.payoutDate == nextPayoutDate }
        .sumOf { it.estPayout ?: 0 }
    val thisMonth = approved.filter {
        val d = it.incomeDate
        d != null && d.year == today.year && d.month == today.month
    }.sumOf { it.estPayout ?: 0 }
    val byPlatform = approved.groupBy { it.platform.ifBlank { "lainnya" } }
        .mapValues { (_, rows) -> rows.sumOf { it.estPayout ?: 0 } }
        .entries.sortedByDescending { it.value }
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
                            "ClipIncome publik belum dibuat, jadi data masih kosong. " +
                            "Login akun campaign tetap bisa di Lainnya → Akun Campaign.",
                        color = Muted, fontSize = 13.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Blue),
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
                        "${approved.size} video approved • ${data.pending.size} pending",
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Bulan ini", color = Muted, fontSize = 13.sp)
                        Text(formatRupiah(thisMonth), fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
            item {
                WhiteCard {
                    approved.take(20).forEachIndexed { index, row ->
                        IncomeRow(row, index, data.ytViewsOf(row))
                    }
                }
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
    val approved = data.approved
    // Pasangan (sekarang di platform, proyeksi view YT realtime).
    fun pair(rows: List<ReportRow>) =
        rows.sumOf { it.estPayout ?: 0 } to rows.sumOf { data.projectedOf(it) }
    val byCampaign = approved.groupBy { it.campaign }
        .mapValues { (_, rows) -> pair(rows) }
        .entries.sortedByDescending { it.value.second }
    val byPayout = approved.filter { it.payoutDate != null }
        .groupBy { it.payoutDate!! }
        .mapValues { (_, rows) -> pair(rows) }
        .entries.sortedBy { it.key }
    val byChannel = approved.groupBy { it.channel }
        .mapValues { (_, rows) -> pair(rows) }
        .entries.sortedByDescending { it.value.second }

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
                    byCampaign.forEachIndexed { index, (campaign, values) ->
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
            SectionTitle("Per tanggal cair")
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
                    byChannel.forEachIndexed { index, (channel, values) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${index + 1}", color = Muted, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(12.dp))
                            Text(channel, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            AmountPair(values.first, values.second)
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun BelumSubmitScreen(data: ClipData, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val rows = data.belumSubmit
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            SectionTitle("Belum di-submit")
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
        items(rows) { row ->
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
                    .clickable(enabled = row.videoUrl.isNotBlank()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(row.videoUrl))
                            )
                        }
                    },
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Blue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(campaignEmoji(row.campaign), fontSize = 22.sp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.title.ifBlank { row.campaign },
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${row.channel} • ${row.campaign} • ${formatUploadDateTime(row)}",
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
        item {
            Spacer(Modifier.height(4.dp))
            WhiteCard {
            var urlText by remember { mutableStateOf("") }
            var campaignText by remember { mutableStateOf("") }
            var minText by remember { mutableStateOf("1000") }
            var trackMsg by remember { mutableStateOf<String?>(null) }
            Text("Pantau video via URL", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(urlText, { urlText = it }, label = { Text("URL YouTube") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(campaignText, { campaignText = it }, label = { Text("Campaign") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(minText, { minText = it }, label = { Text("Ambang min CPM (views)") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                Thread {
                    runCatching { Api.track(urlText.trim(), campaignText.trim(), minText.toIntOrNull() ?: 1000) }
                        .onSuccess {
                            android.os.Handler(android.os.Looper.getMainLooper()).post { onRefresh() }
                        }
                        .onFailure { e ->
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                trackMsg = e.message
                            }
                        }
                }.start()
            }) { Text("Pantau") }
            trackMsg?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Muted, fontSize = 13.sp)
            }
            }
            }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LainnyaScreen(onOpen: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        SectionTitle("Lainnya")
        listOf(
            Triple("target", "Target", "Target tabungan & progresnya"),
            Triple("akun", "Akun Campaign", "Sambungkan akun konten.com, Whop, Ternak Klip"),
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
private fun ChannelsScreen(data: ClipData, onOpen: (String) -> Unit) {
    val totals = data.approved.groupBy { it.channel }
        .mapValues { (_, rows) -> rows.sumOf { it.estPayout ?: 0 } }
    val names = (data.channels.map { it.name } + totals.keys).distinct()
        .sortedByDescending { totals[it] ?: 0 }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            SectionTitle("Semua channel")
            Text(
                "Total views video submit: ${formatCount(data.totalViewsSubmitted)} • " +
                    "Total subs: ${formatCount(data.channels.sumOf { (it.totalSubs ?: 0).toLong() })}",
                color = Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        items(names) { name ->
            val channel = data.channels.firstOrNull { it.name == name }
            val videos = data.reports.count { it.channel == name }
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
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Blue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Blue)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Bold)
                        Text(
                            listOfNotNull(
                                channel?.handle?.ifBlank { null },
                                "$videos video tercatat",
                                channel?.totalSubs?.let { "${formatCount(it.toLong())} subs" },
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
                        Text("approved", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ChannelDetailScreen(data: ClipData, channelName: String) {
    val rows = data.reports.filter { it.channel == channelName }
        .sortedByDescending { it.reportDate ?: LocalDate.MIN }
    val approved = rows.filter { it.isApproved }
    val channel = data.channels.firstOrNull { it.name == channelName }
    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Blue),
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
                        "${approved.size} approved • ${rows.count { it.isPending }} pending • ${rows.size} video tercatat",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                    if (channel != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Subs ${formatCount(channel.totalSubs?.toLong())} • " +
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
            item {
                WhiteCard {
                    rows.forEachIndexed { index, row ->
                        if ((row.estPayout ?: 0) > 0) {
                            IncomeRow(row, index, data.ytViewsOf(row))
                        } else {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEEF1F6)),
                                    contentAlignment = Alignment.Center,
                                ) { Text(campaignEmoji(row.campaign), fontSize = 20.sp) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(row.campaign, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${formatDateShort(row.reportDate)} • ${row.platform.ifBlank { "platform" }} ${formatCount(row.views?.toLong())}" +
                                            (data.ytViewsOf(row)?.let { " • YT ${formatCount(it)}" } ?: ""),
                                        color = Muted, fontSize = 13.sp,
                                    )
                                }
                                StatusChip(row.status.ifBlank { "-" })
                            }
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
                    wallpaperBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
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
                            wallpaperBitmap = null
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
                Text("Sumber data", fontWeight = FontWeight.SemiBold)
                Text(
                    "Data dari API ClipIncome (Vercel) + database Supabase khusus " +
                        "ClipIncome publik, terpisah per user. Isi token akses kamu, " +
                        "lalu muat ulang. Login konten.com/Whop/Ternak pakai akunmu sendiri.",
                    color = Muted, fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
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
                Text("ClipIncome ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                Text(
                    "Catatan penghasilan clipping konten.com + Whop + Ternak Klip. " +
                        "Tampilan mengikuti referensi iSpend; data dari API ClipIncome.",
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
// Whop/Ternak Klip hasil riset karyawan Bansos, belum terverifikasi ke
// halaman login nyata selain pola umum dashboard.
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
        "Whop" -> (host == "whop.com" || host == "www.whop.com" || host == "app.whop.com") &&
            listOf("/home", "/dashboard", "/joined", "/library", "/settings", "/membership", "/@")
                .any { path.startsWith(it) }
        "Ternak Klip" -> host == "app.ternakklip.com" &&
            (path == "/" || listOf("/dashboard", "/campaign", "/connected", "/earning", "/profile", "/home")
                .any { path.startsWith(it) })
        else -> false
    }
}

@Composable
private fun AkunScreen(onSynced: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("clipincome", android.content.Context.MODE_PRIVATE)
    }
    var platform by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var connectedTick by remember { mutableIntStateOf(0) }
    val webViews = remember { mutableMapOf<String, android.webkit.WebView>() }
    val platforms = listOf(
        Triple("konten.com", "https://konten.com/clipper-analytic", "Analitik + pendapatan konten.com"),
        Triple("Whop", "https://whop.com", "Campaign Whop (The Clip Ship)"),
        Triple("Ternak Klip", "https://app.ternakklip.com", "Campaign Ternak Klip"),
    )

    fun markConnected(name: String) {
        prefs.edit().putBoolean("connected_$name", true).apply()
        android.webkit.CookieManager.getInstance().flush()
        connectedTick++
        status = "$name tersambung ✓ Sesi tersimpan di HP ini, tinggal tekan Sinkron."
        platform = null
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp)
            .verticalScroll(rememberScrollState())
    ) {
        SectionTitle("Sambungkan akun")
        Text(
            "Login pakai akunmu sendiri di dalam aplikasi. Login dibuka " +
                "layar penuh seperti tab baru; sesudah login berhasil kamu " +
                "otomatis kembali ke sini. Sesi tersimpan di HP ini, tidak " +
                "dikirim ke server. Tombol Sinkron membaca halaman analitik " +
                "dari sesi itu lalu mengirim ringkasannya ke server ClipIncome.",
            color = Muted, fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        platforms.forEach { (name, url, desc) ->
            val connected = remember(connectedTick) { prefs.getBoolean("connected_$name", false) }
            WhiteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (connected) Text("Tersambung ✓", color = Green, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold)
                }
                Text(desc, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { platform = name }) {
                        Text(if (connected) "Buka" else "Login / Buka")
                    }
                    OutlinedButton(
                        enabled = !syncing,
                        onClick = {
                            val wv = webViews[name]
                            if (wv == null) {
                                status = "Buka dulu $name dan login, baru tekan Sinkron."
                            } else {
                                syncing = true
                                status = "Membaca halaman $name…"
                                wv.evaluateJavascript(
                                    "(function(){return JSON.stringify({text:document.body?document.body.innerText:'',links:Array.from(document.querySelectorAll('a')).map(a=>a.href).filter(h=>/youtube|youtu.be/.test(h)).slice(0,50)});})()"
                                ) { raw ->
                                    Thread {
                                        val msg: String = runCatching {
                                            val inner = org.json.JSONObject(
                                                org.json.JSONArray("[$raw]").getString(0)
                                            )
                                            val text = inner.optString("text")
                                            fun money(label: String): Long? =
                                                Regex(label + "[^0-9]{0,40}([0-9][0-9.]*)")
                                                    .find(text)?.groupValues?.get(1)
                                                    ?.replace(".", "")?.toLongOrNull()
                                            val payload = org.json.JSONObject()
                                                .put("platform", name)
                                            money("Bisa Dicairkan")?.let { bisa ->
                                                payload.put("payout", org.json.JSONObject()
                                                    .put("bisa_dicairkan", bisa)
                                                    .put("sedang_diproses", money("Sedang Diproses") ?: 0L))
                                            }
                                            val links = inner.optJSONArray("links")
                                            val reports = org.json.JSONArray()
                                            if (links != null) {
                                                for (i in 0 until links.length()) {
                                                    val link = links.optString(i)
                                                    val vid = Regex("(?:shorts/|watch\\?v=|youtu\\.be/)([A-Za-z0-9_-]{6,})")
                                                        .find(link)?.groupValues?.get(1) ?: continue
                                                    reports.put(org.json.JSONObject()
                                                        .put("platform", name)
                                                        .put("video_url", link)
                                                        .put("video_id", vid)
                                                        .put("status", "Pending"))
                                                }
                                            }
                                            payload.put("reports", reports)
                                            Api.token = prefs.getString("api_token", "") ?: ""
                                            Api.ingest(payload)
                                        }.getOrElse { "Sinkron gagal: ${it.message}" }
                                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                                            status = msg
                                            syncing = false
                                            onSynced()
                                        }
                                    }.start()
                                }
                            }
                        },
                    ) { Text(if (syncing) "Menyinkronkan…" else "Sinkron") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        status?.let {
            WhiteCard { Text(it, fontSize = 13.sp) }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(16.dp))
    }

    // WebView login layar penuh seperti tab aplikasi baru, tetap di
    // aplikasi yang sama. Login berhasil -> otomatis kembali ke sini.
    val open = platforms.firstOrNull { it.first == platform }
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
                        Text("Login di sini, sesudah berhasil otomatis kembali",
                            color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { platform = null }) { Text("Tutup") }
                }
                AndroidView(
                    factory = { ctx ->
                        val wv = webViews[name] ?: android.webkit.WebView(ctx).also { webViews[name] = it }
                        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                        wv.apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.setSupportMultipleWindows(true)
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
                            webViewClient = object : android.webkit.WebViewClient() {
                                private fun check(u: String?) {
                                    if (isLoginSuccess(name, u)) {
                                        android.os.Handler(android.os.Looper.getMainLooper())
                                            .postDelayed({ if (platform == name) markConnected(name) }, 700)
                                    }
                                }
                                override fun onPageFinished(view: android.webkit.WebView?, u: String?) {
                                    super.onPageFinished(view, u)
                                    android.webkit.CookieManager.getInstance().flush()
                                    check(u)
                                }
                                override fun doUpdateVisitedHistory(
                                    view: android.webkit.WebView?, u: String?, isReload: Boolean,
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
