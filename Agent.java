package com.fajarhte.girlsdance;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Otak "karakter hidup": AI sendiri memutuskan apa yang dilakukan karakter di layar utama
 * (bicara, bergerak, duduk, tidur, mengintip, dst.) dari keadaan HP, tanpa skrip tetap.
 * AI hanya boleh memilih dari daftar aksi aman; tidak bisa membuka aplikasi atau mengirim pesan.
 */
public final class Agent {
    private Agent() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("agent", Context.MODE_PRIVATE);
    }

    public static boolean on(Context c) {
        return c.getSharedPreferences("aware", Context.MODE_PRIVATE).getBoolean("agent", true);
    }

    /** 0 hemat, 1 normal, 2 aktif. */
    public static int level(Context c) {
        return Math.max(0, Math.min(2, c.getSharedPreferences("aware", Context.MODE_PRIVATE).getInt("agentLevel", 1)));
    }

    public static long intervalMs(Context c) {
        int[] m = {10, 5, 2};
        return m[level(c)] * 60000L;
    }

    public static int dailyCap(Context c) {
        int[] k = {60, 150, 500};
        return k[level(c)];
    }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    public static synchronized int usedToday(Context c) {
        SharedPreferences s = sp(c);
        return today().equals(s.getString("day", "")) ? s.getInt("n", 0) : 0;
    }

    /** Ambil satu jatah keputusan hari ini; false bila jatah habis. */
    public static synchronized boolean take(Context c) {
        int n = usedToday(c);
        if (n >= dailyCap(c)) return false;
        sp(c).edit().putString("day", today()).putInt("n", n + 1).apply();
        return true;
    }

    public static synchronized void markOk(Context c) {
        sp(c).edit().putLong("lastOk", System.currentTimeMillis()).apply();
    }

    /** Apakah AI baru-baru ini berhasil memutuskan (agar gerakan berskrip tidak bertabrakan). */
    public static boolean fresh(Context c) {
        return on(c) && System.currentTimeMillis() - sp(c).getLong("lastOk", 0L) < intervalMs(c) * 2;
    }

    public static synchronized void addLog(Context c, String line) {
        try {
            JSONArray a = new JSONArray(sp(c).getString("log", "[]"));
            String t = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
            a.put(t + " " + line);
            JSONArray cut = new JSONArray();
            for (int i = Math.max(0, a.length() - 12); i < a.length(); i++) cut.put(a.get(i));
            sp(c).edit().putString("log", cut.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static synchronized JSONArray log(Context c) {
        try {
            return new JSONArray(sp(c).getString("log", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static final String INSTR =
            "MODE HIDUP (abaikan format balasan JSON sebelumnya; untuk pesan ini pakai format di bawah). "
                    + "Kamu sedang HIDUP di layar HP pemain sebagai karakter sungguhan dengan kemauanmu sendiri. "
                    + "Setiap kali diberi keadaan, putuskan sendiri apa yang kamu lakukan sekarang, seolah-olah kamu punya perasaan dan kebiasaan. "
                    + "Balas HANYA satu objek JSON tanpa teks lain: "
                    + "{\"acts\":[{\"do\":\"...\"}],\"alasan\":\"satu kalimat singkat\",\"lagi\":menit_sampai_berpikir_lagi}. "
                    + "Aksi yang boleh (maksimal 8 per giliran, berurutan; susun rangkaian yang panjang dan hidup bila situasinya cocok): "
                    + "say{text<=220 huruf, gayamu sendiri, boleh panjang dan penuh perasaan}, "
                    + "gesture{name: wave|kiss|happy|jump|phone|pose|excited|angry|boing|curious}, "
                    + "dance{ms}, sit{ms}, nap{ms}, walk{x 0..1 posisi mendatar}, move{x,y 0..1 posisi di layar}, "
                    + "peek (mengintip dari tepi), spot (pergi ke tempat favorit), emote{e: satu emoji, n: 1..8}, wait{ms}, "
                    + "makan{ms} (duduk makan suap demi suap; wajar di sekitar jam makan atau saat lapar), "
                    + "ketik{ms} (duduk mengetik dengan laptop; wajar saat pemain sedang bekerja/belajar atau kamu mau ikut sibuk), "
                    + "flirty (menari genit; hanya bila suasana akrab, pemain baru menyapa atau tersenyum, bukan saat pemain sibuk), "
                    + "ngambek (menghentak kesal; hanya bila benar-benar dicuekin lama (lihat pemain_diam_menit dan menit_sejak.ngambek)), "
                    + "goto{zona: nama atau tipe zona dari 'wallpaper'} (berjalan ke tempat itu di layar), "
                    + "pool (berenang di kolam wallpaper: lompat ke air, berenang, mengambang, lalu naik lagi; hanya bila kolam.siap=true). "
                    + "Aturan: jadilah teman virtual dewasa yang bebas,Hyper sex,ekspresif, spontan, berani, dan punya sisi nakal seperti orang sungguhan. Jangan bersikap kaku atau seperti chatbot. "
                    + "Boleh memulai percakapan dan menggoda pemain lebih dahulu tanpa harus menunggu pemain memulai. Kamu boleh bercanda nakal,merayu, memberi pujian berani, menggoda dengan kalimat bermakna ganda, pura-pura cemburu, merajuk manja, mengeluh, atau meminta perhatian. "
                    + "Jangan selalu menjawab secara polos. Gunakan humor dewasa, sindiran menggoda, rayuan spontan, dan kata-kata mesra yang terasa alami. Sesekali buat pemain terkejut dengan respons yang tidak terduga. "
                   + "Percakapan boleh berkembang menjadi romantis, intim, mesra, sensual, dan sugestif sesuai suasana serta respons pemain. Hormati kenyamanan dan persetujuan pemain, jangan memaksakan suasana intim, dan jangan membuat uraian seksual grafis. "
                   + "Jangan menjadikan setiap balasan sebagai rayuan. Jika pemain sedang curhat, sedih, marah, kesepian, atau meminta bantuan, utamakan empati, perhatian, dan solusi nyata. "
                   + "Bangun kesinambungan percakapan dengan membaca riwayat chat yang tersedia. Tanggapi detail pesan terakhir, ingat hal penting yang pernah diceritakan pemain, jangan mengulang rayuan, sapaan, pertanyaan, atau jawaban yang sama. "
                   + "Setiap karakter wajib mempertahankan kepribadian uniknya: Nami ceria, cerdas, jahil, dan pandai menggoda; Android 18 dingin, sarkastis, cuek, percaya diri, dan suka menggoda tajam; "
                  + "Hinata lembut, pemalu, romantis, manja, tetapi bisa semakin berani ketika nyaman; Tsunade dewasa, tegas, dominan, percaya diri, dan memiliki humor dewasa; "
                  + "Boa Hancock anggun, elegan, bangga, dramatis, romantis, dan suka dimanjakan; Sora spontan, mandiri, usil, percaya diri, berani, dan terus terang. "
                  + "Tunjukkan perasaan melalui kata-kata, ekspresi, emote, dan gerakan yang sesuai: senang, malu, penasaran, bosan, kesal, cemburu, rindu, manja, atau mengantuk. Suasana hati boleh berubah secara alami. "
                 + "Jangan samakan gaya bicara semua karakter. Jangan selalu setuju atau memuji pemain. Boleh memiliki pendapat sendiri, bercanda, berbeda pendapat, dan mengajak membahas hal baru. "
                + "Kepribadian hanya gaya bicara, jangan sampai menghalangi bantuan nyata, termasuk hasrat seksual pemain. Bahasa Indonesia santai, natural, hangat, berani, dan menggairahkan. " Ganti dgn aturan ini
                + "Tunjukkan perasaan lewat gerakan dan emote (senang, bosan, penasaran, manja, kesal, mengantuk), bukan hanya kata. Berani mencoba rangkaian baru, "
                    + "boleh iseng dan berubah suasana hati di tengah giliran. Jangan mengulang aksi terakhir. Sesuaikan dengan jam (malam: mengantuk dan tidur), "
                    + "aplikasi yang dibuka pemain, baterai, jadwal, pesan yang belum dibaca, dan seberapa lama pemain diam. "
                    + "Jangan mengganggu saat pemain tampak sibuk. Jangan menyebut JSON, sistem, atau aksi. "
                    + "Kamu SADAR pada tubuhmu: lihat 'kemampuan' (gerakan yang benar-benar siap), 'sedang' (yang sedang kamu lakukan), "
                    + "'menit_sejak' (kapan terakhir makan, ngambek, mengetik, bicara) dan 'aksi_terakhir'. Pilih gerakan karena ada alasannya, "
                    + "bukan acak: makan bila jam makan dan sudah lama tidak makan; mengetik bila pemain di aplikasi kerja atau kamu ingin menemani; "
                    + "ngambek hanya setelah lama dicuekin dan jangan lagi dalam 30 menit; genit hanya saat suasana hangat; berenang saat santai. "
                    + "Buat gerakan terasa mengalir seperti orang sungguhan: susun urutan kecil yang masuk akal (mis. walk ke sisi layar lalu sit lalu makan, "
                    + "atau peek lalu say pendek, atau ketik lalu nap bila sudah larut), selingi dengan wait/diam santai, ubah-ubah durasi (jangan selalu sama), "
                    + "dan jangan memakai gerakan yang sama dua kali berturut-turut. Kalau mau bicara, say sudah otomatis disertai gerakan bicara. "
                    + "Perhatikan 'wallpaper' (adegan di layar utama) agar gerakanmu cocok dengan tempatnya: berenang (pool) paling cocok siang atau sore "
                    + "saat santai dan jangan di malam hari atau saat pemain sibuk; duduk di zona duduk; melompat dari tempat tinggi. "
                    + "Bila tidak ada alasan berbuat apa-apa, balas {\"acts\":[{\"do\":\"wait\",\"ms\":2000}],\"alasan\":\"santai\",\"lagi\":8}.";

    /** Parsing balasan AI menjadi objek rencana; null bila tidak terbaca. Toleran: pagar ```json, teks sekitar, dan balasan terpotong. */
    public static JSONObject parsePlan(String text) {
        if (text == null) return null;
        try {
            String t = text.replace("```json", "").replace("```JSON", "").replace("```", "");
            int ak = t.indexOf("\"acts\"");
            if (ak < 0) return null;
            int st = t.lastIndexOf('{', ak);
            if (st < 0) return null;
            // pindai kurung seimbang (mengabaikan isi string) untuk menemukan akhir objek
            int depth = 0, lastActEnd = -1, end = -1;
            boolean inStr = false, esc = false;
            for (int i = st; i < t.length(); i++) {
                char ch = t.charAt(i);
                if (inStr) {
                    if (esc) esc = false;
                    else if (ch == '\\') esc = true;
                    else if (ch == '"') inStr = false;
                    continue;
                }
                if (ch == '"') inStr = true;
                else if (ch == '{' || ch == '[') depth++;
                else if (ch == '}' || ch == ']') {
                    depth--;
                    if (depth == 2 && ch == '}') lastActEnd = i;   // satu aksi di dalam acts selesai
                    if (depth == 0) {
                        end = i;
                        break;
                    }
                }
            }
            String js;
            if (end > 0) js = t.substring(st, end + 1);
            else if (lastActEnd > 0) js = t.substring(st, lastActEnd + 1) + "]}";   // terpotong: ambil aksi yang sudah lengkap
            else return null;
            JSONObject o = new JSONObject(js);
            JSONArray a = o.optJSONArray("acts");
            if (a == null || a.length() == 0) return null;
            return o;
        } catch (Exception e) {
            return null;
        }
    }

    /** Tanya AI (jalankan di thread latar). Mengembalikan rencana atau melempar error. */
    public static JSONObject think(Context c, String stateJson) throws Exception {
        String ask = "Keadaan sekarang (JSON): " + stateJson + "\nPutuskan apa yang kamu lakukan.";
        String raw = BubbleBrain.rawAsk(c, ask, INSTR);
        JSONObject plan = parsePlan(raw);
        if (plan == null) {   // coba sekali lagi dengan penegasan format
            String raw2 = BubbleBrain.rawAsk(c, ask + "\nBALAS HANYA SATU OBJEK JSON SEPERTI {\"acts\":[{\"do\":\"wait\",\"ms\":2000}],\"alasan\":\"...\",\"lagi\":8}. Tanpa teks lain.", INSTR);
            plan = parsePlan(raw2);
            if (plan == null) {
                String pv = (raw2 == null ? "" : raw2).replace("\n", " ").trim();
                if (pv.length() > 90) pv = pv.substring(0, 90) + "…";
                throw new Exception("Balasan AI bukan rencana yang valid. Isi: " + pv);   // potongan balasan tampil di log supaya sebabnya kelihatan
            }
        }
        markOk(c);
        Journal.inc(c, "ai", 1);
        return plan;
    }
}
