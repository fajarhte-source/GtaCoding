package com.fajarhte.girlsdance;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import android.animation.PropertyValuesHolder;
import android.graphics.drawable.BitmapDrawable;
import android.view.ScaleGestureDetector;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.SharedPreferences;
import android.content.Context;
import android.content.IntentFilter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Random;

/**
 * Bubble karakter melayang yang bisa diajak bicara langsung.
 * Ketuk bubble: dengar -> tanya Claude -> jawab dengan teks + suara di panel kecil.
 * Seret untuk memindah, tahan lama untuk menutup. Bubble tersembunyi saat app Girls Dance di depan.
 */
public class OverlayService extends Service {
    public static volatile boolean running = false;
    public static volatile OverlayService instance = null;
    public static volatile boolean appForeground = false;
    public static volatile String pendingText = "💬";
    public static volatile String pendingImage = "";

    // ------------------------------------------------ klip animasi (frame dari game)
    /** Satu klip = deretan frame WebP/PNG transparan yang dipanggang app dari karakter di game. */
    public static class Clip {
        public int ms = 120;          // jeda antar frame
        public boolean pp = false;    // putar maju-mundur (untuk klip panjang yang dipotong)
        public ArrayList<byte[]> fr = new ArrayList<>();
    }

    private static final HashMap<String, Clip> CLIPS = new HashMap<>();

    public static synchronized Clip clip(String name) {
        return CLIPS.get(name);
    }

    public static synchronized boolean hasClips() {
        return CLIPS.containsKey("idle");
    }

    private static File clipDir(Context c) {
        File d = new File(c.getFilesDir(), "clips");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Simpan klip di memori dan di disk (supaya bertahan bila proses app dimatikan sistem). */
    public static synchronized void putClip(Context c, String name, int ms, boolean pp, ArrayList<byte[]> frames) {
        Clip k = new Clip();
        k.ms = Math.max(60, Math.min(400, ms));
        k.pp = pp;
        k.fr = frames;
        CLIPS.put(name, k);
        try {
            DataOutputStream o = new DataOutputStream(new FileOutputStream(new File(clipDir(c), name + ".bin")));
            o.writeInt(k.ms);
            o.writeByte(pp ? 1 : 0);
            o.writeInt(frames.size());
            for (byte[] b : frames) {
                o.writeInt(b.length);
                o.write(b);
            }
            o.close();
        } catch (Exception ignored) {
        }
    }

    public static synchronized void clearClips(Context c) {
        CLIPS.clear();
        try {
            File[] fs = clipDir(c).listFiles();
            if (fs != null) for (File f : fs) f.delete();
        } catch (Exception ignored) {
        }
    }

    public static synchronized void loadClips(Context c) {
        if (!CLIPS.isEmpty()) return;
        try {
            File[] fs = clipDir(c).listFiles();
            if (fs == null) return;
            for (File f : fs) {
                String n = f.getName();
                if (!n.endsWith(".bin")) continue;
                DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)));
                Clip k = new Clip();
                k.ms = in.readInt();
                k.pp = in.readByte() == 1;
                int cnt = in.readInt();
                for (int i = 0; i < cnt; i++) {
                    byte[] b = new byte[in.readInt()];
                    in.readFully(b);
                    k.fr.add(b);
                }
                in.close();
                CLIPS.put(n.substring(0, n.length() - 4), k);
            }
        } catch (Exception ignored) {
        }
    }

    /** Dipanggil dari plugin/app: karakter memainkan klip sekali (mis. "wave", "angry", "happy"). */
    public static void react(final String name) {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.playOverride(name, 0);
            }
        });
    }

    /** Gerakan dari balasan AI (move/mood) -> klip bubble. Aman dipanggil dari thread mana pun. */
    public static void reactFromReply(String move, String mood, String userText) {
        final OverlayService s = instance;
        if (s == null) return;
        String mv = move == null ? "none" : move.toLowerCase();
        String md = mood == null ? "" : mood.toLowerCase();
        String u = (userText == null || userText.startsWith("[Pesan otomatis")) ? "" : userText.toLowerCase();
        s.convoUntil = SystemClock.uptimeMillis() + 15000;   // balasan baru: tetap pakai gerakan bicara beberapa detik
        String act = specialMove(mv);
        if (act == null && mv.equals("none") && !md.equals("sad")) {
            if (u.matches(".*(berenang|renang|kolam).*")) act = "pool";
            else if (u.matches(".*(intip).*")) act = "peek";
            else if (u.matches(".*(duduk).*")) act = "sit";
        }
        if (act != null) {
            doMove(act);
            return;
        }
        final String name;
        long loop = 0;
        if (mv.equals("dance")) {
            name = "dance";
            loop = 10000;
        } else if (mv.equals("wave") || mv.equals("jump") || mv.equals("kiss") || mv.equals("cheer") || mv.equals("excited")) {
            return;   // saat ngobrol tidak ada gerakan acak: klip "talk" (Idle_Conversation) yang jalan
        } else if (mv.equals("none") && md.equals("angry")) {
            name = "angry";
        } else if (mv.equals("none") && !md.equals("sad") && u.matches(".*(joget|menari|nari|dance).*")) {
            name = "dance";
            loop = 10000;
        } else {
            return;
        }
        final long lm = loop;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.playOverride(name, lm);
            }
        });
    }

    private static final String CHANNEL = "overlay_bubble";
    private static final int IDLE = 0, LISTENING = 1, THINKING = 2, SPEAKING = 3;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private float density = 3f;
    private int bubbleSize;
    private boolean figureMode = false;
    private GradientDrawable ovalBg;
    private FrameLayout.LayoutParams imgLp;
    private ObjectAnimator bob;

    private FrameLayout root;
    private ImageView img;
    private TextView txt;
    private WindowManager.LayoutParams lp;

    private LinearLayout panel;
    private TextView caption;
    private WindowManager.LayoutParams plp;
    private boolean panelOn = false;
    private long convoUntil = 0;   // sampai kapan sedang ngobrol: bubble memutar klip "talk" (Idle_Conversation), bukan gerakan acak
    private final Runnable hideTask = new Runnable() {
        @Override
        public void run() {
            if (state == IDLE) hidePanel();
        }
    };

    private int state = IDLE;

    // ---- mesin animasi
    private String ovName = null;      // klip tindihan (reaksi/variasi/dance); null = klip dasar
    private long ovUntil = 0;          // >0: berulang sampai waktu ini; 0: sekali putar
    private String curName = null;
    private int fi = 0, dir = 1;
    private int lastW = 0, lastH = 0;
    private boolean screenOff = false;
    private final Random rnd = new Random();
    private long lastTapAt = 0;
    private int tapBurst = 0;
    private boolean tilted = false;
    private boolean sleeping = false;
    private float figScale = 1f;
    private boolean pinching = false;
    private ScaleGestureDetector sgd;
    private String lastVar = "";
    private int flirtyIdx = 0, flirtyLeft = 0;   // gerakan genit: potongan sekarang & sisa potongan berurutan
    private long lastOvEnd = 0;                  // kapan klip terakhir selesai (jeda antar gerakan)
    private long lastMakan = 0, lastKetik = 0, lastFlirty = 0, lastBicara = 0;   // kapan terakhir tiap kegiatan (AI sadar ritmenya)
    private long lastNgambek = 0;               // kapan terakhir ngambek karena dicuekin (jeda minimal 30 menit)
    private boolean peekPending = false;
    private boolean peeking = false;
    private ObjectAnimator swayAnim;
    private final Runnable peekTask = new Runnable() {
        @Override
        public void run() {
            doPeek();
        }
    };
    private final Runnable peekMid = new Runnable() {
        @Override
        public void run() {
            if (!peeking) return;
            burst("👀", 1);
            curious();
        }
    };
    private final Runnable peekEnd = new Runnable() {
        @Override
        public void run() {
            if (!peeking || img == null) return;
            img.animate().translationX(0f).setDuration(600).withEndAction(new Runnable() {
                @Override
                public void run() {
                    peeking = false;
                    playOverride("wave", 0);
                }
            }).start();
        }
    };
    private HandlerThread ht;
    private Handler bg;
    private String lastPkg = "";
    private long lastAppReact = 0;
    private long lastNotifShow = 0;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String ttsPending = null;
    private final Runnable awareTask = new Runnable() {
        @Override
        public void run() {
            try {
                Context c = getApplicationContext();
                if (root != null && root.getVisibility() == View.VISIBLE && !screenOff
                        && Aware.on(c, "app", true) && Aware.usageOk(c)) {
                    final String p = Aware.fgPackage(c);
                    if (p != null && !p.equals(lastPkg)) {
                        lastPkg = p;
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                onAppChanged(p);
                            }
                        });
                    }
                    bg.postDelayed(this, 4000);
                    return;
                }
            } catch (Throwable ignored) {
            }
            bg.postDelayed(this, 8000);
        }
    };
    private final Runnable calTask = new Runnable() {
        @Override
        public void run() {
            try {
                Context c = getApplicationContext();
                if (Aware.on(c, "cal", true) && Aware.calOk(c)) {
                    long now = System.currentTimeMillis();
                    ArrayList<Aware.Ev> es = Aware.events(c, now - 2 * 60000L, now + 15 * 60000L);
                    for (final Aware.Ev e : es) {
                        if (e.allDay || e.begin < now - 2 * 60000L) continue;
                        String key = e.id + "@" + e.begin;
                        if (Aware.calDone(c, key)) continue;
                        if (!(root != null && root.getVisibility() == View.VISIBLE && !screenOff && state == IDLE && !panelOn)) continue;
                        Aware.markCal(c, key);
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                showCalReminder(e);
                            }
                        });
                        break;
                    }
                }
            } catch (Throwable ignored) {
            }
            bg.postDelayed(this, 60000);
        }
    };
    private long lastInteract = SystemClock.uptimeMillis();
    private TextView zzz;
    private ObjectAnimator zzzAnim;
    private TextView proBtn;
    private int walkDir = 0;
    private int walkTargetX = 0;
    private final Runnable proTask = new Runnable() {
        @Override
        public void run() {
            doProactive();
        }
    };
    private BroadcastReceiver screenRx;
    private final Runnable tickTask = new Runnable() {
        @Override
        public void run() {
            tick();
        }
    };
    private final Runnable varTask = new Runnable() {
        @Override
        public void run() {
            doVariation();
        }
    };
    private final Runnable singleTap = new Runnable() {
        @Override
        public void run() {
            if (focusing) {
                long m = Math.max(1, (focusEnd - SystemClock.uptimeMillis()) / 60000L);
                speakCaption("Fokus: sisa " + m + " menit lagi 💪", 3500);
                return;
            }
            playOverride("wave", 0);
            onBubbleTap();
        }
    };
    private SpeechRecognizer sr;
    private MediaPlayer mp;

    /** Dipanggil MainActivity: sembunyikan bubble saat app di depan, tampilkan saat app ke latar. */
    public static void setAppForeground(boolean fg) {
        appForeground = fg;
        final OverlayService s = instance;
        if (s != null && s.root != null) {
            s.root.post(new Runnable() {
                @Override
                public void run() {
                    s.root.setVisibility(appForeground ? View.GONE : View.VISIBLE);
                    if (appForeground) s.hidePanel();
                    else s.kick();
                }
            });
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        ht = new HandlerThread("aware");
        ht.start();
        bg = new Handler(ht.getLooper());
        loadClips(this);
        screenRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                screenOff = Intent.ACTION_SCREEN_OFF.equals(i.getAction());
                long nowS = SystemClock.uptimeMillis();
                if (screenOff) screenOffAt = nowS;
                else if (nowS - screenOffAt > 3 * 60000L) screenOnSince = nowS;
                if (!screenOff) {
                    kick();
                    applyWallpaperLook();
                }
                updateSensors();
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        try {
            ContextCompat.registerReceiver(this, screenRx, f, ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForegroundCompat();
        showBubble();
        apply(pendingText, pendingImage);
        kick();
        scheduleVariation();
        scheduleProactive(2 * 60000L);
        registerHw();
        ui.removeCallbacks(agentTask);
        ui.postDelayed(agentTask, 45000);
        applyWallpaperLook();
        Journal.schedule(this);
        AlarmReceiver.scheduleWake(this);
        bg.removeCallbacks(awareTask);
        bg.postDelayed(awareTask, 3000);
        bg.removeCallbacks(calTask);
        bg.postDelayed(calTask, 5000);
        running = true;
        return START_STICKY;
    }

    private boolean micGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void startForegroundCompat() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "Bubble karakter", NotificationManager.IMPORTANCE_MIN));
        }
        int pf = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        Intent stop = new Intent(this, OverlayService.class);
        stop.setAction("STOP");
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop, pf);

        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        open.putExtra("standby", true);
        PendingIntent openPi = PendingIntent.getActivity(this, 2, open, pf);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setContentTitle("Karakter standby aktif")
                .setContentText("Ketuk bubble untuk bicara, atau ketuk di sini untuk membuka app")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(openPi)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", stopPi);
        Notification n = b.build();

        if (Build.VERSION.SDK_INT >= 34) {
            int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            // tipe mikrofon hanya boleh bila izin sudah diberikan (kalau tidak, Android melempar SecurityException)
            if (micGranted()) type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            startForeground(7, n, type);
        } else {
            startForeground(7, n);
        }
    }

    // ---------------------------------------------------------------- bubble

    /** Isi bubble: potret (base64 PNG) bila ada, kalau tidak huruf/emoji. Harus dipanggil di thread utama. */
    public void apply(String text, String imageB64) {
        if (root == null) return;
        Bitmap bm = null;
        if (imageB64 != null && imageB64.length() > 0) {
            try {
                byte[] b = Base64.decode(imageB64, Base64.DEFAULT);
                bm = BitmapFactory.decodeByteArray(b, 0, b.length);
            } catch (Exception ignored) {
            }
        }
        if (bm != null) {
            setFigure(bm.getHeight() > bm.getWidth() * 1.2f, bm);
            img.setImageBitmap(bm);
            img.setVisibility(View.VISIBLE);
            txt.setVisibility(View.GONE);
            startBob(state == SPEAKING);
        } else {
            setFigure(false, null);
            txt.setText(text == null || text.length() == 0 ? "💬" : text);
            txt.setVisibility(View.VISIBLE);
            img.setVisibility(View.GONE);
            stopBob();
        }
    }

    /** Sosok utuh (gambar tinggi) tampil tanpa lingkaran; potret kecil tetap di dalam lingkaran. */
    private void setFigure(boolean tall, Bitmap bm) {
        boolean wasFig = figureMode;
        figureMode = tall;
        int pad = (int) (3 * density);
        if (tall) {
            figScale = Math.max(0.6f, Math.min(2.2f, getSharedPreferences("aware", MODE_PRIVATE).getFloat("size", 1f)));
            boolean wide = bm.getWidth() > bm.getHeight();   // klip berenang: bingkai lebar
            int w = (int) (96 * density * figScale * (wide ? 1.75f : 1f));
            int h = Math.min((int) (w * (float) bm.getHeight() / bm.getWidth()), (int) (200 * density * figScale));
            float cx0 = lp.x + lp.width / 2f;
            if (wasFig && lp.height > 0) lp.y -= (h - lp.height);   // kaki tetap di tempat saat membesar/mengecil
            lp.width = w;
            lp.height = h;
            if (wide != lastWide) {
                lastWide = wide;
                lp.x = (int) (cx0 - w / 2f);   // tengah tetap saat ganti bingkai lebar/tinggi
            }
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            lp.x = Math.max(0, Math.min(lp.x, dm.widthPixels - w));
            lp.y = Math.max(0, Math.min(lp.y, dm.heightPixels - h));
            root.setBackground(null);
            imgLp.width = w;
            imgLp.height = h;
            imgLp.setMargins(0, 0, 0, 0);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setClipToOutline(false);
            if (shadow != null) {
                FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) shadow.getLayoutParams();
                sp.width = (int) (w * 0.5f);
                sp.height = Math.max(4, (int) (h * 0.045f));
                sp.bottomMargin = (int) (h * 0.012f);
                shadow.setLayoutParams(sp);
            }
        } else {
            lp.width = bubbleSize;
            lp.height = bubbleSize;
            root.setBackground(ovalBg);
            imgLp.width = bubbleSize - 2 * pad;
            imgLp.height = bubbleSize - 2 * pad;
            imgLp.setMargins(pad, pad, pad, pad);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            if (shadow != null) shadow.setVisibility(View.GONE);
        }
        img.setLayoutParams(imgLp);
        try {
            wm.updateViewLayout(root, lp);
        } catch (Exception ignored) {
        }
        if (panelOn) positionPanel();
        if (tall) applyWallpaperLook();
    }

    /** Gerak napas pelan saat diam; lebih cepat saat karakter berbicara. */
    private void startBob(boolean fast) {
        stopBob();
        if (img == null || !figureMode || multiIdle()) return;
        float amp = (fast ? 5 : 3) * density;
        bob = ObjectAnimator.ofFloat(img, "translationY", 0f, -amp, 0f);
        bob.setDuration(fast ? 450 : 2600);
        bob.setRepeatCount(ValueAnimator.INFINITE);
        bob.setInterpolator(new AccelerateDecelerateInterpolator());
        bob.start();
    }

    private void stopBob() {
        if (bob != null) {
            bob.cancel();
            bob = null;
        }
        if (img != null) img.setTranslationY(0f);
    }

    // ------------------------------------------------------------ animasi

    private boolean multiIdle() {
        Clip c = clip("idle");
        return c != null && c.fr.size() > 1;
    }

    /** Mulai/lanjutkan putaran animasi (dipanggil saat bubble muncul, layar menyala, dsb). */
    private void kick() {
        updateSensors();
        ui.removeCallbacks(tickTask);
        if (root != null && hasClips()) ui.post(tickTask);
    }

    /** Putar klip di atas klip dasar. loopMs>0: berulang selama itu; 0: sekali putar lalu kembali. */
    private void playOverride(String name, long loopMs) {
        if (!name.startsWith("flirty")) flirtyLeft = 0;
        if (!"sit".equals(name)) stopSway();
        if (root != null) fx(name);
        long tNow = SystemClock.uptimeMillis();
        if ("makan".equals(name)) lastMakan = tNow;
        else if ("ketik".equals(name)) lastKetik = tNow;
        else if (name.startsWith("flirty")) lastFlirty = tNow;
        else if ("ngambek".equals(name)) lastNgambek = tNow;
        else if ("talk".equals(name)) lastBicara = tNow;
        Clip c = clip(name);
        if (c == null || c.fr.isEmpty() || root == null) return;
        if (!"walk".equals(name) && walkDir != 0) {
            walkDir = 0;
            if (img != null) img.setScaleX(1f);
        }
        ovName = name;
        ovUntil = loopMs > 0 ? SystemClock.uptimeMillis() + loopMs : 0;
        curName = null;
        kick();
    }

    private void endOverride() {
        flirtyLeft = 0;
        lastOvEnd = SystemClock.uptimeMillis();
        stopSway();
        if (walkDir != 0) {
            walkDir = 0;
            if (img != null) img.setScaleX(1f);
        }
        ovName = null;
        ovUntil = 0;
        curName = null;
    }

    private void tick() {
        if (root == null || screenOff || root.getVisibility() != View.VISIBLE) return;   // lanjut lewat kick()
        if (!hasClips()) return;
        long now = SystemClock.uptimeMillis();
        if (ovName != null && ovUntil > 0 && now > ovUntil) endOverride();
        String name;
        if (ovName != null) name = ovName;
        else if ((state != IDLE || panelOn || SystemClock.uptimeMillis() < convoUntil) && clip("talk") != null) name = "talk";   // mendengar, berpikir, bicara, panel chat terbuka
        else name = "idle";
        Clip c = clip(name);
        if (c == null || c.fr.isEmpty()) {
            name = "idle";
            c = clip("idle");
            if (c == null) return;
        }
        if (!name.equals(curName)) {
            curName = name;
            fi = 0;
            dir = 1;
        }
        if (fi >= c.fr.size()) fi = 0;
        show(c, fi);
        int n = c.fr.size();
        boolean once = ovName != null && ovUntil == 0;
        if (n > 1) {
            if (c.pp) {
                fi += dir;
                if (fi >= n) {
                    fi = n - 2;
                    dir = -1;
                } else if (fi < 0) {
                    fi = 1;
                    dir = 1;
                    if (once) finishOnce();
                }
            } else {
                fi++;
                if (fi >= n) {
                    fi = 0;
                    if (once) finishOnce();
                }
            }
        } else if (once) {
            finishOnce();
        }
        if ("walk".equals(name) && walkDir != 0 && lp != null) {
            int step = Math.max(1, (int) (90 * density * c.ms / 1000f));
            lp.x += walkDir * step;
            if ((walkDir > 0 && lp.x >= walkTargetX) || (walkDir < 0 && lp.x <= walkTargetX)) {
                lp.x = walkTargetX;
                endWalk();
            }
            try {
                wm.updateViewLayout(root, lp);
            } catch (Exception ignored) {
            }
            if (panelOn) positionPanel();
        }
        ui.postDelayed(tickTask, n > 1 ? c.ms : 250);
    }

    private void show(Clip c, int i) {
        if (img == null || i < 0 || i >= c.fr.size()) return;
        try {
            byte[] b = c.fr.get(i);
            Bitmap bm = BitmapFactory.decodeByteArray(b, 0, b.length);
            if (bm == null) return;
            if (!figureMode || lastW != bm.getWidth() || lastH != bm.getHeight()) {
                lastW = bm.getWidth();
                lastH = bm.getHeight();
                setFigure(true, bm);
            }
            img.setImageBitmap(bm);
            img.setVisibility(View.VISIBLE);
            txt.setVisibility(View.GONE);
        } catch (Throwable ignored) {
        }
    }

    /** Sesekali karakter melakukan sesuatu sendiri saat menganggur (jeda panjang supaya gerakan tidak berganti-ganti terlalu cepat). */
    private void scheduleVariation() {
        ui.removeCallbacks(varTask);
        ui.postDelayed(varTask, 22000 + rnd.nextInt(18000));
    }

    /** Klip sekali putar selesai: lanjut ke potongan genit berikutnya bila masih ada, kalau tidak kembali diam. */
    private void finishOnce() {
        if (ovName != null && !ovName.startsWith("flirty")) {   // klip panjang yang dibagi: role, role~2, role~3 ...
            int ti = ovName.indexOf('~');
            String base = ti < 0 ? ovName : ovName.substring(0, ti);
            int k = 1;
            try {
                if (ti >= 0) k = Integer.parseInt(ovName.substring(ti + 1));
            } catch (Exception ignored) {
            }
            String nx = base + "~" + (k + 1);
            if (clip(nx) != null) {
                ovName = nx;
                ovUntil = 0;
                return;
            }
        }
        if (flirtyLeft > 0 && ovName != null && ovName.startsWith("flirty")) {
            String nx = "flirty" + (flirtyIdx + 2);
            if (clip(nx) != null) {
                flirtyIdx++;
                flirtyLeft--;
                ovName = nx;
                ovUntil = 0;
                return;
            }
        }
        endOverride();
    }

    private int flirtyCount() {
        int n = 0;
        while (clip("flirty" + (n + 1)) != null) n++;
        return n;
    }

    /** Gerakan genit: 1-3 potongan berurutan dari tarian aslinya (tiap potongan utuh, tersambung mulus). */
    private void startFlirty() {
        int n = flirtyCount();
        if (n == 0) {
            curious();
            return;
        }
        int len = 1 + rnd.nextInt(Math.min(3, n));
        int st = rnd.nextInt(n - len + 1);
        flirtyIdx = st;
        flirtyLeft = len - 1;
        playOverride("flirty" + (st + 1), 0);
    }

    private void startWalk() {
        Clip c = clip("walk");
        if (c == null || root == null || lp == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int maxX = Math.max(0, sw - lp.width);
        int target = lp.x;
        for (int i = 0; i < 6; i++) {
            target = rnd.nextInt(maxX + 1);
            if (Math.abs(target - lp.x) > 120 * density) break;
        }
        if (Math.abs(target - lp.x) < 40 * density) return;
        walkDir = target > lp.x ? 1 : -1;
        walkTargetX = target;
        img.setScaleX(walkDir > 0 ? -1f : 1f);   // klip jalan menghadap kiri; balik bila ke kanan
        playOverride("walk", 25000);
        walkDir = target > lp.x ? 1 : -1;
    }

    private void endWalk() {
        walkDir = 0;
        if (img != null) img.setScaleX(1f);
        if ("walk".equals(ovName)) endOverride();
        if (peekPending) {
            peekPending = false;
            ui.postDelayed(peekTask, 350);
        }
        if (pendingSpot >= 0) {
            pendingSpot = -1;
            ui.postDelayed(spotTask, 300);
        }
        if (pendingPool >= 0) {
            pendingPool = -1;
            ui.postDelayed(poolEdgeTask, 300);
        }
    }

    private void enterSleep() {
        if (sleeping || img == null) return;
        abortPool();
        sleeping = true;
        endWalk();
        img.setPivotX(img.getWidth() / 2f);
        img.setPivotY(img.getHeight());
        img.animate().alpha(0.8f).rotation(5f).setDuration(700).start();
        if (zzz != null) {
            zzz.setVisibility(View.VISIBLE);
            zzzAnim = ObjectAnimator.ofFloat(zzz, "alpha", 0.2f, 1f);
            zzzAnim.setDuration(1400);
            zzzAnim.setRepeatCount(ValueAnimator.INFINITE);
            zzzAnim.setRepeatMode(ValueAnimator.REVERSE);
            zzzAnim.start();
        }
    }

    private void wake() {
        if (!sleeping) return;
        sleeping = false;
        if (img != null) img.animate().alpha(1f).rotation(0f).setDuration(300).start();
        if (zzzAnim != null) {
            zzzAnim.cancel();
            zzzAnim = null;
        }
        if (zzz != null) zzz.setVisibility(View.GONE);
    }

    private void touched() {
        actQueue.clear();
        ui.removeCallbacks(actTask);
        peekPending = false;
        pendingSpot = -1;
        abortPool();
        ui.removeCallbacks(spotTask);
        if (glideAnim != null) {
            glideAnim.removeAllListeners();
            glideAnim.cancel();
        }
        endPeek();
        lastInteract = SystemClock.uptimeMillis();
        wake();
    }

    // ------------------------------------------------ kesadaran: aplikasi, pesan, kalender

    private boolean visibleIdle() {
        return visibleBasic() && !focusing;
    }

    private void openAware() {
        Intent i = new Intent(this, AwareActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void speakLocal(final String t) {
        if (tts == null) {
            ttsPending = t;
            tts = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        try {
                            tts.setLanguage(new Locale("id", "ID"));
                        } catch (Exception ignored) {
                        }
                        ttsReady = true;
                        if (ttsPending != null) {
                            tts.speak(ttsPending, TextToSpeech.QUEUE_FLUSH, null, "n");
                            ttsPending = null;
                        }
                    }
                }
            });
            return;
        }
        if (ttsReady) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "n");
    }

    private void onAppChanged(String pkg) {
        String cat = Aware.category(this, pkg);
        if (cat.equals("abaikan")) {
            Aware.lastApp = "";
            return;
        }
        Aware.lastApp = Aware.label(this, pkg);
        Journal.addApp(this, Aware.lastApp);
        long now = SystemClock.uptimeMillis();
        if (focusing) {   // sedang fokus: tegur sekali-sekali bila membuka aplikasi pengganggu
            boolean bad = cat.equals("sosmed") || cat.equals("video") || cat.equals("game") || cat.equals("belanja");
            if (bad && now - lastDistract > 180000 && visibleBasic()) {
                lastDistract = now;
                wake();
                curious();
                burst("👀", 2);
                speakCaption("Eh, lagi fokus nih! Balik ke tugas yuk 😤", 5000);
            }
            return;
        }
        if (now - lastAppReact < 90000 || sleeping || !visibleIdle()) return;
        lastAppReact = now;
        if (agentEvent("pemain membuka " + Aware.lastApp + " (" + cat + ")")) return;
        if (cat.equals("musik")) playOverride("dance", 8000);
        else if (cat.equals("belanja") || cat.equals("game")) playOverride("happy", 0);
        else if (cat.equals("chat")) playOverride("wave", 0);
        else if (cat.equals("sosmed") || cat.equals("video")) playOverride("phone", 0);
        String line = Aware.quip(cat, rnd);
        if (line != null && rnd.nextInt(100) < 50) {
            showCaption(line);
            scheduleHide(5000);
        }
    }

    /** Dipanggil NotifService dari thread mana pun saat ada notifikasi masuk. */
    public static void onNotif(final String app, final String title, final String text, final boolean msg) {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.handleNotif(app, title, text, msg);
            }
        });
    }

    private void handleNotif(String app, String title, String text, boolean msg) {
        if (!msg || !visibleIdle()) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastNotifShow < 8000) return;
        lastNotifShow = now;
        wake();
        String body = text.length() > 140 ? text.substring(0, 137) + "…" : text;
        showCaption("💬 " + title + ": " + body);
        scheduleHide(Math.min(15000, 6000 + body.length() * 60));
        playOverride("phone", 0);
        if (Aware.on(this, "readAloud", false)) {
            String say = "Pesan dari " + title + ". " + body;
            speakLocal(say);
            playOverride("talk", Math.min(12000, 1500 + say.length() * 70));
        }
    }

    private void showCalReminder(Aware.Ev e) {
        if (!visibleBasic()) return;
        long m = (e.begin - System.currentTimeMillis()) / 60000L;
        String when = m > 0 ? " mulai " + m + " menit lagi" : " mulai sekarang";
        wake();
        showCaption("⏰ " + e.title + when + (e.loc.length() > 0 ? "\n📍 " + e.loc : ""));
        playOverride("wave", 0);
        scheduleHide(14000);
        if (Aware.on(this, "readAloud", false)) speakLocal("Pengingat. " + e.title + when);
    }

    // ------------------------------------------------ reaksi HP, wallpaper, tempat favorit, teman fokus
    private boolean reactOn = true, tiltOn = true, sensing = false, touching = false;
    private SensorManager sm;
    private Sensor accel;
    private SensorEventListener sel;
    private BroadcastReceiver hwRx;
    private AudioDeviceCallback adc;
    private boolean adcReady = false;
    private WallpaperManager.OnColorsChangedListener wcl;
    private long lastReact = 0, lastShake = 0, lastSlideUpd = 0, shakeWindowStart = 0, dizzyWindow = 0, lastHeadset = 0;
    private int shakeCount = 0, dizzyCount = 0;
    private float gx = 0f, vx = 0f;
    private boolean leaning = false;
    private View shadow;
    private GradientDrawable shadowBg;
    private int pendingSpot = -1, spotY = 0;
    private int pendingPool = -1;          // menunggu jalan ke tepi kolam selesai
    private boolean poolOn = false, lastWide = false;
    private int poolDir = -1;
    private float poolCx, poolBottom;      // tepi kolam: tengah-x dan garis kaki (piksel)
    private ValueAnimator poolAnim;
    private ValueAnimator glideAnim;
    private boolean focusing = false, onBreak = false;
    private boolean working = false;   // sedang "bekerja" (mode konten / kirim laporan): bubble memutar klip ketik
    private int focusStartMin = 0, focusBreakMin = 5;
    private long focusEnd = 0, lastDistract = 0, screenOnSince = SystemClock.uptimeMillis(), screenOffAt = 0, lastBreakRemind = 0;

    private final Runnable longTask1 = new Runnable() {
        @Override
        public void run() {
            try {
                root.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            } catch (Exception ignored) {
            }
            Toast.makeText(OverlayService.this, "Lepas sekarang = simpan tempat ini 📌", Toast.LENGTH_SHORT).show();
        }
    };
    private final Runnable longTask2 = new Runnable() {
        @Override
        public void run() {
            try {
                root.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            } catch (Exception ignored) {
            }
            Toast.makeText(OverlayService.this, "Lepas sekarang = tutup bubble", Toast.LENGTH_SHORT).show();
        }
    };
    private final Runnable spotTask = new Runnable() {
        @Override
        public void run() {
            if (lp != null) glideTo(lp.x, spotY);
        }
    };
    private final Runnable napEnd = new Runnable() {
        @Override
        public void run() {
            if (sleeping) {
                wake();
                lastInteract = SystemClock.uptimeMillis();
            }
        }
    };
    private final Runnable focusMidTask = new Runnable() {
        @Override
        public void run() {
            if (focusing && visibleBasic()) {
                burst("💪", 2);
                speakCaption("Sudah setengah jalan! Terus semangat 💪", 4000);
            }
        }
    };
    private final Runnable focusEndTask = new Runnable() {
        @Override
        public void run() {
            finishFocus();
        }
    };
    private final Runnable breakEndTask = new Runnable() {
        @Override
        public void run() {
            onBreak = false;
            if (visibleBasic()) speakCaption("Istirahat selesai. Mau lanjut? Bilang saja \"temani aku fokus\" 😉", 6000);
        }
    };

    private boolean visibleBasic() {
        return root != null && root.getVisibility() == View.VISIBLE && !screenOff && state == IDLE && !panelOn;
    }

    private void speakCaption(String t, long ms) {
        showCaption(t);
        scheduleHide(ms);
    }

    /** Nama gerakan dari AI (termasuk sinonim) menjadi gerakan khusus; null bila bukan gerakan khusus. */
    private static String specialMove(String mv) {
        if (mv.equals("pool") || mv.equals("swim") || mv.equals("dive") || mv.equals("float") || mv.equals("berenang") || mv.equals("renang")) return "pool";
        if (mv.equals("sit") || mv.equals("duduk")) return "sit";
        if (mv.equals("makan") || mv.equals("eat") || mv.equals("nyam")) return "makan";
        if (mv.equals("nap") || mv.equals("tidur")) return "nap";
        if (mv.equals("peek") || mv.equals("intip") || mv.equals("mengintip")) return "peek";
        if (mv.equals("walk") || mv.equals("jalan") || mv.equals("berjalan")) return "walk";
        if (mv.equals("spot") || mv.equals("favorit")) return "spot";
        if (mv.equals("pose") || mv.equals("phone") || mv.equals("angry") || mv.equals("boing") || mv.equals("curious")) return mv;
        if (mv.equals("ketik") || mv.equals("type") || mv.equals("mengetik") || mv.equals("kerja")) return "ketik";
        if (mv.equals("flirty") || mv.equals("genit") || mv.equals("menggoda")) return "flirty";
        if (mv.equals("ngambek") || mv.equals("merajuk") || mv.equals("sulk")) return "ngambek";
        if (mv.equals("shy")) return "curious";
        if (mv.equals("nod")) return "boing";
        return null;
    }

    public static void doMove(final String mv) {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.doMoveNow(mv);
            }
        });
    }

    private void doMoveNow(String mv) {
        if (root == null || lp == null || img == null || root.getVisibility() != View.VISIBLE || screenOff) return;
        if (poolOn || focusing || working) return;
        if (sleeping) wake();
        if (mv.equals("pool")) {
            if (poolReady() && Aware.on(this, "poolSwim", true)) startPool();
            else playOverride("jump", 0);
        } else if (mv.equals("sit")) {
            if (clip("sit") != null) playOverride("sit", 12000);
            else curious();
        } else if (mv.equals("makan")) {
            if (clip("makan") != null) playOverride("makan", 15000);   // makan suap demi suap (klip loop ±7 dtk)
            else curious();
        } else if (mv.equals("nap")) {
            enterSleep();
            ui.removeCallbacks(napEnd);
            ui.postDelayed(napEnd, 30000);
        } else if (mv.equals("peek")) {
            startPeek();
        } else if (mv.equals("walk")) {
            startWalk();
        } else if (mv.equals("spot")) {
            goToSpot();
        } else if (mv.equals("boing")) {
            boing();
        } else if (mv.equals("curious")) {
            curious();
        } else if (mv.equals("flirty")) {
            startFlirty();
        } else if (mv.equals("ketik")) {
            if (clip("ketik") != null) playOverride("ketik", 14000 + rnd.nextInt(12000));   // mengetik sebentar, lama bervariasi
            else curious();
        } else if (mv.equals("ngambek")) {
            if (clip("ngambek") != null) playOverride("ngambek", 0);
            else playOverride("angry", 0);
        } else {
            playOverride(mv, 0);
        }
    }

    /** Dipanggil dari mana saja (mis. jurnal) untuk menampilkan satu kalimat singkat bila karakter sedang terlihat. */
    public static void say(final String t, final long ms) {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                if (s.visibleBasic()) s.speakCaption(t, ms);
            }
        });
    }

    /** Dipanggil saat pengingat berbunyi: karakter ikut mengingatkan bila sedang terlihat. */
    public static void remind(final String label) {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                if (s.root == null || s.root.getVisibility() != View.VISIBLE || s.screenOff) return;
                s.wake();
                s.playOverride("wave", 0);
                s.burst("⏰", 3);
                s.speakCaption("⏰ " + label, 12000);
                if (Aware.on(s, "readAloud", false)) s.speakLocal("Pengingat. " + label);
            }
        });
    }

    private void scheduleLong() {
        ui.removeCallbacks(longTask1);
        ui.removeCallbacks(longTask2);
        ui.postDelayed(longTask1, 700);
        ui.postDelayed(longTask2, 2000);
    }

    private void cancelLong() {
        ui.removeCallbacks(longTask1);
        ui.removeCallbacks(longTask2);
    }

    // ---- sensor: goyang dan miring
    private void updateSensors() {
        SharedPreferences a = getSharedPreferences("aware", MODE_PRIVATE);
        reactOn = a.getBoolean("react", true);
        tiltOn = a.getBoolean("tilt", true);
        boolean want = (reactOn || tiltOn) && root != null && root.getVisibility() == View.VISIBLE && !screenOff;
        try {
            if (want && !sensing) {
                if (sm == null) sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
                if (accel == null && sm != null) accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if (sel == null) {
                    sel = new SensorEventListener() {
                        @Override
                        public void onSensorChanged(SensorEvent e) {
                            onAccel(e.values[0], e.values[1], e.values[2]);
                        }

                        @Override
                        public void onAccuracyChanged(Sensor s, int acc) {
                        }
                    };
                }
                if (sm != null && accel != null) {
                    sm.registerListener(sel, accel, SensorManager.SENSOR_DELAY_UI);
                    sensing = true;
                }
            } else if (!want && sensing) {
                if (sm != null && sel != null) sm.unregisterListener(sel);
                sensing = false;
            }
        } catch (Exception ignored) {
        }
    }

    private void onAccel(float x, float y, float z) {
        long now = SystemClock.uptimeMillis();
        if (reactOn) {
            float mag = (float) Math.sqrt(x * x + y * y + z * z);
            if (mag > 24f) {
                if (now - shakeWindowStart > 1000) {
                    shakeWindowStart = now;
                    shakeCount = 1;
                } else {
                    shakeCount++;
                }
                if (shakeCount >= 3 && now - lastShake > 8000) {
                    lastShake = now;
                    shakeCount = 0;
                    onShake();
                }
            }
        }
        if (tiltOn) tilt(-x, now);
    }

    private void onShake() {
        if (!visibleBasic() || focusing) return;
        long now = SystemClock.uptimeMillis();
        if (now - dizzyWindow > 30000) {
            dizzyWindow = now;
            dizzyCount = 0;
        }
        dizzyCount++;
        Journal.inc(this, "shake", 1);
        wake();
        if (dizzyCount >= 3) {
            dizzyCount = 0;
            playOverride("angry", 0);
            speakCaption("Heiii! Berhenti goyang-goyang dong! 😤", 4500);
            return;
        }
        boing();
        curious();
        burst("💫", 4);
        speakCaption("Aduh, pusing~ jangan digoyang 😵", 4000);
    }

    /** Fisika miring: HP dimiringkan, karakter ikut condong dan menggelincir ke sisi yang lebih rendah. */
    private void tilt(float ax, long now) {
        if (img == null || lp == null || !figureMode) return;
        boolean busy = walkDir != 0 || peeking || peekPending || sleeping || tilted || pinching || touching
                || swayAnim != null || "sit".equals(ovName) || focusing || working;
        if (busy) {
            vx = 0f;
            return;
        }
        gx = gx * 0.8f + ax * 0.2f;
        float a = gx;
        if (Math.abs(a) > 2.0f) {
            float rot = Math.max(-9f, Math.min(9f, a * 1.1f));
            img.setPivotX(lp.width / 2f);
            img.setPivotY(lp.height);
            img.setRotation(rot);
            leaning = true;
        } else if (leaning && Math.abs(a) < 1.2f) {
            leaning = false;
            img.animate().rotation(0f).setDuration(250).start();
        }
        if (Math.abs(a) > 2.5f) {
            vx = (vx + a * 0.9f) * 0.82f;
            int sw = getResources().getDisplayMetrics().widthPixels;
            int nx = (int) (lp.x + vx * density * 0.6f);
            int maxX = sw - lp.width;
            if (nx < 0 || nx > maxX) {
                nx = nx < 0 ? 0 : maxX;
                if (Math.abs(vx) > 3f && now - lastReact > 2500) {
                    lastReact = now;
                    boing();
                    burst("💥", 1);
                }
                vx = 0f;
            }
            if (nx != lp.x && now - lastSlideUpd > 30) {
                lp.x = nx;
                lastSlideUpd = now;
                try {
                    wm.updateViewLayout(root, lp);
                } catch (Exception ignored) {
                }
                if (panelOn) positionPanel();
            }
        } else {
            vx *= 0.6f;
        }
    }

    // ---- pengisian daya, baterai, headset, wallpaper
    private void registerHw() {
        if (hwRx != null) return;
        hwRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                handleHw(i.getAction());
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_BATTERY_LOW);
        try {
            ContextCompat.registerReceiver(this, hwRx, f, ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {
        }
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                adc = new AudioDeviceCallback() {
                    @Override
                    public void onAudioDevicesAdded(AudioDeviceInfo[] ds) {
                        if (!adcReady) return;
                        for (AudioDeviceInfo dv : ds) {
                            int t = dv.getType();
                            if (t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                                    || t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_USB_HEADSET) {
                                onHeadset();
                                break;
                            }
                        }
                    }
                };
                am.registerAudioDeviceCallback(adc, ui);
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        adcReady = true;
                    }
                }, 3000);
            } catch (Exception ignored) {
            }
        }
        if (Build.VERSION.SDK_INT >= 27) {
            try {
                wcl = new WallpaperManager.OnColorsChangedListener() {
                    @Override
                    public void onColorsChanged(WallpaperColors colors, int which) {
                        applyWallpaperLook();
                    }
                };
                WallpaperManager.getInstance(this).addOnColorsChangedListener(wcl, ui);
            } catch (Exception ignored) {
            }
        }
    }

    private void unregisterHw() {
        try {
            if (hwRx != null) unregisterReceiver(hwRx);
        } catch (Exception ignored) {
        }
        hwRx = null;
        try {
            if (adc != null) ((AudioManager) getSystemService(Context.AUDIO_SERVICE)).unregisterAudioDeviceCallback(adc);
        } catch (Exception ignored) {
        }
        adc = null;
        try {
            if (wcl != null) WallpaperManager.getInstance(this).removeOnColorsChangedListener(wcl);
        } catch (Exception ignored) {
        }
        wcl = null;
        try {
            if (sensing && sm != null && sel != null) sm.unregisterListener(sel);
        } catch (Exception ignored) {
        }
        sensing = false;
    }

    private void handleHw(String a) {
        if (a == null || !getSharedPreferences("aware", MODE_PRIVATE).getBoolean("react", true) || focusing) return;
        long now = SystemClock.uptimeMillis();
        if (!visibleIdle() || now - lastReact < 15000) return;
        if (Intent.ACTION_POWER_CONNECTED.equals(a)) {
            lastReact = now;
            Journal.inc(this, "charge", 1);
            if (agentEvent("HP baru saja dicas")) return;
            wake();
            playOverride("happy", 0);
            burst("⚡", 3);
            speakCaption("Yay, dicas! Isi tenaga dulu ya ⚡", 4500);
        } else if (Intent.ACTION_BATTERY_LOW.equals(a)) {
            lastReact = now;
            if (agentEvent("baterai HP tinggal sedikit")) return;
            wake();
            curious();
            burst("🪫", 2);
            speakCaption("Baterainya tinggal sedikit… cas dulu yuk 🥺", 8000);
        }
    }

    private void onHeadset() {
        long now = SystemClock.uptimeMillis();
        if (!getSharedPreferences("aware", MODE_PRIVATE).getBoolean("react", true) || focusing) return;
        if (!visibleIdle() || now - lastHeadset < 60000) return;
        lastHeadset = now;
        if (agentEvent("headphone baru saja dicolok")) return;
        wake();
        playOverride("happy", 0);
        burst("🎧", 2);
        speakCaption("Pakai headphone? Dengerin yang enak ya 🎧", 4500);
    }

    /** Warna karakter sedikit mengikuti wallpaper (atau waktu hari) dan bayangan di kakinya. */
    private void applyWallpaperLook() {
        if (img == null) return;
        boolean on = getSharedPreferences("aware", MODE_PRIVATE).getBoolean("wall", true);
        if (shadow != null) shadow.setVisibility(on && figureMode ? View.VISIBLE : View.GONE);
        if (!on) {
            img.clearColorFilter();
            return;
        }
        int mul = 0xFFFFFFFF;
        int shadowA = 70;
        boolean done = false;
        try {
            if (Build.VERSION.SDK_INT >= 27) {
                WallpaperColors wc = WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                if (wc != null && wc.getPrimaryColor() != null) {
                    int pc = wc.getPrimaryColor().toArgb();
                    float lum = (0.299f * Color.red(pc) + 0.587f * Color.green(pc) + 0.114f * Color.blue(pc)) / 255f;
                    float[] hsv = new float[3];
                    Color.colorToHSV(pc, hsv);
                    hsv[1] = Math.min(hsv[1], 0.45f);
                    hsv[2] = 1f;
                    int tint = Color.HSVToColor(hsv);
                    float k = 0.22f;
                    float dim = lum < 0.30f ? 0.9f : 1f;
                    int r = (int) ((255 * (1 - k) + Color.red(tint) * k) * dim);
                    int g = (int) ((255 * (1 - k) + Color.green(tint) * k) * dim);
                    int b = (int) ((255 * (1 - k) + Color.blue(tint) * k) * dim);
                    mul = Color.rgb(r, g, b);
                    shadowA = (int) (40 + lum * 90);
                    done = true;
                }
            }
        } catch (Exception ignored) {
        }
        if (!done) {
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (h >= 19 || h < 5) mul = Color.rgb(214, 222, 244);
            else if (h >= 17) mul = Color.rgb(255, 238, 218);
        }
        img.setColorFilter(new LightingColorFilter(mul, 0));
        if (shadowBg != null) shadowBg.setAlpha(Math.max(30, Math.min(150, shadowA)));
    }

    // ---- tempat favorit
    private JSONArray spots() {
        try {
            return new JSONArray(getSharedPreferences("aware", MODE_PRIVATE).getString("spots", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveSpot() {
        if (lp == null) return;
        try {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            JSONArray a = spots();
            JSONArray n = new JSONArray();
            for (int i = Math.max(0, a.length() - 5); i < a.length(); i++) n.put(a.get(i));
            n.put(new JSONArray().put((lp.x + lp.width / 2.0) / dm.widthPixels).put((lp.y + lp.height) / (double) dm.heightPixels));
            getSharedPreferences("aware", MODE_PRIVATE).edit().putString("spots", n.toString()).apply();
            Toast.makeText(this, "📌 Tempat favorit disimpan (" + n.length() + ")", Toast.LENGTH_SHORT).show();
            burst("📌", 1);
            boing();
        } catch (Exception ignored) {
        }
    }

    /** Dari layar pengaturan: simpan posisi karakter sekarang. false bila bubble belum menyala. */
    public static boolean saveSpotFromUi() {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.saveSpot();
            }
        });
        return true;
    }

    private void goToSpot() {
        try {
            JSONArray a = spots();
            if (a.length() == 0 || lp == null || img == null) return;
            JSONArray p = a.getJSONArray(rnd.nextInt(a.length()));
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            int tx = Math.max(0, Math.min(dm.widthPixels - lp.width, (int) (p.getDouble(0) * dm.widthPixels - lp.width / 2.0)));
            spotY = Math.max(0, Math.min(dm.heightPixels - lp.height, (int) (p.getDouble(1) * dm.heightPixels - lp.height)));
            if (Math.abs(tx - lp.x) > 40 * density && clip("walk") != null) {
                pendingSpot = 1;
                startWalkTo(tx);
            } else {
                glideTo(tx, spotY);
            }
        } catch (Exception ignored) {
        }
    }

    private void glideTo(final int tx, final int ty) {
        glideTo(tx, ty, true);
    }

    private void glideTo(final int tx, final int ty, final boolean rest) {
        if (lp == null || root == null) return;
        if (glideAnim != null) {
            glideAnim.removeAllListeners();
            glideAnim.cancel();
        }
        final int sx = lp.x, sy = lp.y;
        glideAnim = ValueAnimator.ofFloat(0f, 1f);
        glideAnim.setDuration(900);
        glideAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator v) {
                float f = (Float) v.getAnimatedValue();
                lp.x = sx + (int) ((tx - sx) * f);
                lp.y = sy + (int) ((ty - sy) * f);
                try {
                    wm.updateViewLayout(root, lp);
                } catch (Exception ignored) {
                }
                if (panelOn) positionPanel();
            }
        });
        glideAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator an) {
                if (rest) restAtSpot();
            }
        });
        glideAnim.start();
    }

    // ---- kolam renang: cocok dengan wallpaper kolam di layar utama ----
    // Tepi kolam (tempat kaki berdiri) bawaan: tengah layar, 43% dari atas. Bisa diganti lewat Pengaturan > Tepi kolam.
    private final Runnable poolEdgeTask = new Runnable() {
        @Override
        public void run() {
            poolEdge();
        }
    };

    private boolean poolReady() {
        return clip("dive") != null && clip("swim") != null && clip("float") != null;
    }

    private void poolSpot() {
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        double fx = 0.5, fy = 0.43;
        try {
            JSONArray a = new JSONArray(getSharedPreferences("aware", MODE_PRIVATE).getString("pool", "[0.5,0.43]"));
            fx = a.getDouble(0);
            fy = a.getDouble(1);
        } catch (Exception ignored) {
        }
        poolCx = (float) (fx * dm.widthPixels);
        poolBottom = (float) (fy * dm.heightPixels);
    }

    private void savePool() {
        if (lp == null) return;
        try {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            JSONArray a = new JSONArray().put((lp.x + lp.width / 2.0) / dm.widthPixels).put((lp.y + lp.height) / (double) dm.heightPixels);
            getSharedPreferences("aware", MODE_PRIVATE).edit().putString("pool", a.toString()).apply();
            Toast.makeText(this, "🏊 Tepi kolam disimpan", Toast.LENGTH_SHORT).show();
            burst("🏊", 1);
        } catch (Exception ignored) {
        }
    }

    public static boolean savePoolFromUi() {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.savePool();
            }
        });
        return true;
    }

    public static boolean startPoolFromUi() {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                if (!s.poolReady()) {
                    Toast.makeText(s, "Klip kolam belum ada. Buka app sebentar supaya klip dibuat.", Toast.LENGTH_LONG).show();
                    return;
                }
                s.startPool();
            }
        });
        return true;
    }

    private void startPool() {
        if (!poolReady() || root == null || lp == null || img == null || sleeping || focusing || panelOn || poolOn || peeking) return;
        poolOn = true;
        endWalk();
        poolSpot();
        int sw = getResources().getDisplayMetrics().widthPixels;
        int tx = (int) Math.max(0, Math.min(sw - lp.width, poolCx - lp.width / 2f));
        if (Math.abs(tx - lp.x) > 40 * density && clip("walk") != null) {
            pendingPool = 1;
            startWalkTo(tx);
            if (walkDir == 0) {   // gagal mulai jalan
                pendingPool = -1;
                poolEdge();
            }
        } else {
            poolEdge();
        }
    }

    private void abortPool() {
        pendingPool = -1;
        ui.removeCallbacks(poolEdgeTask);
        ui.removeCallbacks(poolFloatEnd);
        if (poolAnim != null) {
            poolAnim.removeAllListeners();
            poolAnim.cancel();
            poolAnim = null;
        }
        if (poolOn) {
            poolOn = false;
            if (img != null) img.setScaleX(1f);
            if (ovName != null) endOverride();
        }
    }

    /** Geser karakter: cx = tengah-x, b = garis kaki; arc = melengkung ke atas (lompat). */
    private void poolMove(final float cx1, final float b1, long ms, final boolean arc, boolean linear, final Runnable end) {
        if (lp == null || root == null) return;
        if (poolAnim != null) {
            poolAnim.removeAllListeners();
            poolAnim.cancel();
        }
        final android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        final float cx0 = lp.x + lp.width / 2f, b0 = lp.y + lp.height;
        poolAnim = ValueAnimator.ofFloat(0f, 1f);
        poolAnim.setDuration(ms);
        poolAnim.setInterpolator(linear ? new android.view.animation.LinearInterpolator() : new AccelerateDecelerateInterpolator());
        poolAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator v) {
                float f = (Float) v.getAnimatedValue();
                float cx = cx0 + (cx1 - cx0) * f;
                float b = b0 + (b1 - b0) * f - (arc ? 0.07f * dm.heightPixels * 4f * f * (1f - f) : 0f);
                lp.x = (int) Math.max(0, Math.min(dm.widthPixels - lp.width, cx - lp.width / 2f));
                lp.y = (int) Math.max(0, Math.min(dm.heightPixels - lp.height, b - lp.height));
                try {
                    wm.updateViewLayout(root, lp);
                } catch (Exception ignored) {
                }
                if (panelOn) positionPanel();
            }
        });
        poolAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator an) {
                if (end != null && poolOn) end.run();
            }
        });
        poolAnim.start();
    }

    /** 1) berdiri di tepi, lompat ke air (klip dive, menghadap kiri; dibalik bila ke kanan). */
    private void poolEdge() {
        if (!poolOn || root == null || lp == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        poolDir = poolCx < sw / 2f ? 1 : -1;   // berenang ke sisi yang lebih lebar
        float sh = getResources().getDisplayMetrics().heightPixels;
        poolMove(poolCx, poolBottom, 350, false, false, new Runnable() {
            @Override
            public void run() {
                if (!poolOn) return;
                img.setScaleX(poolDir > 0 ? -1f : 1f);
                playOverride("dive", 0);
                float sh2 = getResources().getDisplayMetrics().heightPixels, sw2 = getResources().getDisplayMetrics().widthPixels;
                poolMove(poolCx + poolDir * 0.10f * sw2, poolBottom + 0.07f * sh2, 1150, true, false, new Runnable() {
                    @Override
                    public void run() {
                        poolSwim(0);
                    }
                });
            }
        });
    }

    /** 2) berenang melintasi layar (dua bolak-balik), lalu mengambang. */
    private void poolSwim(final int leg) {
        if (!poolOn || root == null || lp == null) return;
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        burst("💦", leg == 0 ? 4 : 2);
        int dir = leg == 0 ? poolDir : -poolDir;
        img.setScaleX(dir > 0 ? -1f : 1f);
        float far = dir > 0 ? dm.widthPixels * 0.80f : dm.widthPixels * 0.20f;
        if (leg == 1) far = poolCx;
        float dist = Math.abs(far - (lp.x + lp.width / 2f));
        long ms = (long) Math.max(2500, dist / (70 * density) * 1000);
        playOverride("swim", ms + 3000);
        poolMove(far, poolBottom + 0.17f * dm.heightPixels, ms, false, true, new Runnable() {
            @Override
            public void run() {
                if (leg == 0) poolSwim(1);
                else poolFloat();
            }
        });
    }

    /** 3) mengambang tegak beberapa detik. */
    private void poolFloat() {
        if (!poolOn) return;
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        burst("💦", 3);
        img.setScaleX(1f);
        long ms = 8000 + rnd.nextInt(4000);
        playOverride("float", ms + 3000);
        speakCaption("Ahh, mengambang gini enak banget 😌", 3500);
        poolMove(poolCx, poolBottom + 0.20f * dm.heightPixels, 700, false, false, new Runnable() {
            @Override
            public void run() {
                ui.postDelayed(poolFloatEnd, 0);
            }
        });
        poolHold = ms;
    }

    private long poolHold = 8000;
    private final Runnable poolFloatEnd = new Runnable() {
        @Override
        public void run() {
            if (!poolOn) return;
            if (poolHold > 0) {
                long h = poolHold;
                poolHold = 0;
                ui.postDelayed(this, h);
                return;
            }
            poolExit();
        }
    };

    /** 4) naik lagi ke tepi (lompat kecil) lalu kembali normal. */
    private void poolExit() {
        if (!poolOn) return;
        burst("💦", 3);
        if (clip("jump") != null) playOverride("jump", 0);
        poolMove(poolCx, poolBottom, 1100, true, false, new Runnable() {
            @Override
            public void run() {
                poolOn = false;
                if (img != null) img.setScaleX(1f);
                endOverride();
                burst("✨", 2);
                scheduleVariation();
            }
        });
    }

    private void restAtSpot() {
        if (sleeping || focusing || root == null) return;
        if (clip("sit") != null && rnd.nextInt(100) < 55) {
            playOverride("sit", 15000);
        } else {
            enterSleep();
            ui.removeCallbacks(napEnd);
            ui.postDelayed(napEnd, 45000);
        }
    }

    // ---- teman fokus
    public static boolean startFocus(final int min, final int brk) {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.beginFocus(min, brk);
            }
        });
        return true;
    }

    /** Mode konten / kirim laporan: bubble mengetik selama on (maks ms; 0 = sampai dimatikan, paling lama 3 jam). */
    public static boolean work(final boolean on, final long ms) {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                if (on) s.beginWork(ms);
                else s.endWork();
            }
        });
        return true;
    }

    private void beginWork(long ms) {
        if (root == null || focusing || sleeping || screenOff || clip("ketik") == null) return;
        endPeek();
        endWalk();
        working = true;
        playOverride("ketik", ms > 0 ? ms : 3 * 3600000L);
    }

    private void endWork() {
        if (!working) return;
        working = false;
        if (!focusing && "ketik".equals(ovName)) endOverride();
    }

    public static boolean stopFocus() {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.endFocus(true);
            }
        });
        return true;
    }

    private void beginFocus(int min, int brk) {
        endFocus(false);
        min = Math.max(1, Math.min(180, min));
        focusing = true;
        onBreak = false;
        focusStartMin = min;
        focusBreakMin = Math.max(1, Math.min(60, brk));
        focusEnd = SystemClock.uptimeMillis() + min * 60000L;
        endPeek();
        endWalk();
        wake();
        playOverride(clip("ketik") != null ? "ketik" : "sit", min * 60000L);   // fokus = karakter duduk mengetik (klip ketik; cadangan: duduk biasa)
        burst("✊", 2);
        speakCaption("Siap! Aku temani fokus " + min + " menit. Semangat! ✊", 5000);
        ui.postDelayed(focusMidTask, min * 30000L);
        ui.postDelayed(focusEndTask, min * 60000L);
    }

    private void endFocus(boolean manual) {
        ui.removeCallbacks(focusMidTask);
        ui.removeCallbacks(focusEndTask);
        ui.removeCallbacks(breakEndTask);
        boolean was = focusing;
        focusing = false;
        onBreak = false;
        if (was) {
            endOverride();
            if (manual) speakCaption("Oke, sesi fokus dihentikan.", 3500);
        }
    }

    private void finishFocus() {
        if (!focusing) return;
        focusing = false;
        Journal.inc(this, "focusMin", focusStartMin);
        Journal.inc(this, "focusDone", 1);
        endOverride();
        playOverride("happy", 0);
        burst("🎉", 5);
        speakCaption("Selesai! Kamu hebat 🎉 Istirahat " + focusBreakMin + " menit ya, minum dulu 💧", 9000);
        if (Aware.on(this, "readAloud", false)) speakLocal("Sesi fokus selesai. Kamu hebat! Istirahat " + focusBreakMin + " menit ya.");
        onBreak = true;
        ui.postDelayed(breakEndTask, focusBreakMin * 60000L);
    }

    // ------------------------------------------------ AI yang menggerakkan karakter
    private boolean agentBusy = false;
    private long lastAgentAt = 0, lastSayAt = 0, agentNextMs = 0;
    private final ArrayList<JSONObject> actQueue = new ArrayList<>();
    private final Runnable agentTask = new Runnable() {
        @Override
        public void run() {
            agentTick();
        }
    };
    private final Runnable actTask = new Runnable() {
        @Override
        public void run() {
            nextAct();
        }
    };

    private static long clampL(long v, long lo, long hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double clampD(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void agentTick() {
        long next = agentNextMs > 0 ? agentNextMs : Agent.intervalMs(this);
        agentNextMs = 0;
        try {
            if (Agent.on(this) && !agentBusy && visibleIdle() && !sleeping && !poolOn && actQueue.isEmpty()) agentThink("waktu santai biasa");
        } catch (Exception ignored) {
        }
        ui.postDelayed(agentTask, next + rnd.nextInt(30000));
    }

    /** Dipanggil dari layar pengaturan: suruh karakter berpikir sekarang. */
    public static boolean agentNow() {
        final OverlayService s = instance;
        if (s == null) return false;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.agentThink("pemain menyuruhmu memutuskan sendiri sekarang");
            }
        });
        return true;
    }

    private boolean agentEvent(String reason) {
        if (!Agent.on(this) || agentBusy || poolOn || !actQueue.isEmpty()) return false;
        if (SystemClock.uptimeMillis() - lastAgentAt < 60000) return false;
        return agentThink(reason);
    }

    private boolean agentThink(String reason) {
        if (agentBusy || !Agent.on(this) || root == null) return false;
        if (!Agent.take(this)) return false;
        agentBusy = true;
        lastAgentAt = SystemClock.uptimeMillis();
        final String state = agentState(reason);
        final Context ctx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONObject plan = null;
                String err = null;
                try {
                    plan = Agent.think(ctx, state);
                } catch (Exception e) {
                    err = String.valueOf(e.getMessage());
                }
                final JSONObject p = plan;
                final String er = err == null ? "" : (err.length() > 90 ? err.substring(0, 90) : err);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        agentBusy = false;
                        if (p != null) {
                            runPlan(p);
                        } else {
                            Agent.addLog(OverlayService.this, "⚠ gagal berpikir: " + er);
                            agentNextMs = Agent.intervalMs(OverlayService.this) * 2;   // mundur sebentar bila gagal
                        }
                    }
                });
            }
        }).start();
        return true;
    }

    private String agentState(String reason) {
        try {
            JSONObject o = new JSONObject();
            o.put("waktu", new SimpleDateFormat("EEEE HH:mm", new Locale("id", "ID")).format(new Date()));
            o.put("kejadian", reason);
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            double fx = lp == null ? 0.5 : (lp.x + lp.width / 2.0) / dm.widthPixels;
            double fy = lp == null ? 0.5 : (lp.y + lp.height) / (double) dm.heightPixels;
            o.put("posisi", new JSONObject().put("x", Math.round(fx * 100) / 100.0).put("y", Math.round(fy * 100) / 100.0));
            String act = sleeping ? "tidur" : (peeking ? "mengintip" : (walkDir != 0 ? "berjalan" : (ovName == null ? "diam santai" : ovName)));
            if ("ketik".equals(act)) act = "mengetik di laptop";
            else if ("makan".equals(act)) act = "makan";
            else if ("talk".equals(act)) act = "mengobrol";
            else if (act.startsWith("flirty")) act = "menari genit";
            else if ("ngambek".equals(act)) act = "ngambek";
            o.put("sedang", act);
            o.put("aplikasi", Aware.lastApp == null || Aware.lastApp.length() == 0 ? "layar utama" : Aware.lastApp);
            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int lv = bi.getIntExtra("level", -1), sc = bi.getIntExtra("scale", 100);
                if (lv >= 0) o.put("baterai_persen", lv * 100 / Math.max(1, sc));
                o.put("sedang_dicas", bi.getIntExtra("plugged", 0) != 0);
            }
            long now = SystemClock.uptimeMillis();
            o.put("pemain_diam_menit", (now - lastInteract) / 60000L);
            o.put("layar_menyala_menit", (now - screenOnSince) / 60000L);
            o.put("tempat_favorit_tersimpan", spots().length());
            o.put("pesan_belum_dibaca", Aware.recentMsgs(60).size());
            o.put("menit_sejak_bicara", lastSayAt == 0 ? -1 : (now - lastSayAt) / 60000L);
            if (Aware.on(this, "cal", true) && Aware.calOk(this)) {
                long ms = System.currentTimeMillis();
                ArrayList<Aware.Ev> es = Aware.events(this, ms, ms + 3 * 3600000L);
                if (!es.isEmpty()) {
                    Aware.Ev e = es.get(0);
                    o.put("acara_terdekat", new SimpleDateFormat("HH:mm", Locale.US).format(new Date(e.begin)) + " " + e.title);
                }
            }
            JSONArray kem = new JSONArray();   // gerakan yang benar-benar siap dipakai sekarang
            String[][] kp = {{"makan", "makan"}, {"ketik", "ketik"}, {"flirty1", "flirty"}, {"ngambek", "ngambek"}, {"talk", "bicara"}, {"sit", "sit"}, {"walk", "walk"}, {"dance", "dance"}};
            for (String[] k : kp) if (clip(k[0]) != null) kem.put(k[1]);
            if (poolReady() && Aware.on(this, "poolSwim", true)) kem.put("pool");
            o.put("kemampuan", kem);
            JSONObject ms2 = new JSONObject();
            ms2.put("makan", lastMakan == 0 ? -1 : (now - lastMakan) / 60000L);
            ms2.put("ngambek", lastNgambek == 0 ? -1 : (now - lastNgambek) / 60000L);
            ms2.put("ketik", lastKetik == 0 ? -1 : (now - lastKetik) / 60000L);
            ms2.put("genit", lastFlirty == 0 ? -1 : (now - lastFlirty) / 60000L);
            ms2.put("bicara", lastBicara == 0 ? -1 : (now - lastBicara) / 60000L);
            o.put("menit_sejak", ms2);   // -1 = belum pernah sejak bubble menyala
            int hh2 = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            o.put("jam_makan", (hh2 >= 6 && hh2 < 9) || (hh2 >= 11 && hh2 < 14) || (hh2 >= 17 && hh2 < 21));
            JSONObject kolam = new JSONObject();
            kolam.put("siap", poolReady() && Aware.on(this, "poolSwim", true));
            kolam.put("sedang_berenang", poolOn);
            poolSpot();
            kolam.put("tepi_x", Math.round(poolCx / dm.widthPixels * 100) / 100.0);
            kolam.put("tepi_y", Math.round(poolBottom / dm.heightPixels * 100) / 100.0);
            o.put("kolam", kolam);
            JSONObject sc = scene();
            if (sc != null) {
                JSONObject w = new JSONObject();
                w.put("suasana", cut(sc.optString("suasana"), 160));
                JSONArray zs = sc.optJSONArray("zona");
                if (zs != null) w.put("zona", zs);
                o.put("wallpaper", w);
            }
            JSONArray lg = Agent.log(this);
            JSONArray last = new JSONArray();
            for (int i = Math.max(0, lg.length() - 6); i < lg.length(); i++) last.put(lg.get(i));
            o.put("aksi_terakhir", last);
            return o.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    /** Hasil pindai wallpaper (suasana dan zona) yang disimpan dari layar pengaturan; null bila belum ada. */
    private JSONObject scene() {
        try {
            String t = getSharedPreferences("aware", MODE_PRIVATE).getString("scene", "");
            return t.length() == 0 ? null : new JSONObject(t);
        } catch (Exception e) {
            return null;
        }
    }

    /** Cari zona menurut nama atau tipe; kembalikan {x1,y1,x2,y2} atau null. */
    private double[] zoneFor(String q) {
        try {
            JSONObject sc = scene();
            if (sc == null || q == null || q.length() == 0) return null;
            JSONArray zs = sc.optJSONArray("zona");
            if (zs == null) return null;
            String k = q.toLowerCase();
            for (int i = 0; i < zs.length(); i++) {
                JSONObject z = zs.getJSONObject(i);
                if (z.optString("nama", "").toLowerCase().contains(k) || z.optString("tipe", "").toLowerCase().equals(k)) {
                    return new double[]{clampD(z.optDouble("x1", 0), 0, 1), clampD(z.optDouble("y1", 0), 0, 1),
                            clampD(z.optDouble("x2", 1), 0, 1), clampD(z.optDouble("y2", 1), 0, 1)};
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String cut(String s, int n) {
        return s == null ? "" : (s.length() > n ? s.substring(0, n) : s);
    }

    private void runPlan(JSONObject plan) {
        try {
            JSONArray a = plan.getJSONArray("acts");
            actQueue.clear();
            StringBuilder sum = new StringBuilder();
            for (int i = 0; i < a.length() && i < 8; i++) {
                JSONObject x = a.optJSONObject(i);
                if (x == null) continue;
                actQueue.add(x);
                if (sum.length() > 0) sum.append(", ");
                String d = x.optString("do", "");
                sum.append(d);
                if (d.equals("say")) sum.append(" \"").append(cut(x.optString("text"), 50)).append("\"");
                else if (d.equals("gesture")) sum.append(" ").append(x.optString("name"));
            }
            String why = plan.optString("alasan", "");
            Agent.addLog(this, sum + (why.length() > 0 ? " — " + cut(why, 70) : ""));
            double lagi = plan.optDouble("lagi", 0);
            if (lagi > 0) {
                long iv = Agent.intervalMs(this);
                agentNextMs = Math.max(iv / 2, Math.min(iv * 2, (long) (lagi * 60000L)));
            }
            nextAct();
        } catch (Exception ignored) {
        }
    }

    private void nextAct() {
        ui.removeCallbacks(actTask);
        if (actQueue.isEmpty()) return;
        if (focusing || screenOff || root == null || root.getVisibility() != View.VISIBLE) {
            actQueue.clear();
            return;
        }
        JSONObject x = actQueue.remove(0);
        long delay = 1500;
        try {
            delay = doAct(x);
        } catch (Exception ignored) {
        }
        if (!actQueue.isEmpty()) ui.postDelayed(actTask, Math.max(800, delay));
    }

    /** Menjalankan satu aksi dari AI (semuanya dibatasi dan aman). Mengembalikan jeda sebelum aksi berikutnya. */
    private long doAct(JSONObject x) {
        String d = x.optString("do", "");
        if (lp == null || img == null) return 500;
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        if (sleeping && !d.equals("nap") && !d.equals("wait")) wake();
        if (d.equals("say")) {
            String t = x.optString("text", "").trim();
            long now = SystemClock.uptimeMillis();
            if (t.length() == 0 || (lastSayAt != 0 && now - lastSayAt < 100000L) || panelOn || state != IDLE) return 800;
            t = cut(t, 220);
            lastSayAt = now;
            long ms = clampL(3500 + t.length() * 55L, 5000, 15000);
            speakCaption(t, ms);
            if (Aware.on(this, "agentVoice", false)) agentVoice(t);
            // bicara: badan ikut bergerak seperti orang berbicara (hanya bila sedang diam; tidak memotong kegiatan lain)
            if (ovName == null && !sleeping && !poolOn && !peeking && walkDir == 0 && !working && clip("talk") != null) playOverride("talk", Math.min(ms - 800, 1800 + t.length() * 60L));
            return Math.max(2500, ms - 1500);
        }
        if (d.equals("gesture")) {
            String n = x.optString("name", "");
            if (n.equals("boing")) boing();
            else if (n.equals("curious")) curious();
            else if (n.equals("wave") || n.equals("kiss") || n.equals("happy") || n.equals("jump") || n.equals("phone")
                    || n.equals("pose") || n.equals("excited") || n.equals("angry")) playOverride(n, 0);
            else if (n.equals("ngambek") && clip("ngambek") != null && SystemClock.uptimeMillis() - lastNgambek > 10 * 60000L) playOverride("ngambek", 0);
            else if (n.equals("flirty") && clip("flirty1") != null) startFlirty();
            return 2800;
        }
        if (d.equals("ketik")) {
            long ms = clampL(x.optLong("ms", 20000), 8000, 60000);
            if (clip("ketik") != null && !focusing) playOverride("ketik", ms);
            else curious();
            return ms;
        }
        if (d.equals("flirty")) {
            if (clip("flirty1") == null) return 500;
            startFlirty();
            return 9000;
        }
        if (d.equals("ngambek")) {
            long now2 = SystemClock.uptimeMillis();
            if (clip("ngambek") == null || now2 - lastNgambek < 10 * 60000L) return 500;   // jangan ngambek terus-terusan
            playOverride("ngambek", 0);
            return 12000;
        }
        if (d.equals("dance")) {
            long ms = clampL(x.optLong("ms", 8000), 3000, 15000);
            playOverride("dance", ms);
            return ms;
        }
        if (d.equals("makan")) {
            long ms = clampL(x.optLong("ms", 15000), 5000, 40000);
            if (clip("makan") != null) playOverride("makan", ms);
            else curious();
            return ms;
        }
        if (d.equals("sit")) {
            long ms = clampL(x.optLong("ms", 10000), 4000, 40000);
            if (clip("sit") != null) playOverride("sit", ms);
            else curious();
            return ms;
        }
        if (d.equals("nap")) {
            long ms = clampL(x.optLong("ms", 30000), 15000, 120000);
            enterSleep();
            ui.removeCallbacks(napEnd);
            ui.postDelayed(napEnd, ms);
            return ms;
        }
        if (d.equals("walk") || d.equals("move")) {
            int tx = (int) (clampD(x.optDouble("x", 0.5), 0, 1) * dm.widthPixels - lp.width / 2.0);
            tx = Math.max(0, Math.min(dm.widthPixels - lp.width, tx));
            if (d.equals("walk")) {
                if (clip("walk") != null) {
                    startWalkTo(tx);
                    return (long) (Math.abs(tx - lp.x) / (90 * density) * 1000) + 600;
                }
                glideTo(tx, lp.y, false);
                return 1100;
            }
            int ty = (int) (clampD(x.optDouble("y", 0.8), 0, 1) * dm.heightPixels - lp.height);
            ty = Math.max(0, Math.min(dm.heightPixels - lp.height, ty));
            glideTo(tx, ty, false);
            return 1100;
        }
        if (poolOn && !d.equals("say") && !d.equals("wait")) return 1500;   // sedang berenang: jangan diganggu
        if (d.equals("pool")) {
            if (poolReady() && Aware.on(this, "poolSwim", true)) {
                startPool();
                return 32000;
            }
            return 500;
        }
        if (d.equals("goto")) {
            double[] z = zoneFor(x.optString("zona", ""));
            if (z == null) return 500;
            int tx = (int) ((z[0] + z[2]) / 2 * dm.widthPixels - lp.width / 2.0);
            int ty = (int) ((z[1] + (z[3] - z[1]) * 0.85) * dm.heightPixels - lp.height);
            tx = Math.max(0, Math.min(dm.widthPixels - lp.width, tx));
            ty = Math.max(0, Math.min(dm.heightPixels - lp.height, ty));
            glideTo(tx, ty, false);
            return 1400;
        }
        if (d.equals("peek")) {
            startPeek();
            return 6500;
        }
        if (d.equals("spot")) {
            goToSpot();
            return 8000;
        }
        if (d.equals("emote")) {
            burst(cut(x.optString("e", "✨"), 8), (int) clampL(x.optLong("n", 3), 1, 8));
            return 1800;
        }
        if (d.equals("wait")) return clampL(x.optLong("ms", 2000), 500, 20000);
        return 500;
    }

    private void agentVoice(final String t) {
        final Context ctx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final byte[] a = BubbleBrain.tts(ctx, t);
                    if (a != null && a.length > 0) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                if (state == IDLE) {
                                    state = SPEAKING;
                                    play(a);
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    // ------------------------------------------------ menyapa duluan

    private SharedPreferences pp() {
        return getSharedPreferences("bubble_pro", Context.MODE_PRIVATE);
    }

    private boolean proOn() {
        return pp().getBoolean("on", true);
    }

    private void scheduleProactive(long ms) {
        ui.removeCallbacks(proTask);
        ui.postDelayed(proTask, ms);
    }

    private boolean locked() {
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Exception e) {
            return false;
        }
    }

    /** Tiap 40-70 menit (08.00-22.00, maks 8x sehari) karakter membuka percakapan sendiri lewat gelembung teks. */
    private void doProactive() {
        final Context ctx = getApplicationContext();
        if (!proOn()) {
            scheduleProactive(30 * 60000L);
            return;
        }
        Calendar cal = Calendar.getInstance();
        int hr = cal.get(Calendar.HOUR_OF_DAY);
        int mi = cal.get(Calendar.MINUTE);
        String today = String.valueOf(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR));
        SharedPreferences p = pp();
        int n = today.equals(p.getString("day", "")) ? p.getInt("n", 0) : 0;
        boolean ok = hr >= 8 && hr < 22 && n < 8 && state == IDLE && !panelOn && !focusing && root != null
                && root.getVisibility() == View.VISIBLE && !screenOff && !locked();
        if (!ok) {
            scheduleProactive(5 * 60000L);
            return;
        }
        p.edit().putString("day", today).putInt("n", n + 1).apply();
        scheduleProactive((40 + rnd.nextInt(30)) * 60000L);
        final String hint = "[Pesan otomatis dari sistem, bukan ucapan pemain] Sekarang pukul "
                + String.format("%02d:%02d", hr, mi)
                + ". Kamu sedang berdiri di layar HP pemain dan sudah cukup lama tidak diajak bicara. "
                + "Buka percakapan duluan dengan spontan: satu atau dua kalimat pendek sesuai kepribadian dan tingkat kedekatanmu, "
                + "misalnya menyapa, menanyakan kabar, mengomentari waktu, atau mengajak ngobrol. "
                + "Jangan menyebut pesan sistem ini dan jangan mengulang sapaan sebelumnya. Untuk move pakai wave atau none.";
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final BubbleBrain.Reply r = BubbleBrain.chat(ctx, hint, true);
                    BubbleBrain.appendLogAI(ctx, r.say, r.ingat);
                    BubbleBrain.setWidget(ctx, r.say, r.mood);
                    CharacterWidget.refresh(ctx);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (state != IDLE || panelOn || root == null || root.getVisibility() != View.VISIBLE) return;
                            wake();
                            lastInteract = SystemClock.uptimeMillis();
                            showCaption(r.say);
                            if (ovName == null) playOverride("wave", 0);
                            scheduleHide(Math.min(18000, 6000 + r.say.length() * 90));
                        }
                    });
                } catch (Exception ignored) {
                    // diam saja: belum ada kunci/koneksi, coba lagi di jadwal berikutnya
                }
            }
        }).start();
    }

    /** Dicuekin lama: putar gerakan ngambek + celetukan ketus. Pakai AI (sesuai kepribadian) bila obrolan spontan aktif, kalau gagal pakai kalimat cadangan. */
    private void sulkIgnored() {
        final Context ctx = getApplicationContext();
        final String[] fb = {"Hmph… dicuekin terus. 😤", "Kok aku nggak disapa sih… 😒", "Aku ngambek lho! 💢", "Yaudah… nggak apa-apa. (padahal apa-apa) 😤"};
        playOverride("ngambek", 0);
        if (!proOn()) {
            showCaption(fb[rnd.nextInt(fb.length)]);
            scheduleHide(7000);
            return;
        }
        final String hint = "[Pesan otomatis dari sistem, bukan ucapan pemain] Kamu berdiri di layar HP pemain dan sudah beberapa menit tidak disapa atau diajak bicara, "
                + "jadi kamu sedang ngambek dan menghentak kesal. Ucapkan satu kalimat pendek yang ketus atau merajuk sesuai kepribadian dan tingkat kedekatanmu "
                + "(jangan kasar). Jangan menyebut pesan sistem ini dan jangan mengulang kalimat sebelumnya. Untuk move pakai ngambek.";
        new Thread(new Runnable() {
            @Override
            public void run() {
                String say;
                try {
                    BubbleBrain.Reply r = BubbleBrain.chat(ctx, hint, true);
                    BubbleBrain.appendLogAI(ctx, r.say, r.ingat);
                    BubbleBrain.setWidget(ctx, r.say, r.mood);
                    CharacterWidget.refresh(ctx);
                    say = r.say;
                } catch (Exception e) {
                    say = fb[rnd.nextInt(fb.length)];
                }
                final String line = say;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        if (root == null || root.getVisibility() != View.VISIBLE || panelOn || line == null || line.length() == 0) return;
                        showCaption(line);
                        scheduleHide(Math.min(15000, 6000 + line.length() * 90));
                    }
                });
            }
        }).start();
    }

    private void doVariation() {
        try {
            long now = SystemClock.uptimeMillis();
            if (state != IDLE) lastInteract = now;
            if (now < convoUntil) {   // masih ngobrol: tidak ada variasi acak
                scheduleVariation();
                return;
            }
            // dicuekin cukup lama (>= 5 menit tidak disapa/disentuh): ngambek sekali (klip ngambek), sebelum akhirnya tertidur
            if (!sleeping && state == IDLE && ovName == null && !focusing && !panelOn && !screenOff && !poolOn && !peeking && !peekPending
                    && walkDir == 0 && root != null && root.getVisibility() == View.VISIBLE && !Agent.fresh(this) && actQueue.isEmpty()
                    && clip("ngambek") != null && now - lastInteract > 5 * 60000L && now - lastNgambek > 30 * 60000L && now - lastOvEnd > 9000) {
                lastNgambek = now;
                sulkIgnored();
                scheduleVariation();
                return;
            }
            if (!sleeping && state == IDLE && ovName == null && now - lastInteract > 8 * 60000L && !focusing) enterSleep();
            if (sleeping) {
                scheduleVariation();
                return;
            }
            if (getSharedPreferences("aware", MODE_PRIVATE).getBoolean("breakRem", true) && !focusing && visibleBasic()
                    && now - screenOnSince > 45 * 60000L && now - lastBreakRemind > 45 * 60000L) {
                lastBreakRemind = now;
                wake();
                curious();
                burst("💧", 3);
                speakCaption("Sudah lebih dari 45 menit main HP. Istirahat dulu, minum air dan luruskan badan ya 💧", 9000);
                if (Aware.on(this, "readAloud", false)) speakLocal("Sudah lebih dari 45 menit main HP. Istirahat dulu dan minum air ya.");
                Journal.inc(this, "breakRem", 1);
                scheduleVariation();
                return;
            }
            if (state == IDLE && ovName == null && root != null && root.getVisibility() == View.VISIBLE
                    && !screenOff && !panelOn && walkDir == 0 && !peeking && !peekPending && !Agent.fresh(this) && actQueue.isEmpty() && !poolOn && now - lastOvEnd > 9000) {
                String[] opts = {"kiss", "pose", "excited", "boing", "curious", "boing", "curious", "phone", "happy", "wave", "jump", "kiss", "walk", "peek", "peek", "sit", "spot", "spot", "pool", "pool", "flirty", "flirty", "flirty", "makan", "makan"};
                for (int tries = 0; tries < 8; tries++) {
                    String o = opts[rnd.nextInt(opts.length)];
                    if (o.equals(lastVar)) continue;
                    if (o.equals("boing")) {
                        lastVar = o;
                        boing();
                        break;
                    }
                    if (o.equals("curious")) {
                        lastVar = o;
                        curious();
                        break;
                    }
                    if (o.equals("spot")) {
                        if (spots().length() == 0) continue;
                        lastVar = o;
                        goToSpot();
                        break;
                    }
                    if (o.equals("peek")) {
                        lastVar = o;
                        startPeek();
                        break;
                    }
                    if (o.equals("pool")) {
                        if (!poolReady() || !Aware.on(this, "poolSwim", true)) continue;
                        lastVar = o;
                        startPool();
                        break;
                    }
                    if (o.equals("flirty")) {
                        if (clip("flirty1") == null) continue;
                        lastVar = o;
                        startFlirty();
                        break;
                    }
                    if (o.equals("sit")) {
                        if (clip("sit") == null) continue;
                        lastVar = o;
                        playOverride("sit", 9000);
                        break;
                    }
                    if (o.equals("makan")) {
                        // makan hanya di sekitar jam makan (pagi 6-9, siang 11-14, malam 17-21)
                        int hh = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
                        boolean jamMakan = (hh >= 6 && hh < 9) || (hh >= 11 && hh < 14) || (hh >= 17 && hh < 21);
                        if (!jamMakan || clip("makan") == null) continue;
                        lastVar = o;
                        playOverride("makan", 15000);
                        break;
                    }
                    if (o.equals("walk")) {
                        if (clip("walk") == null) continue;
                        lastVar = o;
                        startWalk();
                        break;
                    }
                    if (clip(o) == null && !o.equals("kiss")) continue;
                    lastVar = o;
                    playOverride(o, 0);
                    break;
                }
            }
        } catch (Exception ignored) {
        }
        scheduleVariation();
    }

    // ------------------------------------------------ ukuran & efek imut

    private void refreshSize() {
        try {
            if (img != null && figureMode && img.getDrawable() instanceof BitmapDrawable) {
                setFigure(true, ((BitmapDrawable) img.getDrawable()).getBitmap());
            }
        } catch (Exception ignored) {
        }
    }

    /** Dipanggil AwareActivity saat slider ukuran digeser. */
    public static void applySize() {
        final OverlayService s = instance;
        if (s == null) return;
        s.ui.post(new Runnable() {
            @Override
            public void run() {
                s.refreshSize();
            }
        });
    }

    /** Emoji melayang naik dari sekitar kepala karakter (hati, kilau, not musik). */
    private void burst(final String emoji, int n) {
        if (root == null || lp == null || !(root instanceof FrameLayout)) return;
        for (int i = 0; i < n; i++) {
            ui.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (root == null || root.getVisibility() != View.VISIBLE) return;
                        final TextView t = new TextView(OverlayService.this);
                        t.setText(emoji);
                        t.setTextSize(16);
                        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
                        p.leftMargin = (int) (lp.width * (0.2f + 0.5f * rnd.nextFloat()));
                        p.topMargin = (int) (lp.height * 0.32f);
                        ((FrameLayout) root).addView(t, p);
                        t.animate().translationY(-lp.height * 0.26f - rnd.nextInt((int) (18 * density)))
                                .translationX((rnd.nextFloat() - 0.5f) * 36 * density)
                                .alpha(0f).setDuration(1500)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            ((FrameLayout) root).removeView(t);
                                        } catch (Exception ignored) {
                                        }
                                    }
                                }).start();
                    } catch (Exception ignored) {
                    }
                }
            }, i * 170L);
        }
    }

    /** Boing-boing di tempat: badan memipih lalu memanjang seperti jelly. */
    private void boing() {
        if (img == null || sleeping || walkDir != 0) return;
        img.setPivotX(lp.width / 2f);
        img.setPivotY(lp.height);
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(img,
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.07f, 0.95f, 1.03f, 1f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 0.9f, 1.08f, 0.98f, 1f));
        a.setDuration(480);
        a.setRepeatCount(2);
        a.start();
    }

    /** Memiringkan badan ke kiri-kanan seperti penasaran. */
    private void curious() {
        if (img == null || sleeping) return;
        img.setPivotX(lp.width / 2f);
        img.setPivotY(lp.height);
        img.animate().rotation(6f).setDuration(380).withEndAction(new Runnable() {
            @Override
            public void run() {
                img.animate().rotation(-5f).setDuration(520).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        img.animate().rotation(0f).setDuration(380).start();
                    }
                }).start();
            }
        }).start();
    }

    private void startWalkTo(int target) {
        if (clip("walk") == null || root == null || lp == null) return;
        walkDir = target > lp.x ? 1 : -1;
        walkTargetX = target;
        img.setScaleX(walkDir > 0 ? -1f : 1f);
        playOverride("walk", 25000);
        walkDir = target > lp.x ? 1 : -1;
    }

    /** Mengintip dari tepi layar: jalan ke tepi terdekat, separuh badan menyelip keluar, lalu melambai. */
    private void startPeek() {
        if (img == null || lp == null || sleeping) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int edge = lp.x <= (sw - lp.width) / 2 ? 0 : sw - lp.width;
        if (Math.abs(lp.x - edge) > 40 * density && clip("walk") != null) {
            peekPending = true;
            startWalkTo(edge);
            return;
        }
        lp.x = edge;
        try {
            wm.updateViewLayout(root, lp);
        } catch (Exception ignored) {
        }
        doPeek();
    }

    private void doPeek() {
        if (img == null || lp == null || sleeping || root == null || root.getVisibility() != View.VISIBLE) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int side = lp.x <= (sw - lp.width) / 2 ? -1 : 1;
        peeking = true;
        img.animate().translationX(side * lp.width * 0.5f).setDuration(650).start();
        ui.removeCallbacks(peekMid);
        ui.removeCallbacks(peekEnd);
        ui.postDelayed(peekMid, 900);
        ui.postDelayed(peekEnd, 5200);
    }

    private void endPeek() {
        ui.removeCallbacks(peekTask);
        ui.removeCallbacks(peekMid);
        ui.removeCallbacks(peekEnd);
        if (peeking && img != null) {
            peeking = false;
            img.animate().cancel();
            img.setTranslationX(0f);
        }
    }

    /** Badan berayun pelan seperti duduk santai sambil menggoyang-goyang. */
    private void startSway() {
        if (img == null || sleeping || lp == null) return;
        stopSway();
        img.setPivotX(lp.width / 2f);
        img.setPivotY(lp.height);
        swayAnim = ObjectAnimator.ofFloat(img, "rotation", -3f, 3f);
        swayAnim.setDuration(1100);
        swayAnim.setRepeatCount(ValueAnimator.INFINITE);
        swayAnim.setRepeatMode(ValueAnimator.REVERSE);
        swayAnim.start();
    }

    private void stopSway() {
        if (swayAnim != null) {
            swayAnim.cancel();
            swayAnim = null;
            if (img != null && !sleeping) img.setRotation(0f);
        }
    }

    /** Efek tambahan yang menyertai gerakan tertentu. */
    private void fx(String name) {
        if (name.equals("kiss")) {
            burst("❤", 4);
            if (clip("kiss") == null) boing();
        } else if (name.equals("happy") || name.equals("excited") || name.equals("jump")) {
            burst("✨", 3);
        } else if (name.equals("dance")) {
            burst("🎵", 4);
        } else if (name.startsWith("flirty")) {
            burst("\u2764\ufe0f", 3);
        } else if (name.equals("angry")) {
            burst("💢", 2);
        } else if (name.equals("ngambek")) {
            burst("💢", 3);
        } else if (name.equals("makan")) {
            burst("🍙", 2);
        } else if (name.equals("sit") && clip("sit") != null) {
            startSway();
        }
    }

    /** Ketukan: 1x = menyapa lalu mendengarkan, 2x cepat = menari, 5x cepat = marah. */
    private void onTapAction() {
        long now = SystemClock.uptimeMillis();
        tapBurst = (now - lastTapAt < 350) ? tapBurst + 1 : 1;
        lastTapAt = now;
        ui.removeCallbacks(singleTap);
        if (tapBurst >= 5) {
            tapBurst = 0;
            playOverride("angry", 0);
            return;
        }
        if (tapBurst >= 2) {
            if (tapBurst == 2) playOverride("dance", 9000);
            return;
        }
        ui.postDelayed(singleTap, 400);
    }

    private void showBubble() {
        if (root != null) return;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        density = getResources().getDisplayMetrics().density;
        final float d = density;
        bubbleSize = (int) (64 * d);
        int pad = (int) (3 * d);

        root = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xDD20274A);
        bg.setStroke((int) (2 * d), 0xFF7B8CFF);
        ovalBg = bg;
        root.setBackground(bg);

        txt = new TextView(this);
        txt.setTextSize(28);
        txt.setTextColor(0xFFFFFFFF);
        txt.setGravity(Gravity.CENTER);
        root.addView(txt, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        img.setClipToOutline(true);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(bubbleSize - 2 * pad, bubbleSize - 2 * pad);
        ilp.setMargins(pad, pad, pad, pad);
        imgLp = ilp;
        shadow = new View(this);
        shadowBg = new GradientDrawable();
        shadowBg.setShape(GradientDrawable.OVAL);
        shadowBg.setColor(0xFF000000);
        shadowBg.setAlpha(70);
        shadow.setBackground(shadowBg);
        shadow.setVisibility(View.GONE);
        root.addView(shadow, new FrameLayout.LayoutParams(1, 1, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        root.addView(img, ilp);
        img.setVisibility(View.GONE);
        zzz = new TextView(this);
        zzz.setText("💤");
        zzz.setTextSize(20);
        zzz.setVisibility(View.GONE);
        root.addView(zzz, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));

        int type = (Build.VERSION.SDK_INT >= 26)
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(bubbleSize, bubbleSize, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = (int) (12 * d);
        lp.y = (int) (180 * d);

        sgd = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector det) {
                float ns = Math.max(0.6f, Math.min(2.2f, figScale * det.getScaleFactor()));
                if (Math.abs(ns - figScale) > 0.01f) {
                    getSharedPreferences("aware", MODE_PRIVATE).edit().putFloat("size", ns).apply();
                    refreshSize();
                }
                return true;
            }
        });
        root.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            private boolean moved;
            private long downAt;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (sgd != null && figureMode) {
                    sgd.onTouchEvent(e);
                    if (sgd.isInProgress()) {
                        pinching = true;
                        moved = true;
                        cancelLong();
                        return true;
                    }
                    if (pinching) {
                        int am = e.getActionMasked();
                        if (am == MotionEvent.ACTION_UP || am == MotionEvent.ACTION_CANCEL) pinching = false;
                        return true;
                    }
                }
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN: {
                        startX = lp.x;
                        startY = lp.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        moved = false;
                        downAt = System.currentTimeMillis();
                        touching = true;
                        touched();
                        endWalk();
                        scheduleLong();
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - touchX;
                        float dy = e.getRawY() - touchY;
                        if (Math.abs(dx) > 10 * d || Math.abs(dy) > 10 * d) moved = true;
                        if (moved) cancelLong();
                        if (moved && !tilted) {
                            tilted = true;
                            img.setPivotX(img.getWidth() / 2f);
                            img.setPivotY(img.getHeight());
                            img.animate().rotation(dx >= 0 ? 7f : -7f).setDuration(140).start();
                        }
                        if (moved) {
                            lp.x = startX + (int) dx;
                            lp.y = startY + (int) dy;
                            wm.updateViewLayout(root, lp);
                            if (panelOn) positionPanel();
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        if (tilted) {
                            tilted = false;
                            img.animate().rotation(0f).setInterpolator(new OvershootInterpolator(3f)).setDuration(450).start();
                            playOverride("jump", 0);
                        }
                        touching = false;
                        cancelLong();
                        if (!moved) {
                            long held = System.currentTimeMillis() - downAt;
                            if (held > 2000) {
                                Toast.makeText(OverlayService.this, "Bubble ditutup", Toast.LENGTH_SHORT).show();
                                stopSelf();
                            } else if (held > 700) {
                                saveSpot();
                            } else {
                                onTapAction();
                            }
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL: {
                        touching = false;
                        cancelLong();
                        return true;
                    }
                    default:
                        return false;
                }
            }
        });
        root.setVisibility(appForeground ? View.GONE : View.VISIBLE);
        wm.addView(root, lp);
    }

    // ----------------------------------------------------------------- panel

    private TextView makeButton(String label, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        int p = (int) (10 * density);
        b.setPadding(p, (int) (6 * density), p, (int) (6 * density));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF2B3563);
        g.setCornerRadius(12 * density);
        b.setBackground(g);
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpb.setMargins(0, 0, (int) (8 * density), 0);
        b.setLayoutParams(lpb);
        return b;
    }

    private void ensurePanel() {
        if (panelOn) return;
        if (panel == null) {
            panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (12 * density);
            panel.setPadding(p, p, p, p);
            GradientDrawable pb = new GradientDrawable();
            pb.setColor(0xEE141A38);
            pb.setCornerRadius(16 * density);
            pb.setStroke((int) (1 * density), 0xFF7B8CFF);
            panel.setBackground(pb);

            caption = new TextView(this);
            caption.setTextColor(0xFFFFFFFF);
            caption.setTextSize(15);
            caption.setMaxLines(9);
            panel.addView(caption);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, (int) (10 * density), 0, 0);
            row.addView(makeButton("🎙", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onBubbleTap();
                }
            }));
            row.addView(makeButton("⌨", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cancelWork();
                    hidePanel();
                    openChat();
                }
            }));
            row.addView(makeButton("⤢ App", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hidePanel();
                    openApp();
                }
            }));
            row.addView(makeButton("⚙", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cancelWork();
                    hidePanel();
                    openAware();
                }
            }));
            row.addView(makeButton("✕", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cancelWork();
                    hidePanel();
                }
            }));
            panel.addView(row);

            int sw = getResources().getDisplayMetrics().widthPixels;
            int pw = Math.min(sw - (int) (24 * density), (int) (300 * density));
            int type = (Build.VERSION.SDK_INT >= 26)
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            plp = new WindowManager.LayoutParams(pw, WindowManager.LayoutParams.WRAP_CONTENT, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            plp.gravity = Gravity.TOP | Gravity.START;
        }
        positionPanel();
        wm.addView(panel, plp);
        panelOn = true;
    }

    private void positionPanel() {
        if (panel == null || plp == null || lp == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int pw = plp.width;
        panel.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int ph = panel.getMeasuredHeight();
        int gap = (int) (8 * density);
        int x = Math.max(gap, Math.min(lp.x, sw - pw - gap));
        int y = lp.y + lp.height + gap;
        if (y + ph > sh - (int) (48 * density)) y = lp.y - ph - gap;
        if (y < (int) (24 * density)) y = (int) (24 * density);
        plp.x = x;
        plp.y = y;
        if (panelOn) {
            try {
                wm.updateViewLayout(panel, plp);
            } catch (Exception ignored) {
            }
        }
    }

    private void hidePanel() {
        ui.removeCallbacks(hideTask);
        if (panelOn && panel != null) {
            try {
                wm.removeView(panel);
            } catch (Exception ignored) {
            }
        }
        panelOn = false;
    }

    private void showCaption(String t) {
        ensurePanel();
        caption.setText(t);
        positionPanel();
        ui.removeCallbacks(hideTask);
    }

    private void scheduleHide(long ms) {
        ui.removeCallbacks(hideTask);
        ui.postDelayed(hideTask, ms);
    }

    // ----------------------------------------------------- dengar -> tanya -> jawab

    private void onBubbleTap() {
        if (state == LISTENING) {
            stopListening();
            state = IDLE;
            showCaption("Dibatalkan.");
            scheduleHide(2500);
            return;
        }
        if (state == SPEAKING) {
            stopSpeaking();
            state = IDLE;
            scheduleHide(4000);
            return;
        }
        if (state == THINKING) return;
        startListening();
    }

    private void openChat() {
        Intent i = new Intent(this, ChatActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
    }

    private void openApp() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        i.putExtra("standby", true);
        startActivity(i);
    }

    private void startListening() {
        if (!micGranted()) {
            showCaption("Izin mikrofon belum ada. Ketuk ⤢ App, lalu ketuk 🎙 sekali di app dan pilih Izinkan.");
            scheduleHide(9000);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showCaption("Layanan suara Google tidak tersedia di HP ini.");
            scheduleHide(7000);
            return;
        }
        stopSpeaking();
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                }

                @Override
                public void onError(int error) {
                    if (state != LISTENING) return;
                    state = IDLE;
                    String m;
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        m = "Tidak terdengar. Ketuk bubble untuk mengulang.";
                    } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        m = "Izin mikrofon ditolak. Ketuk ⤢ App untuk bicara di app.";
                    } else {
                        m = "Mikrofon tidak bisa dipakai dari bubble (kode " + error + "). Ketuk ⤢ App untuk bicara di app.";
                    }
                    showCaption(m);
                    scheduleHide(7000);
                }

                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> r = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String t = (r != null && r.size() > 0) ? r.get(0).trim() : "";
                    if (t.length() == 0) {
                        state = IDLE;
                        showCaption("Tidak terdengar. Ketuk bubble untuk mengulang.");
                        scheduleHide(5000);
                        return;
                    }
                    ask(t);
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> r = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (state == LISTENING && r != null && r.size() > 0 && r.get(0).length() > 0) {
                        showCaption("🎙 " + r.get(0));
                    }
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        state = LISTENING;
        showCaption("🎙 Mendengarkan…");
        try {
            sr.startListening(i);
        } catch (Exception e) {
            state = IDLE;
            showCaption("Gagal memulai mikrofon: " + e.getMessage());
            scheduleHide(7000);
        }
    }

    private void stopListening() {
        try {
            if (sr != null) sr.cancel();
        } catch (Exception ignored) {
        }
    }

    private void ask(final String text) {
        state = THINKING;
        showCaption("Kamu: " + text + "\n…");
        final Context ctx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final BubbleBrain.Reply r = BubbleBrain.chat(ctx, text);
                    BubbleBrain.appendLog(ctx, text, r.say, r.ingat);
                    BubbleBrain.setWidget(ctx, r.say, r.mood);
                    CharacterWidget.refresh(ctx);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            showCaption(r.say);
                        }
                    });
                    byte[] mp3 = null;
                    String sErr = null;
                    try {
                        mp3 = BubbleBrain.tts(ctx, r.say);
                    } catch (Exception e) {
                        sErr = e.getMessage();
                    }
                    final byte[] audio = mp3;
                    final String err = sErr;
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (audio != null) {
                                play(audio);
                            } else {
                                state = IDLE;
                                if (err != null) showCaption(r.say + "\n\n⚠ " + err);
                                scheduleHide(14000);
                            }
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            state = IDLE;
                            showCaption("⚠ " + e.getMessage());
                            scheduleHide(10000);
                        }
                    });
                }
            }
        }).start();
    }

    private void play(byte[] audio) {
        try {
            File f = new File(getCacheDir(), "bubble_tts.mp3");
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(audio);
            fo.close();
            stopSpeaking();
            mp = new MediaPlayer();
            mp.setDataSource(f.getAbsolutePath());
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer m) {
                    m.start();
                }
            });
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer m) {
                    stopSpeaking();
                    state = IDLE;
                    scheduleHide(9000);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer m, int what, int extra) {
                    stopSpeaking();
                    state = IDLE;
                    scheduleHide(9000);
                    return true;
                }
            });
            state = SPEAKING;
            startBob(true);
            mp.prepareAsync();
        } catch (Exception e) {
            state = IDLE;
            scheduleHide(9000);
        }
    }

    private void stopSpeaking() {
        if (mp != null) {
            try {
                mp.release();
            } catch (Exception ignored) {
            }
            mp = null;
        }
        if (img != null && figureMode) startBob(false);
    }

    private void cancelWork() {
        stopListening();
        stopSpeaking();
        state = IDLE;
    }

    @Override
    public void onDestroy() {
        running = false;
        instance = null;
        ui.removeCallbacks(tickTask);
        ui.removeCallbacks(varTask);
        ui.removeCallbacks(proTask);
        ui.removeCallbacks(peekTask);
        ui.removeCallbacks(peekMid);
        ui.removeCallbacks(peekEnd);
        ui.removeCallbacks(singleTap);
        ui.removeCallbacks(agentTask);
        ui.removeCallbacks(actTask);
        ui.removeCallbacks(spotTask);
        ui.removeCallbacks(napEnd);
        ui.removeCallbacks(focusMidTask);
        ui.removeCallbacks(focusEndTask);
        ui.removeCallbacks(breakEndTask);
        cancelLong();
        unregisterHw();
        if (bg != null) {
            bg.removeCallbacks(awareTask);
            bg.removeCallbacks(calTask);
        }
        if (ht != null) ht.quit();
        try {
            if (tts != null) tts.shutdown();
        } catch (Exception ignored) {
        }
        tts = null;
        try {
            if (screenRx != null) unregisterReceiver(screenRx);
        } catch (Exception ignored) {
        }
        screenRx = null;
        cancelWork();
        try {
            if (sr != null) sr.destroy();
        } catch (Exception ignored) {
        }
        sr = null;
        hidePanel();
        stopBob();
        try {
            if (wm != null && root != null) wm.removeView(root);
        } catch (Exception ignored) {
        }
        root = null;
        super.onDestroy();
    }
}
