package com.fajarhte.girlsdance;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Otak bubble: ngobrol dengan Claude lewat Worker Cloudflare dan membuat suara ElevenLabs,
 * tanpa memerlukan WebView app. Bahan (prompt karakter, riwayat, Voice ID, token Access)
 * dikirim oleh halaman lewat OverlayPlugin.setBrain() dan disimpan di SharedPreferences.
 * Percakapan dari bubble dicatat di "log" dan diambil app saat dibuka kembali (takeLog).
 */
public class BubbleBrain {
    private static final String PREF = "bubble_brain";

    public static class Reply {
        public String say = "";
        public String mood = "neutral";
        public String ingat = "";
        public String move = "none";
    }

    private static class Resp {
        int code;
        String ctype;
        byte[] data;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static synchronized void saveBrain(Context c, String json) {
        prefs(c).edit().putString("brain", json).apply();
    }

    public static synchronized JSONObject brain(Context c) {
        try {
            String s = prefs(c).getString("brain", null);
            return s == null ? null : new JSONObject(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** Catat satu giliran (kamu + karakter) untuk disinkronkan ke app, dan perbarui riwayat bubble. */
    public static synchronized void appendLog(Context c, String user, String say, String ingat) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject b = brain(c);
            String k = b == null ? "" : b.optString("charKey", "");
            JSONArray log = new JSONArray(p.getString("log", "[]"));
            log.put(new JSONObject().put("r", "u").put("t", user).put("k", k));
            log.put(new JSONObject().put("r", "a").put("t", say).put("k", k));
            JSONArray mem = new JSONArray(p.getString("mem", "[]"));
            if (ingat != null && ingat.length() > 3) mem.put(new JSONObject().put("t", ingat).put("k", k));
            SharedPreferences.Editor ed = p.edit().putString("log", log.toString()).putString("mem", mem.toString());
            if (b != null) {
                JSONArray h = b.optJSONArray("hist");
                if (h == null) h = new JSONArray();
                h.put(new JSONObject().put("r", "u").put("t", user));
                h.put(new JSONObject().put("r", "a").put("t", say));
                JSONArray cut = new JSONArray();
                for (int i = Math.max(0, h.length() - 40); i < h.length(); i++) cut.put(h.get(i));
                b.put("hist", cut);
                ed.putString("brain", b.toString());
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }

    /** Catat ucapan spontan karakter (tanpa giliran pemain) untuk disinkronkan ke app. */
    public static synchronized void appendLogAI(Context c, String say, String ingat) {
        try {
            SharedPreferences p = prefs(c);
            JSONObject b = brain(c);
            String k = b == null ? "" : b.optString("charKey", "");
            JSONArray log = new JSONArray(p.getString("log", "[]"));
            log.put(new JSONObject().put("r", "a").put("t", say).put("k", k));
            JSONArray mem = new JSONArray(p.getString("mem", "[]"));
            if (ingat != null && ingat.length() > 3) mem.put(new JSONObject().put("t", ingat).put("k", k));
            SharedPreferences.Editor ed = p.edit().putString("log", log.toString()).putString("mem", mem.toString());
            if (b != null) {
                JSONArray h = b.optJSONArray("hist");
                if (h == null) h = new JSONArray();
                h.put(new JSONObject().put("r", "a").put("t", say));
                JSONArray cut = new JSONArray();
                for (int i = Math.max(0, h.length() - 40); i < h.length(); i++) cut.put(h.get(i));
                b.put("hist", cut);
                ed.putString("brain", b.toString());
            }
            ed.apply();
        } catch (Exception ignored) {
        }
    }

    /** Ambil dan kosongkan log: {"entries":[{r,t,k}],"mem":[{t,k}]}. */
    public static synchronized String takeLog(Context c) {
        SharedPreferences p = prefs(c);
        String out = "{\"entries\":" + p.getString("log", "[]") + ",\"mem\":" + p.getString("mem", "[]") + "}";
        p.edit().remove("log").remove("mem").apply();
        return out;
    }

    private static String str(JSONObject o, String k) {
        return o.isNull(k) ? "" : o.optString(k, "");
    }

    /** Balasan AI: JSON {say,mood,move,ingat,...}; bila bukan JSON, seluruh teks dianggap ucapan. */
    static Reply parse(String t) {
        Reply r = new Reply();
        t = t == null ? "" : t.trim();
        Matcher m = Pattern.compile("\\{[\\s\\S]*\\}").matcher(t);
        if (m.find()) {
            try {
                JSONObject o = new JSONObject(m.group());
                if (o.has("say")) {
                    r.say = str(o, "say");
                    String mood = str(o, "mood").toLowerCase();
                    r.mood = mood.length() == 0 ? "neutral" : mood;
                    String mv = str(o, "move").toLowerCase().trim();
                    r.move = mv.length() == 0 ? "none" : mv;
                    String ig = str(o, "ingat").trim();
                    r.ingat = ig.length() > 160 ? ig.substring(0, 160) : ig;
                    return r;
                }
            } catch (Exception ignored) {
            }
        }
        r.say = t;
        return r;
    }

    private static byte[] readAll(InputStream is) throws Exception {
        if (is == null) return new byte[0];
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        is.close();
        return bo.toByteArray();
    }

    private static Resp post(String url, JSONObject b, String body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setRequestMethod("POST");
            h.setConnectTimeout(15000);
            h.setReadTimeout(60000);
            h.setDoOutput(true);
            h.setInstanceFollowRedirects(false);
            h.setRequestProperty("Content-Type", "application/json");
            String id = b.optString("cfid", ""), sec = b.optString("cfsec", "");
            if (id.length() > 0 && sec.length() > 0) {
                h.setRequestProperty("CF-Access-Client-Id", id);
                h.setRequestProperty("CF-Access-Client-Secret", sec);
            }
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
            Resp r = new Resp();
            r.code = h.getResponseCode();
            r.ctype = h.getContentType();
            r.data = readAll(r.code >= 400 ? h.getErrorStream() : h.getInputStream());
            return r;
        } finally {
            h.disconnect();
        }
    }

    private static String errText(Resp r) {
        if (r.code >= 300 && r.code < 400) return "Server menolak (Cloudflare Access). Buka app, lalu ketuk 🫧 sekali lagi";
        try {
            String s = new String(r.data, "UTF-8");
            JSONObject j = new JSONObject(s);
            Object e = j.opt("error");
            if (e instanceof JSONObject) return ((JSONObject) e).optString("message", "HTTP " + r.code);
            if (e instanceof String) return (String) e;
        } catch (Exception ignored) {
        }
        return "Gagal (HTTP " + r.code + ")";
    }

    /** Kirim ucapan ke Claude dan kembalikan balasan karakter. Dipanggil dari thread latar. */
    public static Reply chat(Context c, String userText) throws Exception {
        return chat(c, userText, false);
    }

    /**
     * Pilih penyedia AI. Hal ringan (obrolan bubble dan sapaan spontan) boleh memakai "AI lain" (mis. Yupi) bila Worker
     * sudah mengaturnya; bila gagal dan penyedia utama game adalah Claude, otomatis kembali ke Claude.
     */
    public static Reply chat(Context c, String userText, boolean proactive) throws Exception {
        if (Aware.localCommand(c, userText) != null) {
            Reply lr = chatVia(c, userText, null);
            markVia(c, "Lokal (tanpa AI)", "");
            return lr;
        }
        JSONObject b = brain(c);
        String gp = b == null ? "claude" : b.optString("prov", "claude");
        String note = "";
        if (b != null) {
            boolean light = b.optBoolean("oai", false) && Aware.on(c, proactive ? "proOai" : "chatOai", true);
            if ("claude".equals(gp) && light) {
                try {
                    Reply yr = chatVia(c, userText, "oai");
                    markVia(c, "Yupi (AI lain)", "");
                    if (!proactive) Journal.inc(c, "chat", 1);
                    return yr;
                } catch (Exception e) {
                    note = String.valueOf(e.getMessage());   // AI lain gagal (belum diatur, saldo, format): coba Claude
                }
            } else if ("claude".equals(gp) && !b.optBoolean("oai", false)) {
                note = "AI lain belum aktif di Worker (OAI_BASE_URL, OAI_API_KEY, OAI_MODEL)";
            } else if ("claude".equals(gp)) {
                note = "saklar \"Obrolan di bubble pakai AI lain\" mati";
            }
        }
        Reply cr = chatVia(c, userText, null);
        markVia(c, "oai".equals(gp) ? "AI lain" : "Claude", note);
        if (!proactive) Journal.inc(c, "chat", 1);
        return cr;
    }

    /** Panggilan sekali jalan tanpa persona karakter (system + satu pesan user -> teks). Dipakai Asisten Laporan. */
    public static String oneShot(Context c, String system, String user, int maxTokens) throws Exception {
        JSONObject b = brain(c);
        if (b == null) throw new Exception("Buka app dan ketuk 🫧 sekali dulu supaya karakter siap");
        String base = b.optString("base", "");
        if (base.length() == 0) throw new Exception("Alamat server belum diketahui. Buka app dan ketuk 🫧 lagi");
        String prov = b.optString("prov", "claude");
        if ("oai".equals(prov)) {
            JSONArray om = new JSONArray();
            om.put(new JSONObject().put("role", "system").put("content", system));
            om.put(new JSONObject().put("role", "user").put("content", user));
            JSONObject ob = new JSONObject();
            String cpick = c.getSharedPreferences("aware", Context.MODE_PRIVATE).getString("chatPick", "");
            ob.put("model", cpick.length() > 0 ? cpick : "proxy");
            ob.put("max_tokens", maxTokens);
            ob.put("messages", om);
            Resp orr = post(base + "/api/oai/chat/completions", b, ob.toString());
            if (orr.code != 200) throw new Exception(errText(orr));
            JSONArray ch = new JSONObject(new String(orr.data, "UTF-8")).optJSONArray("choices");
            if (ch != null && ch.length() > 0) {
                JSONObject mm = ch.getJSONObject(0).optJSONObject("message");
                if (mm != null) return mm.optString("content", "");
            }
            return "";
        }
        String model = b.optString("model", "claude-haiku-5-5");
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("max_tokens", maxTokens);
        body.put("system", system);
        body.put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", user)));
        boolean th = model.toLowerCase().contains("haiku-5");
        if (th) body.put("thinking", new JSONObject().put("type", "disabled"));
        String url = base + "/api/anthropic/v1/messages";
        Resp r = post(url, b, body.toString());
        if (r.code == 400 && th) {
            body.remove("thinking");
            r = post(url, b, body.toString());
        }
        if (r.code != 200) throw new Exception(errText(r));
        JSONArray content = new JSONObject(new String(r.data, "UTF-8")).optJSONArray("content");
        StringBuilder sb = new StringBuilder();
        if (content != null) {
            for (int i = 0; i < content.length(); i++) {
                JSONObject blk = content.getJSONObject(i);
                if ("text".equals(blk.optString("type"))) sb.append(blk.optString("text"));
            }
        }
        return sb.toString();
    }

    /**
     * Satu giliran bebas format untuk mode "AI menggerakkan karakter": mengembalikan teks mentah balasan AI.
     * Rute sama dengan obrolan ringan (Yupi dulu bila aktif, lalu Claude).
     */
    public static String rawAsk(Context c, String userMsg, String extraSystem) throws Exception {
        JSONObject b = brain(c);
        if (b == null) throw new Exception("Buka app dan ketuk 🫧 sekali dulu supaya karakter siap");
        String gp = b.optString("prov", "claude");
        boolean light = b.optBoolean("oai", false) && Aware.on(c, "proOai", true);
        String note = "";
        if ("oai".equals(gp) || ("claude".equals(gp) && light)) {
            try {
                String t = rawVia(c, b, userMsg, extraSystem, "oai");
                markVia(c, "Yupi (AI lain)", "");
                return t;
            } catch (Exception e) {
                if (!"claude".equals(gp)) throw e;
                note = String.valueOf(e.getMessage());
            }
        }
        String t = rawVia(c, b, userMsg, extraSystem, "claude");
        markVia(c, "Claude", note);
        return t;
    }

    private static String rawVia(Context c, JSONObject b, String user, String extra, String prov) throws Exception {
        String base = b.optString("base", "");
        if (base.length() == 0) throw new Exception("Alamat server belum diketahui. Buka app dan ketuk 🫧 lagi");
        String system = b.optString("sys", "") + "\n\n" + extra;
        if ("oai".equals(prov)) {
            JSONArray om = new JSONArray();
            om.put(new JSONObject().put("role", "system").put("content", system));
            om.put(new JSONObject().put("role", "user").put("content", user));
            JSONObject ob = new JSONObject();
            String cpick = c.getSharedPreferences("aware", Context.MODE_PRIVATE).getString("chatPick", "");
            ob.put("model", cpick.length() > 0 ? cpick : "proxy");
            ob.put("max_tokens", 1500);
            ob.put("messages", om);
            Resp r = post(base + "/api/oai/chat/completions", b, ob.toString());
            if (r.code != 200) throw new Exception(errText(r));
            JSONObject oj = new JSONObject(new String(r.data, "UTF-8"));
            JSONArray ch = oj.optJSONArray("choices");
            String text = "";
            if (ch != null && ch.length() > 0) {
                JSONObject mm = ch.getJSONObject(0).optJSONObject("message");
                if (mm != null) text = mm.optString("content", "");
            }
            if (text.length() == 0) throw new Exception("Balasan kosong");
            return text;
        }
        String model = b.optString("model", "claude-haiku-5-5");
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("max_tokens", 1500);
        body.put("system", system);
        body.put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", user)));
        boolean th = model.toLowerCase().contains("haiku-5");
        if (th) body.put("thinking", new JSONObject().put("type", "disabled"));
        String url = base + "/api/anthropic/v1/messages";
        Resp r = post(url, b, body.toString());
        if (r.code == 400 && th) {
            body.remove("thinking");
            r = post(url, b, body.toString());
        }
        if (r.code != 200) throw new Exception(errText(r));
        JSONObject j = new JSONObject(new String(r.data, "UTF-8"));
        JSONArray content = j.optJSONArray("content");
        StringBuilder sb = new StringBuilder();
        if (content != null) {
            for (int i = 0; i < content.length(); i++) {
                JSONObject blk = content.getJSONObject(i);
                if ("text".equals(blk.optString("type"))) sb.append(blk.optString("text"));
            }
        }
        if (sb.length() == 0) throw new Exception("Balasan kosong");
        return sb.toString();
    }

    /** Kirim satu gambar (JPEG base64) ke Claude lewat Worker dan minta jawaban teks. Dipakai untuk memindai wallpaper. */
    public static String visionAsk(Context c, String jpegB64, String prompt) throws Exception {
        JSONObject b = brain(c);
        if (b == null) throw new Exception("Buka app dan ketuk 🫧 sekali dulu");
        String base = b.optString("base", "");
        if (base.length() == 0) throw new Exception("Alamat server belum diketahui. Buka app dan ketuk 🫧 lagi");
        String model = b.optString("model", "claude-haiku-5-5");
        if (!model.toLowerCase().contains("claude")) model = "claude-haiku-5-5";
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("max_tokens", 1500);
        JSONArray content = new JSONArray();
        content.put(new JSONObject().put("type", "image").put("source",
                new JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", jpegB64)));
        content.put(new JSONObject().put("type", "text").put("text", prompt));
        body.put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", content)));
        boolean th = model.toLowerCase().contains("haiku-5");
        if (th) body.put("thinking", new JSONObject().put("type", "disabled"));
        String url = base + "/api/anthropic/v1/messages";
        Resp r = post(url, b, body.toString());
        if (r.code == 400 && th) {
            body.remove("thinking");
            r = post(url, b, body.toString());
        }
        if (r.code != 200) throw new Exception(errText(r));
        JSONObject j = new JSONObject(new String(r.data, "UTF-8"));
        JSONArray blocks = j.optJSONArray("content");
        StringBuilder sb = new StringBuilder();
        if (blocks != null) {
            for (int i = 0; i < blocks.length(); i++) {
                JSONObject blk = blocks.getJSONObject(i);
                if ("text".equals(blk.optString("type"))) sb.append(blk.optString("text"));
            }
        }
        if (sb.length() == 0) throw new Exception("Balasan kosong");
        return sb.toString();
    }

    /** Uji satu model chat lewat Worker: apakah balasannya JSON yang benar dan seberapa cepat. */
    public static String testChat(Context c, String model) throws Exception {
        JSONObject b = brain(c);
        if (b == null || b.optString("base", "").length() == 0) throw new Exception("Buka app dan ketuk 🫧 sekali dulu");
        if (!b.optBoolean("oai", false)) throw new Exception("AI lain belum aktif di Worker (butuh OAI_BASE_URL dan OAI_API_KEY)");
        JSONArray om = new JSONArray();
        om.put(new JSONObject().put("role", "system").put("content",
                "Kamu karakter anime yang ramah. Balas HANYA dengan satu objek JSON tanpa teks lain: "
                        + "{\"say\":\"ucapanmu satu kalimat\",\"mood\":\"smile\",\"move\":\"wave\",\"ingat\":\"\"}"));
        om.put(new JSONObject().put("role", "user").put("content", "Sapa aku dengan ceria."));
        JSONObject ob = new JSONObject();
        ob.put("model", model);
        ob.put("max_tokens", 400);
        ob.put("messages", om);
        long t0 = System.currentTimeMillis();
        Resp r = post(b.optString("base", "") + "/api/oai/chat/completions", b, ob.toString());
        if (r.code != 200) throw new Exception(errText(r));
        long ms = System.currentTimeMillis() - t0;
        JSONObject oj = new JSONObject(new String(r.data, "UTF-8"));
        JSONArray ch = oj.optJSONArray("choices");
        String text = "";
        if (ch != null && ch.length() > 0) {
            JSONObject mm = ch.getJSONObject(0).optJSONObject("message");
            if (mm != null) text = mm.optString("content", "");
        }
        boolean ok = false;
        String say = "";
        try {
            int i = text.indexOf('{'), j = text.lastIndexOf('}');
            if (i >= 0 && j > i) {
                JSONObject o = new JSONObject(text.substring(i, j + 1));
                ok = o.has("say");
                say = o.optString("say", "");
            }
        } catch (Exception ignored) {
        }
        String shown = ok ? say : (text.length() > 220 ? text.substring(0, 220) + "…" : text);
        if (shown.length() == 0) shown = "(balasan kosong; model penalaran sering menghabiskan jatah token untuk berpikir)";
        return (ok ? "✔ Format JSON benar" : "✖ Format JSON TIDAK benar") + " (" + String.format(java.util.Locale.US, "%.1f", ms / 1000.0) + " dtk)\n" + shown;
    }

    /** Catat penyedia yang menjawab obrolan terakhir (ditampilkan di layar 🧩). */
    private static void markVia(Context c, String via, String note) {
        try {
            String n = note == null ? "" : note.replace('\n', ' ');
            if (n.length() > 160) n = n.substring(0, 157) + "…";
            c.getSharedPreferences("aware", Context.MODE_PRIVATE).edit()
                    .putString("lastVia", via).putString("lastViaNote", n)
                    .putLong("lastViaAt", System.currentTimeMillis()).apply();
        } catch (Exception ignored) {
        }
    }

    private static Reply chatVia(Context c, String userText, String forceProv) throws Exception {
        Reply loc = Aware.localCommand(c, userText);   // "bacakan pesan" dijawab langsung dari notifikasi HP
        if (loc != null) return loc;
        JSONObject b = brain(c);
        if (b == null) throw new Exception("Buka app dan ketuk 🫧 sekali dulu supaya karakter siap");
        String prov = forceProv != null ? forceProv : b.optString("prov", "claude");
        if (!"claude".equals(prov) && !"oai".equals(prov))
            throw new Exception("Bubble mendukung Claude dan \"AI lain\". Pilih salah satunya di ⚙ app");
        String base = b.optString("base", "");
        if (base.length() == 0) throw new Exception("Alamat server belum diketahui. Buka app dan ketuk 🫧 lagi");

        JSONArray hist = b.optJSONArray("hist");
        JSONArray msgs = new JSONArray();
        if (hist != null) {
            for (int i = Math.max(0, hist.length() - 8); i < hist.length(); i++) {
                JSONObject m = hist.getJSONObject(i);
                boolean u = "u".equals(m.optString("r"));
                String t = m.optString("t");
                JSONObject o = new JSONObject();
                o.put("role", u ? "user" : "assistant");
                o.put("content", u ? t : new JSONObject().put("say", t).put("mood", "neutral").put("move", "none").toString());
                msgs.put(o);
            }
        }
        msgs.put(new JSONObject().put("role", "user").put("content", userText));
        while (msgs.length() > 0 && "assistant".equals(msgs.getJSONObject(0).optString("role"))) msgs.remove(0);

        if ("oai".equals(prov)) {   // "AI lain" (OpenAI-compatible, mis. Kiosapi) lewat Worker /api/oai
            JSONArray om = new JSONArray();
            om.put(new JSONObject().put("role", "system").put("content", b.optString("sys", "") + Aware.ctx(c) + Aware.moveGuide(c)));
            for (int i = 0; i < msgs.length(); i++) om.put(msgs.getJSONObject(i));
            JSONObject ob = new JSONObject();
            String cpick = c.getSharedPreferences("aware", Context.MODE_PRIVATE).getString("chatPick", "");
            ob.put("model", cpick.length() > 0 ? cpick : "proxy");   // pilihan dari Lab model chat; "proxy" = bawaan Worker (OAI_MODEL)
            ob.put("max_tokens", 1024);
            ob.put("messages", om);
            Resp orr = post(base + "/api/oai/chat/completions", b, ob.toString());
            if (orr.code != 200) throw new Exception(errText(orr));
            JSONObject oj = new JSONObject(new String(orr.data, "UTF-8"));
            JSONArray ch = oj.optJSONArray("choices");
            String otext = "";
            if (ch != null && ch.length() > 0) {
                JSONObject mm = ch.getJSONObject(0).optJSONObject("message");
                if (mm != null) otext = mm.optString("content", "");
            }
            Reply orep = parse(otext);
            if (orep.say.length() == 0) throw new Exception("Balasan kosong");
            OverlayService.reactFromReply(orep.move, orep.mood, userText);
            return orep;
        }

        String model = b.optString("model", "claude-haiku-5-5");
        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("max_tokens", 1024);
        body.put("system", b.optString("sys", "") + Aware.ctx(c) + Aware.moveGuide(c));   // + aplikasi dibuka, jadwal, pesan (sesuai izin)
        body.put("messages", msgs);
        boolean th = model.toLowerCase().contains("haiku-5");
        if (th) body.put("thinking", new JSONObject().put("type", "disabled"));

        String url = base + "/api/anthropic/v1/messages";
        Resp r = post(url, b, body.toString());
        if (r.code == 400 && th) {
            body.remove("thinking");
            r = post(url, b, body.toString());
        }
        if (r.code != 200) throw new Exception(errText(r));
        JSONObject j = new JSONObject(new String(r.data, "UTF-8"));
        JSONArray content = j.optJSONArray("content");
        StringBuilder sb = new StringBuilder();
        if (content != null) {
            for (int i = 0; i < content.length(); i++) {
                JSONObject blk = content.getJSONObject(i);
                if ("text".equals(blk.optString("type"))) sb.append(blk.optString("text"));
            }
        }
        Reply rep = parse(sb.toString());
        if (rep.say.length() == 0) throw new Exception("Balasan kosong");
        OverlayService.reactFromReply(rep.move, rep.mood, userText);   // karakter di bubble ikut bergerak
        return rep;
    }

    /** Suara ElevenLabs (mp3) untuk teks; null bila Voice ID belum diisi. Dipanggil dari thread latar. */
    public static byte[] tts(Context c, String text) throws Exception {
        JSONObject b = brain(c);
        if (b == null) return null;
        String voice = b.optString("voice", "");
        String base = b.optString("base", "");
        String pick = c.getSharedPreferences("aware", Context.MODE_PRIVATE).getString("ttsPick", "");   // pilihan dari Lab suara
        if (base.length() == 0 || (voice.length() == 0 && pick.length() == 0)) return null;
        String t = text.replaceAll("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}]", "").replaceAll("\\s+", " ").trim();
        if (t.length() > 200) t = t.substring(0, 200);
        if (t.length() == 0) return null;
        if (b.optBoolean("tts", false)) {   // suara AI lain (mis. Yupi): "model|suara" atau nama suara saja
            String sel = pick.length() > 0 ? pick : voice;
            String ym = "", yv = "";
            if (sel.indexOf('|') > 0) {
                String[] pr = sel.split("\\|", 2);
                ym = pr[0];
                yv = pr[1];
            } else if (sel.matches("[a-z]{3,12}")) {
                yv = sel;
            }
            if (yv.length() > 0) return speakYupi(c, ym, yv, t);
        }
        String model = b.optString("vmodel", "eleven_flash_v2_5");
        JSONObject body = new JSONObject().put("text", t).put("model_id", model);
        if ("eleven_flash_v2_5".equals(model)) body.put("language_code", "id");
        Resp r = post(base + "/api/eleven/v1/text-to-speech/" + URLEncoder.encode(voice, "UTF-8")
                + "?output_format=mp3_44100_128", b, body.toString());
        if (r.code != 200) throw new Exception("Suara gagal: " + errText(r));
        return r.data;
    }

    /** Suara AI lain lewat Worker (/api/oai/audio/speech). model boleh kosong (pakai bawaan Worker). */
    public static byte[] speakYupi(Context c, String model, String voice, String text) throws Exception {
        JSONObject b = brain(c);
        if (b == null || b.optString("base", "").length() == 0) throw new Exception("Buka app dan ketuk 🫧 sekali dulu");
        if (!b.optBoolean("tts", false)) throw new Exception("Suara AI lain belum aktif di Worker (butuh TTS_MODEL dan OAI_API_KEY)");
        JSONObject yb = new JSONObject().put("input", text).put("voice", voice).put("response_format", "mp3");
        if (model != null && model.length() > 0) yb.put("model", model);
        int rate = c.getSharedPreferences("aware", Context.MODE_PRIVATE).getInt("ttsRate", 0);   // laju sampel PCM (bila penyedia hanya PCM)
        if (rate > 0) yb.put("rate", rate);
        Resp r = post(b.optString("base", "") + "/api/oai/audio/speech", b, yb.toString());
        if (r.code != 200) throw new Exception("Suara gagal: " + errText(r));
        return r.data;
    }

    // ------------------------------------------------------------ keadaan widget

    public static synchronized void saveWidgetImage(Context c, String b64) {
        prefs(c).edit().putString("wimg", b64 == null ? "" : b64).apply();
    }

    public static synchronized Bitmap widgetBitmap(Context c) {
        try {
            String s = prefs(c).getString("wimg", "");
            if (s.length() == 0) return null;
            byte[] b = Base64.decode(s, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized void setWidget(Context c, String caption, String mood) {
        prefs(c).edit().putString("wcap", caption == null ? "" : caption).putString("wmood", mood == null ? "" : mood).apply();
    }

    public static synchronized void setWidgetCaption(Context c, String caption) {
        prefs(c).edit().putString("wcap", caption == null ? "" : caption).apply();
    }

    public static synchronized String widgetCaption(Context c) {
        String s = prefs(c).getString("wcap", "");
        return s.length() == 0 ? "Ketuk 🎙 Bicara untuk ngobrol. Pertama kali: buka app, ketuk 🌙 lalu 🫧 sekali." : s;
    }

    public static synchronized String widgetMood(Context c) {
        return prefs(c).getString("wmood", "");
    }

    /** Emoji kecil untuk mood balasan terakhir. */
    public static String moodEmoji(String m) {
        if (m == null) return "";
        m = m.toLowerCase();
        if (m.contains("love") || m.contains("sayang") || m.contains("cinta")) return "😍";
        if (m.contains("happy") || m.contains("senang") || m.contains("joy") || m.contains("cheer")) return "😊";
        if (m.contains("excit") || m.contains("semangat")) return "🤩";
        if (m.contains("sad") || m.contains("sedih")) return "😢";
        if (m.contains("angry") || m.contains("marah") || m.contains("kesal")) return "😠";
        if (m.contains("shy") || m.contains("malu") || m.contains("blush")) return "😳";
        if (m.contains("sleep") || m.contains("ngantuk") || m.contains("tired")) return "😴";
        if (m.contains("surpris") || m.contains("kaget")) return "😮";
        if (m.contains("jealous") || m.contains("cemburu")) return "😒";
        if (m.contains("tease") || m.contains("jahil") || m.contains("playful")) return "😜";
        return "";
    }

    /** Mode chat: apakah balasan ikut dibacakan (bawaan: mati). */
    public static synchronized boolean voiceOn(Context c) {
        return prefs(c).getBoolean("chat_voice", false);
    }

    public static synchronized void setVoiceOn(Context c, boolean on) {
        prefs(c).edit().putBoolean("chat_voice", on).apply();
    }
}
