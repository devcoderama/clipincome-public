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
  var statusRe=/(Approved|Disetujui|Pending|Menunggu(?:\s*Review)?|In Review|Rejected|Ditolak|Paid|Dibayar)/i;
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
    var lines=txt(card).split('\n').map(function(s){return s.trim();}).filter(Boolean);
    var joined=lines.join(' | ');
    var status=(joined.match(statusRe)||[])[1]||'Pending';
    if(/ditolak|rejected/i.test(status))status='Rejected';
    else if(/dibayar|paid/i.test(status))status='Paid';
    else if(/disetujui|approved/i.test(status))status='Approved';
    else status='Pending';
    var moneyAll=joined.match(/Rp\s?[\d.,]+|\${'$'}\s?[\d.,]+/g)||[];
    var moneyMatch=null;
    var labelled=joined.match(/(?:estimasi|payout|pendapatan|penghasilan|earnings?)[^R$]{0,30}(Rp\s?[\d.,]+|\${'$'}\s?[\d.,]+)/i);
    if(labelled)moneyMatch=labelled[1];
    else if(moneyAll.length)moneyMatch=moneyAll[moneyAll.length-1];
    var est=moneyMatch?parseNum(moneyMatch,us):null;
    var views=null;
    var vm=joined.match(/([\d][\d.,]*\s?(?:rb|jt|k|m)?)\s*(?:views?|ditonton|tayangan)/i)
      ||joined.match(/(?:views?|ditonton|tayangan)\s*[:\-]?\s*([\d][\d.,]*\s?(?:rb|jt|k|m)?)/i);
    if(vm)views=parseNum(vm[1],us);
    var channel=null;
    var chm=joined.match(/@[\w.\-]+/);
    if(chm)channel=chm[0];
    var cand=lines.filter(function(l){
      return l.length>=4&&!statusRe.test(l)&&!/^Rp|^\${'$'}/.test(l)
        &&!/view|ditonton|tayangan/i.test(l)&&!/^\d{1,2}[\/\- ]\d{1,2}[\/\- ]\d{2,4}$/.test(l)
        &&l!==channel&&!/^(estimasi|payout|pendapatan|penghasilan)$/i.test(l);
    });
    var campaign=cand.length?cand[0]:null;
    var title=null;
    if(cand.length>1)title=cand.slice(1).sort(function(x,y){return y.length-x.length;})[0];
    else if(cand.length===1)title=cand[0];
    seen[vid]=1;
    reports.push({video_url:href,video_id:vid,campaign:campaign,channel:channel,
      title:title,views:views,status:status,est_payout:us?null:est,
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
  if(reports.length===0){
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
    leaves.forEach(function(el){
      var vid=idFromElement(el);
      if(!vid||seen[vid])return;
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
        val row = org.json.JSONObject()
            .put("platform", platform)
            .put("video_url", r.optString("video_url"))
            .put("video_id", r.optString("video_id"))
            .put("status", r.optString("status").ifBlank { "Pending" })
        if (!r.isNull("campaign")) row.put("campaign", r.optString("campaign"))
        if (!r.isNull("channel")) row.put("channel", r.optString("channel"))
        if (!r.isNull("title")) row.put("title", r.optString("title"))
        if (!r.isNull("views")) row.put("views", r.optLong("views"))
        if (!r.isNull("est_payout")) {
            row.put("est_payout", r.optLong("est_payout"))
            payoutSum += r.optLong("est_payout")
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
    val body = outer.optString("body")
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
                    pick(v, "name", "title", "handle", "username")?.let { return it }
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
    val reports = org.json.JSONArray()
    var payoutSum = 0L
    for (i in 0 until items.length()) {
        val o = items.optJSONObject(i) ?: continue
        val url = pick(o, "video_url", "url", "link", "youtube_url", "content_url")
        var vid = pick(o, "video_id", "youtube_video_id", "content_id")
        if (vid == null && url != null) {
            vid = Regex("(?:shorts/|watch\\?v=|youtu\\.be/|embed/)([A-Za-z0-9_-]{5,})")
                .find(url)?.groupValues?.get(1)
        }
        if (vid == null) continue
        val statusRaw = pick(o, "status", "display_status", "review_status",
            "metrics_status", "state") ?: "Pending"
        val status = when {
            statusRaw.contains("approv", true) || statusRaw.contains("setujui", true) -> "Approved"
            statusRaw.contains("reject", true) || statusRaw.contains("tolak", true) -> "Rejected"
            statusRaw.contains("paid", true) || statusRaw.contains("bayar", true) ||
                o.optBoolean("is_claimed", false) -> "Paid"
            else -> "Pending"
        }
        val row = org.json.JSONObject()
            .put("platform", platform)
            .put("video_url", url ?: "https://youtube.com/shorts/$vid")
            .put("video_id", vid)
            .put("status", status)
        pick(o, "campaign_title", "campaign", "campaign_name")?.let { row.put("campaign", it) }
        pick(o, "verified_account", "social_account_username", "channel",
            "channel_name", "channel_handle", "handle", "account")?.let {
            row.put("channel", it)
        }
        // Judul konten.com = baris pertama description; Ternak = video_label.
        val title = pick(o, "video_label", "title", "video_title", "caption")
            ?: pick(o, "description")?.lineSequence()?.firstOrNull()?.trim()
        title?.let { row.put("title", it) }
        pickLong(o, "current_views", "views", "view_count", "total_views")?.let {
            row.put("views", it)
        }
        pickLong(o, "total_earned", "indication", "est_payout",
            "estimated_payout", "payout", "amount", "earnings",
            "estimated_earnings", "reward")?.let {
            row.put("est_payout", it)
            payoutSum += it
        }
        pickLong(o, "min_views_at_submit")?.let { row.put("min_cpm", it) }
        pickLong(o, "max_views_at_submit")?.let { row.put("full_cpm", it) }
        pick(o, "submitted_at", "created_at")?.let { row.put("upload_time", it) }
        pickLong(o, "min_views_at_submit")?.let { row.put("min_cpm", it) }
        pickLong(o, "max_views_at_submit")?.let { row.put("full_cpm", it) }
        pick(o, "submitted_at", "created_at")?.let { row.put("upload_time", it) }
        reports.put(row)
    }
    if (reports.length() == 0) return null
    val payload = org.json.JSONObject()
        .put("platform", platform)
        .put("reports", reports)
    return ScrapeResult(
        payload, reports.length(),
        if (payoutSum > 0) "Total estimasi Rp$payoutSum" else null,
        false, "API gateway.konten.com tracked-videos",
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
