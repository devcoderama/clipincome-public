// ClipIncome publik API (Vercel serverless).
// Env wajib (hanya di Vercel, tidak pernah di repo/APK):
//   SUPABASE_URL, SUPABASE_ANON_KEY, YOUTUBE_API_KEY,
//   USER_TOKENS = "user1:token1,user2:token2,user3:token3"
const crypto = require('crypto');

function users() {
  const map = {};
  for (const part of (process.env.USER_TOKENS || '').split(',')) {
    const [id, token] = part.split(':');
    if (id && token) map[crypto.createHash('sha256').update(token.trim()).digest('hex')] = id.trim();
  }
  return map;
}
function auth(req) {
  const h = req.headers.authorization || '';
  const token = h.replace(/^Bearer\s+/i, '');
  if (!token) return null;
  return users()[crypto.createHash('sha256').update(token).digest('hex')] || null;
}
async function sb(path, opts = {}) {
  let r;
  try {
    r = await fetch(process.env.SUPABASE_URL + path, {
    ...opts,
    headers: {
      apikey: process.env.SUPABASE_ANON_KEY,
      Authorization: 'Bearer ' + process.env.SUPABASE_ANON_KEY,
      'Content-Type': 'application/json',
      Prefer: 'resolution=merge-duplicates,return=representation',
      ...(opts.headers || {}),
      },
    });
  } catch (e) {
    return { status: 503, json: null, text: 'database tidak terjangkau' };
  }
  const text = await r.text();
  let json = null; try { json = JSON.parse(text); } catch {}
  return { status: r.status, json, text };
}
function send(res, code, obj) { res.status(code).json(obj); }
// Est payout konten.com dari tracked-videos (total_earned/indication)
// TIDAK ikut naik saat views naik: nilainya nyangkut di angka
// submit/approval awal (terbukti 15 Des 2026: views 110.233 tapi est
// Rp9.163, padahal dashboard konten.com Rp529.118). Dashboard
// menghitung est = views x tarif tier CPM, dan tarif itu sudah
// tersimpan per baris (min_cpm/full_cpm/pay_at_min/pay_at_full).
// Hitung ulang di sini dan ambil yang terbesar: di bawah ambang
// penuh tarif pay_at_min/min_cpm per view, di atasnya
// pay_at_full/full_cpm. Cocok persis angka live: 110233x4,8=529118,
// 55335x4,8=265608, Teh 33977x6,4=217452, Miranda 671x4=2684.
function effectiveEst(r) {
  const est = Math.max(0, Number(r.est_payout) || 0);
  // Budget Habis: Views Berjalan hangus tidak dibayar (CS konten.com
  // 17 Des 2026). Est tersimpan = Sedang/Berhasil Diproses saja,
  // angka final — jangan hitung ulang views x tarif.
  if (r.budget_habis === true || r.budget_habis === 'true') return est;
  if (String(r.platform || '').toLowerCase() !== 'konten.com') {
    return r.est_payout == null ? r.est_payout : est;
  }
  const views = Number(r.views) || 0;
  const min = Number(r.min_cpm) || 0;
  const payMin = Number(r.pay_at_min) || 0;
  const full = Number(r.full_cpm) || 0;
  const payFull = Number(r.pay_at_full) || 0;
  if (!views || !min || !payMin || views < min) return est;
  const hitung = (full && payFull && views >= full)
    ? Math.floor(views * payFull / full)
    : Math.floor(views * payMin / min);
  return Math.max(est, hitung);
}
function dbReady() {
  const u = process.env.SUPABASE_URL || '';
  return /^https:\/\/[a-z0-9-]+\.supabase\.co\/?$/.test(u) &&
    (process.env.SUPABASE_ANON_KEY || '').length > 20;
}
const DB_BELUM_SIAP = 'Database belum siap: project Supabase khusus ClipIncome publik belum dibuat/dikonfigurasi.';

module.exports = async (req, res) => {
  const url = new URL(req.url, 'http://x');
  const route = url.pathname.replace(/^\/api\/?/, '');
  if (route === 'health') return send(res, 200, { ok: true, service: 'clipincome-public' });
  const user = auth(req);
  if (!user) return send(res, 401, { error: 'token tidak valid' });

  try {
    if (route === 'data' && req.method === 'GET') {
      if (!dbReady()) return send(res, 200, {
        user, reports: [], channels: [], payout: null, ytViews: {},
        database_belum_siap: true, pesan: DB_BELUM_SIAP,
        fetchedAt: new Date().toISOString(),
      });
      const [reports, channels, payout, targets] = await Promise.all([
        sb(`/rest/v1/pub_reports?user_id=eq.${user}&order=report_date.desc&limit=1000`),
        sb(`/rest/v1/pub_channels?user_id=eq.${user}`),
        sb(`/rest/v1/pub_payout?user_id=eq.${user}`),
        sb(`/rest/v1/pub_targets?user_id=eq.${user}`),
      ]);
      if (reports.status >= 400) return send(res, 200, {
        user, reports: [], channels: [], payout: null, ytViews: {},
        database_belum_siap: true, pesan: DB_BELUM_SIAP,
        fetchedAt: new Date().toISOString(),
      });
      // Views realtime YouTube untuk video user ini (key hanya di server).
      const ids = [...new Set((reports.json || []).map(r => r.video_id).filter(Boolean))];
      let ytViews = {};
      // Jam upload ASLI YouTube (snippet.publishedAt) per video.
      // upload_time di database isinya jam submit konten.com
      // (submitted_at), bukan jam upload — aplikasi menampilkan
      // "Upload JJ:MM-DD-MM-YYYY" dari publishedAt ini.
      let ytPublishedAt = {};
      // Nama + avatar channel asli dari YouTube (server-side, key di env).
      let channelInfo = {};
      if (ids.length && process.env.YOUTUBE_API_KEY) {
        const byVideo = {};
        // videos.list maks 50 id per panggilan: chunk supaya video
        // ke-51 dst tetap dapat views + jam upload.
        for (let i = 0; i < ids.length; i += 50) {
          const yt = await fetch('https://www.googleapis.com/youtube/v3/videos?part=statistics,snippet&id=' +
            ids.slice(i, i + 50).join(',') + '&key=' + process.env.YOUTUBE_API_KEY);
          const yj = await yt.json();
          for (const item of yj.items || []) {
            ytViews[item.id] = Number(item.statistics?.viewCount || 0);
            if (item.snippet?.publishedAt) ytPublishedAt[item.id] = item.snippet.publishedAt;
            if (item.snippet?.channelId) byVideo[item.id] = item.snippet;
          }
        }
        const chanIds = [...new Set(Object.values(byVideo).map(x => x.channelId))].slice(0, 50);
        let chanById = {};
        if (chanIds.length) {
          // statistics buat subscriberCount: pub_channels kosong
          // (aplikasi tidak pernah kirim channels), subs diambil
          // langsung dari YouTube di sini.
          const ch = await fetch('https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&id=' +
            chanIds.join(',') + '&key=' + process.env.YOUTUBE_API_KEY);
          const cj = await ch.json();
          for (const c of cj.items || []) chanById[c.id] = c;
        }
        for (const r of reports.json || []) {
          const sn = byVideo[r.video_id];
          if (!sn || !r.channel) continue;
          const chan = chanById[sn.channelId] || {};
          const cs = chan.snippet || {};
          const stats = chan.statistics || {};
          channelInfo[String(r.channel).toLowerCase().replace(/^@/, '')] = {
            name: cs.title || sn.channelTitle || '',
            handle: cs.customUrl || ('@' + String(r.channel).replace(/^@/, '')),
            avatar: cs.thumbnails?.medium?.url || cs.thumbnails?.default?.url || '',
            subs: stats.hiddenSubscriberCount ? null
              : (stats.subscriberCount != null ? Number(stats.subscriberCount) : null),
            channelId: sn.channelId || '',
          };
        }
      }
      // Baris sampah scrape sintetis (syn_*) tidak dikirim lagi;
      // baris aslinya dihapus permanen saat ingest berikutnya.
      // Video tanpa nama channel tetap dikirim dengan fallback —
      // dulu baris seperti ini dibuang di sini (dan di aplikasi),
      // jadi channel yang sudah submit campaign tidak muncul.
      const cleanReports = (reports.json || [])
        .filter(r => !String(r.video_id || '').startsWith('syn_'))
        // Tombstone hapus dari aplikasi: tidak dikirim lagi.
        .filter(r => r.status !== 'Dihapus')
        .map(r => ({
        ...r,
        // Est dihitung ulang dari views + tarif tier: data lama
        // yang est-nya nyangkut langsung benar tanpa sinkron ulang.
        est_payout: effectiveEst(r),
        // Jam upload asli YouTube saja; upload_time database
        // (jam submit) TIDAK dipakai sebagai jam upload. Kosong =
        // aplikasi tampilkan tanggal laporan tanpa jam.
        upload_time: ytPublishedAt[r.video_id] || null,
        channel: (r.channel && String(r.channel).trim() &&
          String(r.channel).trim().toLowerCase() !== 'null')
          ? r.channel : 'Channel tidak diketahui',
      }));
      return send(res, 200, {
        user, reports: cleanReports, channels: channels.json || [],
        payout: (payout.json || [])[0] || null, ytViews, channelInfo,
        targets: targets.status < 400 ? ((targets.json || [])[0]?.targets || []) : null,
        fetchedAt: new Date().toISOString(),
      });
    }
    if (route === 'data' && req.method === 'DELETE') {
      // Hapus semua data user ini (testing dari awal). Hanya baris
      // milik token yang dipakai, tidak menyentuh user lain.
      if (!dbReady()) return send(res, 200, { ok: false, database_belum_siap: true });
      const tables = ['pub_reports', 'pub_channels', 'pub_payout', 'pub_targets', 'pub_crash'];
      const hasil = {};
      for (const t of tables) {
        const r = await sb(`/rest/v1/${t}?user_id=eq.${user}`, { method: 'DELETE' });
        hasil[t] = r.status;
      }
      return send(res, 200, { ok: Object.values(hasil).every(c => c < 400), hasil });
    }
    if (route === 'targets' && req.method === 'POST') {
      if (!dbReady()) return send(res, 200, { ok: false, database_belum_siap: true });
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body || {});
      const list = Array.isArray(body.targets) ? body.targets.slice(0, 50) : [];
      const r = await sb('/rest/v1/pub_targets?on_conflict=user_id',
        { method: 'POST', body: JSON.stringify({ user_id: user, targets: list }) });
      return send(res, 200, { ok: r.status < 400, saved: list.length });
    }
    if (route === 'ingest' && req.method === 'POST') {
      if (!dbReady()) return send(res, 200, { ok: false, saved: 0, database_belum_siap: true, error: DB_BELUM_SIAP });
      // Hasil scraping sesi user di aplikasi (konten.com/whop/ternak).
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body || {});
      // Baris sintetis syn_* dari fallback scrape tidak pernah
      // disimpan lagi (campaign teks views, channel/views kosong).
      // Guard persisten Budget Habis (17 Des 2026): baris tersimpan
      // yang sudah terkunci aman (budget_habis, atau tarif CPM null
      // sesudah koreksi kartu analitik) TIDAK boleh dihidupkan lagi
      // oleh sinkron berikutnya yang membawa est tier views x tarif
      // (Views Berjalan hangus). Tanpa guard ini koreksi server
      // sekali jalan tertimpa sinkron berikutnya: Rp1.329.256 balik
      // Rp4.057.335 di HP Rams 05:15. Sentinel est_payout=-1 dari
      // aplikasi = campaign habis, est aman per video tidak terbaca
      // di kartu: pertahankan est tersimpan (0 bila belum ada).
      const existingRes = await sb(
        `/rest/v1/pub_reports?user_id=eq.${user}&select=video_id,est_payout,min_cpm,pay_at_min,status,platform&limit=1000`);
      const existing = {};
      for (const r of (existingRes.json || [])) existing[r.video_id] = r;
      const lockedSafe = r => r &&
        String(r.platform || '').toLowerCase() === 'konten.com' &&
        (r.budget_habis === true ||
        r.budget_habis === 'true' ||
        (r.min_cpm == null && r.pay_at_min == null &&
          (r.status === 'Approved' || r.status === 'Paid')));
      const rawRows = (body.reports || []).slice(0, 200)
        .filter(r => !String(r.video_id || '').startsWith('syn_'))
        // Video yang sudah dihapus user dari aplikasi (tombstone
        // status='Dihapus') tidak dihidupkan lagi oleh sinkron.
        // Pantau ulang manual lewat /api/track tetap boleh.
        .filter(r => !existing[r.video_id] ||
          existing[r.video_id].status !== 'Dihapus')
        .map(r => {
          const prev = existing[r.video_id];
          const habis = r.budget_habis === true || r.budget_habis === 'true';
          if (lockedSafe(prev) || habis) {
            const prevEst = prev ? (Number(prev.est_payout) || 0) : null;
            let est;
            if (Number(r.est_payout) < 0) est = prevEst ?? 0;
            else if (habis && prevEst != null && lockedSafe(prev)) {
              // Est aman final tidak naik lagi sesudah Budget Habis;
              // kartu salah baca (Views Berjalan) tidak boleh
              // menaikkan angka terkunci.
              est = Math.min(Number(r.est_payout) || 0, prevEst);
            } else if (!habis && lockedSafe(prev)) est = prevEst;
            else est = Number(r.est_payout) || 0;
            return {
              ...r, user_id: user, budget_habis: true,
              min_cpm: null, full_cpm: null,
              pay_at_min: null, pay_at_full: null,
              est_payout: est,
              channel: (r.channel && String(r.channel).trim() &&
                String(r.channel).trim().toLowerCase() !== 'null')
                ? r.channel : 'Channel tidak diketahui',
            };
          }
          return ({
        ...r, user_id: user,
        // Budget Habis: paksa tarif null sebelum upsert supaya tarif
        // lama di DB tertimpa walau kolom budget_habis belum ada
        // (migrasi 006 belum jalan) — tanpa tarif, effectiveEst di
        // bawah dan di aplikasi tidak menghitung Views Berjalan
        // hangus. Est = angka aman mentah platform.
        ...(r.budget_habis === true || r.budget_habis === 'true'
          ? { min_cpm: null, full_cpm: null, pay_at_min: null, pay_at_full: null }
          : {}),
        // Simpan est hasil hitung tier bila lebih besar dari est
        // mentah platform (yang nyangkut di angka awal).
        est_payout: effectiveEst(r),
        // Channel kosong diisi fallback, jangan sampai baris video
        // yang sudah di-submit hilang dari aplikasi.
        channel: (r.channel && String(r.channel).trim() &&
          String(r.channel).trim().toLowerCase() !== 'null')
          ? r.channel : 'Channel tidak diketahui',
          });
        });
      // PostgREST bulk upsert menolak baris dengan set kunci berbeda
      // (PGRST102) — samakan kunci semua baris, yang kosong diisi null.
      const allKeys = [...new Set(rawRows.flatMap(r => Object.keys(r)))];
      const rows = rawRows.map(r =>
        Object.fromEntries(allKeys.map(k => [k, r[k] === undefined ? null : r[k]])));
      let saved = 0;
      if (rows.length) {
        let r = await sb('/rest/v1/pub_reports?on_conflict=user_id,video_id',
          { method: 'POST', body: JSON.stringify(rows) });
        if (r.status >= 400) {
          // Kolom detail belum ada (migrasi 005 belum jalan): simpan
          // tanpa kolom baru, jangan gagalkan sinkron.
          const stripped = rows.map(({ status_date, payout_date, description, thumbnail_url, budget_habis, reason, ...rest }) => rest);
          r = await sb('/rest/v1/pub_reports?on_conflict=user_id,video_id',
            { method: 'POST', body: JSON.stringify(stripped) });
        }
        if (r.status >= 400) return send(res, 200, { ok: false, saved: 0, database_belum_siap: true, error: DB_BELUM_SIAP, detail: String(r.text || '').slice(0, 200) });
        saved = rows.length;
      }
      // Baris tanpa channel TIDAK dihapus lagi: itu video yang sudah
      // di-submit tapi nama channel-nya tidak terbaca dari API
      // platform; sekarang channel-nya diisi fallback di atas dan
      // tetap tampil di aplikasi.
      // Yang dihapus hanya baris sampah sintetis syn_* milik user
      // ini (hasil fallback scrape lama) — dibersihkan tiap ingest
      // sah masuk, termasuk ingest payout saja.
      await sb(`/rest/v1/pub_reports?user_id=eq.${user}&video_id=like.syn_*`,
        { method: 'DELETE' });
      if (body.payout) {
        const pr = await sb('/rest/v1/pub_payout?on_conflict=user_id',
          { method: 'POST', body: JSON.stringify({ ...body.payout, user_id: user }) });
        if (pr.status >= 400) {
          // Kolom bulan_ini belum ada (migrasi 003 belum jalan):
          // simpan payout tanpa bulan_ini, jangan gagalkan sinkron.
          const { bulan_ini, ...rest } = body.payout;
          await sb('/rest/v1/pub_payout?on_conflict=user_id',
            { method: 'POST', body: JSON.stringify({ ...rest, user_id: user }) });
        }
      }
      if ((body.channels || []).length) {
        await sb('/rest/v1/pub_channels?on_conflict=user_id,name',
          { method: 'POST', body: JSON.stringify(body.channels.map(c => ({ ...c, user_id: user }))) });
      }
      return send(res, 200, { ok: true, saved });
    }
    if (route === 'delete-report' && req.method === 'POST') {
      // Hapus video dari aplikasi (mis. video sudah dihapus dari
      // channel). BUKAN hard-delete: status jadi 'Dihapus'
      // (tombstone) supaya sinkron berikutnya tidak menghidupkan
      // lagi — ingest melewati baris Dihapus, /api/data menyaringnya.
      // Satuan: {video_id} / {video_url} (v0.1.29/30). Massal
      // (mode tandai v0.1.31): {video_ids:[...]} satu PATCH in.().
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body || {});
      const parseId = raw => {
        const s = String(raw || '');
        const m = s.match(/(?:shorts\/|watch\?v=|youtu\.be\/)([A-Za-z0-9_-]{6,})/);
        const id = m ? m[1] : s.trim();
        return /^[A-Za-z0-9_-]{6,}$/.test(id) ? id : null;
      };
      const bulk = Array.isArray(body.video_ids);
      const ids = bulk
        ? [...new Set(body.video_ids.map(parseId).filter(Boolean))]
        : [parseId(body.video_id || body.video_url)].filter(Boolean);
      if (!ids.length) {
        return send(res, 400, { ok: false, error: 'video_id tidak valid' });
      }
      if (ids.length > 500) {
        return send(res, 400, { ok: false, error: 'Terlalu banyak video dipilih (maks 500)' });
      }
      if (!dbReady()) return send(res, 200, { ok: false, database_belum_siap: true, error: DB_BELUM_SIAP });
      const filter = ids.length === 1
        ? `video_id=eq.${encodeURIComponent(ids[0])}`
        : `video_id=in.(${ids.map(encodeURIComponent).join(',')})`;
      const r = await sb(
        `/rest/v1/pub_reports?user_id=eq.${user}&${filter}`,
        { method: 'PATCH', body: JSON.stringify({ status: 'Dihapus' }) });
      if (r.status >= 400) {
        return send(res, 200, { ok: false, error: 'Gagal menghapus video dari aplikasi' });
      }
      // Prefer return=representation: json = baris yang benar-benar
      // kena tombstone (milik user token ini saja).
      const deleted = Array.isArray(r.json) ? r.json.length : ids.length;
      return send(res, 200, { ok: true, deleted });
    }
    if (route === 'track' && req.method === 'POST') {
      // Pantau video belum submit via URL manual.
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body || {});
      const m = String(body.url || '').match(/(?:shorts\/|watch\?v=|youtu\.be\/)([A-Za-z0-9_-]{6,})/);
      if (!m) return send(res, 400, { error: 'URL YouTube tidak valid' });
      const videoId = m[1];
      const yt = await fetch('https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics&id=' +
        videoId + '&key=' + process.env.YOUTUBE_API_KEY);
      const yj = await yt.json();
      const item = (yj.items || [])[0];
      if (!item) return send(res, 404, { error: 'video tidak ditemukan' });
      const row = {
        user_id: user, platform: body.platform || 'konten.com',
        campaign: body.campaign || '-', channel: item.snippet.channelTitle,
        title: item.snippet.title,
        video_url: 'https://youtube.com/shorts/' + videoId, video_id: videoId,
        views: Number(item.statistics.viewCount || 0), status: 'Belum Submit',
        min_cpm: Number(body.minCpm) || null,
        upload_time: item.snippet.publishedAt,
        report_date: String(item.snippet.publishedAt).slice(0, 10),
      };
      if (!dbReady()) return send(res, 200, { ok: false, database_belum_siap: true, error: DB_BELUM_SIAP, video: row });
      const r = await sb('/rest/v1/pub_reports?on_conflict=user_id,video_id',
        { method: 'POST', body: JSON.stringify([row]) });
      if (r.status >= 400) return send(res, 200, { ok: false, database_belum_siap: true, error: DB_BELUM_SIAP, video: row });
      return send(res, 200, { ok: true, video: row });
    }
    if (route === 'crash' && req.method === 'GET') {
      // Baca log crash/error user ini (buat diperbaiki FufUkAfa).
      if (!dbReady()) return send(res, 200, { ok: false, rows: [] });
      const r = await sb(`/rest/v1/pub_crash?user_id=eq.${user}&order=created_at.desc&limit=50`);
      return send(res, 200, { ok: r.status < 400, rows: r.json || [] });
    }
    if (route === 'crash' && req.method === 'POST') {
      // Report crash/error dari aplikasi. Aplikasi hanya tahu token user
      // + endpoint ini; kredensial database hanya di env Vercel.
      const body = typeof req.body === 'string' ? JSON.parse(req.body) : (req.body || {});
      const clean = (v, n) => String(v || '')
        .replace(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/g, '[jwt]')
        .replace(/(access_token|refresh_token|cookie|authorization)\s*[:=]\s*[^\s;,]+/gi, '$1=[redacted]')
        .slice(0, n);
      const row = {
        user_id: user,
        kind: clean(body.kind, 40) || 'crash',
        platform: clean(body.platform, 60) || null,
        stage: clean(body.stage, 120) || null,
        message: clean(body.message, 2000),
        stack: clean(body.stack, 8000),
        app_version: clean(body.app_version, 40),
        device: clean(body.device, 200),
      };
      if (!dbReady()) return send(res, 200, { ok: false, database_belum_siap: true, error: DB_BELUM_SIAP });
      const r = await sb('/rest/v1/pub_crash', { method: 'POST', body: JSON.stringify([row]) });
      if (r.status >= 400) return send(res, 200, {
        ok: false, error: 'tabel pub_crash belum ada / insert gagal',
        detail: String(r.text || '').slice(0, 200),
      });
      return send(res, 200, { ok: true });
    }
    return send(res, 404, { error: 'route tidak ada' });
  } catch (e) {
    return send(res, 500, { error: String(e).slice(0, 200) });
  }
};
