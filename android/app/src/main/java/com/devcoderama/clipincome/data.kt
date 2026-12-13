package com.devcoderama.clipincome

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Satu baris laporan clipping dari API ClipIncome (per user). */
data class ReportRow(
    val reportDate: LocalDate?,
    val campaign: String,
    val platform: String,
    val aiName: String,
    val channel: String,
    val title: String,
    val videoUrl: String,
    val views: Int?,
    val status: String,
    val estPayout: Long?,
    val payoutDate: LocalDate?,
    val statusDate: LocalDate?,
    val minCpm: Int? = null,
    val fullCpm: Int? = null,
    val payAtMin: Long? = null,
    val payAtFull: Long? = null,
    /** Teks jam upload dari laporan, mis. "2026-12-13 11:08" (boleh kosong). */
    val uploadTime: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
) {
    /**
     * Estimasi payout konten.com untuk jumlah views tertentu.
     * Di bawah CPM penuh tarif = Bayaran Awal / Min CPM per view;
     * mencapai CPM penuh tarif naik ke Bayaran Penuh / CPM Penuh per view
     * (terverifikasi dari data analitik: Karomah Rp4,8/view, Teh Pucuk
     * Rp3,2/view di bawah 10 rb dan Rp6,4/view di atasnya).
     */
    fun projectedPayout(forViews: Long): Long? {
        val min = minCpm ?: return null
        val payMin = payAtMin ?: return null
        if (min <= 0 || forViews < min) return 0L
        val full = fullCpm
        val payFull = payAtFull
        return if (full != null && payFull != null && full > 0 && forViews >= full) {
            forViews * payFull / full
        } else {
            forViews * payMin / min
        }
    }
    /** ID video YouTube dari URL (shorts/watch/youtu.be). */
    val videoId: String?
        get() = Regex("(?:shorts/|watch\\?v=|youtu\\.be/)([A-Za-z0-9_-]{6,})")
            .find(videoUrl)?.groupValues?.get(1)
    val isApproved get() = status.equals("Approved", ignoreCase = true)
    val isPending get() = status.equals("Pending", ignoreCase = true)
    /** Sudah upload tapi belum di-submit ke platform (status laporan harian). */
    val isBelumSubmit get() = status.contains("Belum Submit", ignoreCase = true)
    /** Tanggal yang dipakai buat urutan penghasilan: cair, lalu status, lalu upload. */
    val incomeDate: LocalDate? get() = payoutDate ?: statusDate ?: reportDate
}

data class ChannelRow(
    val name: String,
    val handle: String,
    val aiName: String,
    val totalVideo: Int?,
    val totalSubs: Int?,
    val totalViews: Long?,
    val channelUrl: String,
)

/** Status payout konten.com (clipper-earnings): bisa dicairkan + sedang diproses. */
data class PayoutStatus(
    val bisaDicairkan: Long,
    val sedangDiproses: Long?,
    val bulanIni: Long? = null,
)

data class ClipData(
    val reports: List<ReportRow>,
    val channels: List<ChannelRow>,
    val fetchedAtMillis: Long,
    /** View realtime YouTube per video ID dari API ClipIncome. */
    val ytViews: Map<String, Long> = emptyMap(),
    /** Null bila data payout belum ada — kartu disembunyikan, bukan Rp0 palsu. */
    val payout: PayoutStatus? = null,
    val databaseBelumSiap: Boolean = false,
    /** Target per user dari API/database; null = tabel belum ada. */
    val targetsJson: String? = null,
    /** Nama + avatar channel asli dari YouTube via API, kunci handle kecil tanpa @. */
    val channelInfo: Map<String, Pair<String, String>> = emptyMap(),
) {
    fun channelNameOf(handle: String): String =
        channelInfo[handle.lowercase().removePrefix("@")]?.first?.ifBlank { null } ?: handle
    fun channelAvatarOf(handle: String): String =
        channelInfo[handle.lowercase().removePrefix("@")]?.second ?: ""

    fun ytViewsOf(row: ReportRow): Long? = row.videoId?.let { ytViews[it] }
    /** Total view YouTube realtime video yang sudah di-submit (Approved + Pending). */
    /**
     * Proyeksi total approved kalau view YouTube realtime sudah masuk
     * hitungan platform. Hanya konten.com (Whop mata uang USD, terpisah);
     * video tanpa data YT/CPM memakai est_payout saat ini.
     */
    /** Proyeksi payout satu baris bila view YT realtime masuk platform. */
    fun projectedOf(row: ReportRow): Long {
        val yt = ytViewsOf(row)
        return if (yt != null && row.platform.equals("konten.com", ignoreCase = true)) {
            row.projectedPayout(yt) ?: (row.estPayout ?: 0)
        } else {
            row.estPayout ?: 0
        }
    }
    val totalProjectedApproved: Long
        get() = approved.sumOf { projectedOf(it) }
    val totalYtViewsSubmitted: Long
        get() = reports.filter { it.isApproved || it.isPending }
            .sumOf { ytViewsOf(it) ?: 0L }
    val approved get() = reports.filter { it.isApproved && (it.estPayout ?: 0) > 0 }
    val pending get() = reports.filter { it.isPending }
    /** Video sudah upload, belum submit — urut view YT realtime tertinggi. */
    val belumSubmit: List<ReportRow>
        get() = reports.filter { it.isBelumSubmit }
            .sortedByDescending { ytViewsOf(it) ?: (it.views ?: 0).toLong() }
    val totalApproved get() = approved.sumOf { it.estPayout ?: 0 }
    /** Views video yang sudah di-submit (Approved + Pending), semua platform. */
    val totalViewsSubmitted: Long
        get() = reports.filter { it.isApproved || it.isPending }.sumOf { (it.views ?: 0).toLong() }
    /** Views konten.com saja (Approved + Pending) — sama dengan Total Views di clipper-analytic. */
    val totalViewsKonten: Long
        get() = reports.filter {
            (it.isApproved || it.isPending) && it.platform.equals("konten.com", ignoreCase = true)
        }.sumOf { (it.views ?: 0).toLong() }
    /** Views video submit milik satu channel (Approved + Pending). */
    fun viewsSubmittedOf(channel: String): Long =
        reports.filter { it.channel == channel && (it.isApproved || it.isPending) }
            .sumOf { (it.views ?: 0).toLong() }
}

/** Token akses ditolak API (HTTP 401) — aplikasi dikunci di halaman token. */
class TokenInvalidException : Exception("Token akses salah")

object Api {
    /** Token akses user (diisi dari Pengaturan, disimpan lokal di HP). */
    var token: String = ""

    fun fetch(): ClipData {
        check(BuildConfig.API_URL.isNotBlank()) { "API_URL belum disuntikkan saat build" }
        check(token.isNotBlank()) { "Token akses belum diisi di Pengaturan" }
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/data")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 20_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/json")
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        if (code == 401) throw TokenInvalidException()
        check(code in 200..299) { "API HTTP $code" }
        val root = org.json.JSONObject(body)
        val reportsJson = root.optJSONArray("reports") ?: JSONArray()
        val channelsJson = root.optJSONArray("channels") ?: JSONArray()
        val reports = buildList {
            for (i in 0 until reportsJson.length()) {
                val o = reportsJson.getJSONObject(i)
                add(ReportRow(
                    reportDate = parseDate(o.optString("report_date")),
                    campaign = o.optString("campaign").ifBlank { "-" },
                    platform = o.optString("platform"),
                    aiName = o.optString("ai_name"),
                    channel = o.optString("channel").ifBlank { "-" },
                    title = o.optString("title"),
                    videoUrl = o.optString("video_url"),
                    views = o.optString("views").toIntOrNull(),
                    status = o.optString("status"),
                    estPayout = parseMoney(o.optString("est_payout")),
                    payoutDate = parseDate(o.optString("payout_date")),
                    statusDate = parseDate(o.optString("status_date")),
                    minCpm = o.optString("min_cpm").toIntOrNull(),
                    fullCpm = o.optString("full_cpm").toIntOrNull(),
                    payAtMin = parseMoney(o.optString("pay_at_min")),
                    payAtFull = parseMoney(o.optString("pay_at_full")),
                    uploadTime = o.optString("upload_time"),
                    description = o.optString("description"),
                    thumbnailUrl = o.optString("thumbnail_url"),
                ))
            }
        }
        val channels = buildList {
            for (i in 0 until channelsJson.length()) {
                val o = channelsJson.getJSONObject(i)
                add(ChannelRow(
                    name = o.optString("name").ifBlank { "-" },
                    handle = o.optString("handle"),
                    aiName = o.optString("platform"),
                    totalVideo = o.optString("total_video").toIntOrNull(),
                    totalSubs = o.optString("total_subs").toIntOrNull(),
                    totalViews = o.optString("total_views").toLongOrNull(),
                    channelUrl = o.optString("channel_url"),
                ))
            }
        }
        val ytObj = root.optJSONObject("ytViews")
        val ytViews = buildMap {
            ytObj?.keys()?.forEach { k -> ytObj.optString(k).toLongOrNull()?.let { put(k, it) } }
        }
        val payoutObj = root.optJSONObject("payout")
        val payout = payoutObj?.optString("bisa_dicairkan")?.toLongOrNull()?.let {
            PayoutStatus(it, payoutObj.optString("sedang_diproses").toLongOrNull(),
                payoutObj.optString("bulan_ini").toLongOrNull())
        }
        // Baris lama tanpa channel (scrape gagal) jangan ditampilkan.
        val cleanReports = reports.filter {
            it.channel.isNotBlank() && it.channel != "-" &&
                !it.channel.equals("null", ignoreCase = true)
        }
        val infoObj = root.optJSONObject("channelInfo")
        val channelInfo = buildMap {
            infoObj?.keys()?.forEach { k ->
                val o = infoObj.optJSONObject(k)
                if (o != null) put(k, o.optString("name") to o.optString("avatar"))
            }
        }
        return ClipData(cleanReports, channels, System.currentTimeMillis(), ytViews, payout,
            root.optBoolean("database_belum_siap", false),
            if (root.isNull("targets")) null else root.optJSONArray("targets")?.toString(),
            channelInfo)
    }

/** Kirim hasil scraping sesi user ke /api/ingest. Balas pesan server. */
    fun ingest(payload: org.json.JSONObject): String {
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/ingest")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 20_000; conn.readTimeout = 30_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        val root = runCatching { org.json.JSONObject(body) }.getOrNull()
        if (root?.optBoolean("database_belum_siap") == true) {
            return root.optString("error", "Database belum siap.")
        }
        check(code in 200..299) { "API HTTP $code" }
        return "Sinkron berhasil: ${root?.optInt("saved", 0) ?: 0} laporan tersimpan."
    }

    /** Simpan target per user lewat API (database di server). */
    fun saveTargets(arr: org.json.JSONArray) {
        if (token.isBlank()) return
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/targets")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15_000; conn.readTimeout = 15_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use {
            it.write(org.json.JSONObject().put("targets", arr).toString().toByteArray())
        }
        conn.responseCode
        conn.disconnect()
    }

    /** Pantau video belum submit via URL; server ambil judul/channel/views YT. */
    fun track(url: String, campaign: String, minCpm: Int) {
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/track")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 20_000; conn.readTimeout = 30_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", "application/json")
        val payload = org.json.JSONObject()
            .put("url", url).put("campaign", campaign).put("minCpm", minCpm)
        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        val code = conn.responseCode
        conn.disconnect()
        check(code in 200..299) { "Gagal pantau video (HTTP $code)" }
    }
}

/** "20840", "Rp20.840", "20.840" -> 20840. Kosong/bukan angka -> null. */
fun parseMoney(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    // Format desimal USD Whop ("4.50") belum masuk sheet sebagai est_payout;
    // semua nilai saat ini rupiah bulat.
    return digits.toLongOrNull()
}

/** Tanggal ISO (2026-12-16), serial Excel (46372), atau kosong. */
fun parseDate(raw: String?): LocalDate? {
    if (raw.isNullOrBlank()) return null
    val s = raw.trim()
    runCatching { return LocalDate.parse(s.take(10)) }
    val serial = s.toDoubleOrNull() ?: return null
    if (serial < 20000 || serial > 80000) return null
    return LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
}

private val idLocale = Locale("in", "ID")
private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
private val dateFmtShort = DateTimeFormatter.ofPattern("d MMM", idLocale)

fun formatRupiah(value: Long): String {
    val grouped = value.toString().reversed().chunked(3).joinToString(".").reversed()
    return "Rp$grouped"
}

fun formatDate(date: LocalDate?): String = date?.format(dateFmt) ?: "-"

/** "13 Des 2026, 11:08 WIB" dari upload_time "2026-12-13 11:08"; tanpa jam bila kosong. */
fun formatUploadDateTime(row: ReportRow): String {
    val jam = Regex("""(\d{1,2}):(\d{2})""").find(row.uploadTime)
    val tanggal = formatDate(row.reportDate)
    return if (jam != null) {
        val hh = jam.groupValues[1].padStart(2, '0')
        "$tanggal, $hh:${jam.groupValues[2]} WIB"
    } else {
        tanggal
    }
}
fun formatDateShort(date: LocalDate?): String = date?.format(dateFmtShort) ?: "-"

fun formatCount(value: Long?): String {
    if (value == null) return "-"
    return when {
        value >= 1_000_000 -> String.format(idLocale, "%.1f jt", value / 1_000_000.0)
        value >= 1_000 -> String.format(idLocale, "%.1f rb", value / 1_000.0)
        else -> value.toString()
    }
}

/** Nama campaign pendek buat legenda grafik (rapi, tidak kepanjangan). */
fun shortCampaign(campaign: String): String = when {
    campaign.contains("Teh Pucuk", true) -> "Teh Pucuk"
    campaign.contains("Karomah", true) -> "Karomah Insani"
    campaign.contains("Miranda", true) -> "Miranda"
    campaign.contains("Secret Clean", true) -> "Secret Clean"
    campaign.contains("King Cello", true) -> "King Cello"
    campaign.contains("Milkow", true) -> "Milkow"
    campaign.contains("Nada", true) -> "Nada Doaku"
    else -> campaign.substringBefore("|").substringBefore("—").substringBefore("-")
        .trim().take(24).ifBlank { campaign.take(24) }
}

/** Emoji + warna kategori per campaign, gaya iSpend (emoji di lingkaran pastel). */
fun campaignEmoji(campaign: String): String = when {
    campaign.contains("Teh Pucuk", true) -> "🍵"
    campaign.contains("Karomah", true) -> "🐐"
    campaign.contains("Miranda", true) -> "💇"
    campaign.contains("Milkow", true) -> "🥛"
    campaign.contains("Secret Clean", true) -> "🧴"
    campaign.contains("Nada", true) -> "🎵"
    campaign.contains("King Cello", true) -> "📈"
    campaign.contains("Ella", true) -> "🎤"
    campaign.contains("Mumford", true) -> "🪕"
    else -> "🎬"

}


/**
 * Report crash/error otomatis ke POST /api/crash (Vercel) dengan token
 * user. Aplikasi TIDAK menulis langsung ke database dan tidak membawa
 * kredensial database. Antre offline di SharedPreferences, dikirim saat
 * aplikasi dibuka lagi. Token platform/cookie tidak pernah dikirim:
 * teks disanitasi dari pola JWT + header auth sebelum antre.
 */
object CrashReporter {
    private fun sanitize(text: String): String = text
        .replace(Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"), "[jwt]")
        .replace(Regex("(?i)(access_token|refresh_token|cookie|authorization)\\s*[:=]\\s*[^\\s;,]+"),
            "$1=[redacted]")
        .take(8000)

    fun report(
        context: android.content.Context, kind: String, platform: String?,
        stage: String?, message: String, stack: String? = null,
    ) {
        runCatching {
            val prefs = context.getSharedPreferences(
                "clipincome", android.content.Context.MODE_PRIVATE)
            val queue = org.json.JSONArray(prefs.getString("crash_queue", "[]"))
            val item = org.json.JSONObject()
                .put("kind", kind)
                .put("platform", platform ?: org.json.JSONObject.NULL)
                .put("stage", stage ?: org.json.JSONObject.NULL)
                .put("message", sanitize(message).take(2000))
                .put("stack", sanitize(stack ?: ""))
                .put("app_version", BuildConfig.VERSION_NAME)
                .put("device", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} " +
                    "Android ${android.os.Build.VERSION.RELEASE}")
            queue.put(item)
            // Antre maks 20 report terakhir.
            val trimmed = org.json.JSONArray()
            for (i in maxOf(0, queue.length() - 20) until queue.length()) {
                trimmed.put(queue.get(i))
            }
            prefs.edit().putString("crash_queue", trimmed.toString()).apply()
            flush(context)
        }
    }

    /** Kirim antrean report; gagal = tetap antre buat pembukaan berikutnya. */
    fun flush(context: android.content.Context) {
        Thread {
            runCatching {
                val prefs = context.getSharedPreferences(
                    "clipincome", android.content.Context.MODE_PRIVATE)
                val token = prefs.getString("api_token", "") ?: ""
                if (token.isBlank()) return@runCatching
                val queue = org.json.JSONArray(prefs.getString("crash_queue", "[]"))
                if (queue.length() == 0) return@runCatching
                val remaining = org.json.JSONArray()
                for (i in 0 until queue.length()) {
                    val item = queue.getJSONObject(i)
                    val ok = runCatching {
                        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/crash")
                            .openConnection() as HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.connectTimeout = 10_000; conn.readTimeout = 15_000
                        conn.doOutput = true
                        conn.setRequestProperty("Authorization", "Bearer $token")
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.outputStream.use { it.write(item.toString().toByteArray()) }
                        val code = conn.responseCode
                        val body = (if (code in 200..299) conn.inputStream
                            else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                        conn.disconnect()
                        code in 200..299 &&
                            org.json.JSONObject(body).optBoolean("ok", false)
                    }.getOrDefault(false)
                    if (!ok) remaining.put(item)
                }
                prefs.edit().putString("crash_queue", remaining.toString()).apply()
            }
        }.start()
    }

    /** Pasang uncaught exception handler: simpan report, lalu crash normal. */
    fun install(context: android.content.Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                report(
                    context, "crash", null, thread.name,
                    "${error.javaClass.name}: ${error.message}",
                    android.util.Log.getStackTraceString(error),
                )
            }
            previous?.uncaughtException(thread, error)
        }
        flush(context)
    }
}
