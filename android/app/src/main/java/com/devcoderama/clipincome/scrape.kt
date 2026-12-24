package com.devcoderama.clipincome

// Parser halaman analitik platform, dijalankan di WebView sesi user sendiri
// lewat evaluateJavascript. Multi-strategi TANPA selector class (class situs
// bisa berubah), karena DOM nyata bisa berbeda dari fixture:
//  A. anchor tautan video (youtube/instagram/threads/tiktok),
//  B. elemen kartu terkecil yang memuat status + (Rp/views), video_id
//     diambil dari atribut/innerHTML mana pun (thumbnail i.ytimg.com/vi/ID,
//     data-video-id, onclick, /embed/, /shorts/, watch?v=).
// Hasil membawa debug (url, panjang teks, jumlah anchor/status) supaya
// kegagalan 0 kartu bisa didiagnosis dari pesan error aplikasi.
// JS yang sama persis dites di Chromium lokal (docs/parser-test.md).
//
// SCRAPE_JS_BEGIN
const val SCRAPE_JS = """
(function(platform){
  function txt(el){return (el&&el.innerText?el.innerText:'').trim();}
  function parseNum(s,us){
    if(!s)return null;
    s=String(s).trim().toLowerCase().replace(/rp|\$|idr/g,'').trim();
    var mult=1;
    if(/rb|ribu|\bk\b/.test(s))mult=1e3;
    else if(/jt|juta|\bm\b/.test(s))mult=1e6;
    s=s.replace(/rb|ribu|jt|juta|k|m/g,'').trim();
    if(us){s=s.replace(/,/g,'');}
    else{s=s.replace(/\.(?=\d{3}(\D|$))/g,'').replace(',','.');}
    var n=parseFloat(s);
    return isNaN(n)?null:Math.round(n*mult);
  }
  var us=(platform==='Whop');
  var bodyText=txt(document.body);
  var loginWall=/\/(login|signin|sign-in|masuk|auth)/i.test(location.pathname)
    ||/accounts\.google\.com/.test(location.hostname);
  var statusRe=/(Need\s*Action|Ditinjau|Campaign\s*Selesai|Tidak\s*Lolos|Menunggu\s*(?:Review|Diproses)|Approved|Disetujui|Pending|Menunggu|In Review|Rejected|Ditolak|Paid|Dibayar)/i;
  var idRe=/(?:shorts\/|watch\?v=|youtu\.be\/|embed\/|vi\/|reel\/|p\/|post\/|video\/)([A-Za-z0-9_-]{5,})/;
  var idAttrRe=/video[_-]?id["'=:\s]+([A-Za-z0-9_-]{5,})/i;
  function idFromString(s){
    if(!s)return null;
    var dec=s; try{dec=decodeURIComponent(s);}catch(e){}
    var m=dec.match(idRe)||dec.match(idAttrRe);
    return m?m[1]:null;
  }
  function idFromElement(el){
    var nodes=[el].concat(Array.prototype.slice.call(el.querySelectorAll('*')));
    for(var i=0;i<nodes.length;i++){
      var attrs=nodes[i].attributes||[];
      for(var j=0;j<attrs.length;j++){
        var v=idFromString(attrs[j].value);
        if(v)return v;
      }
    }
    return idFromString(el.innerHTML);
  }
  function hrefFromElement(el,vid){
    var a=el.querySelector('a[href]');
    if(a&&/youtube|youtu\.be|instagram|threads|tiktok/.test(a.href))return a.href;
    return 'https://youtube.com/shorts/'+vid;
  }
  var seen={},reports=[];
  function parseCard(card,vid,href){
    // Kartu analitik sering tanpa anchor: id asli ada di thumbnail
    // i.ytimg.com/vi/ID atau atribut lain di dalam kartu.
    if(/^syn_/.test(vid)){var real=idFromElement(card);if(real)vid=real;}
    var lines=txt(card).split('\n').map(function(s){return s.trim();}).filter(Boolean);
    var joined=lines.join(' | ');
    var status=(joined.match(statusRe)||[])[1]||'';
    // Need Action/Rejected/Ditinjau/banding (Menunggu Review/Diproses
    // sesudah ditolak) BUKAN Pending tab konten.com — dulu 5 kartu
    // Need Action ikut terhitung Pending (8 vs 3, 23 Des 2026).
    // Urutan: penolakan/banding dulu, baru approved/paid/pending.
    if(/ditinjau/i.test(joined))status='Ditinjau';
    else if(/need\s*action|tidak\s*lolos|ditolak|rejected|menunggu\s*(review|diproses)/i.test(joined))status='Rejected';
    else if(/campaign\s*selesai/i.test(joined))status='Campaign Selesai';
    else if(/dibayar|paid/i.test(status))status='Paid';
    else if(/disetujui|approved/i.test(status))status='Approved';
    else if(/pending|menunggu|in review/i.test(status))status='Pending';
    else status='Tidak Diketahui';
    var moneyAll=joined.match(/Rp\s?[\d.,]+|\${'$'}\s?[\d.,]+/g)||[];
    var moneyMatch=null;
    var labelled=joined.match(/(?:est\.?\s*payout|estimasi|payout|pendapatan|penghasilan|earnings?)[^R$]{0,30}(Rp\s?[\d.,]+|Rp\s*-|\${'$'}\s?[\d.,]+)/i);
    if(labelled)moneyMatch=labelled[1];
    else if(moneyAll.length)moneyMatch=moneyAll[moneyAll.length-1];
    var est=moneyMatch?parseNum(moneyMatch,us):null;
    if(moneyMatch&&/Rp\s*-/.test(moneyMatch))est=0;
    var views=null;
    var vm=joined.match(/([\d][\d.,]*\s?(?:rb|jt|k|m)?)\s*(?:views?|ditonton|tayangan)/i)
      ||joined.match(/(?:views?|ditonton|tayangan)\s*[:\-]?\s*([\d][\d.,]*\s?(?:rb|jt|k|m)?)/i);
    if(vm)views=parseNum(vm[1],us);
    var channel=null;
    var chm=joined.match(/@[\w.\-]+/);
    if(chm)channel=chm[0];
    var cand=lines.filter(function(l){
      return l.length>=4&&!statusRe.test(l)&&!/budget\s*habis/i.test(l)
        &&!/^(est\.?\s*payout|views?\s*berjalan|sedang\s*diproses|berhasil\s*diproses)/i.test(l)
        &&!/^Rp|^\${'$'}/.test(l)
        &&!/view|ditonton|tayangan/i.test(l)&&!/^\d{1,2}[\/\- ]\d{1,2}[\/\- ]\d{2,4}$/.test(l)
        &&l!==channel&&!/^(estimasi|payout|pendapatan|penghasilan)$/i.test(l);
    });
    var campaign=cand.length?cand[0]:null;
    var title=null;
    if(cand.length>1)title=cand.slice(1).sort(function(x,y){return y.length-x.length;})[0];
    else if(cand.length===1)title=cand[0];
    seen[vid]=1;
    // Label Budget Habis di kartu: Views Berjalan hangus, Est Payout
    // kartu (Sedang/Berhasil Diproses, Rp- bila kosong) angka final.
    // Alasan ditolak/ditinjau dari teks kartu (Rams 25 Des 2026).
    var reasonLines=lines.filter(function(l){
      return /alasan|ditolak karena|tidak memenuhi|pembayaran ditinjau|engagement|bot|spam|opening|hashtag tidak|brief|melanggar|sisa banding|ajukan banding/i.test(l)
        && l.length>=8 && l.length<=300;
    });
    var reason=reasonLines.length?reasonLines.join(' — '):null;
    var budgetHabis=/budget\s*habis/i.test(joined);
    reports.push({video_url:href,video_id:vid,campaign:campaign,channel:channel,
      title:title,views:views,status:status,
      est_payout:us?null:(budgetHabis?(est||0):est),
      budget_habis:budgetHabis,reason:reason,
      est_text:moneyMatch});
  }
  // Strategi A: anchor tautan video.
  var anchors=Array.prototype.slice.call(document.querySelectorAll('a[href]'))
    .filter(function(a){return /youtube\.com|youtu\.be|instagram\.com|threads\.(net|com)|tiktok\.com/.test(a.href);});
  anchors.forEach(function(a){
    var vid=idFromString(a.href);
    if(!vid||seen[vid])return;
    var node=a,card=null;
    for(var i=0;i<10&&node&&node!==document.body;i++){
      node=node.parentElement;
      if(!node)break;
      var t=txt(node);
      if(t.length>2000)break;
      if(statusRe.test(t)&&(/Rp|\${'$'}/.test(t)||/view|ditonton|tayangan/i.test(t))){card=node;break;}
    }
    if(!card){node=a;for(var j=0;j<3&&node.parentElement;j++)node=node.parentElement;card=node;}
    parseCard(card,vid,a.href);
  });
  // Strategi B: kartu terkecil berstatus (tanpa anchor video pun terbaca).
  var statusHits=0;
  // Selalu jalan (bukan hanya saat anchor kosong): kartu Budget Habis
  // di analitik adalah sumber label + est aman final, sedangkan API
  // tracked-videos terbukti tidak membawa label itu (17 Des 2026
  // Karomah tetap kehitung penuh di HP Rams sesudah v0.1.19).
  if(true){
    var els=Array.prototype.slice.call(
      document.querySelectorAll('div,li,article,tr,section'));
    var qualifying=els.filter(function(el){
      var t=txt(el);
      return t.length>=20&&t.length<=1500&&statusRe.test(t)
        &&(/Rp|\${'$'}/.test(t)||/view|ditonton|tayangan/i.test(t));
    });
    statusHits=qualifying.length;
    // Buang ancestor yang memuat kartu kualifikasi lain di dalamnya.
    var leaves=qualifying.filter(function(el){
      return !qualifying.some(function(other){return other!==el&&el.contains(other);});
    });
    // Kartu berstatus tanpa tautan/id (DOM nyata konten.com: 61 elemen
    // berstatus, 0 tautan): tetap parse, video_id sintetis stabil dari
    // campaign|channel|views-awal-terurut. Ordinal membedakan dua video
    // campaign+channel sama; views TIDAK masuk hash supaya id awet.
    var synthCount={};
    leaves.forEach(function(el){
      // Leaf terkecil bisa cuma sub-blok status+Budget Habis+est,
      // tanpa campaign/channel/views. Panjat ancestor (teks tetap
      // seukuran satu kartu) supaya merge bisa cocokkan kartu ke
      // baris API per channel+views / campaign.
      if(/budget\s*habis/i.test(txt(el))){
        var anc=el;
        for(var up=0;up<6&&anc.parentElement;up++){
          var candAnc=anc.parentElement, ct=txt(candAnc);
          if(ct.length>2000)break;
          anc=candAnc;
          if(/@[\w.\-]+/.test(ct)&&/views?|ditonton/i.test(ct))break;
        }
        el=anc;
      }
      var vid=idFromElement(el);
      if(vid&&seen[vid])return;
      if(!vid){
        var t=txt(el);
        // Sudah ada kartu ber-id asli: kartu sintetis hanya diambil
        // bila berlabel Budget Habis (buat koreksi campaign), sisanya
        // sampah scrape yang dulu mengotori database.
        if(reports.length>0&&!/budget\s*habis/i.test(t))return;
        var ch=(t.match(/@[\w.\-]+/)||[''])[0];
        var first=t.split('\n').map(function(x){return x.trim();}).filter(Boolean)[0]||'';
        var key=first+'|'+ch;
        synthCount[key]=(synthCount[key]||0)+1;
        var h=5381,src=key+'#'+synthCount[key];
        for(var i=0;i<src.length;i++)h=((h<<5)+h+src.charCodeAt(i))|0;
        vid='syn_'+(h>>>0).toString(36);
        if(seen[vid])return;
        parseCard(el,vid,'https://konten.com/clipper-analytic#'+vid);
        return;
      }
      parseCard(el,vid,hrefFromElement(el,vid));
    });
  }
  function moneyAfter(label){
    var re=new RegExp(label+'[^0-9$]{0,40}(Rp\\s?[\\d.,]+|\\$\\s?[\\d.,]+)','i');
    var mm=bodyText.match(re);
    return mm?parseNum(mm[1],us):null;
  }
  var payout=null;
  var bisa=moneyAfter('Bisa Dicairkan');
  if(bisa!==null)payout={bisa_dicairkan:bisa,sedang_diproses:moneyAfter('Sedang Diproses')||0};
  var balance=moneyAfter('Balance')||moneyAfter('Saldo');
  return JSON.stringify({url:location.href,login_wall:loginWall&&reports.length===0,
    reports:reports,payout:payout,balance:balance,
    debug:{text_length:bodyText.length,anchors:anchors.length,
      status_hits:statusHits,path:location.pathname}});
})
"""
// SCRAPE_JS_END

data class ScrapeResult(
    val payload: org.json.JSONObject,
    val videoCount: Int,
    val payoutText: String?,
    val loginWall: Boolean,
    val debugText: String,
)

/** Ubah hasil JS scrape jadi payload /api/ingest (hanya kolom pub_reports). */
fun buildIngestPayload(platform: String, rawJsResult: String): ScrapeResult {
    val inner = org.json.JSONObject(
        org.json.JSONArray("[$rawJsResult]").getString(0)
    )
    val loginWall = inner.optBoolean("login_wall", false)
    val reportsIn = inner.optJSONArray("reports") ?: org.json.JSONArray()
    val reports = org.json.JSONArray()
    var payoutSum = 0L
    for (i in 0 until reportsIn.length()) {
        val r = reportsIn.getJSONObject(i)
        // Baris sintetis strategi B (syn_*) TIDAK di-ingest: itu kartu
        // halaman tanpa id video asli, campaign-nya teks views dan
        // channel/views/est kosong — dulu 23 baris sampah seperti ini
        // menetap di database dan tampil sebagai grup channel palsu.
        // Pratinjau lokal saja; sinkron yang hanya menghasilkan syn_*
        // dianggap gagal baca halaman, bukan sukses menyimpan sampah.
        // syn_* Budget Habis dipertahankan khusus buat mergeBudgetHabis:
        // kartu analitik tanpa id asli adalah satu-satunya sumber
        // label+est aman. Server tetap memfilter syn_* saat ingest,
        // jadi baris ini tidak pernah tersimpan sebagai laporan.
        // (Bug v0.1.20: syn_* dibuang di sini, merge menerima 0 kartu,
        // sinkron Rams 17 Des 05:15 balik Rp4.057.335.)
        if (r.optString("video_id").startsWith("syn_") &&
            !r.optBoolean("budget_habis", false)) continue
        val row = org.json.JSONObject()
            .put("platform", platform)
            .put("video_url", r.optString("video_url"))
            .put("video_id", r.optString("video_id"))
            .put("status", r.optString("status").ifBlank { "Tidak Diketahui" })
        if (!r.isNull("campaign")) row.put("campaign", r.optString("campaign"))
        // Channel kosong tetap dikirim dengan fallback: video yang sudah
        // di-submit tidak boleh hilang dari aplikasi.
        row.put("channel", channelOrFallback(
            if (r.isNull("channel")) null else r.optString("channel")))
        if (!r.isNull("title")) row.put("title", r.optString("title"))
        if (!r.isNull("reason") && r.optString("reason").isNotBlank())
            row.put("reason", r.optString("reason"))
        if (!r.isNull("views")) row.put("views", r.optLong("views"))
        if (!r.isNull("est_payout")) {
            row.put("est_payout", r.optLong("est_payout"))
            payoutSum += r.optLong("est_payout")
        }
        if (r.optBoolean("budget_habis", false)) {
            row.put("budget_habis", true)
            if (r.isNull("est_payout")) row.put("est_payout", 0)
            // Tarif lama di DB wajib tertimpa null: tanpa ini API/
            // aplikasi menghitung ulang views x tarif dan Views
            // Berjalan hangus ikut terhitung (terbukti v0.1.18).
            for (k in listOf("min_cpm", "full_cpm", "pay_at_min", "pay_at_full")) {
                row.put(k, org.json.JSONObject.NULL)
            }
        }
        reports.put(row)
    }
    val payload = org.json.JSONObject()
        .put("platform", platform)
        .put("reports", reports)
    var payoutText: String? = null
    val payout = inner.optJSONObject("payout")
    if (payout != null) {
        payload.put("payout", payout)
        payoutText = "Bisa dicairkan Rp${payout.optLong("bisa_dicairkan")}" +
            " • Sedang diproses Rp${payout.optLong("sedang_diproses")}"
    } else if (!inner.isNull("balance")) {
        payoutText = "Saldo ${inner.optLong("balance")}"
    } else if (payoutSum > 0) {
        payoutText = "Total estimasi Rp$payoutSum"
    }
    val debug = inner.optJSONObject("debug")
    val debugText = if (debug != null) {
        "halaman ${debug.optString("path")} • teks ${debug.optInt("text_length")} " +
            "karakter • ${debug.optInt("anchors")} tautan video • " +
            "${debug.optInt("status_hits")} kartu berstatus"
    } else "tanpa info debug"
    return ScrapeResult(payload, reports.length(), payoutText, loginWall, debugText)
}


/**
 * Gabung koreksi Budget Habis dari kartu analitik ke payload API.
 * API tracked-videos tidak terbukti membawa label Budget Habis dan
 * est mentahnya bisa memuat Views Berjalan yang hangus; kartu
 * analitik menampilkan label + Est Payout aman (Sedang/Berhasil
 * Diproses, Rp- = 0). Cocokkan per video_id asli; kartu sintetis
 * syn_* hanya dipakai sebagai penanda campaign: semua baris API
 * campaign yang sama ditandai budget_habis + tarif dikosongkan,
 * est baris yang tidak cocok id TIDAK diubah (tidak mengarang).
 */
fun mergeBudgetHabis(api: ScrapeResult, analytic: ScrapeResult?): ScrapeResult {
    if (analytic == null) return api
    val apiReports = api.payload.optJSONArray("reports") ?: return api
    val anReports = analytic.payload.optJSONArray("reports")
        ?: return api
    fun normHandle(v: String) = v.trim().lowercase().removePrefix("@")
    val habisCards = mutableListOf<org.json.JSONObject>()
    val habisCampaigns = mutableSetOf<String>()
    for (i in 0 until anReports.length()) {
        val r = anReports.getJSONObject(i)
        if (!r.optBoolean("budget_habis", false)) continue
        habisCards.add(r)
        r.optString("campaign").trim().lowercase()
            .takeIf { it.isNotBlank() && it != "budget habis" }
            ?.let { habisCampaigns.add(it) }
    }
    if (habisCards.isEmpty()) return api
    // Cocokkan kartu ke baris API: video_id asli > channel+views >
    // views unik di campaign habis. Kartu analitik tidak membawa id
    // asli (syn_*), jadi channel+views adalah jalur utamanya.
    val usedCards = mutableSetOf<Int>()
    fun findCard(row: org.json.JSONObject): org.json.JSONObject? {
        val vid = row.optString("video_id")
        val channel = normHandle(row.optString("channel"))
        val views = if (row.isNull("views")) -1L else row.optLong("views")
        var bestIdx = -1
        var bestScore = 0
        for ((idx, card) in habisCards.withIndex()) {
            if (idx in usedCards) continue
            val cardVid = card.optString("video_id")
            val cardChannel = normHandle(card.optString("channel"))
            val cardViews = if (card.isNull("views")) -1L else card.optLong("views")
            val score = when {
                cardVid.isNotBlank() && !cardVid.startsWith("syn_") &&
                    cardVid == vid -> 100
                channel.isNotBlank() && cardChannel == channel &&
                    views > 0 && cardViews == views -> 90
                views > 0 && cardViews == views &&
                    habisCards.count {
                        !it.isNull("views") && it.optLong("views") == views
                    } == 1 -> 80
                else -> 0
            }
            if (score > bestScore) { bestScore = score; bestIdx = idx }
        }
        if (bestIdx < 0) return null
        usedCards.add(bestIdx)
        return habisCards[bestIdx]
    }
    var corrected = 0
    var campaignOnly = 0
    for (i in 0 until apiReports.length()) {
        val row = apiReports.getJSONObject(i)
        val card = findCard(row)
        val campaignHabis = row.optString("campaign").trim().lowercase() in habisCampaigns
        if (card == null && !campaignHabis &&
            !row.optBoolean("budget_habis", false)) continue
        row.put("budget_habis", true)
        for (k in listOf("min_cpm", "full_cpm", "pay_at_min", "pay_at_full")) {
            row.put(k, org.json.JSONObject.NULL)
        }
        if (card != null) {
            // Est aman final dari kartu (0 bila Rp-).
            row.put("est_payout",
                if (card.isNull("est_payout")) 0 else card.optLong("est_payout"))
            corrected++
        } else {
            // Campaign habis tapi kartu per-video tidak cocok: est
            // tier di baris ini memuat Views Berjalan hangus, TIDAK
            // boleh dikirim apa adanya. Sentinel -1 = server
            // mempertahankan est aman tersimpan (0 bila belum ada).
            row.put("est_payout", -1)
            campaignOnly++
        }
    }
    return ScrapeResult(api.payload, api.videoCount, api.payoutText,
        false, api.debugText + " | kartu budget_habis ${habisCards.size}" +
            " terkoreksi $corrected campaign-saja $campaignOnly" +
            " | campaign habis ${habisCampaigns.size}")
}

// ---- Jalur utama konten.com: API langsung (ide Rams) ----
// Sesudah login WebView, access token Supabase auth konten.com ada di
// localStorage origin konten.com. JS ini mengambilnya DI DALAM WebView
// (token tidak pernah keluar HP kecuali ke gateway.konten.com sendiri),
// lalu GET tracked-videos. Hasil dikirim ke Kotlin lewat
// window.__clipApiResult dan di-poll. Bila API gagal/401, sinkron jatuh
// ke scraping halaman (fallback). Token kedaluwarsa ~1 jam: memuat ulang
// halaman konten.com membuat sesi WebView me-refresh token sendiri.
const val KONTEN_API_JS = """
(function(){
  window.__clipApiResult = null;
  function findToken(){
    try{
      for(var i=0;i<localStorage.length;i++){
        var k=localStorage.key(i);
        if(!k || k.indexOf('auth')<0) continue;
        var v=localStorage.getItem(k);
        if(!v) continue;
        try{
          var o=JSON.parse(v);
          var t=o.access_token || (o.currentSession&&o.currentSession.access_token)
            || (o.session&&o.session.access_token);
          if(t) return t;
        }catch(e){}
        var m=v.match(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/);
        if(m) return m[0];
      }
    }catch(e){}
    return null;
  }
  var token=findToken();
  if(!token){ window.__clipApiResult=JSON.stringify({ok:false,error:'no_token'}); return 'no_token'; }
  fetch('https://gateway.konten.com/api/tracked-videos?scope=self',{
    method:'GET',
    headers:{'authorization':'Bearer '+token,'accept':'application/json'},
    credentials:'include'
  }).then(function(r){
    return r.text().then(function(t){
      window.__clipApiResult=JSON.stringify({ok:r.ok,status:r.status,body:t.slice(0,200000)});
    });
  }).catch(function(e){
    window.__clipApiResult=JSON.stringify({ok:false,error:String(e)});
  });
  return 'started';
})()
"""

/** Parse respons JSON tracked-videos (bentuk fleksibel) jadi payload ingest. */
fun buildApiPayload(platform: String, rawJsResult: String): ScrapeResult? {
    val outer = org.json.JSONObject(
        org.json.JSONArray("[$rawJsResult]").getString(0)
    )
    if (!outer.optBoolean("ok", false)) return null
    return buildApiPayloadFromBody(platform, outer.optString("body"))
}

fun buildApiPayloadFromBody(platform: String, body: String): ScrapeResult? {
    if (body.isBlank()) return null
    val root = org.json.JSONTokener(body).nextValue()
    val items: org.json.JSONArray = when (root) {
        is org.json.JSONArray -> root
        is org.json.JSONObject -> {
            var arr: org.json.JSONArray? = null
            for (key in listOf("videos", "data", "tracked_videos", "items", "results")) {
                arr = root.optJSONArray(key)
                if (arr != null) break
            }
            arr ?: return null
        }
        else -> return null
    }
    fun pick(o: org.json.JSONObject, vararg keys: String): String? {
        for (k in keys) {
            if (!o.isNull(k)) {
                val v = o.opt(k)
                if (v is org.json.JSONObject) {
                    pick(v, "username", "handle", "account_username",
                        "channel_handle", "name", "display_name",
                        "channel_name", "title")?.let { return it }
                } else if (v != null && v.toString().isNotBlank()) return v.toString()
            }
        }
        return null
    }
    fun pickLong(o: org.json.JSONObject, vararg keys: String): Long? {
        for (k in keys) {
            if (!o.isNull(k)) {
                val v = o.opt(k)
                val n = when (v) {
                    is Number -> v.toLong()
                    is String -> v.replace(Regex("[^0-9]"), "").toLongOrNull()
                    else -> null
                }
                if (n != null) return n
            }
        }
        return null
    }
    // Seperti pickLong tapi lewati 0: total_earned konten.com sering 0
    // padahal indication/estimated_payout terisi — dulu 0 itu yang
    // diambil dan field berikutnya tidak pernah dicoba, est jadi Rp0.
    fun pickLongNonZero(o: org.json.JSONObject, vararg keys: String): Long? {
        for (k in keys) {
            val n = pickLong(o, k)
            if (n != null && n != 0L) return n
        }
        return null
    }
    fun pickDouble(o: org.json.JSONObject, vararg keys: String): Double? {
        for (k in keys) {
            if (!o.isNull(k)) {
                val v = o.opt(k)
                val n = when (v) {
                    is Number -> v.toDouble()
                    is String -> v.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
                    else -> null
                }
                if (n != null && n > 0) return n
            }
        }
        return null
    }
    // Budget Habis: label itu tampil di kartu analitik konten.com
    // (17 Des 2026 semua kartu Karomah). Field persisnya di respons
    // tracked-videos belum terkonfirmasi (fixture 13 Des tidak
    // memuatnya), jadi deteksi dari nilai string mana pun di item
    // (termasuk objek bersarang campaign/display_status) yang
    // memuat "budget habis", atau boolean budget_exhausted sejenis.
    // Bukan mengarang field: labelnya dicari di data asli respons.
    fun isBudgetHabis(node: Any?, depth: Int = 0, ctx: String = ""): Boolean {
        if (node == null || depth > 5) return false
        // Normalisasi: camelCase dipecah, _/- jadi spasi, huruf kecil.
        // "budget_habis"/"BudgetHabis"/"BUDGET-EXHAUSTED" semua jadi
        // "budget habis"/"budget exhausted".
        fun norm(s: String): String = s
            .replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
            .lowercase().replace(Regex("[_\\-]+"), " ")
            .replace(Regex("\\s+"), " ").trim()
        val habisWords = setOf("habis", "exhausted", "depleted", "ended",
            "completed", "closed", "selesai", "finished")
        return when (node) {
            is String -> {
                val v = norm(node)
                // end_cause terisi = earning video ini sudah berakhir
                // (field asli tracked-videos, terlihat di debug sinkron
                // 17 Des 05:14; nilainya tidak tertangkap regex lama).
                (ctx.contains("end cause") && v.isNotBlank()) ||
                v.contains("budget habis") || v.contains("budget exhausted") ||
                v.split(" ").any { it in setOf("habis", "exhausted", "depleted") } ||
                    // Enum pada key budget/campaign, mis.
                    // budget_status:"exhausted", campaign:{status:"selesai"}.
                    // Nilai harus persis enum (atau key status/state/label)
                    // supaya judul campaign biasa tidak ikut tertandai.
                    ((ctx.contains("budget") || ctx.contains("campaign")) &&
                        (v in habisWords ||
                            (Regex("(^| )(status|state|label)( |$)").containsMatchIn(ctx) &&
                                v.split(" ").any { it in habisWords })))
            }
            is Boolean -> node && (
                (ctx.contains("budget") && habisWords.any { ctx.contains(it) }) ||
                    (ctx.contains("campaign") &&
                        listOf("ended", "closed", "finished", "completed", "selesai")
                            .any { ctx.contains(it) }))
            is Number -> node.toDouble() == 0.0 && ctx.contains("budget") &&
                listOf("remaining", "left", "tersisa", "sisa").any { ctx.contains(it) }
            is org.json.JSONObject -> {
                val keys = node.keys()
                var found = false
                while (!found && keys.hasNext()) {
                    val k = keys.next()
                    val v = node.opt(k)
                    val kNorm = norm(k)
                    val childCtx = if (ctx.isEmpty()) kNorm else "$ctx $kNorm"
                    found = when {
                        // budget_exhausted_at terisi = sudah habis.
                        v is String && v.isNotBlank() &&
                            kNorm.contains("budget") &&
                            (kNorm.contains("exhaust") || kNorm.contains("habis")) &&
                            kNorm.contains("at") -> true
                        // budget_available/budget_active false.
                        v == false && kNorm.contains("budget") &&
                            (kNorm.contains("available") || kNorm.contains("active")) -> true
                        // Sisa budget "0" sebagai string.
                        v is String && v.trim().toDoubleOrNull() == 0.0 &&
                            childCtx.contains("budget") &&
                            listOf("remaining", "left", "tersisa", "sisa")
                                .any { childCtx.contains(it) } -> true
                        else -> isBudgetHabis(v, depth + 1, childCtx)
                    }
                }
                found
            }
            is org.json.JSONArray -> {
                var found = false
                for (i in 0 until node.length()) {
                    if (isBudgetHabis(node.opt(i), depth + 1, ctx)) { found = true; break }
                }
                found
            }
            else -> false
        }
    }
    val reports = org.json.JSONArray()
    var payoutSum = 0L
    for (i in 0 until items.length()) {
        val o = items.optJSONObject(i) ?: continue
        val url = pick(o, "video_url", "url", "link", "youtube_url", "content_url",
            "link_url", "post_url", "media_url", "permalink")
        var vid = pick(o, "video_id", "youtube_video_id", "content_id", "youtube_id")
        if (vid != null && !Regex("^[A-Za-z0-9_-]{6,20}$").matches(vid)) vid = null
        if (vid == null) {
            val sumber = listOfNotNull(url, pick(o, "thumbnail_url", "thumbnail"))
            for (src in sumber) {
                vid = Regex("(?:shorts/|watch\\?v=|youtu\\.be/|embed/|vi/)([A-Za-z0-9_-]{5,})")
                    .find(src)?.groupValues?.get(1)
                if (vid != null) break
            }
        }
        if (vid == null) continue
        // Status review yang sebenarnya ada di review_status/
        // display_status; field "status" konten.com bisa berarti ambang
        // views tercapai, bukan lolos review — dulu video yang masih
        // Pending/review tercatat Approved gara-gara urutan ini.
        val statusRaw = pick(o, "review_status", "display_status", "status",
            "metrics_status", "state") ?: ""
        // Semua field status digabung: kartu Need Action bisa membawa
        // review_status="menunggu review" (banding) sementara status
        // lain bilang rejected — ambil yang paling menentukan.
        // Pending HANYA pending_review/pending normal (tab Pending
        // konten.com); Need Action/Ditinjau/banding/Campaign Selesai
        // dan status tak dikenal TIDAK boleh jadi Pending (bug
        // 23 Des 2026: Pending aplikasi 8 vs konten.com 3).
        val statusBlob = listOf("review_status", "display_status", "status",
            "metrics_status", "state", "appeal_status", "banding_status")
            .mapNotNull { pick(o, it) }.joinToString(" | ")
            .ifBlank { statusRaw }
        fun blobHas(vararg words: String) =
            words.any { statusBlob.contains(it, true) }
        var status = when {
            blobHas("need_action", "need action", "reject", "tolak",
                "tidak lolos", "ditinjau", "banding", "appeal",
                "menunggu review", "menunggu diproses",
                "menunggu_review", "menunggu_diproses") -> "Rejected"
            blobHas("campaign selesai", "campaign_selesai",
                "campaign ended", "campaign_ended") -> "Campaign Selesai"
            blobHas("approv", "setujui") -> "Approved"
            blobHas("paid", "bayar") ||
                o.optBoolean("is_claimed", false) -> "Paid"
            blobHas("pending", "menunggu", "in review", "in_review") -> "Pending"
            else -> "Tidak Diketahui"
        }
        val row = org.json.JSONObject()
            .put("platform", platform)
            .put("video_url", url ?: "https://youtube.com/shorts/$vid")
            .put("video_id", vid)
            .put("status", status)
        pick(o, "campaign_title", "campaign", "campaign_name")?.let { row.put("campaign", it) }
        // Nama channel/handle akun terhubung: bentuk field bisa beda per
        // platform/akun (objek verified_account, social_account, dst).
        // Kalau semua kosong, fallback "Channel tidak diketahui" —
        // jangan kosong, baris tanpa channel dulu dibuang API+aplikasi
        // sehingga channel yang sudah submit tidak muncul.
        val channel = pick(o, "verified_account", "social_account",
            "social_account_username", "account_username", "username",
            "channel", "channel_name", "channel_handle", "channel_title",
            "handle", "account", "owner", "creator", "author")
        row.put("channel", channelOrFallback(channel))
        // Judul konten.com = baris pertama description; Ternak = video_label.
        val title = pick(o, "video_label", "title", "video_title", "caption")
            ?: pick(o, "description")?.lineSequence()?.firstOrNull()?.trim()
        title?.let { row.put("title", it) }
        val views = pickLong(o, "current_views", "views", "view_count", "total_views")
        views?.let { row.put("views", it) }
        // est: lewati 0 dari total_earned, coba indication dst.
        // CATATAN: field itu nyangkut di angka submit/approval awal
        // dan tidak ikut naik saat views naik (15 Des: views
        // 110.233, est Rp9.163 vs dashboard Rp529.118) — di bawah,
        // setelah tarif tier terbaca, est dihitung ulang dari
        // views x tarif dan diambil yang terbesar.
        var est = pickLongNonZero(o, "total_earned", "indication", "est_payout",
            "estimated_payout", "payout", "amount", "earnings",
            "estimated_earnings", "reward") ?: 0L
        row.put("est_payout", est)
        payoutSum += est
        // Budget Habis: est mentah platform = yang sudah Sedang/
        // Berhasil Diproses (angka aman final). Views Berjalan
        // hangus tidak dibayar (CS Sofia 17 Des 2026), jadi est
        // TIDAK dihitung ulang views x tarif di bawah, dan tarif
        // CPM tidak dikirim supaya API/aplikasi tidak menghitung
        // ulang dari data tersimpan. Approved Rp0 tetap Approved
        // (kartu Rp- memang sah), bukan diturunkan Pending.
        val budgetHabis = isBudgetHabis(o)
        if (budgetHabis) {
            row.put("budget_habis", true)
            // Eksplisit null supaya tarif lama di DB tertimpa walau
            // kolom budget_habis belum ada (migrasi 006 belum jalan):
            // tanpa tarif, effectiveEst/projected tidak bisa
            // menghitung Views Berjalan yang hangus.
            for (k in listOf("min_cpm", "full_cpm", "pay_at_min", "pay_at_full")) {
                row.put(k, org.json.JSONObject.NULL)
            }
        }
        // Approved tanpa est belum terbukti dibayar (baru submit /
        // masih review tapi field status bilang approved): perlakukan
        // Pending sampai sinkron berikutnya membawa est > 0.
        if (status == "Approved" && est == 0L && !budgetHabis) {
            status = "Pending"
            row.put("status", status)
        }
        // Semantik CPM konten.com dari data asli tersimpan:
        // min_views_at_submit = ambang views CPM penuh (Karomah 10.000,
        // Nada 5.000) atau ambang submit bila campaign tanpa tier
        // penuh (Miranda 500, Secret Clean 1.000); max_views_at_submit
        // = maks views dibayar (1.000.000), BUKAN ambang penuh.
        // Dulu keduanya disalin mentah ke min_cpm/full_cpm sehingga
        // proyeksi tidak pernah bisa dihitung. Sekarang:
        //   min_cpm    = ambang submit/approve (ambang penuh / 10 bila
        //                tier penuh ada, pola brief konten.com)
        //   full_cpm   = ambang views tarif CPM penuh
        //   pay_at_min = bayaran di ambang submit (tarif setengah
        //                bersih bila ada tier penuh)
        //   pay_at_full= bayaran di ambang penuh (tarif bersih 80%)
        // cpm_at_submit/cpm_at_approval = CPM kotor per 1.000 views.
        val minViewsRaw = pickLong(o, "min_views_at_submit", "min_views",
            "minimum_views", "min_views_to_approve", "approval_min_views")
        val cpmGross = pickDouble(o, "cpm_at_approval", "cpm_at_submit",
            "cpm", "rate_per_1000", "cpm_rate")
        if (!budgetHabis && minViewsRaw != null && minViewsRaw > 0) {
            val fullViews = minViewsRaw
            val submitViews = if (fullViews >= 5_000) fullViews / 10 else fullViews
            val adaTierPenuh = fullViews > submitViews
            row.put("min_cpm", submitViews)
            row.put("full_cpm", fullViews)
            // Tarif bersih per view; cadangan dari rasio est/views
            // bila CPM tidak ada di respons (di bawah tier penuh
            // rasio itu tarif setengah, jadi digandakan).
            val netRateFull = when {
                cpmGross != null -> cpmGross * 0.8 / 1000.0
                est > 0 && views != null && views > 0 -> {
                    val ratio = est.toDouble() / views
                    if (adaTierPenuh && views < fullViews) ratio * 2 else ratio
                }
                else -> null
            }
            if (netRateFull != null && netRateFull > 0) {
                val payAtMin = submitViews * netRateFull *
                    (if (adaTierPenuh) 0.5 else 1.0)
                row.put("pay_at_min", Math.round(payAtMin))
                row.put("pay_at_full", Math.round(fullViews * netRateFull))
                // Est berjalan = views konten x tarif tier (di bawah
                // ambang penuh tarif setengah, di atasnya tarif
                // penuh) — persis hitungan dashboard konten.com.
                // Ambil yang terbesar lawan est mentah platform.
                if (views != null && views >= submitViews) {
                    val estTier = if (adaTierPenuh && views >= fullViews) {
                        views * Math.round(fullViews * netRateFull) / fullViews
                    } else {
                        views * Math.round(payAtMin) / submitViews
                    }
                    if (estTier > est) {
                        payoutSum += estTier - est
                        est = estTier
                        row.put("est_payout", est)
                    }
                    // Approved yang tadi diturunkan jadi Pending
                    // gara-gara est mentah Rp0: pulihkan bila est
                    // hitungan terbukti > 0 dan status mentah memang
                    // approved.
                    if (status == "Pending" && est > 0 &&
                        (statusRaw.contains("approv", true) ||
                            statusRaw.contains("setujui", true))) {
                        status = "Approved"
                        row.put("status", status)
                    }
                }
            }
        }
        pick(o, "submitted_at", "created_at")?.let { row.put("upload_time", it) }
        // Tanggal buat kartu Bulan ini: approved_at (status) + submitted_at.
        val statusDate = pick(o, "approved_at", "reviewed_at",
            "submitted_at", "created_at")?.take(10)
        statusDate?.let { row.put("status_date", it) }
        pick(o, "submitted_at", "created_at")?.let {
            row.put("report_date", it.take(10))
        }
        pick(o, "description")?.let { row.put("description", it.take(4000)) }
        pick(o, "thumbnail_url", "thumbnail")?.let { row.put("thumbnail_url", it) }
        // Tanggal cair: field API bila ada; tracked-videos tampaknya
        // tidak membawanya, jadi cadangan pola konten.com/private:
        // cair = tanggal approve + 5 hari (hanya Approved/Paid).
        val payoutDate = pick(o, "payout_date", "payout_at",
            "estimated_payout_date", "withdrawal_date", "paid_at")?.take(10)
            ?: if ((status == "Approved" || status == "Paid") && statusDate != null) {
                runCatching {
                    java.time.LocalDate.parse(statusDate).plusDays(5).toString()
                }.getOrNull()
            } else null
        payoutDate?.let { row.put("payout_date", it) }
        reports.put(row)
    }
    if (reports.length() == 0) return null
    val payload = org.json.JSONObject()
        .put("platform", platform)
        .put("reports", reports)
    // Debug bentuk respons (nama field + nilai field status/budget
    // saja, tanpa token/deskripsi): dikirim ke pub_crash supaya
    // field Budget Habis asli ketahuan dari sinkron berikutnya.
    val firstItem = items.optJSONObject(0)
    val fieldKeys = if (firstItem != null) {
        val ks = mutableListOf<String>()
        val it = firstItem.keys()
        while (it.hasNext()) ks.add(it.next())
        ks.sorted().joinToString(",")
    } else ""
    val statusFields = StringBuilder()
    for (i in 0 until minOf(items.length(), 30)) {
        val o = items.optJSONObject(i) ?: continue
        val it = o.keys()
        while (it.hasNext()) {
            val k = it.next()
            if ((i < 3 && Regex("(?i)budget|status|state|label|habis|exhaust|claim|paid|earn|indication")
                    .containsMatchIn(k)) ||
                Regex("(?i)end_cause|earning_stopped|balance_deducted|budget|habis|exhaust")
                    .containsMatchIn(k)) {
                val v = o.opt(k)
                if (v is String || v is Number || v is Boolean) {
                    statusFields.append(k).append("=").append(v).append(";")
                }
            }
        }
        statusFields.append("|")
    }
    return ScrapeResult(
        payload, reports.length(),
        if (payoutSum > 0) "Total estimasi Rp$payoutSum" else null,
        false, "API gateway.konten.com tracked-videos keys=$fieldKeys" +
            " statusfields=$statusFields",
    )
}

// Jalur utama Ternak Klip: API langsung dari sesi WebView.
// GET /api/v1/me/videos?page=N&limit=15, pagination sampai habis.
// access_token dicari dari cookie (bila tidak httpOnly) / localStorage;
// fetch credentials:include tetap mengirim cookie sesi apa pun.
const val TERNAK_API_JS = """
(function(){
  window.__clipApiResult = null;
  function findToken(){
    try{
      var m=document.cookie.match(/access_token=([^;]+)/);
      if(m) return decodeURIComponent(m[1]);
      for(var i=0;i<localStorage.length;i++){
        var k=localStorage.key(i), v=localStorage.getItem(k)||'';
        var j=v.match(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/);
        if(j && /token|auth/i.test(k)) return j[0];
      }
    }catch(e){}
    return null;
  }
  var token=findToken();
  var headers={'accept':'application/json','x-app-platform':'web'};
  if(token) headers['authorization']='Bearer '+token;
  var all=[];
  function page(n){
    fetch('https://app.ternakklip.com/api/v1/me/videos?page='+n+'&limit=15',{
      method:'GET',headers:headers,credentials:'include'
    }).then(function(r){
      return r.text().then(function(t){
        if(!r.ok){
          window.__clipApiResult=JSON.stringify({ok:false,status:r.status,body:t.slice(0,2000)});
          return;
        }
        var items=[];
        try{
          var o=JSON.parse(t);
          items=Array.isArray(o)?o:(o.data||o.videos||o.items||o.results||[]);
          if(!Array.isArray(items)) items=items.videos||items.items||[];
          var totalPages=(o.meta&&o.meta.total_pages)||n;
        }catch(e){}
        all=all.concat(items);
        if(n<totalPages && n<20){ page(n+1); }
        else{
          window.__clipApiResult=JSON.stringify({ok:true,status:200,
            body:JSON.stringify(all).slice(0,200000)});
        }
      });
    }).catch(function(e){
      window.__clipApiResult=JSON.stringify({ok:false,error:String(e)});
    });
  }
  page(1);
  return 'started';
})()
"""


// ---- Ambil token sesi dari WebView, API dipanggil NATIVE dari Kotlin ----
// Fetch dari dalam WebView konten.com -> gateway.konten.com itu
// cross-origin: bisa mati kena CORS preflight (diagnosis v0.1.5 di HP
// Rams: API gagal, fallback scrape 0 tautan). Native HttpURLConnection
// tidak kena CORS. Token hanya berpindah WebView -> Kotlin di HP yang
// sama, lalu ke gateway platform; tidak pernah ke server ClipIncome.
// Hunt: SEMUA kunci localStorage+sessionStorage (bukan cuma 'auth'),
// JSON bersarang, cookie sb-* (termasuk chunk .0/.1 base64-), JWT
// divalidasi payload-nya (aud/role authenticated, exp belum lewat).
const val TOKEN_HUNT_JS = """
(function(){
  var debug={ls_keys:0,ss_keys:0,cookie_names:[],candidates:0,source:null};
  function b64u(s){s=s.replace(/-/g,'+').replace(/_/g,'/');
    while(s.length%4)s+='=';try{return atob(s);}catch(e){return '';}}
  function jwtOk(t){
    var parts=String(t).split('.'); if(parts.length!==3)return false;
    if(!(parts[0].length>5 && parts[1].length>10 && parts[2].length>5))return false;
    // Access token kedaluwarsa jangan dipilih: gateway pasti 401.
    // Hunt diulang tiap detik, SPA yang refresh sesi akan menulis
    // token baru ke storage dan hunt berikutnya menangkapnya.
    try{
      var o=JSON.parse(b64u(parts[1]));
      if(o.exp && o.exp*1000<Date.now())return false;
    }catch(e){}
    return true;
  }
  function jwtScore(t){
    try{
      var o=JSON.parse(b64u(String(t).split('.')[1]));
      var sc=0;
      if(o.aud==='authenticated'||o.role==='authenticated')sc-=4;
      if(o.exp && o.exp*1000>Date.now())sc-=2;
      if(o.role==='anon'||o.aud==='anon')sc+=4;
      if(o.typ==='access')sc-=4;
      if(o.typ==='refresh')sc+=4;
      return sc;
    }catch(e){return 0;}
  }
  var found=[];
  function consider(t,src,prio){
    if(typeof t!=='string')return;
    var ms=t.match(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/g)||[];
    ms.forEach(function(m){ if(jwtOk(m))found.push({t:m,src:src,prio:prio+jwtScore(m)}); });
  }
  function scanVal(v,src,prio){
    if(!v)return;
    consider(v,src,prio);
    try{
      var o=JSON.parse(v);
      (function walk(x,d){
        if(!x||d>4)return;
        if(typeof x==='string'){consider(x,src,prio);return;}
        if(typeof x==='object')for(var k in x){
          walk(x[k],d+1);
        }
      })(o,0);
      var at=o.access_token||(o.currentSession&&o.currentSession.access_token)
        ||(o.session&&o.session.access_token);
      if(at&&jwtOk(at))found.push({t:at,src:src+':access_token',prio:prio-2+jwtScore(at)});
    }catch(e){}
  }
  try{
    debug.ls_keys=localStorage.length;
    for(var i=0;i<localStorage.length;i++){
      var k=localStorage.key(i);
      scanVal(localStorage.getItem(k),'localStorage:'+k,/auth|sb-|token/i.test(k)?1:3);
    }
  }catch(e){debug.ls_error=String(e);}
  try{
    debug.ss_keys=sessionStorage.length;
    for(var j=0;j<sessionStorage.length;j++){
      var k2=sessionStorage.key(j);
      scanVal(sessionStorage.getItem(k2),'sessionStorage:'+k2,2);
    }
  }catch(e){}
  try{
    var cookies={};
    document.cookie.split(';').forEach(function(c){
      var idx=c.indexOf('='); if(idx<0)return;
      var name=c.slice(0,idx).trim();
      cookies[name]=decodeURIComponent(c.slice(idx+1));
      debug.cookie_names.push(name);
    });
    Object.keys(cookies).forEach(function(name){
      var v=cookies[name];
      if(v.indexOf('base64-')===0){
        try{v=atob(v.slice(7).replace(/-/g,'+').replace(/_/g,'/'));}catch(e){}
      }
      scanVal(v,'cookie:'+name,/sb-|auth|token/i.test(name)?1:3);
    });
    // Cookie Supabase ter-chunk: sb-<ref>-auth-token.0 + .1
    var chunks={};
    Object.keys(cookies).forEach(function(name){
      var m=name.match(/^(sb-.+-auth-token)\.(\d+)$/);
      if(m){chunks[m[1]]=chunks[m[1]]||[];chunks[m[1]][+m[2]]=cookies[name];}
    });
    Object.keys(chunks).forEach(function(base){
      var joined=chunks[base].join('');
      if(joined.indexOf('base64-')===0){
        try{joined=atob(joined.slice(7).replace(/-/g,'+').replace(/_/g,'/'));}catch(e){}
      }
      scanVal(joined,'cookie-chunk:'+base,0);
    });
  }catch(e){debug.cookie_error=String(e);}
  debug.candidates=found.length;
  found.sort(function(a,b){return a.prio-b.prio;});
  var best=found[0]||null;
  if(best)debug.source=best.src;
  return JSON.stringify({token:best?best.t:null,debug:debug,
    href:location.href});
})()
"""

data class ApiFetchResult(val result: ScrapeResult?, val errorText: String?)

/** Panggil API platform native (tanpa CORS) memakai token sesi WebView. */
const val CHROME_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
    "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

fun fetchPlatformApi(platform: String, token: String?, cookieHeader: String?): ApiFetchResult {
    fun get(url: String, headers: Map<String, String>): Pair<Int, String> {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 20_000
        conn.instanceFollowRedirects = false
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.readText()?.take(400_000) ?: ""
        conn.disconnect()
        return code to body
    }
    return try {
        if (platform == "konten.com") {
            if (token.isNullOrBlank()) {
                return ApiFetchResult(null, "tahap token: access_token tidak ditemukan di storage/cookie sesi")
            }
            val hdrs = mapOf(
                "authorization" to "Bearer $token",
                "accept" to "application/json",
                "origin" to "https://konten.com",
                "Referer" to "https://konten.com/",
                "User-Agent" to CHROME_UA,
            )
            // 3 jalur API ditembak PARALEL: tracked-videos (per video),
            // campaigns/joined-details (total per campaign),
            // earnings/summary (payout). Selesai hitungan detik.
            var joinedRes: Pair<Int, String>? = null
            var earnRes: Pair<Int, String>? = null
            val t1 = Thread { runCatching {
                joinedRes = get(
                    "https://gateway.konten.com/api/campaigns/joined-details", hdrs) } }
            val t2 = Thread { runCatching {
                earnRes = get(
                    "https://gateway.konten.com/api/earnings/summary", hdrs) } }
            t1.start(); t2.start()
            val (code, body) = get(
                "https://gateway.konten.com/api/tracked-videos?scope=self", hdrs)
            t1.join(10_000); t2.join(10_000)
            if (code !in 200..299) {
                ApiFetchResult(null, "tahap API konten.com: HTTP $code")
            } else {
                val r = buildApiPayloadFromBody(platform, body)
                if (r == null) {
                    ApiFetchResult(null, "tahap parse API konten.com: 0 video dari respons ${body.length} karakter")
                } else {
                    // Cek cepat + payout langsung API (detik, tanpa
                    // scrape halaman earnings): joined-details buat
                    // total per campaign, earnings/summary buat payout.
                    var note = r.payoutText
                    runCatching {
                        val (jc, jb) = joinedRes ?: (0 to "")
                        if (jc in 200..299) {
                            val camps = org.json.JSONObject(jb)
                                .optJSONArray("campaigns")
                            if (camps != null) {
                                var earned = 0L; var vids = 0
                                for (i in 0 until camps.length()) {
                                    val c = camps.optJSONObject(i) ?: continue
                                    earned += c.optLong("my_total_earned")
                                    vids += c.optInt("my_video_count")
                                }
                                note = "${camps.length()} campaign • $vids video" +
                                    " • total Rp$earned"
                            }
                        }
                    }
                    runCatching {
                        val (ec, eb) = earnRes ?: (0 to "")
                        if (ec in 200..299) {
                            val e = org.json.JSONObject(eb)
                            val payout = org.json.JSONObject()
                                .put("bisa_dicairkan", e.optLong("available"))
                                .put("sedang_diproses", e.optLong("sedangDiproses"))
                                .put("bulan_ini", e.optLong("thisMonth"))
                            r.payload.put("payout", payout)
                            note = "Bisa dicairkan Rp${e.optLong("available")}" +
                                " • Sedang diproses Rp${e.optLong("sedangDiproses")}" +
                                (note?.let { " • $it" } ?: "")
                        }
                    }
                    ApiFetchResult(
                        ScrapeResult(r.payload, r.videoCount, note,
                            r.loginWall, r.debugText), null)
                }
            }
        } else {
            val headers = mutableMapOf(
                "accept" to "application/json",
                "content-type" to "application/json",
                "x-app-platform" to "web",
                "referer" to "https://app.ternakklip.com/history-video",
                "User-Agent" to CHROME_UA,
            )
            if (!token.isNullOrBlank()) headers["authorization"] = "Bearer $token"
            if (!cookieHeader.isNullOrBlank()) headers["Cookie"] = cookieHeader
            val all = org.json.JSONArray()
            var page = 1
            var totalPages = 1
            while (page <= totalPages && page <= 20) {
                val (code, body) = get(
                    "https://app.ternakklip.com/api/v1/me/videos?page=$page&limit=15", headers)
                if (code !in 200..299) {
                    return ApiFetchResult(null, "tahap API Ternak Klip: HTTP $code")
                }
                val root = org.json.JSONObject(body)
                val data = root.optJSONArray("data") ?: org.json.JSONArray()
                for (i in 0 until data.length()) all.put(data.get(i))
                totalPages = root.optJSONObject("meta")?.optInt("total_pages", 1) ?: 1
                page++
            }
            val r = buildApiPayloadFromBody(platform, all.toString())
            if (r == null) {
                ApiFetchResult(null, "tahap parse API Ternak Klip: 0 video")
            } else {
                // Ringkasan + earnings profil (saldo tidak ada di API;
                // wallet_number tidak pernah ditampilkan/disimpan).
                var note = r.payoutText
                runCatching {
                    val (sc, sb) = get(
                        "https://app.ternakklip.com/api/v1/me/profile/summary", headers)
                    if (sc in 200..299) {
                        val d = org.json.JSONObject(sb).optJSONObject("data")
                        if (d != null) note = "${d.optInt("total_videos")} video" +
                            " • ${d.optLong("total_views")} views" +
                            " • approval ${d.optString("approval_rate")}"
                    }
                }
                runCatching {
                    val (ec, eb) = get(
                        "https://app.ternakklip.com/api/v1/me/profile/earnings", headers)
                    if (ec in 200..299) {
                        val days = org.json.JSONObject(eb).optJSONObject("data")
                            ?.optJSONArray("data")
                        if (days != null) {
                            var total = 0L
                            for (i in 0 until days.length())
                                total += days.optJSONObject(i)?.optLong("amount") ?: 0
                            if (total > 0) note = "Earnings Rp$total" +
                                (note?.let { " • $it" } ?: "")
                        }
                    }
                }
                ApiFetchResult(ScrapeResult(r.payload, r.videoCount, note,
                    r.loginWall, r.debugText), null)
            }
        }
    } catch (e: Exception) {
        ApiFetchResult(null, "tahap API $platform: ${e.javaClass.simpleName} ${e.message}")
    }
}
