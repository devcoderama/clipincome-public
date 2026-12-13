package com.devcoderama.clipincome

// Parser halaman analitik platform, dijalankan di WebView sesi user sendiri
// lewat evaluateJavascript. Strategi TANPA selector class (class situs bisa
// berubah): temukan tautan video, naik ke ancestor terkecil yang memuat
// status, lalu parse baris teks kartu itu. JS yang sama persis dites di
// Chromium lokal terhadap fixture kartu nyata (docs/parser-test.md).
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
  var anchors=Array.prototype.slice.call(document.querySelectorAll('a[href]'))
    .filter(function(a){return /youtube\.com|youtu\.be|instagram\.com|threads\.(net|com)|tiktok\.com/.test(a.href);});
  var seen={},reports=[];
  var statusRe=/(Approved|Pending|Rejected|Ditolak|Paid|Dibayar|Menunggu|In Review)/i;
  anchors.forEach(function(a){
    var href=a.href,vid=null;
    var m=href.match(/(?:shorts\/|watch\?v=|youtu\.be\/|reel\/|p\/|post\/|video\/)([A-Za-z0-9_-]{5,})/);
    if(m)vid=m[1];
    if(!vid||seen[vid])return;
    // Ancestor terkecil yang memuat status + (uang/views), maks 8 tingkat.
    var node=a,card=null;
    for(var i=0;i<8&&node&&node!==document.body;i++){
      node=node.parentElement;
      if(!node)break;
      var t=txt(node);
      if(t.length>1500)break;
      if(statusRe.test(t)&&(/Rp|\${'$'}/.test(t)||/view|ditonton|tayangan/i.test(t))){card=node;break;}
    }
    if(!card){node=a;for(var j=0;j<3&&node.parentElement;j++)node=node.parentElement;card=node;}
    var lines=txt(card).split('\n').map(function(s){return s.trim();}).filter(Boolean);
    var joined=lines.join(' | ');
    var status=(joined.match(statusRe)||[])[1]||'Pending';
    if(/ditolak/i.test(status))status='Rejected';
    if(/dibayar/i.test(status))status='Paid';
    if(/menunggu|in review/i.test(status))status='Pending';
    status=status.charAt(0).toUpperCase()+status.slice(1).toLowerCase();
    var moneyMatch=joined.match(/Rp\s?[\d.,]+|\${'$'}\s?[\d.,]+/);
    var est=moneyMatch?parseNum(moneyMatch[0],us):null;
    var views=null;
    var vm=joined.match(/([\d][\d.,]*\s?(?:rb|jt|k|m)?)\s*(?:views?|ditonton|tayangan)/i)
      ||joined.match(/(?:views?|ditonton|tayangan)\s*[:\-]?\s*([\d][\d.,]*\s?(?:rb|jt|k|m)?)/i);
    if(vm)views=parseNum(vm[1],us);
    var channel=null,title=null,campaign=null;
    lines.forEach(function(l){
      if(!channel&&/^@[\w.\-]+$/.test(l))channel=l;
    });
    var cand=lines.filter(function(l){
      return l.length>=4&&!statusRe.test(l)&&!/^Rp|^\${'$'}/.test(l)
        &&!/view|ditonton|tayangan/i.test(l)&&!/^\d{1,2}[\/\- ]\d{1,2}[\/\- ]\d{2,4}$/.test(l)
        &&l!==channel;
    });
    if(cand.length){campaign=cand[0];}
    if(cand.length>1){title=cand.slice(1).sort(function(x,y){return y.length-x.length;})[0];}
    else if(cand.length===1){title=cand[0];}
    seen[vid]=1;
    reports.push({video_url:href,video_id:vid,campaign:campaign,channel:channel,
      title:title,views:views,status:status,est_payout:us?null:est,
      est_text:moneyMatch?moneyMatch[0]:null});
  });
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
    reports:reports,payout:payout,balance:balance,text_length:bodyText.length});
})
"""
// SCRAPE_JS_END

data class ScrapeResult(
    val payload: org.json.JSONObject,
    val videoCount: Int,
    val payoutText: String?,
    val loginWall: Boolean,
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
    return ScrapeResult(payload, reports.length(), payoutText, loginWall)
}
