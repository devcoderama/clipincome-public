package com.devcoderama.clipincome

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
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
    /** Campaign Budget Habis: Views Berjalan hangus, est = yang sudah
     *  Sedang/Berhasil Diproses saja, tidak naik lagi walau views naik. */
    val budgetHabis: Boolean = false,
    /** Alasan ditolak/ditinjau dari platform (boleh kosong). */
    val reason: String = "",
) {
    /**
     * Estimasi payout konten.com untuk jumlah views tertentu.
     * Di bawah CPM penuh tarif = Bayaran Awal / Min CPM per view;
     * mencapai CPM penuh tarif naik ke Bayaran Penuh / CPM Penuh per view
     * (terverifikasi dari data analitik: Karomah Rp4,8/view, Teh Pucuk
     * Rp3,2/view di bawah 10 rb dan Rp6,4/view di atasnya).
     */
    fun projectedPayout(forViews: Long): Long? {
        // Budget Habis: views tambahan tidak menghasilkan apa-apa.
        if (budgetHabis) return estPayout ?: 0L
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
    // Semua nilai turunan dihitung SEKALI saat baris dibuat (data
    // dimuat), bukan getter: getter lama mengompilasi Regex di tiap
    // akses dan sorting memanggilnya di tiap perbandingan -> lag
    // scroll (pelajaran ClipIncome pribadi v0.2.18 -> v0.2.19).
    /** ID video YouTube dari URL (shorts/watch/youtu.be). */
    val videoId: String? =
        VIDEO_ID_REGEX.find(videoUrl)?.groupValues?.get(1)
    val isApproved: Boolean = status.equals("Approved", ignoreCase = true)
    val isPending: Boolean = status.equals("Pending", ignoreCase = true)
    /** Sudah upload tapi belum di-submit ke platform (status laporan harian). */
    val isBelumSubmit: Boolean = status.contains("Belum Submit", ignoreCase = true)
    /** Tidak lolos/dihapus/ditolak — disembunyikan dari semua daftar (sama pribadi). */
    val isHiddenStatus: Boolean =
        HIDDEN_STATUSES.any { status.contains(it, ignoreCase = true) }
    /** Tanggal yang dipakai buat hitungan bulan/cair: cair, lalu status, lalu laporan. */
    val incomeDate: LocalDate? = payoutDate ?: statusDate ?: reportDate
    /**
     * Tanggal+jam upload ASLI (WIB) dari upload_time. Sumber utama
     * API: snippet.publishedAt YouTube (ISO instant UTC, mis.
     * "2026-12-15T00:14:00Z" = 07:14 WIB). Format lokal
     * "2026-12-15 07:14" dianggap sudah WIB. Tanpa jam valid ->
     * null (tampil tanggal saja, tidak mengarang jam).
     */
    val uploadDateTimeWib: LocalDateTime? = parseUploadDateTimeWib(uploadTime)
    /**
     * Kunci urutan daftar (terbaru di atas): epoch-menit upload.
     * Tanpa jam: reportDate jam 00:00. Tanpa tanggal: paling bawah.
     */
    val uploadSortKey: Long = run {
        val dt = uploadDateTimeWib
            ?: reportDate?.atTime(LocalTime.MIDNIGHT)
        dt?.let { it.toLocalDate().toEpochDay() * 1440L + it.hour * 60L + it.minute }
            ?: Long.MIN_VALUE
    }
    /** "07:14-15-12-2026" siap tampil (sama persis pribadi); "" bila tanpa tanggal. */
    val uploadStamp: String = run {
        val dt = uploadDateTimeWib
        when {
            dt != null -> "%02d:%02d-%02d-%02d-%04d".format(
                dt.hour, dt.minute, dt.dayOfMonth, dt.monthValue, dt.year)
            reportDate != null -> "%02d-%02d-%04d".format(
                reportDate.dayOfMonth, reportDate.monthValue, reportDate.year)
            else -> ""
        }
    }
}

private val HIDDEN_STATUSES = listOf("Tidak Lolos", "Dihapus", "Rejected", "Ditolak")
private val VIDEO_ID_REGEX = Regex("(?:shorts/|watch\\?v=|youtu\\.be/)([A-Za-z0-9_-]{6,})")
private val UPLOAD_LOCAL_REGEX =
    Regex("""(\d{4})-(\d{1,2})-(\d{1,2})[ T](\d{1,2}):(\d{2})""")
private val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

/** Parse upload_time jadi tanggal+jam WIB; null bila tidak ada jam valid. */
private fun parseUploadDateTimeWib(raw: String): LocalDateTime? {
    val s = raw.trim()
    if (s.isEmpty()) return null
    // ISO instant/offset (publishedAt YouTube, UTC) -> WIB.
    runCatching { return Instant.parse(s).atZone(WIB_ZONE).toLocalDateTime() }
    runCatching { return OffsetDateTime.parse(s).atZoneSameInstant(WIB_ZONE).toLocalDateTime() }
    // Format lokal "2026-12-15 07:14" (sudah WIB).
    val m = UPLOAD_LOCAL_REGEX.find(s) ?: return null
    return runCatching {
        LocalDateTime.of(
            m.groupValues[1].toInt(), m.groupValues[2].toInt(),
            m.groupValues[3].toInt(), m.groupValues[4].toInt(),
            m.groupValues[5].toInt(),
        )
    }.getOrNull()
}

/** Urut daftar video: upload terbaru paling atas, tanpa tanggal paling bawah. */
fun List<ReportRow>.sortedNewestFirst(): List<ReportRow> =
    sortedByDescending { it.uploadSortKey }

/** Info channel YouTube dari API (snippet + statistics). */
data class ChannelInfo(
    val name: String,
    val avatar: String,
    val subs: Long? = null,
    val channelId: String = "",
)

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
    /** Nama + avatar + subs channel asli dari YouTube via API, kunci handle kecil tanpa @. */
    val channelInfo: Map<String, ChannelInfo> = emptyMap(),
) {
    fun channelNameOf(handle: String): String =
        channelInfo[handle.lowercase().removePrefix("@")]?.name?.ifBlank { null } ?: handle
    fun channelAvatarOf(handle: String): String =
        channelInfo[handle.lowercase().removePrefix("@")]?.avatar ?: ""
    fun channelSubsOf(handle: String): Long? =
        channelInfo[handle.lowercase().removePrefix("@")]?.subs
    /** Total subs semua channel unik (channelId sama tidak dihitung dua kali). */
    val totalSubs: Long by lazy {
        channelInfo.values
            .distinctBy { it.channelId.ifBlank { it.name } }
            .sumOf { it.subs ?: 0L }
    }
    /**
     * Semua laporan terurut upload terbaru di atas — daftar turunan
     * (approved/pending/belum submit/per channel) mewarisi urutan.
     * lazy: filter+sort SEKALI per ClipData, bukan per recomposition.
     */
    val visibleReports: List<ReportRow> by lazy {
        reports.filter { !it.isHiddenStatus }.sortedNewestFirst()
    }

    fun ytViewsOf(row: ReportRow): Long? = row.videoId?.let { ytViews[it] }
    /** Total view YouTube realtime video yang sudah di-submit (Approved + Pending). */
    /**
     * Proyeksi total approved kalau view YouTube realtime sudah masuk
     * hitungan platform. Hanya konten.com (Whop mata uang USD, terpisah);
     * video tanpa data YT/CPM memakai est_payout saat ini.
     */
    /** Proyeksi payout satu baris bila view YT realtime masuk platform. */
    fun projectedOf(row: ReportRow): Long {
        val est = row.estPayout ?: 0
        // Budget Habis: proyeksi = est aman, selisih view YT tidak
        // menambah apa-apa (Views Berjalan hangus, CS 17 Des 2026).
        if (row.budgetHabis) return est
        val yt = ytViewsOf(row)
        if (yt == null || !row.platform.equals("konten.com", ignoreCase = true)) {
            return est
        }
        // Jalur utama: tarif CPM (pay_at_min/pay_at_full dari parser).
        row.projectedPayout(yt)?.takeIf { it > 0 }?.let { return it }
        // Cadangan data lama sebelum pay_at terisi: rasio est/views
        // platform dikali view YT realtime. Jangan diam-diam sama
        // dengan est — itu yang membuat proyeksi = approved kemarin.
        // Tanpa data CPM sama sekali (mis. Budget Habis yang tarifnya
        // sengaja dikosongkan) tidak ada dasar proyeksi: pakai est.
        if (row.minCpm == null && row.fullCpm == null) return est
        val views = (row.views ?: 0).toLong()
        return if (est > 0 && views > 0) est * yt / views else est
    }
    val totalProjectedApproved: Long by lazy { approved.sumOf { projectedOf(it) } }
    val totalYtViewsSubmitted: Long by lazy {
        visibleReports.filter { it.isApproved || it.isPending }
            .sumOf { ytViewsOf(it) ?: 0L }
    }
    /** Semua Approved buat hitungan jumlah (est Rp0 tetap dihitung), terbaru di atas. */
    val approved: List<ReportRow> by lazy { visibleReports.filter { it.isApproved } }
    /** Approved berbayar buat total uang/grafik (est > 0), terbaru di atas. */
    val approvedPaid: List<ReportRow> by lazy {
        approved.filter { (it.estPayout ?: 0) > 0 }
    }
    val pending: List<ReportRow> by lazy { visibleReports.filter { it.isPending } }
    /** Video sudah upload, belum submit — upload terbaru di atas. */
    val belumSubmit: List<ReportRow> by lazy {
        visibleReports.filter { it.isBelumSubmit }
    }
    /** Video ditolak platform (Rejected/Ditolak/Need Action), terbaru di atas. */
    val rejected: List<ReportRow> by lazy {
        reports.filter {
            it.status.contains("Rejected", true) ||
                it.status.contains("Ditolak", true) ||
                it.status.contains("Need Action", true)
        }.sortedNewestFirst()
    }
    /** Video menunggu hasil banding (Ditinjau), terbaru di atas. */
    val appeal: List<ReportRow> by lazy {
        reports.filter { it.status.contains("Ditinjau", true) }.sortedNewestFirst()
    }
    val totalApproved: Long by lazy { approved.sumOf { it.estPayout ?: 0 } }
    /** Views video yang sudah di-submit (Approved + Pending), semua platform. */
    val totalViewsSubmitted: Long by lazy {
        visibleReports.filter { it.isApproved || it.isPending }
            .sumOf { (it.views ?: 0).toLong() }
    }
    /** Views konten.com saja (Approved + Pending) — sama dengan Total Views di clipper-analytic. */
    val totalViewsKonten: Long by lazy {
        visibleReports.filter {
            (it.isApproved || it.isPending) &&
                it.platform.equals("konten.com", ignoreCase = true)
        }.sumOf { (it.views ?: 0).toLong() }
    }
    /** Views video submit per channel, dihitung sekali (bukan filter per item). */
    private val viewsSubmittedByChannel: Map<String, Long> by lazy {
        visibleReports.filter { it.isApproved || it.isPending }
            .groupBy { it.channel }
            .mapValues { (_, rows) -> rows.sumOf { (it.views ?: 0).toLong() } }
    }
    fun viewsSubmittedOf(channel: String): Long =
        viewsSubmittedByChannel[channel] ?: 0L
    /** Jumlah video per channel, dihitung sekali. */
    val videoCountByChannel: Map<String, Int> by lazy {
        visibleReports.groupingBy { it.channel }.eachCount()
    }
    /** Jumlah approved per channel, dihitung sekali. */
    val approvedCountByChannel: Map<String, Int> by lazy {
        approved.groupingBy { it.channel }.eachCount()
    }
    /** Video satu channel, upload terbaru di atas (mewarisi visibleReports). */
    fun reportsOfChannel(channel: String): List<ReportRow> =
        visibleReports.filter { it.channel == channel }
}

/** Token akses ditolak API (HTTP 401) — aplikasi dikunci di halaman token. */
class TokenInvalidException : Exception("Token akses salah")

/** Fallback nama channel: video submit tanpa channel tidak boleh hilang. */
const val CHANNEL_TIDAK_DIKETAHUI = "Channel tidak diketahui"

fun channelOrFallback(raw: String?): String {
    val c = raw?.trim().orEmpty()
    return if (c.isBlank() || c == "-" || c.equals("null", ignoreCase = true)) {
        CHANNEL_TIDAK_DIKETAHUI
    } else {
        c
    }
}

object Api {
    /** Token akses user (diisi dari Pengaturan, disimpan lokal di HP). */
    var token: String = ""

    /** Body mentah /api/data terakhir, buat cache tampilan saat dibuka lagi. */
    var lastRawBody: String? = null
        private set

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
        lastRawBody = body
        return parse(body)
    }

    /** Parse body /api/data (juga dipakai buat cache data terakhir). */
    fun parse(body: String): ClipData {
        val root = org.json.JSONObject(body)
        val reportsJson = root.optJSONArray("reports") ?: JSONArray()
        val channelsJson = root.optJSONArray("channels") ?: JSONArray()
        val reports = buildList {
            for (i in 0 until reportsJson.length()) {
                val o = reportsJson.getJSONObject(i)
                // Baris sampah scrape sintetis (syn_*) dan campaign
                // pola teks views tidak ditampilkan — pertahanan
                // selama baris lama belum terhapus ingest berikutnya.
                val videoIdRaw = o.optString("video_id")
                val campaignRaw = o.optString("campaign")
                if (videoIdRaw.startsWith("syn_") ||
                    o.optString("video_url").contains("#syn_") ||
                    Regex("""^\d[\d.,]*\s*(rb|jt|k|m)?\s*views?$""",
                        RegexOption.IGNORE_CASE).matches(campaignRaw.trim())
                ) continue
                val statusRaw = o.optString("status")
                val statusDateRaw = parseDate(o.optString("status_date"))
                val parsedRow = ReportRow(
                    reportDate = parseDate(o.optString("report_date")),
                    campaign = campaignRaw.ifBlank { "-" },
                    platform = o.optString("platform"),
                    aiName = o.optString("ai_name"),
                    channel = channelOrFallback(o.optString("channel")),
                    title = o.optString("title"),
                    videoUrl = o.optString("video_url"),
                    views = o.optString("views").toIntOrNull(),
                    status = statusRaw,
                    estPayout = parseMoney(o.optString("est_payout")),
                    // Cair = approve + 5 hari bila payout_date kosong
                    // (data lama semua null; grafik jangan tampil
                    // tanggal approve sebagai tanggal cair).
                    payoutDate = parseDate(o.optString("payout_date"))
                        ?: if (statusRaw.equals("Approved", true) ||
                            statusRaw.equals("Paid", true)) {
                            statusDateRaw?.plusDays(5)
                        } else null,
                    statusDate = statusDateRaw,
                    minCpm = o.optString("min_cpm").toIntOrNull(),
                    fullCpm = o.optString("full_cpm").toIntOrNull(),
                    payAtMin = parseMoney(o.optString("pay_at_min")),
                    payAtFull = parseMoney(o.optString("pay_at_full")),
                    uploadTime = o.optString("upload_time"),
                    description = o.optString("description"),
                    thumbnailUrl = o.optString("thumbnail_url"),
                    budgetHabis = o.optBoolean("budget_habis", false) ||
                        o.optString("budget_habis").equals("true", true),
                    reason = o.optString("reason"),
                )
                // Est mentah platform nyangkut di angka awal submit/
                // approval; est berjalan = views konten x tarif tier.
                // Ambil yang terbesar supaya kartu/total tidak basi
                // walau API/database masih menyimpan angka lama.
                // KECUALI Budget Habis: est kartu (Sedang/Berhasil
                // Diproses) adalah angka final, views x tarif justru
                // menghitung Views Berjalan yang hangus.
                val estTier = if (!parsedRow.budgetHabis &&
                    parsedRow.platform.equals("konten.com", true)) {
                    parsedRow.projectedPayout((parsedRow.views ?: 0).toLong()) ?: 0L
                } else 0L
                add(if (estTier > (parsedRow.estPayout ?: 0L)) {
                    parsedRow.copy(estPayout = estTier)
                } else parsedRow)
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
        // Video tanpa nama channel tetap ditampilkan dengan fallback
        // "Channel tidak diketahui" — dulu baris seperti ini dibuang di
        // sini + di API, jadi channel yang sudah submit tidak muncul.
        val cleanReports = reports
        val infoObj = root.optJSONObject("channelInfo")
        val channelInfo = buildMap {
            infoObj?.keys()?.forEach { k ->
                val o = infoObj.optJSONObject(k)
                if (o != null) put(k, ChannelInfo(
                    name = o.optString("name"),
                    avatar = o.optString("avatar"),
                    subs = o.optString("subs").toLongOrNull(),
                    channelId = o.optString("channelId"),
                ))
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

    /**
     * Hapus satu video dari aplikasi (tombstone status 'Dihapus' di
     * server): video hilang dari daftar dan tidak muncul lagi walau
     * sinkron ulang. Tidak menghapus apa pun di YouTube/konten.com.
     * videoId boleh ID polos atau URL video (server parse ID-nya).
     * Gagal -> throw dengan pesan server.
     */
    fun deleteReport(videoId: String) {
        check(BuildConfig.API_URL.isNotBlank()) { "API_URL belum disuntikkan saat build" }
        check(token.isNotBlank()) { "Token akses belum diisi di Pengaturan" }
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/delete-report")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 20_000; conn.readTimeout = 30_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", "application/json")
        val payload = org.json.JSONObject().put("video_id", videoId)
        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        if (code == 401) throw TokenInvalidException()
        val root = runCatching { org.json.JSONObject(body) }.getOrNull()
        check(code in 200..299 && root?.optBoolean("ok", false) == true) {
            root?.optString("error")?.ifBlank { null }
                ?: "Gagal menghapus video (HTTP $code)"
        }
    }

    /**
     * Hapus beberapa video sekaligus dari aplikasi (mode tandai):
     * satu panggilan {video_ids:[...]}, server tombstone semuanya
     * dalam satu PATCH. Mengembalikan jumlah yang terhapus.
     * Gagal -> throw dengan pesan server.
     */
    fun deleteReports(videoIds: List<String>): Int {
        check(BuildConfig.API_URL.isNotBlank()) { "API_URL belum disuntikkan saat build" }
        check(token.isNotBlank()) { "Token akses belum diisi di Pengaturan" }
        check(videoIds.isNotEmpty()) { "Tidak ada video dipilih" }
        val conn = URL(BuildConfig.API_URL.trimEnd('/') + "/api/delete-report")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 20_000; conn.readTimeout = 30_000
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", "application/json")
        val payload = org.json.JSONObject()
            .put("video_ids", org.json.JSONArray(videoIds))
        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText().orEmpty()
        conn.disconnect()
        if (code == 401) throw TokenInvalidException()
        val root = runCatching { org.json.JSONObject(body) }.getOrNull()
        check(code in 200..299 && root?.optBoolean("ok", false) == true) {
            root?.optString("error")?.ifBlank { null }
                ?: "Gagal menghapus video (HTTP $code)"
        }
        return root?.optInt("deleted", videoIds.size) ?: videoIds.size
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

/** "Upload 07:14-15-12-2026" sama persis pribadi; "" bila tanpa tanggal. */
fun formatUploadStamp(row: ReportRow): String =
    if (row.uploadStamp.isBlank()) "" else "Upload ${row.uploadStamp}"

/** "15 Des 2026, 07:14 WIB" dari jam upload asli; tanpa jam bila kosong. */
fun formatUploadDateTime(row: ReportRow): String {
    val dt = row.uploadDateTimeWib
    return if (dt != null) {
        "${formatDate(dt.toLocalDate())}, " +
            "%02d:%02d WIB".format(dt.hour, dt.minute)
    } else {
        formatDate(row.reportDate)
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

/** Detail video YouTube buat popup: deskripsi, hashtag, tag, avatar channel. */
data class VideoDetail(
    val description: String,
    val hashtags: List<String>,
    val tags: List<String>,
    val avatarUrl: String?,
    val channelTitle: String?,
)

private val videoDetailCache = java.util.concurrent.ConcurrentHashMap<String, VideoDetail>()

/** URL thumbnail video (hqdefault selalu ada untuk video publik). */
fun thumbnailUrl(videoId: String): String =
    "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

/**
 * POST InnerTube (key publik bawaan web YouTube, bukan API key pribadi).
 * Client WEB 2.20241201.00.00 sama seperti ClipIncome private.
 */
private fun youtubeiPost(
    endpoint: String,
    videoId: String?,
    continuation: String? = null,
): JSONObject? = runCatching {
    val url = "https://www.youtube.com/youtubei/v1/$endpoint" +
        "?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8&prettyPrint=false"
    val body = JSONObject()
        .put(
            "context",
            JSONObject().put(
                "client",
                JSONObject()
                    .put("clientName", "WEB")
                    .put("clientVersion", "2.20241201.00.00")
                    // Locale Indonesia: tanpa hl/gl InnerTube mengembalikan
                    // deskripsi terjemahan Inggris (Rams 15 Des 22:47 WIB).
                    .put("hl", "id")
                    .put("gl", "ID")
            )
        )
        .apply {
            if (videoId != null) put("videoId", videoId)
            if (continuation != null) put("continuation", continuation)
        }
        .toString()
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.requestMethod = "POST"
    conn.connectTimeout = 15_000
    conn.readTimeout = 20_000
    conn.doOutput = true
    conn.setRequestProperty("Content-Type", "application/json")
    conn.setRequestProperty(
        "User-Agent",
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    )
    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
    val code = conn.responseCode
    val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
        ?.bufferedReader()?.readText().orEmpty()
    conn.disconnect()
    if (code !in 200..299 || text.isBlank()) null else JSONObject(text)
}.getOrNull()

/** Cari attributedDescription.content pertama secara rekursif. */
private fun findDescription(node: Any?): String? {
    when (node) {
        is JSONObject -> {
            val attributed = node.optJSONObject("attributedDescription")
            val content = attributed?.optString("content").orEmpty()
            if (content.isNotBlank()) return content
            val keys = node.keys()
            while (keys.hasNext()) {
                findDescription(node.opt(keys.next()))?.let { return it }
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                findDescription(node.opt(i))?.let { return it }
            }
        }
    }
    return null
}

/** Cari videoOwnerRenderer pertama: avatar terbesar + judul channel. */
private fun findChannelOwner(node: Any?): Pair<String?, String?>? {
    when (node) {
        is JSONObject -> {
            val owner = node.optJSONObject("videoOwnerRenderer")
            if (owner != null) {
                val thumbs = owner.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                var avatar: String? = null
                var bestWidth = -1
                if (thumbs != null) {
                    for (i in 0 until thumbs.length()) {
                        val t = thumbs.optJSONObject(i) ?: continue
                        val w = t.optInt("width", 0)
                        val u = t.optString("url")
                        if (u.isNotBlank() && w >= bestWidth) {
                            bestWidth = w
                            avatar = u
                        }
                    }
                }
                val titleObj = owner.optJSONObject("title")
                val title = titleObj?.optJSONArray("runs")?.optJSONObject(0)
                    ?.optString("text")?.ifBlank { null }
                    ?: titleObj?.optString("simpleText")?.ifBlank { null }
                return avatar to title
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                findChannelOwner(node.opt(keys.next()))?.let { return it }
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                findChannelOwner(node.opt(i))?.let { return it }
            }
        }
    }
    return null
}

/**
 * Ambil detail video dari InnerTube (next = deskripsi + avatar channel,
 * player = tag/keywords). Tag bisa kosong bila player kena bot-check —
 * pemanggil menyembunyikan bagian tag, bukan menampilkan data palsu.
 * Hasil sukses di-cache di memori per videoId. Gagal total -> null.
 * Panggil dari background thread.
 */
fun fetchVideoDetail(videoId: String): VideoDetail? {
    videoDetailCache[videoId]?.let { return it }
    val next = youtubeiPost("next", videoId)
    val description = next?.let { findDescription(it) }.orEmpty()
    val owner = next?.let { findChannelOwner(it) }
    val tags = runCatching {
        val player = youtubeiPost("player", videoId)
        val keywords = player?.optJSONObject("videoDetails")?.optJSONArray("keywords")
        buildList {
            if (keywords != null) {
                for (i in 0 until keywords.length()) {
                    keywords.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
    }.getOrDefault(emptyList())
    if (next == null && tags.isEmpty()) return null
    val detail = VideoDetail(
        description = description,
        hashtags = Regex("#[\\p{L}\\p{N}_]+").findAll(description)
            .map { it.value }.distinct().toList(),
        tags = tags,
        avatarUrl = owner?.first,
        channelTitle = owner?.second,
    )
    videoDetailCache[videoId] = detail
    return detail
}

/** Satu komentar YouTube (read-only; balas komentar butuh login OAuth). */
data class VideoComment(
    val author: String,
    val avatarUrl: String?,
    val text: String,
    val publishedTime: String,
    val isCreator: Boolean,
    val likeText: String?,
    val replyText: String?,
    val commentId: String = "",
    val replies: List<VideoComment> = emptyList(),
)

private val videoCommentsCache =
    java.util.concurrent.ConcurrentHashMap<String, List<VideoComment>>()

/** Cari token continuation komentar di engagementPanels secara rekursif. */
private fun findCommentsToken(node: Any?): String? {
    when (node) {
        is JSONObject -> {
            if (node.optString("panelIdentifier") ==
                "engagement-panel-comments-section"
            ) {
                val token = findContinuationToken(node)
                if (token != null) return token
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                findCommentsToken(node.opt(keys.next()))?.let { return it }
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                findCommentsToken(node.opt(i))?.let { return it }
            }
        }
    }
    return null
}

private fun findContinuationToken(node: Any?): String? {
    when (node) {
        is JSONObject -> {
            val command = node.optJSONObject("continuationCommand")
            val token = command?.optString("token").orEmpty()
            if (token.isNotBlank()) return token
            val keys = node.keys()
            while (keys.hasNext()) {
                findContinuationToken(node.opt(keys.next()))?.let { return it }
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                findContinuationToken(node.opt(i))?.let { return it }
            }
        }
    }
    return null
}

/**
 * Kumpulkan semua commentEntityPayload secara rekursif.
 * minReplyLevel=1 buat respons balasan: hanya payload level>=1 yang
 * diambil (induk level 0 di respons yang sama dilewati).
 */
private fun collectComments(
    node: Any?,
    out: MutableList<VideoComment>,
    minReplyLevel: Int = 0,
) {
    when (node) {
        is JSONObject -> {
            val payload = node.optJSONObject("commentEntityPayload")
            if (payload != null) {
                val props = payload.optJSONObject("properties")
                val author = payload.optJSONObject("author")
                val toolbar = payload.optJSONObject("toolbar")
                val text = props?.optJSONObject("content")
                    ?.optString("content").orEmpty()
                val replyLevel = props?.optInt("replyLevel", 0) ?: 0
                if (text.isNotBlank() && replyLevel >= minReplyLevel) {
                    out.add(
                        VideoComment(
                            author = author?.optString("displayName")
                                ?.ifBlank { null } ?: "-",
                            avatarUrl = author?.optString("avatarThumbnailUrl")
                                ?.ifBlank { null },
                            text = text,
                            publishedTime = props?.optString("publishedTime")
                                .orEmpty(),
                            isCreator = author?.optBoolean("isCreator") ?: false,
                            likeText = toolbar?.optString("likeCountA11y")
                                ?.ifBlank { null }
                                ?: toolbar?.optString("likeCountNotliked")
                                    ?.ifBlank { null },
                            replyText = toolbar?.optString("replyCountA11y")
                                ?.ifBlank { null }
                                ?: toolbar?.optString("replyCount")
                                    ?.ifBlank { null },
                            commentId = props?.optString("commentId")
                                .orEmpty(),
                        )
                    )
                }
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                collectComments(node.opt(keys.next()), out, minReplyLevel)
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                collectComments(node.opt(i), out, minReplyLevel)
            }
        }
    }
}

/**
 * Petakan commentId induk -> token continuation balasan dari
 * commentThreadRenderer di respons komentar. Hanya thread yang punya
 * replies.commentRepliesRenderer yang masuk peta.
 */
private fun collectReplyTokens(node: Any?, out: MutableMap<String, String>) {
    when (node) {
        is JSONObject -> {
            val thread = node.optJSONObject("commentThreadRenderer")
            if (thread != null) {
                val commentId = thread.optJSONObject("commentViewModel")
                    ?.optJSONObject("commentViewModel")
                    ?.optString("commentId").orEmpty()
                val replies = thread.optJSONObject("replies")
                    ?.optJSONObject("commentRepliesRenderer")
                val token = replies?.optJSONArray("contents")
                    ?.optJSONObject(0)
                    ?.optJSONObject("continuationItemRenderer")
                    ?.optJSONObject("continuationEndpoint")
                    ?.optJSONObject("continuationCommand")
                    ?.optString("token")?.ifBlank { null }
                    ?: replies?.let { findContinuationToken(it) }
                if (commentId.isNotBlank() && !token.isNullOrBlank()) {
                    out[commentId] = token
                }
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                collectReplyTokens(node.opt(keys.next()), out)
            }
        }
        is JSONArray -> {
            for (i in 0 until node.length()) {
                collectReplyTokens(node.opt(i), out)
            }
        }
    }
}

/**
 * Ambil balasan satu thread dari token continuation-nya. Respons
 * kadang kosong/non-JSON sesaat -> retry sekali. Gagal ->
 * emptyList, induk tetap tampil dengan hitungan reply-nya.
 */
private fun fetchCommentReplies(token: String): List<VideoComment> {
    val response = youtubeiPost("next", null, token)
        ?: youtubeiPost("next", null, token)
        ?: return emptyList()
    return buildList { collectComments(response, this, minReplyLevel = 1) }
        .distinctBy { it.commentId.ifBlank { it.author + it.text } }
}

/**
 * Ambil komentar video dari InnerTube: next pertama buat token
 * continuation panel komentar, next kedua dengan token itu buat daftar
 * commentEntityPayload. Thread yang punya balasan (maks 10 pertama)
 * diambil balasannya lewat token commentThreadRenderer dan ditempel
 * bersarang ke induknya; gagal satu thread tidak menggagalkan sisanya.
 * Hasil di-cache per videoId. Gagal -> null, tidak ada komentar ->
 * emptyList. Panggil dari background thread.
 */
fun fetchVideoComments(videoId: String): List<VideoComment>? {
    videoCommentsCache[videoId]?.let { return it }
    val comments = runCatching {
        val first = youtubeiPost("next", videoId) ?: return@runCatching null
        val token = findCommentsToken(first) ?: return@runCatching emptyList<VideoComment>()
        val second = youtubeiPost("next", null, token)
            ?: return@runCatching null
        val parents = buildList { collectComments(second, this) }
        val replyTokens = buildMap { collectReplyTokens(second, this) }
        if (replyTokens.isEmpty()) return@runCatching parents
        var fetchedThreads = 0
        parents.map { parent ->
            val replyToken = replyTokens[parent.commentId]
            if (replyToken == null || fetchedThreads >= 10) {
                parent
            } else {
                fetchedThreads++
                val replies = runCatching { fetchCommentReplies(replyToken) }
                    .getOrDefault(emptyList())
                if (replies.isEmpty()) parent else parent.copy(replies = replies)
            }
        }
    }.getOrNull()
    if (!comments.isNullOrEmpty()) videoCommentsCache[videoId] = comments
    return comments
}
