package com.hassan.murshid;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PointF;
import android.hardware.Camera;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.CamcorderProfile;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.FaceDetector;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.io.FileInputStream;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.io.OutputStream;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements SurfaceHolder.Callback, SensorEventListener {
    boolean sceneMode = false;
    Uri lastMedia = null; String lastMediaType = null;
    File videoFile;
    Button btnShare;
    Handler ui = new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    Button btnTimer, btnZoomIn, btnZoomOut, btnTime;
    CheckBox chkAuto;
    int zoomStep = 0;
    boolean countdownRunning = false;
    long autoCooldownUntil = 0;
    int recSeconds = 0, lowAmpCount = 0;
    long lastMicWarn = 0;

    Button btnMode;
    SensorManager sm;
    float shakeLevel = 0; boolean selfieOn = false; boolean selfiePrevFront = false; Button btnSelfie, btnGroup, btnAutoZoom, btnTrack; boolean trackOn = false; Button btnUpdate, btnVol; CheckBox chkShutter; String pendingShortcut = null; int shortcutTries = 0; Button btnGallery; boolean galleryOpen = false; LinearLayout galleryView; android.widget.TextView galInfo; android.widget.ImageView galImg; ScrollView svPanel; List<Object[]> gal = new ArrayList<>(); int galIdx = 0; CheckBox chkVib, chkCheck, chkRecSound; boolean bypassRec = false; boolean trackWarned = false; int retryN = 0; byte[] bestData = null; float bestScore = -1; int volMode = 0; long lastVib = 0; volatile boolean updating = false; float lastSeenCx = 0.5f; boolean wasFace = false; long lastBeep = 0; volatile boolean beepBusy = false; boolean autoZoomOn = false; long lastZoomAt = 0; boolean groupOn = false;
    float gyroSum = 0; int gyroN = 0; float gAx = 0, gAy = 9.8f;
    boolean motionOn = false, nightOn = false; Button btnMotion, btnNight; int[] prevLum = null; float motCx = 0.5f, motCy = 0.45f, motCov = 0; boolean motFound = false, motTooBig = false;
    boolean autoVidOn = false; Button btnAutoVid; long autoVidCooldownUntil = 0;
    CheckBox chkAutoFlash, chkBurst; int burstN = 0;
    CheckBox chkAutoFace; boolean hadFace = false; long faceLostAt = 0, autoFaceCooldownUntil = 0;
    CheckBox chkAutoVidFace; long autoVidFaceCooldownUntil = 0;
    CheckBox chkDist;

    static final String TELEGRAM = "https://t.me/tecblind";
    static final int REQ_PERM = 11;

    FrameLayout root;
    SurfaceView surface;
    SurfaceHolder holder;
    Button btnPhoto, btnVideo, btnSwitch, btnDescribe, btnTelegram;
    CheckBox chkFlash, chkGuide;
    TextToSpeech tts;
    boolean ttsReady = false;

    Camera camera;
    int camId = -1;
    boolean useFront = false;
    boolean surfaceReady = false;
    boolean resumed = false;
    boolean recording = false;
    MediaRecorder recorder;
    ParcelFileDescriptor videoPfd;
    Uri videoUri;
    boolean hwFaces = false;
    int previewW, previewH;
    byte[] buf1, buf2;
    long lastAnalysis = 0;
    long lastSpoken = 0;
    String lastMsg = "";
    int noFaceCount = 0;
    int okCount = 0;
    int lastAnnCount = -1, pendCount = -1, pendRuns = 0;
    volatile List<float[]> hwFaceList = new ArrayList<>();
    volatile long hwFaceTime = 0;
    Camera.CameraInfo info = new Camera.CameraInfo();
    int deviceRot = 0; // 0/90/180/270 degrees the phone is turned from upright
    android.view.OrientationEventListener oel;


    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        prefs = getSharedPreferences("murshid", MODE_PRIVATE);
        useFront = prefs.getBoolean("front", false);
        sceneMode = prefs.getBoolean("scene", false);
        nightOn = prefs.getBoolean("night", false);
        autoVidOn = prefs.getBoolean("autovid", false);
        chkGuide.setChecked(prefs.getBoolean("guide", true));
        chkAuto.setChecked(prefs.getBoolean("auto", false));
        chkFlash.setChecked(prefs.getBoolean("flash", false));
        chkGuide.setOnCheckedChangeListener((c, on) -> prefs.edit().putBoolean("guide", on).apply());
        chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
        volMode = prefs.getInt("vol", 0);
        chkVib.setChecked(prefs.getBoolean("vib", true));
        chkVib.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("vib", on).apply(); say(on ? "الاهتزاز شغال" : "الاهتزاز مقفول", true); });
        chkCheck.setChecked(prefs.getBoolean("pcheck", true));
        chkCheck.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("pcheck", on).apply(); say(on ? "فحص الصورة شغال" : "فحص الصورة مقفول", true); });
        chkAutoFlash.setChecked(prefs.getBoolean("autoflash", false));
        chkAutoFlash.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autoflash", on).apply(); applyAutoFlash(on); say(on ? "الفلاش التلقائي شغال. هيشتغل لوحده وقت التصوير لما المكان يبقى ضلمة" : "الفلاش التلقائي اتقفل", true); });
        chkBurst.setChecked(prefs.getBoolean("burst", false));
        chkBurst.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("burst", on).apply(); say(on ? "تصوير تلات لقطات شغال. كل ضغطة هتصور تلات لقطات ورا بعض وأحفظ الأوضح فيهم" : "تصوير تلات لقطات اتقفل", true); });
        chkAutoFace.setChecked(prefs.getBoolean("autoface", false));
        chkAutoFace.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autoface", on).apply(); if (on) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); } say(on ? "الالتقاط التلقائي عند ظهور شخص شغال. أول ما شخص يظهر في الكادر هقولك وأعد تلاتة وأصور، في كل الأوضاع حتى وضع المشهد" : "الالتقاط التلقائي عند ظهور شخص اتقفل", true); });
        chkAutoVidFace.setChecked(prefs.getBoolean("autovidface", false));
        chkAutoVidFace.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autovidface", on).apply(); if (on) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); } say(on ? "بدء الفيديو التلقائي عند ظهور شخص شغال. أول ما شخص يظهر في الكادر هعلن وأعد تلاتة وأبدأ تسجيل، في كل الأوضاع حتى وضع المشهد. التسجيل مش بيقف لوحده، وقّفه بنفسك" : "بدء الفيديو التلقائي عند ظهور شخص اتقفل", true); });
        if (chkAutoVidFace.isChecked()) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); }
        chkDist.setChecked(prefs.getBoolean("dist", true));
        chkDist.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("dist", on).apply(); say(on ? "توجيه المسافة شغال. هقولك قرّب أو ابعد الموبايل لحد ما الوش يتظبط في الكادر" : "توجيه المسافة اتقفل", true); });
        if (chkAutoFace.isChecked()) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); }
        chkRecSound.setChecked(prefs.getBoolean("recsound", false));
        chkRecSound.setOnCheckedChangeListener((c, on) -> prefs.edit().putBoolean("recsound", on).apply());
        chkShutter.setChecked(prefs.getBoolean("mute", false));
        chkShutter.setOnCheckedChangeListener((c, on) -> {
            prefs.edit().putBoolean("mute", on).apply();
            boolean ok = applyShutter();
            say(on ? (ok ? "صوت الغالق اتكتم" : "الجهاز ده مش بيسمح بكتم صوت الغالق") : "صوت الغالق رجع", true);
        });
        setupShortcuts();
        if (b == null) handleShortcutIntent(getIntent());
        refreshSettingsUi();
        updateModeUi();
        updateMotionUi();
        updateNightUi();
        updateAutoVidUi();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("ar"));
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        installReceiver = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                int st = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -1);
                if (st == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) {
                        say("اضغط تثبيت أو تحديث في الشاشة اللي ظهرت", true);
                        try { confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(confirm); } catch (Exception e) { say("تعذر فتح شاشة التثبيت", true); }
                    }
                } else if (st != android.content.pm.PackageInstaller.STATUS_SUCCESS) {
                    updating = false;
                    say("التحديث ماتثبتش. ممكن تحاول تاني من زرار فحص التحديث", true);
                }
            }
        };
        android.content.IntentFilter inf = new android.content.IntentFilter("com.hassan.murshid.INSTALL_RESULT");
        registerReceiver(installReceiver, inf, Context.RECEIVER_NOT_EXPORTED);
        ui.postDelayed(() -> checkUpdate(false), 5000);
    }

    // ---------- update check (GitHub releases of tecblind/photo-blind) ----------
    android.content.BroadcastReceiver installReceiver;
    static final String REL_API = "https://api.github.com/repos/tecblind/photo-blind/releases/latest";

    static int[] parseVer(String v) {
        v = v.trim(); if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] a = v.split("\\.");
        int[] r = new int[3];
        for (int i = 0; i < 3 && i < a.length; i++) { try { r[i] = Integer.parseInt(a[i].replaceAll("[^0-9]", "")); } catch (Exception e) {} }
        return r;
    }
    static boolean newer(String remote, String local) {
        int[] a = parseVer(remote), b = parseVer(local);
        for (int i = 0; i < 3; i++) { if (a[i] != b[i]) return a[i] > b[i]; }
        return false;
    }

    void checkUpdate(boolean manual) {
        if (updating) { if (manual) say("التحديث شغال", true); return; }
        long now = System.currentTimeMillis();
        if (!manual && now - prefs.getLong("lastUpd", 0) < 6L * 3600 * 1000) return;
        prefs.edit().putLong("lastUpd", now).apply();
        if (manual) say("بفحص التحديث", true);
        new Thread(() -> {
            try {
                String local = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(REL_API).openConnection();
                c.setRequestProperty("User-Agent", "PhotoBlind");
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setConnectTimeout(10000); c.setReadTimeout(15000);
                if (c.getResponseCode() != 200) throw new Exception("http " + c.getResponseCode());
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] bf = new byte[8192]; int n;
                java.io.InputStream in = c.getInputStream();
                while ((n = in.read(bf)) > 0) bo.write(bf, 0, n);
                in.close();
                org.json.JSONObject j = new org.json.JSONObject(bo.toString("UTF-8"));
                String tag = j.getString("tag_name");
                String url = null;
                org.json.JSONArray as = j.getJSONArray("assets");
                for (int i = 0; i < as.length(); i++) {
                    org.json.JSONObject a = as.getJSONObject(i);
                    if (a.getString("name").toLowerCase().endsWith(".apk")) { url = a.getString("browser_download_url"); break; }
                }
                final String fTag = tag, fUrl = url;
                if (!newer(tag, local) || url == null) {
                    if (manual) ui.post(() -> say("عندك آخر نسخة، " + local, true));
                    return;
                }
                if (!url.startsWith("https://github.com/tecblind/photo-blind/")) throw new Exception("bad url");
                ui.post(() -> say("فيه نسخة جديدة " + fTag.replace("v", "") + ". هنزّلها دلوقتي", true));
                downloadAndInstall(fUrl);
            } catch (Exception e) {
                if (manual) ui.post(() -> say("تعذر فحص التحديث، اتأكد من النت", true));
            }
        }).start();
    }

    void downloadAndInstall(String url) throws Exception {
        updating = true;
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setRequestProperty("User-Agent", "PhotoBlind");
        c.setInstanceFollowRedirects(true);
        c.setConnectTimeout(10000); c.setReadTimeout(30000);
        if (c.getResponseCode() != 200) { updating = false; throw new Exception("http"); }
        android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller();
        android.content.pm.PackageInstaller.SessionParams sp = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(sp);
        android.content.pm.PackageInstaller.Session ss = pi.openSession(id);
        try {
            java.io.InputStream in = c.getInputStream();
            OutputStream os = ss.openWrite("update.apk", 0, -1);
            byte[] bf = new byte[16384]; int n;
            while ((n = in.read(bf)) > 0) os.write(bf, 0, n);
            ss.fsync(os); os.close(); in.close();
            Intent it = new Intent("com.hassan.murshid.INSTALL_RESULT").setPackage(getPackageName());
            android.app.PendingIntent pend = android.app.PendingIntent.getBroadcast(this, id, it, android.app.PendingIntent.FLAG_MUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            ui.post(() -> say("نزلت النسخة الجديدة. هيظهر لك تأكيد التثبيت", true));
            ss.commit(pend.getIntentSender());
        } catch (Exception e) {
            ss.abandon(); updating = false;
            ui.post(() -> say("تعذر تنزيل التحديث", true));
        } finally { ss.close(); }
    }

    void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        surface = new SurfaceView(this);
        surface.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        holder = surface.getHolder();
        holder.addCallback(this);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(surface, sp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xCC000000);
        panel.setPadding(16, 16, 16, 16);
        android.widget.TextView title = new android.widget.TextView(this);
        title.setText("Photo Blind");
        title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setAccessibilityHeading(true);
        panel.addView(title);

        btnPhoto = mkButton("التقاط صورة", "التقاط صورة", v -> takePhoto());
        btnVideo = mkButton("بدء تسجيل فيديو", "بدء تسجيل فيديو", v -> toggleVideo());
        btnSwitch = mkButton("تبديل الكاميرا: الخلفية", "تبديل الكاميرا بين الخلفية والأمامية. الآن الخلفية", v -> switchCamera());
        btnMode = mkButton("الوضع: أنا (وجه وزاوية)", "تبديل الوضع. الآن وضع أنا، توجيه الوجه والزاوية", v -> switchMode());
        btnSelfie = mkButton("وضع السيلفي: مقفول", "وضع السيلفي. يفتح الكاميرا الأمامية ويوجهك لحد ما وشك يتظبط، وبعدين يعد تلاتة ويصور. الآن مقفول", v -> toggleSelfie());
        btnGroup = mkButton("وضع الصورة الجماعية: مقفول", "وضع الصورة الجماعية. يقولك لما الكل يبقى في الكادر، أو مين مقطوع من أنهي ناحية. الآن مقفول", v -> toggleGroup());
        btnAutoZoom = mkButton("التقريب التلقائي: مقفول", "التقريب التلقائي على الوش. يقرّب لوحده لحد ما الوش يتظبط، وبعدين يقول تمام جاهز ويصور. الآن مقفول", v -> toggleAutoZoom());
        btnTrack = mkButton("التتبع الحي: مقفول", "التتبع الحي للوش. الموبايل يتابع الوش ويوجهك بصوت وإحساس: صوت بيتحرك يمين وشمال على حسب مكان الوش، ونغمة أعلى لو الوش فوق، وبيقولك كام تحرك الموبايل. الآن مقفول", v -> toggleTrack());
        btnMotion = mkButton("تتبع هدف متحرك: مقفول", "تتبع هدف متحرك زي شخص ماشي أو حيوان. يتابع الحركة ويقولك مكانها بنفس صوت التتبع الحي. لو وش ظهر يتابع الوش. الآن مقفول", v -> toggleMotion());
        btnNight = mkButton("وضع الليل: مقفول", "وضع الليل. في الإضاءة الضعيفة يقولك ثبّت إيدك ويستنى الموبايل يهدى قبل ما يصور. الآن مقفول", v -> toggleNight());
        btnAutoVid = mkButton("تسجيل فيديو تلقائي: مقفول", "تسجيل فيديو تلقائي لما الكادر يتظبط والموبايل يثبت. يعلن ويعد تلاتة وبعدين يبدأ التسجيل لوحده. التسجيل يفضل شغال لحد ما توقفه بنفسك. الآن مقفول", v -> toggleAutoVid());
        btnUpdate = mkButton("فحص التحديث", "فحص وجود نسخة جديدة من فوتو بلايند. لو فيه نسخة بتتنزل وتتثبت فوق القديمة", v -> checkUpdate(true));
        btnVol = mkButton("زراير الصوت: زيادة صورة ونقص فيديو", "وظيفة زراير الصوت. الآن زيادة الصوت تصوّر صورة ونقص الصوت يبدأ أو يوقف فيديو. اضغط للتغيير", v -> cycleVol());
        chkCheck = new CheckBox(this);
        chkCheck.setText("فحص الصورة بعد التصوير وإعادة التصوير لو وحشة");
        chkCheck.setChecked(true);
        chkCheck.setTextColor(Color.WHITE);
        chkCheck.setTextSize(18);
        chkAutoFlash = new CheckBox(this);
        chkAutoFlash.setText("الفلاش التلقائي في الإضاءة الضعيفة");
        chkAutoFlash.setChecked(false);
        chkAutoFlash.setTextColor(Color.WHITE);
        chkAutoFlash.setTextSize(18);
        chkBurst = new CheckBox(this);
        chkBurst.setText("تصوير 3 لقطات ورا بعض واختيار الأوضح");
        chkBurst.setChecked(false);
        chkBurst.setTextColor(Color.WHITE);
        chkBurst.setTextSize(18);
        chkShutter = new CheckBox(this);
        chkShutter.setText("كتم صوت الغالق عند التصوير");
        chkShutter.setChecked(false);
        chkShutter.setTextColor(Color.WHITE);
        chkShutter.setTextSize(18);
        btnGallery = mkButton("معرض الصور والفيديوهات", "معرض الصور والفيديوهات اللي صورتها بالتطبيق. تتنقل بينهم وتسمع نوع كل واحدة ووقت تصويرها", v -> openGallery());
        chkRecSound = new CheckBox(this);
        chkRecSound.setText("صوت التتبع أثناء الفيديو من غير سماعة، هيتسجل في الفيديو");
        chkRecSound.setChecked(false);
        chkRecSound.setTextColor(Color.WHITE);
        chkRecSound.setTextSize(18);
        chkVib = new CheckBox(this);
        chkVib.setText("الاهتزاز في التتبع الحي");
        chkVib.setChecked(true);
        chkVib.setTextColor(Color.WHITE);
        chkVib.setTextSize(18);
        btnDescribe = mkButton("وصف الكادر الآن", "وصف الكادر الآن", v -> describeNow());
        btnTelegram = mkButton("قناة تيليجرام: الكفيف والتقنية", "فتح قناة تيليجرام الكفيف والتقنية", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM))); } catch (Exception e) { say("تعذر فتح الرابط", true); }
        });
        btnTimer = mkButton("مؤقت التقاط 5 ثواني", "التقاط صورة بعد خمس ثواني مع عد تنازلي صوتي", v -> startTimer(5));
        btnShare = mkButton("مشاركة آخر صورة أو فيديو", "مشاركة آخر صورة أو فيديو تم حفظه", v -> shareLast());
        btnZoomIn = mkButton("تقريب", "تقريب الصورة", v -> zoom(1));
        btnZoomOut = mkButton("تبعيد", "تبعيد الصورة", v -> zoom(-1));
        btnTime = mkButton("مدة التسجيل", "كام مدة التسجيل", v -> sayRecTime());
        chkAutoFace = new CheckBox(this);
        chkAutoFace.setText("التقاط تلقائي أول ما شخص يظهر في الكادر");
        chkAutoVidFace = new CheckBox(this);
        chkAutoVidFace.setText("بدء فيديو تلقائي أول ما شخص يظهر في الكادر");
        chkAutoVidFace.setTextColor(Color.WHITE);
        chkAutoVidFace.setTextSize(18);
        chkDist = new CheckBox(this);
        chkDist.setText("توجيه المسافة: قول قرّب أو ابعد لحد ما الوش يتظبط في الكادر");
        chkDist.setChecked(true);
        chkDist.setTextColor(Color.WHITE);
        chkDist.setTextSize(18);
        chkAutoFace.setTextColor(Color.WHITE);
        chkAutoFace.setTextSize(18);
        chkAuto = new CheckBox(this);
        chkAuto.setText("التقاط تلقائي لما الكادر يتظبط");
        chkAuto.setTextColor(Color.WHITE);
        chkAuto.setTextSize(18);
        chkGuide = new CheckBox(this);
        chkGuide.setText("التوجيه الصوتي");
        chkGuide.setChecked(true);
        chkGuide.setTextColor(Color.WHITE);
        chkGuide.setTextSize(18);
        chkFlash = new CheckBox(this);
        chkFlash.setText("الفلاش");
        chkFlash.setTextColor(Color.WHITE);
        chkFlash.setTextSize(18);
        chkFlash.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("flash", on).apply(); applyFlash(on); });

        LinearLayout row1 = row(); row1.addView(btnPhoto, w1()); row1.addView(btnVideo, w1());
        LinearLayout row2 = row(); row2.addView(btnSwitch, w1()); row2.addView(btnDescribe, w1());
        LinearLayout row2c = row(); row2c.addView(btnTimer, w1()); row2c.addView(btnTime, w1());
        LinearLayout row2d = row(); row2d.addView(btnZoomIn, w1()); row2d.addView(btnZoomOut, w1());
        LinearLayout row2e = row(); row2e.addView(btnShare, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2b = row(); row2b.addView(btnMode, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2z = row(); row2z.addView(btnAutoZoom, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2t = row(); row2t.addView(btnTrack, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2m = row(); row2m.addView(btnMotion, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2n = row(); row2n.addView(btnNight, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2av = row(); row2av.addView(btnAutoVid, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2g = row(); row2g.addView(btnGroup, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2s = row(); row2s.addView(btnSelfie, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row3 = row(); row3.addView(chkGuide, w1()); row3.addView(chkFlash, w1());
        panel.addView(row1); panel.addView(row2); panel.addView(row2b); panel.addView(row2s); panel.addView(row2g); panel.addView(row2t); panel.addView(row2m); panel.addView(row2n); panel.addView(row2av); panel.addView(row2z); panel.addView(row2c); panel.addView(row2d); panel.addView(row2e); panel.addView(row3); panel.addView(chkAuto, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoFace, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoVidFace, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkDist, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkCheck, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoFlash, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkBurst, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnVol, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkVib, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkRecSound, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkShutter, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnGallery, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnUpdate, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnTelegram, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this); svPanel = sv;
        sv.addView(panel);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(sv, pp);
        setContentView(root);
    }

    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }
    LinearLayout.LayoutParams w1() { return new LinearLayout.LayoutParams(0, -2, 1f); }

    Button mkButton(String text, String desc, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setContentDescription(desc);
        bt.setTextSize(16);
        bt.setOnClickListener(l);
        return bt;
    }

    // ---------- gallery (photos and videos saved by this app) ----------
    void markSelfie(String name) {
        if (!useFront) return;
        java.util.Set<String> cur = new java.util.HashSet<>(prefs.getStringSet("selfie", new java.util.HashSet<String>()));
        cur.add(name);
        prefs.edit().putStringSet("selfie", cur).apply();
    }

    static final String[] DAYS = {"الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة", "السبت"};
    static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    String whenText(long ms) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ms);
        int h = c.get(java.util.Calendar.HOUR_OF_DAY), m = c.get(java.util.Calendar.MINUTE);
        String ap = h < 12 ? "الصبح" : h < 17 ? "بعد الضهر" : h < 20 ? "المغرب" : "بالليل";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return "يوم " + DAYS[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " " + c.get(java.util.Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(java.util.Calendar.MONTH)]
                + " " + c.get(java.util.Calendar.YEAR) + " الساعة " + h12 + ":" + (m < 10 ? "0" : "") + m + " " + ap;
    }

    // item: {Uri, Boolean video, Long ms, Boolean selfie, Long durMs}
    void loadGallery() {
        gal.clear();
        java.util.Set<String> selfies = prefs.getStringSet("selfie", new java.util.HashSet<String>());
        for (int k = 0; k < 2; k++) {
            boolean video = k == 1;
            Uri base = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            String path = video ? "Movies/Photoblind%" : "Pictures/Photoblind%";
            String[] cols = video
                    ? new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED, MediaStore.Video.Media.DURATION}
                    : new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED};
            android.database.Cursor cu = null;
            try {
                cu = getContentResolver().query(base, cols, MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", new String[]{path}, null);
                while (cu != null && cu.moveToNext()) {
                    long id = cu.getLong(0);
                    String name = cu.getString(1);
                    long ms = cu.getLong(2) * 1000L;
                    long dur = video ? cu.getLong(3) : 0;
                    gal.add(new Object[]{android.content.ContentUris.withAppendedId(base, id), video, ms, selfies.contains(name), dur});
                }
            } catch (Exception e) {
            } finally { if (cu != null) cu.close(); }
        }
        java.util.Collections.sort(gal, (a, b) -> Long.compare((Long) b[2], (Long) a[2]));
    }

    String galText() {
        if (gal.isEmpty()) return "مفيش صور أو فيديوهات متسجلة بالتطبيق";
        Object[] it = gal.get(galIdx);
        boolean video = (Boolean) it[1];
        boolean selfie = (Boolean) it[3];
        String t = (video ? "فيديو " : "صورة ") + (selfie ? "سيلفي" : "عادية") + "، " + (galIdx + 1) + " من " + gal.size()
                + ". اتصورت " + whenText((Long) it[2]);
        if (video && (Long) it[4] > 0) t += ". مدته " + Math.max(1, (Long) it[4] / 1000) + " ثانية";
        return t;
    }

    void showGalItem(boolean speak) {
        String t = galText();
        galInfo.setText(t);
        galImg.setImageBitmap(null);
        if (!gal.isEmpty()) {
            try {
                Bitmap b = getContentResolver().loadThumbnail((Uri) gal.get(galIdx)[0], new android.util.Size(700, 700), null);
                galImg.setImageBitmap(b);
            } catch (Exception e) {}
        }
        if (speak) say(t, true);
    }

    void galMove(int d) {
        if (gal.isEmpty()) { say("مفيش صور أو فيديوهات متسجلة بالتطبيق", true); return; }
        int n = galIdx + d;
        if (n < 0) { say("دي أحدث واحدة", true); return; }
        if (n >= gal.size()) { say("دي آخر واحدة، أقدم حاجة", true); return; }
        galIdx = n;
        showGalItem(true);
    }

    void galOpenExternal() {
        if (gal.isEmpty()) { say("مفيش حاجة تتفتح", true); return; }
        Object[] it = gal.get(galIdx);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType((Uri) it[0], (Boolean) it[1] ? "video/mp4" : "image/jpeg");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) { say("تعذر فتح الملف", true); }
    }

    void galShare() {
        if (gal.isEmpty()) { say("مفيش حاجة تتشارك", true); return; }
        Object[] it = gal.get(galIdx);
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType((Boolean) it[1] ? "video/mp4" : "image/jpeg");
            i.putExtra(Intent.EXTRA_STREAM, (Uri) it[0]);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "مشاركة");
            c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(c);
        } catch (Exception e) { say("تعذرت المشاركة", true); }
    }

    void openGallery() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (galleryOpen) return;
        loadGallery();
        galIdx = 0;
        galleryOpen = true;
        if (galleryView == null) {
            galleryView = new LinearLayout(this);
            galleryView.setOrientation(LinearLayout.VERTICAL);
            galleryView.setBackgroundColor(Color.BLACK);
            galleryView.setPadding(16, 32, 16, 16);
            galInfo = new android.widget.TextView(this);
            galInfo.setTextColor(Color.WHITE);
            galInfo.setTextSize(22);
            galInfo.setFocusable(true);
            galInfo.setContentDescription(null);
            galInfo.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
            galInfo.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo ni) {
                    super.onInitializeAccessibilityNodeInfo(host, ni);
                    ni.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
                    ni.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
                }
                @Override public boolean performAccessibilityAction(View host, int action, Bundle args) {
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { galMove(1); return true; }
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { galMove(-1); return true; }
                    return super.performAccessibilityAction(host, action, args);
                }
            });
            galImg = new android.widget.ImageView(this);
            galImg.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            galImg.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            Button bn = mkButton("التالي، الأقدم", "التالية، الأقدم", v -> galMove(1));
            Button bp = mkButton("السابق، الأحدث", "السابقة، الأحدث", v -> galMove(-1));
            Button bo = mkButton("فتح", "فتح الصورة أو الفيديو للمشاهدة أو التشغيل", v -> galOpenExternal());
            Button bs = mkButton("مشاركة", "مشاركة الصورة أو الفيديو", v -> galShare());
            Button bb = mkButton("رجوع للكاميرا", "رجوع للكاميرا", v -> closeGallery());
            galleryView.addView(galInfo, new LinearLayout.LayoutParams(-1, -2));
            galleryView.addView(galImg, new LinearLayout.LayoutParams(-1, 0, 1f));
            LinearLayout r1 = row(); r1.addView(bp, w1()); r1.addView(bn, w1());
            LinearLayout r2 = row(); r2.addView(bo, w1()); r2.addView(bs, w1());
            galleryView.addView(r1); galleryView.addView(r2); galleryView.addView(bb, new LinearLayout.LayoutParams(-1, -2));
            final android.view.GestureDetector gd = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onFling(android.view.MotionEvent a, android.view.MotionEvent b, float vx, float vy) {
                    if (a == null || b == null) return false;
                    float dx = b.getX() - a.getX();
                    if (Math.abs(dx) > 150 && Math.abs(vx) > Math.abs(vy)) { galMove(dx < 0 ? 1 : -1); return true; }
                    return false;
                }
            });
            galImg.setOnTouchListener((v, ev) -> { gd.onTouchEvent(ev); return true; });
        }
        root.addView(galleryView, new FrameLayout.LayoutParams(-1, -1));
        svPanel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        showGalItem(false);
        say("المعرض. " + (gal.isEmpty() ? "مفيش صور أو فيديوهات متسجلة بالتطبيق" : "في " + gal.size() + " ملف. " + galText()), true);
        galInfo.post(() -> galInfo.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED));
    }

    void closeGallery() {
        if (!galleryOpen) return;
        galleryOpen = false;
        try { root.removeView(galleryView); } catch (Exception e) {}
        svPanel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        lastMsg = "";
        say("رجعت للكاميرا", true);
    }

    @Override public void onBackPressed() {
        if (galleryOpen) { closeGallery(); return; }
        super.onBackPressed();
    }

    // ---------- shutter sound ----------
    // returns true when the sound is in the state the checkbox asks for
    boolean applyShutter() {
        if (camera == null) return true;
        try {
            boolean wantOff = chkShutter.isChecked();
            if (!wantOff) { if (info.canDisableShutterSound) camera.enableShutterSound(true); return true; }
            if (!info.canDisableShutterSound) return false;
            return camera.enableShutterSound(false);
        } catch (Exception e) { return !chkShutter.isChecked(); }
    }

    // ---------- launcher shortcuts (long-press the app icon) ----------
    void setupShortcuts() {
        try {
            android.content.pm.ShortcutManager sm2 = getSystemService(android.content.pm.ShortcutManager.class);
            if (sm2 == null) return;
            List<android.content.pm.ShortcutInfo> l = new ArrayList<>();
            String[][] defs = {{"selfie", "سيلفي", "تصوير سيلفي بتوجيه صوتي"}, {"video", "تصوير فيديو", "بدء تسجيل فيديو"}, {"photo", "صورة عادية", "تصوير صورة عادية بالكاميرا الخلفية"}};
            for (String[] d : defs) {
                Intent it = new Intent(this, MainActivity.class).setAction("com.hassan.murshid.SHORTCUT").putExtra("mode", d[0]);
                l.add(new android.content.pm.ShortcutInfo.Builder(this, d[0]).setShortLabel(d[1]).setLongLabel(d[2]).setIntent(it).build());
            }
            sm2.setDynamicShortcuts(l);
        } catch (Exception e) {}
    }

    void handleShortcutIntent(Intent i) {
        if (i == null || !"com.hassan.murshid.SHORTCUT".equals(i.getAction())) return;
        String m = i.getStringExtra("mode");
        if (m == null) return;
        i.setAction(null);
        pendingShortcut = m; shortcutTries = 0;
        ui.postDelayed(this::runPendingShortcut, 1500);
    }

    void retryShortcut() {
        if (++shortcutTries < 8) ui.postDelayed(this::runPendingShortcut, 1500); else pendingShortcut = null;
    }

    void runPendingShortcut() {
        if (pendingShortcut == null) return;
        if (camera == null || !resumed) { retryShortcut(); return; }
        if (galleryOpen) closeGallery();
        if (recording) { pendingShortcut = null; return; }
        String a = pendingShortcut;
        if (a.equals("selfie")) {
            pendingShortcut = null;
            if (!selfieOn) toggleSelfie(); else say("وضع السيلفي شغال", true);
            return;
        }
        if (selfieOn) { toggleSelfie(); retryShortcut(); return; }
        if (useFront) {
            closeCamera(); useFront = false; prefs.edit().putBoolean("front", false).apply(); openCamera();
            retryShortcut(); return;
        }
        pendingShortcut = null;
        if (a.equals("video")) startVideo(); else startTimer(3);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        handleShortcutIntent(i);
    }

    // ---------- settings ----------
    void refreshSettingsUi() {
        String vn = volMode == 0 ? "زيادة صورة ونقص فيديو" : "الاتنين صورة";
        btnVol.setText("زراير الصوت: " + vn);
        btnVol.setContentDescription("وظيفة زراير الصوت. الآن " + vn + ". اضغط للتغيير");
    }
    void cycleVol() {
        volMode = (volMode + 1) % 2;
        prefs.edit().putInt("vol", volMode).apply();
        refreshSettingsUi();
        say(volMode == 0 ? "زيادة الصوت تصوّر صورة، ونقص الصوت يبدأ أو يوقف فيديو" : "زيادة ونقص الصوت الاتنين بيصوّروا صورة", true);
    }

    // ---------- speech ----------
    boolean headphones() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            for (android.media.AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int t = d.getType();
                if (t == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET || t == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                        || t == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || t == android.media.AudioDeviceInfo.TYPE_USB_HEADSET) return true;
            }
        } catch (Exception e) {}
        return false;
    }
    // while recording video, sound would be captured by the mic: only play tracking sound/speech with headphones (or when allowed)
    boolean recSoundOK() { return !recording || chkRecSound.isChecked() || headphones(); }
    void sayRec(String s) { bypassRec = true; try { say(s, true); } finally { bypassRec = false; } }

    void say(String s, boolean force) {
        if (galleryOpen && !force) return;
        if (recording && !bypassRec && !recSoundOK()) return;
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastSpoken < 2200) return;
        lastSpoken = now;
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am != null && am.isEnabled() && am.isTouchExplorationEnabled()) {
            root.announceForAccessibility(s);
        } else if (ttsReady) {
            tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "m");
        }
    }

    // ---------- permissions / lifecycle ----------
    boolean hasPerms() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sm != null) {
            Sensor g = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE), a = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (g != null) sm.registerListener(this, g, SensorManager.SENSOR_DELAY_GAME);
            if (a != null) sm.registerListener(this, a, SensorManager.SENSOR_DELAY_UI);
        }
        if (oel == null) oel = new android.view.OrientationEventListener(this, SensorManager.SENSOR_DELAY_UI) {
            @Override public void onOrientationChanged(int deg) {
                if (deg == ORIENTATION_UNKNOWN) return;
                deviceRot = ((deg + 45) / 90 % 4) * 90;
            }
        };
        if (oel.canDetectOrientation()) oel.enable();
        if (!hasPerms()) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, REQ_PERM);
        } else if (surfaceReady) {
            openCamera();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (hasPerms()) {
            if (surfaceReady && resumed) openCamera();
        } else {
            say("لازم تسمح للتطبيق بالكاميرا والميكروفون عشان يشتغل", true);
        }
    }

    @Override protected void onPause() {
        resumed = false;
        if (oel != null) oel.disable();
        if (sm != null) sm.unregisterListener(this);
        if (recording) stopVideo(false);
        closeCamera();
        super.onPause();
    }

    @Override protected void onDestroy() {
        trackOn = false;
        try { if (installReceiver != null) unregisterReceiver(installReceiver); } catch (Exception e) {}
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }

    @Override public void surfaceCreated(SurfaceHolder h) { surfaceReady = true; if (resumed && hasPerms()) openCamera(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {}
    @Override public void surfaceDestroyed(SurfaceHolder h) { surfaceReady = false; closeCamera(); }

    // ---------- camera ----------
    void openCamera() {
        if (camera != null) return;
        try {
            int n = Camera.getNumberOfCameras();
            camId = -1;
            int want = useFront ? Camera.CameraInfo.CAMERA_FACING_FRONT : Camera.CameraInfo.CAMERA_FACING_BACK;
            for (int i = 0; i < n; i++) {
                Camera.getCameraInfo(i, info);
                if (info.facing == want) { camId = i; break; }
            }
            if (camId < 0) { say("الكاميرا دي مش موجودة في الموبايل", true); useFront = !useFront; return; }
            Camera.getCameraInfo(camId, info);
            camera = Camera.open(camId);
            Camera.Parameters p = camera.getParameters();

            CamcorderProfile prof = videoProfile();
            Camera.Size ps = pickPreview(p, prof);
            p.setPreviewSize(ps.width, ps.height);
            previewW = ps.width; previewH = ps.height;
            Camera.Size pic = pickPicture(p, ps);
            if (pic != null) p.setPictureSize(pic.width, pic.height);
            List<String> fm = p.getSupportedFocusModes();
            if (fm != null && fm.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            p.setRotation(info.orientation % 360);
            boolean flashOk = p.getSupportedFlashModes() != null && p.getSupportedFlashModes().contains(Camera.Parameters.FLASH_MODE_TORCH);
            chkFlash.setEnabled(flashOk);
            boolean autoFlashOk = p.getSupportedFlashModes() != null && p.getSupportedFlashModes().contains(Camera.Parameters.FLASH_MODE_AUTO);
            chkAutoFlash.setEnabled(autoFlashOk);
            if (flashOk && chkFlash.isChecked()) p.setFlashMode(Camera.Parameters.FLASH_MODE_TORCH);
            else if (autoFlashOk && chkAutoFlash.isChecked()) p.setFlashMode(Camera.Parameters.FLASH_MODE_AUTO);
            if (p.isZoomSupported()) { int mz = p.getMaxZoom(); p.setZoom(Math.min(mz, zoomStep * Math.max(1, mz / 5))); }
            camera.setParameters(p);
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
            int sw = root.getWidth();
            if (sw > 0) {
                lp = new FrameLayout.LayoutParams(sw, (int) (sw * (double) ps.width / ps.height), Gravity.TOP);
                surface.setLayoutParams(lp);
            }

            int sz = previewW * previewH * 3 / 2;
            buf1 = new byte[sz]; buf2 = new byte[sz];
            camera.addCallbackBuffer(buf1);
            camera.addCallbackBuffer(buf2);
            camera.setPreviewCallbackWithBuffer(previewCb);
            camera.startPreview();

            hwFaces = p.getMaxNumDetectedFaces() > 0;
            if (hwFaces) {
                camera.setFaceDetectionListener((faces, c) -> {
                    List<float[]> l = new ArrayList<>();
                    if (faces != null) for (Camera.Face f : faces) {
                        if (f.score < 30) continue;
                        float cx = (f.rect.centerX() + 1000f) / 2000f;
                        float cy = (f.rect.centerY() + 1000f) / 2000f;
                        float w = f.rect.width() / 2000f;
                        float h = f.rect.height() / 2000f;
                        l.add(new float[]{cx, cy, w, h});
                    }
                    hwFaceList = l;
                    hwFaceTime = SystemClock.elapsedRealtime();
                });
                try { camera.startFaceDetection(); } catch (Exception e) { hwFaces = false; }
            }
            btnSwitch.setText(useFront ? "تبديل الكاميرا: الأمامية" : "تبديل الكاميرا: الخلفية");
            btnSwitch.setContentDescription("تبديل الكاميرا بين الخلفية والأمامية. الآن " + (useFront ? "الأمامية" : "الخلفية"));
            lastMsg = ""; noFaceCount = 0; okCount = 0;
            applyShutter();
        } catch (Exception e) {
            closeCamera();
            say("تعذر فتح الكاميرا", true);
        }
    }

    // rotation tag for saved photos/videos: follows how the phone is actually held
    int captureRotation() {
        if (useFront) return (info.orientation + deviceRot) % 360;
        return (info.orientation - deviceRot + 360) % 360;
    }

    void closeCamera() {
        if (camera != null) {
            try { camera.setPreviewCallbackWithBuffer(null); } catch (Exception e) {}
            try { camera.setFaceDetectionListener(null); camera.stopFaceDetection(); } catch (Exception e) {}
            try { camera.stopPreview(); } catch (Exception e) {}
            try { camera.release(); } catch (Exception e) {}
            camera = null;
        }
    }

    CamcorderProfile videoProfile() {
        if (CamcorderProfile.hasProfile(camId, CamcorderProfile.QUALITY_720P)) return CamcorderProfile.get(camId, CamcorderProfile.QUALITY_720P);
        return CamcorderProfile.get(camId, CamcorderProfile.QUALITY_HIGH);
    }

    Camera.Size pickPreview(Camera.Parameters p, CamcorderProfile prof) {
        List<Camera.Size> l = p.getSupportedPreviewSizes();
        if (prof != null) for (Camera.Size s : l) if (s.width == prof.videoFrameWidth && s.height == prof.videoFrameHeight) return s;
        Camera.Size best = null;
        for (Camera.Size s : l) {
            if (Math.abs(s.width / (double) s.height - 16.0 / 9) < 0.03 && s.width <= 1280) {
                if (best == null || s.width > best.width) best = s;
            }
        }
        if (best != null) return best;
        for (Camera.Size s : l) if (s.width <= 1280 && (best == null || s.width > best.width)) best = s;
        return best != null ? best : l.get(0);
    }

    Camera.Size pickPicture(Camera.Parameters p, Camera.Size ps) {
        double ratio = ps.width / (double) ps.height;
        Camera.Size best = null;
        for (Camera.Size s : p.getSupportedPictureSizes()) {
            if (Math.abs(s.width / (double) s.height - ratio) < 0.03 && (long) s.width * s.height <= 12_000_000L) {
                if (best == null || (long) s.width * s.height > (long) best.width * best.height) best = s;
            }
        }
        return best;
    }

    void applyFlash(boolean on) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            List<String> m = p.getSupportedFlashModes();
            if (m == null || !m.contains(Camera.Parameters.FLASH_MODE_TORCH)) { say("الفلاش مش متاح في الكاميرا دي", true); return; }
            if (!on && chkAutoFlash.isChecked() && m.contains(Camera.Parameters.FLASH_MODE_AUTO)) p.setFlashMode(Camera.Parameters.FLASH_MODE_AUTO);
            else p.setFlashMode(on ? Camera.Parameters.FLASH_MODE_TORCH : Camera.Parameters.FLASH_MODE_OFF);
            camera.setParameters(p);
        } catch (Exception e) { say("تعذر تغيير الفلاش", true); }
    }

    void applyAutoFlash(boolean on) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            List<String> m = p.getSupportedFlashModes();
            if (m == null || !m.contains(Camera.Parameters.FLASH_MODE_AUTO)) { if (on) say("الفلاش التلقائي مش متاح في الكاميرا دي", true); return; }
            if (chkFlash.isChecked()) return; // the manual torch wins while it is on
            p.setFlashMode(on ? Camera.Parameters.FLASH_MODE_AUTO : Camera.Parameters.FLASH_MODE_OFF);
            camera.setParameters(p);
        } catch (Exception e) { say("تعذر تغيير الفلاش", true); }
    }

    void setZoomIdx(int n) throws Exception {
        Camera.Parameters p = camera.getParameters();
        int mz = p.getMaxZoom();
        n = Math.max(0, Math.min(mz, n));
        p.setZoom(n);
        camera.setParameters(p);
        zoomStep = Math.min(5, Math.round(n / (float) Math.max(1, mz / 5)));
        lastZoomAt = SystemClock.elapsedRealtime();
        lastMsg = ""; okCount = 0;
    }

    void toggleAutoZoom() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        try {
            if (!camera.getParameters().isZoomSupported()) { say("التقريب مش متاح على الكاميرا دي", true); return; }
        } catch (Exception e) { say("تعذر تشغيل التقريب التلقائي", true); return; }
        autoZoomOn = !autoZoomOn;
        btnAutoZoom.setText(autoZoomOn ? "التقريب التلقائي: شغال" : "التقريب التلقائي: مقفول");
        btnAutoZoom.setContentDescription("التقريب التلقائي على الوش. الآن " + (autoZoomOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
        if (autoZoomOn) {
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            clearMotion();
            chkGuide.setChecked(true);
            if (!chkAuto.isChecked()) chkAuto.setChecked(true);
            lastMsg = ""; okCount = 0; noFaceCount = 0;
            say("التقريب التلقائي شغال. هقرّب على الوش لوحدي، وبعدين أقول تمام جاهز وأصور", true);
        } else {
            try { setZoomIdx(0); } catch (Exception e) {}
            say("التقريب التلقائي اتقفل. رجّعت التقريب للوضع العادي", true);
        }
    }

    void toggleTrack() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        trackOn = !trackOn;
        if (trackOn) clearMotion();
        updateTrackUi();
        if (trackOn) {
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            chkGuide.setChecked(true);
            lastMsg = ""; okCount = 0; noFaceCount = 0; wasFace = false;
            say("التتبع الحي شغال. هسمعك صوت بيتحرك مع الوش: لو الوش ناحية الشمال الصوت في السماعة الشمال، ولو فوق النغمة أعلى. لما الوش يبقى في النص هقولك تمام. استخدم سماعة لو تقدر", true);
        } else {
            say("التتبع الحي اتقفل", true);
        }
    }

    void updateTrackUi() {
        btnTrack.setText(trackOn ? "التتبع الحي: شغال" : "التتبع الحي: مقفول");
        btnTrack.setContentDescription("التتبع الحي للوش. الآن " + (trackOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    void clearTrack() { if (trackOn) { trackOn = false; updateTrackUi(); } }
    void clearMotion() { if (motionOn) { motionOn = false; prevLum = null; updateMotionUi(); } }

    void toggleMotion() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        motionOn = !motionOn;
        if (motionOn) {
            clearTrack();
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            chkGuide.setChecked(true);
            prevLum = null; motFound = false; motTooBig = false; wasFace = false; lastMsg = ""; noFaceCount = 0; okCount = 0;
            say("تتبع هدف متحرك شغال. وجّه الكاميرا لحاجة بتتحرك، شخص ماشي أو حيوان، وهتابعها وأقولك مكانها، وبصوت بيتحرك معاها زي التتبع الحي. لو وش ظهر هتابع الوش. لازم الحاجة تفضل بتتحرك، لو وقفت خالص هقولك مفيش حركة", true);
        } else {
            say("تتبع الهدف المتحرك اتقفل", true);
        }
        updateMotionUi();
    }

    void updateMotionUi() {
        btnMotion.setText(motionOn ? "تتبع هدف متحرك: شغال" : "تتبع هدف متحرك: مقفول");
        btnMotion.setContentDescription("تتبع هدف متحرك زي شخص ماشي أو حيوان. الآن " + (motionOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    void toggleAutoVid() {
        autoVidOn = !autoVidOn;
        prefs.edit().putBoolean("autovid", autoVidOn).apply();
        updateAutoVidUi();
        if (autoVidOn) { chkGuide.setChecked(true); lastMsg = ""; okCount = 0; }
        say(autoVidOn ? "تسجيل الفيديو التلقائي شغال. لما الكادر يتظبط والموبايل يثبت هعلن وأعد تلاتة وأبدأ التسجيل لوحدي. التسجيل مش بيقف لوحده: وقّفه بزرار إيقاف التسجيل أو زرار الصوت" : "تسجيل الفيديو التلقائي اتقفل", true);
    }

    void updateAutoVidUi() {
        btnAutoVid.setText(autoVidOn ? "تسجيل فيديو تلقائي: شغال" : "تسجيل فيديو تلقائي: مقفول");
        btnAutoVid.setContentDescription("تسجيل فيديو تلقائي لما الكادر يتظبط والموبايل يثبت. الآن " + (autoVidOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    // automatic video: announce, count down from three, wait for steadiness, then start recording
    void autoVidStart() {
        if (countdownRunning || recording || camera == null) return;
        if (SystemClock.elapsedRealtime() < autoVidCooldownUntil) return;
        autoVidCooldownUntil = SystemClock.elapsedRealtime() + 15000;
        countdownRunning = true;
        say("الكادر مظبوط وثابت، هبدأ تسجيل فيديو بعد تلاتة", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) startVidWhenSteady(); else countdownRunning = false; }, 3500);
    }

    void startVidWhenSteady() {
        if (!countdownRunning || camera == null || recording) { countdownRunning = false; return; }
        if (shakeLevel <= 0.35f) { countdownRunning = false; toggleVideo(); return; }
        say("ثبّت إيدك", true);
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null || recording) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 7000;
                if (shakeLevel <= 0.3f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 3) { countdownRunning = false; toggleVideo(); return; }
                if (timeout) { countdownRunning = false; say("الموبايل لسه بيهتز، هحاول تاني لما الكادر يتظبط", true); return; }
                if (SystemClock.elapsedRealtime() - lastSpoken > 3500) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    // appearance trigger shared by the photo and video auto modes: fires once when a face shows up after the frame was empty for a while
    void appearanceTick(List<float[]> faces) {
        if (camera == null) return;
        long nowAF = SystemClock.elapsedRealtime();
        if (!faces.isEmpty()) {
            if (!hadFace && nowAF - faceLostAt >= 2500 && !countdownRunning && !recording) {
                if (chkAutoVidFace.isChecked() && nowAF >= autoVidFaceCooldownUntil) {
                    autoVidFaceCooldownUntil = nowAF + 15000;
                    autoVidFaceStart();
                } else if (chkAutoFace.isChecked() && nowAF >= autoFaceCooldownUntil) {
                    autoFaceCooldownUntil = nowAF + 12000;
                    autoFaceShot();
                }
            }
            hadFace = true;
        } else if (hadFace) {
            hadFace = false; faceLostAt = nowAF;
        }
    }

    // auto-start video when a person appears: announce, count down from three, wait for steadiness, start recording
    void autoVidFaceStart() {
        if (countdownRunning || recording || camera == null) return;
        countdownRunning = true;
        say("ظهر شخص في الكادر، هبدأ تسجيل فيديو بعد تلاتة", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) startVidWhenSteady(); else countdownRunning = false; }, 3500);
    }

    // auto capture on person appearing: announce, count down from three, wait for steadiness, shoot
    void autoFaceShot() {
        if (countdownRunning || recording || camera == null) return;
        countdownRunning = true;
        say("ظهر شخص في الكادر، هصور بعد تلاتة، ثبّت", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) shootWhenSteady(); }, 3500);
    }

    void toggleNight() {
        nightOn = !nightOn;
        prefs.edit().putBoolean("night", nightOn).apply();
        updateNightUi();
        say(nightOn ? "وضع الليل شغال. في الإضاءة الضعيفة هقولك ثبّت إيدك وأستنى الموبايل يهدى قبل ما أصور" : "وضع الليل اتقفل", true);
    }

    void updateNightUi() {
        btnNight.setText(nightOn ? "وضع الليل: شغال" : "وضع الليل: مقفول");
        btnNight.setContentDescription("وضع الليل. في الإضاءة الضعيفة يستنى الموبايل يثبت قبل التصوير. الآن " + (nightOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    // night mode: stricter steadiness wait before the shot in low light
    void shootWhenSteadyNight() {
        if (shakeLevel <= 0.22f) { countdownRunning = false; shootNow(); return; }
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 12000;
                if (shakeLevel <= 0.2f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 4 || timeout) {
                    say("تمام، بصور", true);
                    ui.postDelayed(() -> { countdownRunning = false; shootNow(); }, 400);
                    return;
                }
                if (SystemClock.elapsedRealtime() - lastSpoken > 4000) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    // stereo beep: pan = where the face is horizontally, pitch = how high it is, centred = double high-low chime
    void trackBeep(float cx, float cy, boolean centred) {
        long now = SystemClock.elapsedRealtime();
        if (beepBusy || now - lastBeep < 600) return;
        lastBeep = now; beepBusy = true;
        final float pan = Math.max(-1f, Math.min(1f, (cx - 0.5f) * 3f));
        final float freq = centred ? 880f : 440f + (0.5f - cy) * 900f;
        final boolean ctr = centred;
        new Thread(() -> {
            AudioTrack at = null;
            try {
                int sr = 22050, n = sr * (ctr ? 260 : 110) / 1000;
                short[] d = new short[n * 2];
                float lg = pan <= 0 ? 1f : 1f - pan, rg = pan >= 0 ? 1f : 1f + pan;
                if (ctr) { lg = 1f; rg = 1f; }
                for (int i = 0; i < n; i++) {
                    float f = ctr ? (i < n / 2 ? 880f : 1175f) : freq;
                    float env = Math.min(1f, Math.min(i, n - i) / (sr * 0.008f));
                    short v = (short) (Math.sin(2 * Math.PI * f * i / sr) * 9000 * env);
                    d[2 * i] = (short) (v * lg); d[2 * i + 1] = (short) (v * rg);
                }
                at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, d.length * 2, AudioTrack.MODE_STATIC);
                at.write(d, 0, d.length);
                at.play();
                Thread.sleep(n * 1000L / sr + 40);
            } catch (Exception e) {
            } finally { try { if (at != null) { at.stop(); at.release(); } } catch (Exception e) {} beepBusy = false; }
        }).start();
    }

    // vibration rhythm: far = one slow tick, closer = two ticks, near = fast triple, centred = long steady buzz
    void trackVibe(float cx, float cy, boolean centred) {
        if (!chkVib.isChecked()) return;
        long now = SystemClock.elapsedRealtime();
        float d = Math.max(Math.abs(cx - 0.5f), Math.abs(cy - 0.44f) * 0.8f);
        long gap; long[] pat;
        if (centred) { gap = 1100; pat = new long[]{0, 600}; }
        else if (d < 0.14f) { gap = 600; pat = new long[]{0, 35, 60, 35, 60, 35}; }
        else if (d < 0.25f) { gap = 900; pat = new long[]{0, 40, 90, 40}; }
        else { gap = 1300; pat = new long[]{0, 60}; }
        if (now - lastVib < gap) return;
        lastVib = now;
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createWaveform(pat, -1));
        } catch (Exception e) {}
    }

    String amount(float err) { float a = Math.abs(err); return a < 0.12f ? " شوية صغيرة" : a < 0.25f ? "" : " كتير"; }

    // returns true when it changed the zoom (or is waiting for it to settle), so guidance should skip this round
    boolean autoZoomTick() {
        if (camera == null || recording || countdownRunning || sceneMode) return false;
        long now = SystemClock.elapsedRealtime();
        if (now - lastZoomAt < 1400) return true;
        try {
            Camera.Parameters p = camera.getParameters();
            if (!p.isZoomSupported()) return false;
            int mz = p.getMaxZoom(), cur = p.getZoom();
            List<Integer> zr = p.getZoomRatios();
            int step = Math.max(1, mz / 10);
            int cap = mz;
            if (zr != null) { cap = 0; for (int i = 0; i < zr.size(); i++) if (zr.get(i) <= 300) cap = i; }
            if (lastFaces.isEmpty()) {
                if (noFaceCount >= 3 && cur > 0) { setZoomIdx(cur - step * 2); say("بوسّع الكادر عشان ألاقي الوش", false); return true; }
                return false;
            }
            float l = 9, r = -9, t = 9, b = -9;
            for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
            float w = r - l;
            if (trackOn && (Math.abs((l + r) / 2 - 0.5f) > 0.12f || Math.abs((t + b) / 2 - 0.45f) > 0.18f)) return false;
            if (w < 0.28f && cur < cap) {
                int nxt = Math.min(cap, cur + step);
                float ratio = zr != null ? zr.get(nxt) / (float) zr.get(cur) : 1.2f;
                boolean fits = 0.5f + (l - 0.5f) * ratio >= 0.04f && 0.5f + (r - 0.5f) * ratio <= 0.96f
                        && 0.5f + (t - 0.5f) * ratio >= 0.03f && 0.5f + (b - 0.5f) * ratio <= 0.97f;
                if (fits) { setZoomIdx(nxt); say("بقرّب على الوش", false); return true; }
            } else if (w > 0.7f && cur > 0) {
                setZoomIdx(cur - step); say("بوسّع الكادر شوية", false); return true;
            }
        } catch (Exception e) {}
        return false;
    }

    void toggleGroup() {
        groupOn = !groupOn;
        if (groupOn) clearMotion();
        if (groupOn && sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
        btnGroup.setText(groupOn ? "وضع الصورة الجماعية: شغال" : "وضع الصورة الجماعية: مقفول");
        btnGroup.setContentDescription("وضع الصورة الجماعية. الآن " + (groupOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
        lastMsg = ""; noFaceCount = 0; okCount = 0;
        say(groupOn ? "وضع الصورة الجماعية شغال. هقولك لما الكل يبقى في الكادر، أو مين مقطوع من أنهي ناحية" : "وضع الصورة الجماعية اتقفل", true);
    }

    String groupMessage() {
        int n = lastFaces.size();
        if (n == 0) return "مفيش وشوش في الكادر";
        float l = 9, r = -9, t = 9, b = -9;
        for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
        boolean cutL = l < 0.03f, cutR = r > 0.97f;
        if (cutL && cutR) return "في ناس مقطوعين من الناحيتين، ابعد الموبايل شوية";
        if (cutL) return "في حد مقطوع من ناحية الشمال، حرّك الموبايل ناحية الشمال";
        if (cutR) return "في حد مقطوع من ناحية اليمين، حرّك الموبايل ناحية اليمين";
        if (t < 0.02f) return "في حد مقطوع من فوق، ارفع الموبايل لفوق شوية";
        if (b > 0.98f) return "في حد مقطوع من تحت، نزّل الموبايل شوية";
        if (r - l < 0.25f) return "قرّب الموبايل شوية";
        return null;
    }

    void toggleSelfie() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        selfieOn = !selfieOn;
        if (selfieOn) {
            selfiePrevFront = useFront;
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            clearMotion();
            if (!useFront) { closeCamera(); useFront = true; prefs.edit().putBoolean("front", true).apply(); openCamera(); }
            chkGuide.setChecked(true);
            chkAuto.setOnCheckedChangeListener(null);
            chkAuto.setChecked(true);
            chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
            btnSelfie.setText("وضع السيلفي: شغال");
            btnSelfie.setContentDescription("وضع السيلفي. الآن شغال. اضغط لإيقافه");
            lastMsg = ""; noFaceCount = 0; okCount = 0;
            say("وضع السيلفي شغال. الكاميرا الأمامية. هوجهك لحد ما وشك يتظبط، وبعدين هعد تلاتة وأصور", true);
        } else {
            chkAuto.setOnCheckedChangeListener(null);
            chkAuto.setChecked(false);
            chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
            prefs.edit().putBoolean("auto", false).apply();
            if (!selfiePrevFront) { closeCamera(); useFront = false; prefs.edit().putBoolean("front", false).apply(); openCamera(); }
            btnSelfie.setText("وضع السيلفي: مقفول");
            btnSelfie.setContentDescription("وضع السيلفي. الآن مقفول. اضغط لتشغيله");
            say("وضع السيلفي اتقفل", true);
        }
    }

    // shake check before the shot: say hold steady, wait until the hand is still, say OK, shoot
    void shootWhenSteady() {
        if (shakeLevel <= 0.35f) { countdownRunning = false; shootNow(); return; }
        say("ثبّت إيدك", true);
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 7000;
                if (shakeLevel <= 0.3f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 3 || timeout) {
                    say("تمام", true);
                    ui.postDelayed(() -> { countdownRunning = false; shootNow(); }, 500);
                    return;
                }
                if (SystemClock.elapsedRealtime() - lastSpoken > 3500) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    void switchCamera() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (selfieOn) { selfieOn = false; btnSelfie.setText("وضع السيلفي: مقفول"); btnSelfie.setContentDescription("وضع السيلفي. الآن مقفول. اضغط لتشغيله"); }
        closeCamera();
        useFront = !useFront;
        prefs.edit().putBoolean("front", useFront).apply();
        openCamera();
        say(useFront ? "الكاميرا الأمامية" : "الكاميرا الخلفية", true);
    }

    // ---------- shooting ----------
    @Override public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_VOLUME_UP) { if (e.getRepeatCount() == 0) takePhoto(); return true; }
        if (code == KeyEvent.KEYCODE_VOLUME_DOWN) { if (e.getRepeatCount() == 0) { if (volMode == 1) takePhoto(); else toggleVideo(); } return true; }
        return super.onKeyDown(code, e);
    }
    @Override public boolean onKeyUp(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) return true;
        return super.onKeyUp(code, e);
    }

    void takePhoto() {
        if (nightOn && camera != null && !recording && !countdownRunning && lastMean < 60) {
            countdownRunning = true;
            say("إضاءة ضعيفة. ثبّت إيدك كويس، هصور أول ما الموبايل يهدى", true);
            shootWhenSteadyNight();
            return;
        }
        shootNow();
    }
    void shootNow() { retryN = 0; bestData = null; bestScore = -1; burstN = 0; takePhotoOnce(); }

    // quality: {mean brightness, sharpness (variance of Laplacian on ~600px gray image)}
    float[] photoQuality(byte[] d) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        int ss = 1; while (Math.max(o.outWidth, o.outHeight) / ss > 1300) ss *= 2;
        o = new android.graphics.BitmapFactory.Options(); o.inSampleSize = ss;
        Bitmap bm = android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        if (bm == null) return new float[]{128, 999};
        int w = bm.getWidth(), h = bm.getHeight();
        int[] px = new int[w * h];
        bm.getPixels(px, 0, w, 0, 0, w, h);
        bm.recycle();
        float[] g = new float[w * h];
        double sum = 0;
        for (int i = 0; i < px.length; i++) { int c = px[i]; g[i] = 0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255); sum += g[i]; }
        double ls = 0, ls2 = 0; long n = 0;
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) {
            int i = y * w + x;
            double l = 4 * g[i] - g[i - 1] - g[i + 1] - g[i - w] - g[i + w];
            ls += l; ls2 += l * l; n++;
        }
        double var = n > 0 ? ls2 / n - (ls / n) * (ls / n) : 999;
        // scale by size so the number does not depend on the photo resolution
        float sharp = (float) (var * (1300f / Math.max(w, h)) * 0.5f);
        return new float[]{(float) (sum / (w * h)), sharp};
    }

    void takePhotoOnce() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        try {
            try { Camera.Parameters cp = camera.getParameters(); cp.setRotation(captureRotation()); camera.setParameters(cp); } catch (Exception e) {}
            camera.takePicture(null, null, (data, c) -> {
                try { c.startPreview(); } catch (Exception e) {}
                try { if (hwFaces) c.startFaceDetection(); } catch (Exception e) {}
                try { c.setPreviewCallbackWithBuffer(previewCb); c.addCallbackBuffer(buf1); c.addCallbackBuffer(buf2); } catch (Exception e) {}
                if (chkBurst.isChecked()) {
                    float[] bq;
                    try { bq = photoQuality(data); } catch (Throwable t) { bq = new float[]{128, 999}; }
                    float bscore = bq[1] * (bq[0] < 45 || bq[0] > 225 ? 0.3f : 1f);
                    if (bscore > bestScore) { bestScore = bscore; bestData = data; }
                    burstN++;
                    if (burstN < 3) {
                        ui.postDelayed(() -> { if (camera != null && !recording) takePhotoOnce(); }, 600);
                    } else {
                        boolean ok = savePhoto(bestData != null ? bestData : data);
                        burstN = 0; bestData = null; bestScore = -1;
                        say(ok ? "صورت تلات لقطات وحفظت الأوضح فيهم" : "فشل حفظ الصورة", true);
                    }
                    return;
                }
                if (!chkCheck.isChecked()) {
                    boolean ok = savePhoto(data);
                    say(ok ? "تم التقاط الصورة وحفظها" : "فشل حفظ الصورة", true);
                    return;
                }
                float[] q;
                try { q = photoQuality(data); } catch (Throwable t) { q = new float[]{128, 999}; }
                String bad = q[0] < 45 ? "مظلمة" : q[0] > 225 ? "مضيئة أوي" : q[1] < 25 ? "مهزوزة أو مش واضحة" : null;
                float score = q[1] * (q[0] < 45 || q[0] > 225 ? 0.3f : 1f);
                if (score > bestScore) { bestScore = score; bestData = data; }
                if (bad == null) {
                    boolean ok = savePhoto(data);
                    retryN = 0; bestData = null; bestScore = -1;
                    say(ok ? "الصورة كويسة وواضحة، واتحفظت" : "فشل حفظ الصورة", true);
                } else if (retryN < 2) {
                    retryN++;
                    say("الصورة " + bad + ". هصور تاني، ثبّت إيدك" + (q[0] < 45 ? " وزوّد النور" : ""), true);
                    ui.postDelayed(() -> { if (camera != null && !recording) takePhotoOnce(); }, 2500);
                } else {
                    boolean ok = savePhoto(bestData != null ? bestData : data);
                    retryN = 0; bestData = null; bestScore = -1;
                    say("صورت تلات مرات والصورة لسه " + bad + ". حفظت أحسن واحدة" + (ok ? "" : " بس فشل الحفظ"), true);
                }
            });
        } catch (Exception e) { say("تعذر التقاط الصورة", true); }
    }

    boolean savePhoto(byte[] data) {
        try {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            String name = "Photoblind_" + System.currentTimeMillis() + ".jpg";
            v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Photoblind");
            Uri u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            OutputStream os = cr.openOutputStream(u);
            os.write(data); os.close();
            lastMedia = u; lastMediaType = "image/jpeg";
            markSelfie(name);
            return true;
        } catch (Exception e) { return false; }
    }

    void toggleVideo() {
        if (recording) stopVideo(true); else startVideo();
    }

    void startVideo() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            if (dir != null && !dir.exists()) dir.mkdirs();
            videoFile = new File(dir, "Photoblind_" + System.currentTimeMillis() + ".mp4");
            markSelfie(videoFile.getName());
            camera.unlock();
            recorder = new MediaRecorder();
            recorder.setCamera(camera);
            recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            recorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);
            recorder.setProfile(videoProfile());
            recorder.setOutputFile(videoFile.getAbsolutePath());
            recorder.setOrientationHint(captureRotation());
            recorder.setPreviewDisplay(holder.getSurface());
            recorder.prepare();
            recorder.start();
            recording = true;
            recSeconds = 0; lowAmpCount = 0; lastMicWarn = 0;
            ui.postDelayed(recTick, 1000);
            btnVideo.setText("إيقاف التسجيل");
            btnVideo.setContentDescription("إيقاف تسجيل الفيديو");
            sayRec(trackOn ? (recSoundOK() ? "بدأ التسجيل، التتبع الحي شغال" : "بدأ التسجيل، التتبع الحي بالاهتزاز بس") : "بدأ التسجيل");
            trackWarned = false;
        } catch (Exception e) {
            cleanupRecorder(true);
            try { camera.lock(); } catch (Exception x) {}
            say("تعذر بدء التسجيل", true);
        }
    }

    void stopVideo(boolean announce) {
        autoVidCooldownUntil = SystemClock.elapsedRealtime() + 30000;
        autoVidFaceCooldownUntil = SystemClock.elapsedRealtime() + 30000;
        boolean ok = true;
        ui.removeCallbacks(recTick);
        try { recorder.stop(); } catch (RuntimeException e) { ok = false; }
        try { recorder.reset(); recorder.release(); } catch (Exception e) {}
        recorder = null;
        final File f = videoFile;
        videoFile = null;
        recording = false;
        btnVideo.setText("بدء تسجيل فيديو");
        btnVideo.setContentDescription("بدء تسجيل فيديو");
        closeCamera();
        if (resumed && surfaceReady) openCamera();
        if (!ok || f == null) {
            if (f != null) f.delete();
            if (announce) say("التسجيل كان قصير جدا ولم يُحفظ", true);
            return;
        }
        if (announce) say(trackWarned ? "جاري حفظ الفيديو. التتبع مكانش شغال أثناء التسجيل على التليفون ده" : "جاري حفظ الفيديو", true);
        new Thread(() -> finishVideo(f, announce)).start();
    }

    // verify the finished file, then publish it to the gallery in one piece
    void finishVideo(File f, boolean announce) {
        long durMs = 0;
        try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(f.getAbsolutePath());
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String hv = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO);
            r.release();
            durMs = d == null ? 0 : Long.parseLong(d);
            if (!"yes".equals(hv)) durMs = 0;
        } catch (Exception e) { durMs = 0; }
        if (durMs < 300 || f.length() < 2000) {
            f.delete();
            if (announce) ui.post(() -> say("الفيديو ما اتسجلش صح ولم يُحفظ", true));
            return;
        }
        Uri u = null;
        boolean ok = false;
        try {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.Video.Media.DISPLAY_NAME, f.getName());
            v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            v.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Photoblind");
            v.put(MediaStore.Video.Media.IS_PENDING, 1);
            u = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
            ParcelFileDescriptor pfd = cr.openFileDescriptor(u, "w");
            java.io.FileOutputStream os = new java.io.FileOutputStream(pfd.getFileDescriptor());
            FileInputStream is = new FileInputStream(f);
            byte[] b = new byte[64 * 1024];
            int n;
            long total = 0;
            while ((n = is.read(b)) > 0) { os.write(b, 0, n); total += n; }
            os.flush();
            try { pfd.getFileDescriptor().sync(); } catch (Exception e) {}
            os.close(); is.close(); pfd.close();
            ok = total == f.length();
            ContentValues v2 = new ContentValues();
            v2.put(MediaStore.Video.Media.IS_PENDING, 0);
            cr.update(u, v2, null, null);
        } catch (Exception e) { ok = false; }
        if (ok) {
            f.delete();
            lastMedia = u; lastMediaType = "video/mp4";
            final long sec = durMs / 1000;
            if (announce) ui.post(() -> say("تم حفظ الفيديو كامل، مدته " + sec + " ثانية", true));
        } else {
            try { if (u != null) getContentResolver().delete(u, null, null); } catch (Exception e) {}
            if (announce) ui.post(() -> say("فشل حفظ الفيديو في المعرض، النسخة محفوظة جوه التطبيق", true));
        }
    }

    void cleanupRecorder(boolean delete) {
        try { if (recorder != null) { recorder.reset(); recorder.release(); } } catch (Exception e) {}
        recorder = null;
        if (delete && videoFile != null) { videoFile.delete(); }
        videoFile = null;
    }

    void shareLast() {
        if (lastMedia == null) { say("مفيش صورة أو فيديو اتحفظ في الجلسة دي", true); return; }
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(lastMediaType);
            i.putExtra(Intent.EXTRA_STREAM, lastMedia);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "مشاركة");
            c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(c);
        } catch (Exception e) { say("تعذرت المشاركة", true); }
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            gyroSum += (float) Math.sqrt(e.values[0]*e.values[0] + e.values[1]*e.values[1] + e.values[2]*e.values[2]);
            gyroN++;
            shakeLevel = 0.9f * shakeLevel + 0.1f * (float) Math.sqrt(e.values[0]*e.values[0] + e.values[1]*e.values[1] + e.values[2]*e.values[2]);
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            gAx = 0.8f * gAx + 0.2f * e.values[0];
            gAy = 0.8f * gAy + 0.2f * e.values[1];
        }
    }
    @Override public void onAccuracyChanged(Sensor s, int a) {}

    void switchMode() {
        sceneMode = !sceneMode;
        if (sceneMode) clearMotion();
        prefs.edit().putBoolean("scene", sceneMode).apply();
        updateModeUi();
        lastMsg = ""; noFaceCount = 0;
        say(sceneMode ? "وضع المشهد. هوجهك في الإضاءة وثبات الموبايل" : "وضع أنا. هوجهك في الوجه والزاوية", true);
    }

    void updateModeUi() {
        String t = sceneMode ? "الوضع: مشهد (إضاءة وثبات)" : "الوضع: أنا (وجه وزاوية)";
        btnMode.setText(t);
        btnMode.setContentDescription("تبديل الوضع. الآن " + (sceneMode ? "وضع مشهد، توجيه الإضاءة والثبات" : "وضع أنا، توجيه الوجه والزاوية"));
    }

    // tilt: null if upright. The phone leans left when roll > 0, so say which way to tilt it back.
    String tiltMessage() {
        if (Math.abs(gAy) < 5) return null;
        double roll = Math.toDegrees(Math.atan2(gAx, gAy));
        if (roll > 8) return "الموبايل مايل شمال، ميّله يمين شوية";
        if (roll < -8) return "الموبايل مايل يمين، ميّله شمال شوية";
        return null;
    }

    String posWord(float x) { return x < 0.4f ? "ناحية الشمال" : (x > 0.6f ? "ناحية اليمين" : "في النص"); }

    String facesDescription() {
        int n = lastFaces.size();
        if (n == 0) return "مفيش وش في الكادر";
        if (n == 1) return "في وش واحد " + posWord(lastFaces.get(0)[0]);
        List<float[]> sorted = new ArrayList<>(lastFaces);
        java.util.Collections.sort(sorted, (a, b) -> Float.compare(a[0], b[0]));
        StringBuilder sb = new StringBuilder(n == 2 ? "في وشين: " : "في " + n + " وشوش: ");
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) sb.append("، ");
            sb.append(posWord(sorted.get(i)[0]));
        }
        return sb.toString();
    }

    // scene mode: steadiness + tilt + light
    String sceneMessage() {
        float shake = gyroN > 0 ? gyroSum / gyroN : 0;
        gyroSum = 0; gyroN = 0;
        double roll = Math.toDegrees(Math.atan2(gAx, gAy));
        if (shake > 0.35f) return "الموبايل بيهتز، ثبّته";
        String tm = tiltMessage();
        if (tm != null) return tm;
        float[] f = biggest(lastFaces);
        if (f != null) {
            float l = f[0] - f[2] / 2, r = f[0] + f[2] / 2, t = f[1] - f[3] / 2, b = f[1] + f[3] / 2;
            if (l < 0.01f) return "الشخص مقصوص من الشمال، حرّك الموبايل شمال شوية";
            if (r > 0.99f) return "الشخص مقصوص من اليمين، حرّك الموبايل يمين شوية";
            if (t < 0.01f) return "الشخص مقصوص من فوق، ارفع الموبايل شوية";
            if (b > 0.99f) return "الشخص مقصوص من تحت، نزّل الموبايل شوية";
        }
        if (chkDist.isChecked()) {
            if (f != null) {
                if (f[3] > 0.65f) return "الشخص قريب أوي، ابعد الموبايل شوية";
                if (f[3] < 0.25f) return "الشخص بعيد، قرّب الموبايل شوية";
            }
        }
        return lightIssue();
    }

    // ---------- analysis ----------
    final Camera.PreviewCallback previewCb = (data, c) -> {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAnalysis >= (trackOn || motionOn ? 350 : 700) && !recordingBusy()) {
            lastAnalysis = now;
            try { analyze(data); } catch (Exception e) {}
        }
        try { c.addCallbackBuffer(data); } catch (Exception e) {}
    };
    boolean recordingBusy() { return recording && !(trackOn || motionOn); }

    // result of last analysis
    float lastMean = 128, lastFaceLuma = 0, lastBgLuma = 0;
    List<float[]> lastFaces = new ArrayList<>();

    void analyze(byte[] nv21) {
        if (galleryOpen) return;
        final int W = previewW, H = previewH;
        final int step = 4;
        final int dw = H / step / 2 * 2; // rotated width
        final int dh = W / step;         // rotated height
        short[] px = new short[dw * dh];
        int[] lum = new int[dw * dh];
        long sum = 0;
        for (int sy = 0; sy < H / step * step && sy / step < dw; sy++) {
            if (sy % step != 0) continue;
            for (int sx = 0; sx < W / step * step; sx++) {
                if (sx % step != 0) continue;
                int y = nv21[sy * W + sx] & 0xFF;
                int x2 = dw - 1 - (sy / step); // rotate 90 CW
                int y2 = sx / step;
                if (x2 < 0 || x2 >= dw || y2 >= dh) continue;
                if (useFront) x2 = dw - 1 - x2; // mirror to match the preview
                px[y2 * dw + x2] = (short) (((y >> 3) << 11) | ((y >> 2) << 5) | (y >> 3));
                lum[y2 * dw + x2] = y;
                sum += y;
            }
        }
        lastMean = sum / (float) (dw * dh);

        if (motionOn) computeMotion(lum, dw, dh);
        List<float[]> faces = new ArrayList<>();
        long nowT = SystemClock.elapsedRealtime();
        boolean hwOk = false;
        if (hwFaces && nowT - hwFaceTime < 1500 && !hwFaceList.isEmpty()) {
            faces.addAll(hwFaceList);
            hwOk = true;
        }
        if (!hwOk) {
            // software fallback, also when the hardware detector misses: the detector only
            // finds upright faces, so try the rotation matching how the phone is held first,
            // then the other rotations, so a sideways or upside-down face is still found
            Bitmap bmp = Bitmap.createBitmap(dw, dh, Bitmap.Config.RGB_565);
            bmp.copyPixelsFromBuffer(ShortBuffer.wrap(px));
            int expected = ((deviceRot + 45) / 90) % 4;
            int[] order = {expected, 0, 1, 2, 3};
            for (int oi = 0; oi < order.length; oi++) {
                int r = order[oi];
                if (oi > 0 && r == expected) continue;
                Bitmap rb = bmp;
                if (r != 0) {
                    android.graphics.Matrix mx = new android.graphics.Matrix();
                    mx.postRotate(r * 90);
                    try { rb = Bitmap.createBitmap(bmp, 0, 0, dw, dh, mx, false); } catch (Exception e) { continue; }
                }
                int rw = rb.getWidth(), rh = rb.getHeight();
                FaceDetector fd = new FaceDetector(rw, rh, 6);
                FaceDetector.Face[] fs = new FaceDetector.Face[6];
                int n = fd.findFaces(rb, fs);
                for (int i = 0; i < n; i++) {
                    if (fs[i] == null || fs[i].confidence() < 0.4f) continue;
                    PointF m = new PointF();
                    fs[i].getMidPoint(m);
                    float len = fs[i].eyesDistance() * 2.4f;
                    float cxn = m.x / rw, cyn = m.y / rh;
                    float axn, ayn, fw, fh;
                    if (r == 0) { axn = cxn; ayn = cyn; fw = len / rw; fh = len / rh * 1.3f; }
                    else if (r == 2) { axn = 1 - cxn; ayn = 1 - cyn; fw = len / rw; fh = len / rh * 1.3f; }
                    else if (r == 1) { axn = cyn; ayn = 1 - cxn; fw = len / rh; fh = len / rw * 1.3f; }
                    else { axn = 1 - cyn; ayn = cxn; fw = len / rh; fh = len / rw * 1.3f; }
                    faces.add(new float[]{axn, ayn + fh * 0.1f, fw, fh});
                }
                if (rb != bmp) rb.recycle();
                if (!faces.isEmpty()) break;
            }
            bmp.recycle();
        }
        lastFaces = faces;
        if (sceneMode) {
            // scene mode now detects faces too, so the appearance triggers work when filming other people
            lastFaceLuma = 0; lastBgLuma = lastMean;
            appearanceTick(faces);
            if (chkGuide.isChecked()) guideScene(false);
            return;
        }
        appearanceTick(faces);
        // luminance inside the biggest face vs outside
        lastFaceLuma = 0; lastBgLuma = lastMean;
        float[] big = biggest(faces);
        if (big != null) {
            int x0 = Math.max(0, (int) ((big[0] - big[2] / 2) * dw)), x1 = Math.min(dw, (int) ((big[0] + big[2] / 2) * dw));
            int y0 = Math.max(0, (int) ((big[1] - big[3] / 2) * dh)), y1 = Math.min(dh, (int) ((big[1] + big[3] / 2) * dh));
            long fs2 = 0; int fc = 0;
            for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) { fs2 += lum[y * dw + x]; fc++; }
            if (fc > 20) {
                lastFaceLuma = fs2 / (float) fc;
                int bc = dw * dh - fc;
                if (bc > 0) lastBgLuma = (sum - fs2) / (float) bc;
            }
        }
        if (trackOn && !countdownRunning) {
            float[] tb = biggest(faces);
            if (faces.size() > 1) { float l = 9, r = -9, t = 9, b = -9; for (float[] q : faces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); } tb = new float[]{(l + r) / 2, (t + b) / 2, r - l, b - t}; }
            if (tb != null) {
                lastSeenCx = tb[0]; wasFace = true;
                boolean ctr = Math.abs(tb[0] - 0.5f) <= 0.1f && tb[1] > 0.3f && tb[1] < 0.58f;
                if (recSoundOK()) trackBeep(tb[0], tb[1], ctr);
                trackVibe(tb[0], tb[1], ctr);
            } else if (wasFace && noFaceCount >= 1) {
                wasFace = false;
                if (recording) { try { Vibrator vv = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (vv != null) vv.vibrate(VibrationEffect.createWaveform(new long[]{0, 300, 150, 300}, -1)); } catch (Exception e) {} }
                say("الوش راح ناحية " + (lastSeenCx < 0.5f ? "الشمال" : "اليمين") + "، لف الموبايل ناحيتها", true);
            }
        }
        if (motionOn && !countdownRunning) {
            float[] fb = biggest(faces);
            float mx, my; boolean have;
            if (fb != null) { mx = fb[0]; my = fb[1]; have = true; }
            else if (motFound) { mx = motCx; my = motCy; have = true; }
            else { mx = 0; my = 0; have = false; }
            if (have) {
                lastSeenCx = mx; wasFace = true;
                boolean ctr = Math.abs(mx - 0.5f) <= 0.12f && my > 0.3f && my < 0.6f;
                if (recSoundOK()) trackBeep(mx, my, ctr);
                trackVibe(mx, my, ctr);
            } else if (wasFace) {
                wasFace = false;
                if (recording) { try { Vibrator vv = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (vv != null) vv.vibrate(VibrationEffect.createWaveform(new long[]{0, 300, 150, 300}, -1)); } catch (Exception e) {} }
                say(motTooBig ? "الكادر كله بيتحرك، ثبّت الموبايل شوية" : "الهدف بطل يتحرك أو راح من الكادر", true);
            }
        }
        if (chkGuide.isChecked()) guide(false);
    }

    // moving-subject tracking: frame differencing on the luma grid
    void computeMotion(int[] lum, int dw, int dh) {
        int n = dw * dh;
        if (prevLum == null || prevLum.length != n) {
            prevLum = new int[n];
            System.arraycopy(lum, 0, prevLum, 0, n);
            motFound = false; motTooBig = false;
            return;
        }
        int[] xs = new int[n], ys = new int[n];
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            int d = lum[i] - prevLum[i]; if (d < 0) d = -d;
            prevLum[i] = lum[i];
            if (d > 26) { xs[cnt] = i % dw; ys[cnt] = i / dw; cnt++; }
        }
        if (cnt < n * 0.004f) { motFound = false; motTooBig = false; return; }
        if (cnt > n * 0.5f) { motFound = false; motTooBig = true; return; }
        motTooBig = false;
        int[] sx = java.util.Arrays.copyOf(xs, cnt); java.util.Arrays.sort(sx);
        int[] sy = java.util.Arrays.copyOf(ys, cnt); java.util.Arrays.sort(sy);
        int lo = (int) (cnt * 0.05f), hi = Math.max(lo, (int) (cnt * 0.95f) - 1);
        int minx = sx[lo], maxx = sx[hi], miny = sy[lo], maxy = sy[hi];
        motCx = (minx + maxx + 1) / 2f / dw; motCy = (miny + maxy + 1) / 2f / dh;
        motCov = ((float) (maxx - minx + 1) / dw) * ((maxy - miny + 1) / dh);
        motFound = true;
    }

    String motionMessage() {
        if (motTooBig) return "الكادر كله بيتحرك، ثبّت الموبايل شوية";
        if (!motFound) return "مفيش حركة واضحة في الكادر";
        if (motCx < 0.38f) return "الهدف ناحية الشمال، حرّك الموبايل ناحية الشمال" + amount(motCx - 0.5f);
        if (motCx > 0.62f) return "الهدف ناحية اليمين، حرّك الموبايل ناحية اليمين" + amount(motCx - 0.5f);
        if (motCy < 0.3f) return "الهدف فوق، ارفع الموبايل" + amount(motCy - 0.45f);
        if (motCy > 0.62f) return "الهدف تحت، نزّل الموبايل" + amount(motCy - 0.45f);
        return null;
    }

    float[] biggest(List<float[]> faces) {
        float[] b = null;
        for (float[] f : faces) if (b == null || f[2] > b[2]) b = f;
        return b;
    }

    String lightIssue() {
        if (lastMean < 50) return "الإضاءة ضعيفة، افتح نور أو شغّل الفلاش";
        if (lastMean > 205) return "الإضاءة قوية أوي";
        if (lastFaceLuma > 0 && lastBgLuma > 90 && lastFaceLuma < lastBgLuma * 0.6f) return "النور جاي من ورا، لف ناحية النور";
        if (lastFaceLuma > 0 && lastFaceLuma < 55) return "الوش مضلم، زوّد النور";
        return null;
    }

    // returns the guidance sentence for the current state (null = all good)
    String framingMessage() {
        if (groupOn) return groupMessage();
        if (motionOn && biggest(lastFaces) == null) return motionMessage();
        float[] f = biggest(lastFaces);
        if (f == null) return "مفيش وش في الكادر";
        if (lastFaces.size() > 1) {
            float l = 9, r = -9, t = 9, b = -9;
            for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
            f = new float[]{(l + r) / 2, (t + b) / 2, r - l, b - t};
        }
        float cx = f[0], cy = f[1], fw = f[2], fh = f[3];
        float left = cx - fw / 2, right = cx + fw / 2, top = cy - fh / 2, bottom = cy + fh / 2;
        // part of the face outside the frame: fix that before any distance advice
        if (left < 0.01f) return "الوش مقصوص من الشمال، حرّك الموبايل ناحية الشمال شوية";
        if (right > 0.99f) return "الوش مقصوص من اليمين، حرّك الموبايل ناحية اليمين شوية";
        if (top < 0.01f) return "الوش مقصوص من فوق، ارفع الموبايل شوية";
        if (bottom > 0.99f) return "الوش مقصوص من تحت، نزّل الموبايل شوية";
        if (chkDist.isChecked()) {
            // target: the whole head fits with margin, face height about 50-65% of frame height
            if (fh > 0.65f) return "قريب أوي، ابعد الموبايل شوية عشان الوش كله يدخل في الكادر";
            if (fh < 0.5f) return "بعيد، قرّب الموبايل شوية";
        } else {
            if (fw > 0.75f) return "قريب أوي، ابعد الموبايل شوية";
            if (fw < 0.2f) return "بعيد، قرّب الموبايل";
        }
        if (trackOn) {
            if (left < 0.02f || cx < 0.4f) return "حرّك الموبايل ناحية الشمال" + amount(cx - 0.5f);
            if (right > 0.98f || cx > 0.6f) return "حرّك الموبايل ناحية اليمين" + amount(cx - 0.5f);
            if (top < 0.02f || cy < 0.3f) return "ارفع الموبايل لفوق" + amount(cy - 0.45f);
            if (bottom > 0.98f || cy > 0.58f) return "نزّل الموبايل لتحت" + amount(cy - 0.45f);
            return null;
        }
        if (left < 0.02f || cx < 0.35f) return "حرّك الموبايل ناحية الشمال";
        if (right > 0.98f || cx > 0.65f) return "حرّك الموبايل ناحية اليمين";
        if (top < 0.02f || cy < 0.28f) return "ارفع الموبايل لفوق شوية";
        if (bottom > 0.98f || cy > 0.6f) return "نزّل الموبايل لتحت شوية";
        return null;
    }

    void guide(boolean describe) {
        if (describe) {
            String fm = framingMessage();
            String li = lightIssue();
            int n = lastFaces.size();
            StringBuilder sb = new StringBuilder();
            sb.append(facesDescription()).append(". ");
            if (n > 0) sb.append(fm == null ? "الكادر مظبوط. " : fm + ". ");
            String tm0 = tiltMessage();
            if (tm0 != null) sb.append(tm0).append(". ");
            sb.append(li == null ? "الإضاءة كويسة." : li);
            say(sb.toString(), true);
            return;
        }
        if (autoZoomOn && autoZoomTick()) return;
        String fm = framingMessage();
        if (fm != null && fm.startsWith("مفيش")) {
            noFaceCount++;
            if (noFaceCount < 2) return;
        } else noFaceCount = 0;
        String li = lightIssue();
        String tm = tiltMessage();
        String msg;
        if (fm != null) { msg = fm; okCount = 0; }
        else if (tm != null) { msg = tm; okCount = 0; }
        else if (li != null) { msg = li; okCount = 0; }
        else { okCount++; msg = (autoZoomOn && !groupOn) ? "تمام جاهز" : groupOn ? "تمام، الكل في الكادر، " + (lastFaces.size() == 1 ? "وش واحد" : lastFaces.size() + " وشوش") : "تمام، الكادر مظبوط"; if (okCount >= 3 && autoVidOn) { okCount = 0; autoVidStart(); return; } if (chkAuto.isChecked() && !motionOn && okCount >= 3) { okCount = 0; autoShot(); return; } }
        // announce a change in the number of faces (needs two matching readings in a row)
        int nf = lastFaces.size();
        if (nf == pendCount) pendRuns++; else { pendCount = nf; pendRuns = 1; }
        if (pendRuns >= 2 && nf != lastAnnCount) {
            boolean first = lastAnnCount == -1 && nf == 1;
            lastAnnCount = nf;
            if (nf >= 1 && !first) { say(facesDescription(), true); lastMsg = msg; return; }
        }
        boolean changed = !msg.equals(lastMsg);
        boolean repeat = !msg.startsWith("تمام") && SystemClock.elapsedRealtime() - lastSpoken > 5000;
        if (msg.startsWith("تمام") && changed) {
            vibrate();
            say(msg, false);
            lastMsg = msg;
        } else if (changed || repeat) {
            if (!msg.startsWith("تمام")) { say(msg, false); }
            lastMsg = msg;
        }
    }

    void guideScene(boolean describe) {
        String m = sceneMessage();
        if (describe) { say(m == null ? "المشهد تمام، الإضاءة كويسة والموبايل ثابت" : m, true); return; }
        String msg = m == null ? "تمام، المشهد مظبوط" : m;
        boolean changed = !msg.equals(lastMsg);
        boolean repeat = m != null && SystemClock.elapsedRealtime() - lastSpoken > 5000;
        if (changed || repeat) {
            if (m == null) { if (changed) { vibrate(); say(msg, false); } }
            else say(msg, false);
            lastMsg = msg;
        }
    }

    void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception e) {}
    }

    void zoom(int d) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            if (!p.isZoomSupported()) { say("التقريب مش متاح هنا", true); return; }
            int mz = p.getMaxZoom();
            int unit = Math.max(1, mz / 5);
            int n = Math.max(0, Math.min(5, zoomStep + d));
            if (n == zoomStep) { say(d > 0 ? "ده أقصى تقريب" : "ده أقل تقريب", true); return; }
            zoomStep = n;
            p.setZoom(Math.min(mz, zoomStep * unit));
            camera.setParameters(p);
            say(zoomStep == 0 ? "من غير تقريب" : "تقريب " + zoomStep + " من 5", true);
        } catch (Exception e) { say("تعذر تغيير التقريب", true); }
    }

    // countdown then photo
    void startTimer(int secs) {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (countdownRunning) { say("العد شغال", true); return; }
        countdownRunning = true;
        say("هصور بعد " + secs + " ثواني", true);
        tick(secs - 1, secs);
    }
    void tick(int left, int total) {
        ui.postDelayed(() -> {
            if (!countdownRunning || camera == null) { countdownRunning = false; return; }
            if (left <= 0) { shootWhenSteady(); return; }
            if (left <= 3) say(String.valueOf(left), true);
            tick(left - 1, total);
        }, 1000);
    }

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PointF;
import android.hardware.Camera;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.CamcorderProfile;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.FaceDetector;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.io.FileInputStream;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.io.OutputStream;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements SurfaceHolder.Callback, SensorEventListener {
    boolean sceneMode = false;
    Uri lastMedia = null; String lastMediaType = null;
    File videoFile;
    Button btnShare;
    Handler ui = new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    Button btnTimer, btnZoomIn, btnZoomOut, btnTime;
    CheckBox chkAuto;
    int zoomStep = 0;
    boolean countdownRunning = false;
    long autoCooldownUntil = 0;
    int recSeconds = 0, lowAmpCount = 0;
    long lastMicWarn = 0;

    Button btnMode;
    SensorManager sm;
    float shakeLevel = 0; boolean selfieOn = false; boolean selfiePrevFront = false; Button btnSelfie, btnGroup, btnAutoZoom, btnTrack; boolean trackOn = false; Button btnUpdate, btnVol; CheckBox chkShutter; String pendingShortcut = null; int shortcutTries = 0; Button btnGallery; boolean galleryOpen = false; LinearLayout galleryView; android.widget.TextView galInfo; android.widget.ImageView galImg; ScrollView svPanel; List<Object[]> gal = new ArrayList<>(); int galIdx = 0; CheckBox chkVib, chkCheck, chkRecSound; boolean bypassRec = false; boolean trackWarned = false; int retryN = 0; byte[] bestData = null; float bestScore = -1; int volMode = 0; long lastVib = 0; volatile boolean updating = false; float lastSeenCx = 0.5f; boolean wasFace = false; long lastBeep = 0; volatile boolean beepBusy = false; boolean autoZoomOn = false; long lastZoomAt = 0; boolean groupOn = false;
    float gyroSum = 0; int gyroN = 0; float gAx = 0, gAy = 9.8f;
    boolean motionOn = false, nightOn = false; Button btnMotion, btnNight; int[] prevLum = null; float motCx = 0.5f, motCy = 0.45f, motCov = 0; boolean motFound = false, motTooBig = false;
    boolean autoVidOn = false; Button btnAutoVid; long autoVidCooldownUntil = 0;
    CheckBox chkAutoFlash, chkBurst; int burstN = 0;
    CheckBox chkAutoFace; boolean hadFace = false; long faceLostAt = 0, autoFaceCooldownUntil = 0;
    CheckBox chkAutoVidFace; long autoVidFaceCooldownUntil = 0;
    CheckBox chkDist;

    static final String TELEGRAM = "https://t.me/tecblind";
    static final int REQ_PERM = 11;

    FrameLayout root;
    SurfaceView surface;
    SurfaceHolder holder;
    Button btnPhoto, btnVideo, btnSwitch, btnDescribe, btnTelegram;
    CheckBox chkFlash, chkGuide;
    TextToSpeech tts;
    boolean ttsReady = false;

    Camera camera;
    int camId = -1;
    boolean useFront = false;
    boolean surfaceReady = false;
    boolean resumed = false;
    boolean recording = false;
    MediaRecorder recorder;
    ParcelFileDescriptor videoPfd;
    Uri videoUri;
    boolean hwFaces = false;
    int previewW, previewH;
    byte[] buf1, buf2;
    long lastAnalysis = 0;
    long lastSpoken = 0;
    String lastMsg = "";
    int noFaceCount = 0;
    int okCount = 0;
    int lastAnnCount = -1, pendCount = -1, pendRuns = 0;
    volatile List<float[]> hwFaceList = new ArrayList<>();
    volatile long hwFaceTime = 0;
    Camera.CameraInfo info = new Camera.CameraInfo();
    int deviceRot = 0; // 0/90/180/270 degrees the phone is turned from upright
    android.view.OrientationEventListener oel;


    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        prefs = getSharedPreferences("murshid", MODE_PRIVATE);
        useFront = prefs.getBoolean("front", false);
        sceneMode = prefs.getBoolean("scene", false);
        nightOn = prefs.getBoolean("night", false);
        autoVidOn = prefs.getBoolean("autovid", false);
        chkGuide.setChecked(prefs.getBoolean("guide", true));
        chkAuto.setChecked(prefs.getBoolean("auto", false));
        chkFlash.setChecked(prefs.getBoolean("flash", false));
        chkGuide.setOnCheckedChangeListener((c, on) -> prefs.edit().putBoolean("guide", on).apply());
        chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
        volMode = prefs.getInt("vol", 0);
        chkVib.setChecked(prefs.getBoolean("vib", true));
        chkVib.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("vib", on).apply(); say(on ? "الاهتزاز شغال" : "الاهتزاز مقفول", true); });
        chkCheck.setChecked(prefs.getBoolean("pcheck", true));
        chkCheck.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("pcheck", on).apply(); say(on ? "فحص الصورة شغال" : "فحص الصورة مقفول", true); });
        chkAutoFlash.setChecked(prefs.getBoolean("autoflash", false));
        chkAutoFlash.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autoflash", on).apply(); applyAutoFlash(on); say(on ? "الفلاش التلقائي شغال. هيشتغل لوحده وقت التصوير لما المكان يبقى ضلمة" : "الفلاش التلقائي اتقفل", true); });
        chkBurst.setChecked(prefs.getBoolean("burst", false));
        chkBurst.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("burst", on).apply(); say(on ? "تصوير تلات لقطات شغال. كل ضغطة هتصور تلات لقطات ورا بعض وأحفظ الأوضح فيهم" : "تصوير تلات لقطات اتقفل", true); });
        chkAutoFace.setChecked(prefs.getBoolean("autoface", false));
        chkAutoFace.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autoface", on).apply(); if (on) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); } say(on ? "الالتقاط التلقائي عند ظهور شخص شغال. أول ما شخص يظهر في الكادر هقولك وأعد تلاتة وأصور، في كل الأوضاع حتى وضع المشهد" : "الالتقاط التلقائي عند ظهور شخص اتقفل", true); });
        chkAutoVidFace.setChecked(prefs.getBoolean("autovidface", false));
        chkAutoVidFace.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("autovidface", on).apply(); if (on) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); } say(on ? "بدء الفيديو التلقائي عند ظهور شخص شغال. أول ما شخص يظهر في الكادر هعلن وأعد تلاتة وأبدأ تسجيل، في كل الأوضاع حتى وضع المشهد. التسجيل مش بيقف لوحده، وقّفه بنفسك" : "بدء الفيديو التلقائي عند ظهور شخص اتقفل", true); });
        if (chkAutoVidFace.isChecked()) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); }
        chkDist.setChecked(prefs.getBoolean("dist", true));
        chkDist.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("dist", on).apply(); say(on ? "توجيه المسافة شغال. هقولك قرّب أو ابعد الموبايل لحد ما الوش يتظبط في الكادر" : "توجيه المسافة اتقفل", true); });
        if (chkAutoFace.isChecked()) { hadFace = false; faceLostAt = SystemClock.elapsedRealtime(); }
        chkRecSound.setChecked(prefs.getBoolean("recsound", false));
        chkRecSound.setOnCheckedChangeListener((c, on) -> prefs.edit().putBoolean("recsound", on).apply());
        chkShutter.setChecked(prefs.getBoolean("mute", false));
        chkShutter.setOnCheckedChangeListener((c, on) -> {
            prefs.edit().putBoolean("mute", on).apply();
            boolean ok = applyShutter();
            say(on ? (ok ? "صوت الغالق اتكتم" : "الجهاز ده مش بيسمح بكتم صوت الغالق") : "صوت الغالق رجع", true);
        });
        setupShortcuts();
        if (b == null) handleShortcutIntent(getIntent());
        refreshSettingsUi();
        updateModeUi();
        updateMotionUi();
        updateNightUi();
        updateAutoVidUi();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("ar"));
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
        installReceiver = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                int st = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -1);
                if (st == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) {
                        say("اضغط تثبيت أو تحديث في الشاشة اللي ظهرت", true);
                        try { confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(confirm); } catch (Exception e) { say("تعذر فتح شاشة التثبيت", true); }
                    }
                } else if (st != android.content.pm.PackageInstaller.STATUS_SUCCESS) {
                    updating = false;
                    say("التحديث ماتثبتش. ممكن تحاول تاني من زرار فحص التحديث", true);
                }
            }
        };
        android.content.IntentFilter inf = new android.content.IntentFilter("com.hassan.murshid.INSTALL_RESULT");
        registerReceiver(installReceiver, inf, Context.RECEIVER_NOT_EXPORTED);
        ui.postDelayed(() -> checkUpdate(false), 5000);
    }

    // ---------- update check (GitHub releases of tecblind/photo-blind) ----------
    android.content.BroadcastReceiver installReceiver;
    static final String REL_API = "https://api.github.com/repos/tecblind/photo-blind/releases/latest";

    static int[] parseVer(String v) {
        v = v.trim(); if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        String[] a = v.split("\\.");
        int[] r = new int[3];
        for (int i = 0; i < 3 && i < a.length; i++) { try { r[i] = Integer.parseInt(a[i].replaceAll("[^0-9]", "")); } catch (Exception e) {} }
        return r;
    }
    static boolean newer(String remote, String local) {
        int[] a = parseVer(remote), b = parseVer(local);
        for (int i = 0; i < 3; i++) { if (a[i] != b[i]) return a[i] > b[i]; }
        return false;
    }

    void checkUpdate(boolean manual) {
        if (updating) { if (manual) say("التحديث شغال", true); return; }
        long now = System.currentTimeMillis();
        if (!manual && now - prefs.getLong("lastUpd", 0) < 6L * 3600 * 1000) return;
        prefs.edit().putLong("lastUpd", now).apply();
        if (manual) say("بفحص التحديث", true);
        new Thread(() -> {
            try {
                String local = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(REL_API).openConnection();
                c.setRequestProperty("User-Agent", "PhotoBlind");
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setConnectTimeout(10000); c.setReadTimeout(15000);
                if (c.getResponseCode() != 200) throw new Exception("http " + c.getResponseCode());
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] bf = new byte[8192]; int n;
                java.io.InputStream in = c.getInputStream();
                while ((n = in.read(bf)) > 0) bo.write(bf, 0, n);
                in.close();
                org.json.JSONObject j = new org.json.JSONObject(bo.toString("UTF-8"));
                String tag = j.getString("tag_name");
                String url = null;
                org.json.JSONArray as = j.getJSONArray("assets");
                for (int i = 0; i < as.length(); i++) {
                    org.json.JSONObject a = as.getJSONObject(i);
                    if (a.getString("name").toLowerCase().endsWith(".apk")) { url = a.getString("browser_download_url"); break; }
                }
                final String fTag = tag, fUrl = url;
                if (!newer(tag, local) || url == null) {
                    if (manual) ui.post(() -> say("عندك آخر نسخة، " + local, true));
                    return;
                }
                if (!url.startsWith("https://github.com/tecblind/photo-blind/")) throw new Exception("bad url");
                ui.post(() -> say("فيه نسخة جديدة " + fTag.replace("v", "") + ". هنزّلها دلوقتي", true));
                downloadAndInstall(fUrl);
            } catch (Exception e) {
                if (manual) ui.post(() -> say("تعذر فحص التحديث، اتأكد من النت", true));
            }
        }).start();
    }

    void downloadAndInstall(String url) throws Exception {
        updating = true;
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setRequestProperty("User-Agent", "PhotoBlind");
        c.setInstanceFollowRedirects(true);
        c.setConnectTimeout(10000); c.setReadTimeout(30000);
        if (c.getResponseCode() != 200) { updating = false; throw new Exception("http"); }
        android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller();
        android.content.pm.PackageInstaller.SessionParams sp = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(sp);
        android.content.pm.PackageInstaller.Session ss = pi.openSession(id);
        try {
            java.io.InputStream in = c.getInputStream();
            OutputStream os = ss.openWrite("update.apk", 0, -1);
            byte[] bf = new byte[16384]; int n;
            while ((n = in.read(bf)) > 0) os.write(bf, 0, n);
            ss.fsync(os); os.close(); in.close();
            Intent it = new Intent("com.hassan.murshid.INSTALL_RESULT").setPackage(getPackageName());
            android.app.PendingIntent pend = android.app.PendingIntent.getBroadcast(this, id, it, android.app.PendingIntent.FLAG_MUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT);
            ui.post(() -> say("نزلت النسخة الجديدة. هيظهر لك تأكيد التثبيت", true));
            ss.commit(pend.getIntentSender());
        } catch (Exception e) {
            ss.abandon(); updating = false;
            ui.post(() -> say("تعذر تنزيل التحديث", true));
        } finally { ss.close(); }
    }

    void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        surface = new SurfaceView(this);
        surface.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        holder = surface.getHolder();
        holder.addCallback(this);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(surface, sp);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xCC000000);
        panel.setPadding(16, 16, 16, 16);
        android.widget.TextView title = new android.widget.TextView(this);
        title.setText("Photo Blind");
        title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setAccessibilityHeading(true);
        panel.addView(title);

        btnPhoto = mkButton("التقاط صورة", "التقاط صورة", v -> takePhoto());
        btnVideo = mkButton("بدء تسجيل فيديو", "بدء تسجيل فيديو", v -> toggleVideo());
        btnSwitch = mkButton("تبديل الكاميرا: الخلفية", "تبديل الكاميرا بين الخلفية والأمامية. الآن الخلفية", v -> switchCamera());
        btnMode = mkButton("الوضع: أنا (وجه وزاوية)", "تبديل الوضع. الآن وضع أنا، توجيه الوجه والزاوية", v -> switchMode());
        btnSelfie = mkButton("وضع السيلفي: مقفول", "وضع السيلفي. يفتح الكاميرا الأمامية ويوجهك لحد ما وشك يتظبط، وبعدين يعد تلاتة ويصور. الآن مقفول", v -> toggleSelfie());
        btnGroup = mkButton("وضع الصورة الجماعية: مقفول", "وضع الصورة الجماعية. يقولك لما الكل يبقى في الكادر، أو مين مقطوع من أنهي ناحية. الآن مقفول", v -> toggleGroup());
        btnAutoZoom = mkButton("التقريب التلقائي: مقفول", "التقريب التلقائي على الوش. يقرّب لوحده لحد ما الوش يتظبط، وبعدين يقول تمام جاهز ويصور. الآن مقفول", v -> toggleAutoZoom());
        btnTrack = mkButton("التتبع الحي: مقفول", "التتبع الحي للوش. الموبايل يتابع الوش ويوجهك بصوت وإحساس: صوت بيتحرك يمين وشمال على حسب مكان الوش، ونغمة أعلى لو الوش فوق، وبيقولك كام تحرك الموبايل. الآن مقفول", v -> toggleTrack());
        btnMotion = mkButton("تتبع هدف متحرك: مقفول", "تتبع هدف متحرك زي شخص ماشي أو حيوان. يتابع الحركة ويقولك مكانها بنفس صوت التتبع الحي. لو وش ظهر يتابع الوش. الآن مقفول", v -> toggleMotion());
        btnNight = mkButton("وضع الليل: مقفول", "وضع الليل. في الإضاءة الضعيفة يقولك ثبّت إيدك ويستنى الموبايل يهدى قبل ما يصور. الآن مقفول", v -> toggleNight());
        btnAutoVid = mkButton("تسجيل فيديو تلقائي: مقفول", "تسجيل فيديو تلقائي لما الكادر يتظبط والموبايل يثبت. يعلن ويعد تلاتة وبعدين يبدأ التسجيل لوحده. التسجيل يفضل شغال لحد ما توقفه بنفسك. الآن مقفول", v -> toggleAutoVid());
        btnUpdate = mkButton("فحص التحديث", "فحص وجود نسخة جديدة من فوتو بلايند. لو فيه نسخة بتتنزل وتتثبت فوق القديمة", v -> checkUpdate(true));
        btnVol = mkButton("زراير الصوت: زيادة صورة ونقص فيديو", "وظيفة زراير الصوت. الآن زيادة الصوت تصوّر صورة ونقص الصوت يبدأ أو يوقف فيديو. اضغط للتغيير", v -> cycleVol());
        chkCheck = new CheckBox(this);
        chkCheck.setText("فحص الصورة بعد التصوير وإعادة التصوير لو وحشة");
        chkCheck.setChecked(true);
        chkCheck.setTextColor(Color.WHITE);
        chkCheck.setTextSize(18);
        chkAutoFlash = new CheckBox(this);
        chkAutoFlash.setText("الفلاش التلقائي في الإضاءة الضعيفة");
        chkAutoFlash.setChecked(false);
        chkAutoFlash.setTextColor(Color.WHITE);
        chkAutoFlash.setTextSize(18);
        chkBurst = new CheckBox(this);
        chkBurst.setText("تصوير 3 لقطات ورا بعض واختيار الأوضح");
        chkBurst.setChecked(false);
        chkBurst.setTextColor(Color.WHITE);
        chkBurst.setTextSize(18);
        chkShutter = new CheckBox(this);
        chkShutter.setText("كتم صوت الغالق عند التصوير");
        chkShutter.setChecked(false);
        chkShutter.setTextColor(Color.WHITE);
        chkShutter.setTextSize(18);
        btnGallery = mkButton("معرض الصور والفيديوهات", "معرض الصور والفيديوهات اللي صورتها بالتطبيق. تتنقل بينهم وتسمع نوع كل واحدة ووقت تصويرها", v -> openGallery());
        chkRecSound = new CheckBox(this);
        chkRecSound.setText("صوت التتبع أثناء الفيديو من غير سماعة، هيتسجل في الفيديو");
        chkRecSound.setChecked(false);
        chkRecSound.setTextColor(Color.WHITE);
        chkRecSound.setTextSize(18);
        chkVib = new CheckBox(this);
        chkVib.setText("الاهتزاز في التتبع الحي");
        chkVib.setChecked(true);
        chkVib.setTextColor(Color.WHITE);
        chkVib.setTextSize(18);
        btnDescribe = mkButton("وصف الكادر الآن", "وصف الكادر الآن", v -> describeNow());
        btnTelegram = mkButton("قناة تيليجرام: الكفيف والتقنية", "فتح قناة تيليجرام الكفيف والتقنية", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(TELEGRAM))); } catch (Exception e) { say("تعذر فتح الرابط", true); }
        });
        btnTimer = mkButton("مؤقت التقاط 5 ثواني", "التقاط صورة بعد خمس ثواني مع عد تنازلي صوتي", v -> startTimer(5));
        btnShare = mkButton("مشاركة آخر صورة أو فيديو", "مشاركة آخر صورة أو فيديو تم حفظه", v -> shareLast());
        btnZoomIn = mkButton("تقريب", "تقريب الصورة", v -> zoom(1));
        btnZoomOut = mkButton("تبعيد", "تبعيد الصورة", v -> zoom(-1));
        btnTime = mkButton("مدة التسجيل", "كام مدة التسجيل", v -> sayRecTime());
        chkAutoFace = new CheckBox(this);
        chkAutoFace.setText("التقاط تلقائي أول ما شخص يظهر في الكادر");
        chkAutoVidFace = new CheckBox(this);
        chkAutoVidFace.setText("بدء فيديو تلقائي أول ما شخص يظهر في الكادر");
        chkAutoVidFace.setTextColor(Color.WHITE);
        chkAutoVidFace.setTextSize(18);
        chkDist = new CheckBox(this);
        chkDist.setText("توجيه المسافة: قول قرّب أو ابعد لحد ما الوش يتظبط في الكادر");
        chkDist.setChecked(true);
        chkDist.setTextColor(Color.WHITE);
        chkDist.setTextSize(18);
        chkAutoFace.setTextColor(Color.WHITE);
        chkAutoFace.setTextSize(18);
        chkAuto = new CheckBox(this);
        chkAuto.setText("التقاط تلقائي لما الكادر يتظبط");
        chkAuto.setTextColor(Color.WHITE);
        chkAuto.setTextSize(18);
        chkGuide = new CheckBox(this);
        chkGuide.setText("التوجيه الصوتي");
        chkGuide.setChecked(true);
        chkGuide.setTextColor(Color.WHITE);
        chkGuide.setTextSize(18);
        chkFlash = new CheckBox(this);
        chkFlash.setText("الفلاش");
        chkFlash.setTextColor(Color.WHITE);
        chkFlash.setTextSize(18);
        chkFlash.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("flash", on).apply(); applyFlash(on); });

        LinearLayout row1 = row(); row1.addView(btnPhoto, w1()); row1.addView(btnVideo, w1());
        LinearLayout row2 = row(); row2.addView(btnSwitch, w1()); row2.addView(btnDescribe, w1());
        LinearLayout row2c = row(); row2c.addView(btnTimer, w1()); row2c.addView(btnTime, w1());
        LinearLayout row2d = row(); row2d.addView(btnZoomIn, w1()); row2d.addView(btnZoomOut, w1());
        LinearLayout row2e = row(); row2e.addView(btnShare, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2b = row(); row2b.addView(btnMode, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2z = row(); row2z.addView(btnAutoZoom, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2t = row(); row2t.addView(btnTrack, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2m = row(); row2m.addView(btnMotion, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2n = row(); row2n.addView(btnNight, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2av = row(); row2av.addView(btnAutoVid, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2g = row(); row2g.addView(btnGroup, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row2s = row(); row2s.addView(btnSelfie, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row3 = row(); row3.addView(chkGuide, w1()); row3.addView(chkFlash, w1());
        panel.addView(row1); panel.addView(row2); panel.addView(row2b); panel.addView(row2s); panel.addView(row2g); panel.addView(row2t); panel.addView(row2m); panel.addView(row2n); panel.addView(row2av); panel.addView(row2z); panel.addView(row2c); panel.addView(row2d); panel.addView(row2e); panel.addView(row3); panel.addView(chkAuto, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoFace, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoVidFace, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkDist, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkCheck, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkAutoFlash, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkBurst, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnVol, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkVib, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkRecSound, new LinearLayout.LayoutParams(-1, -2)); panel.addView(chkShutter, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnGallery, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnUpdate, new LinearLayout.LayoutParams(-1, -2)); panel.addView(btnTelegram, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this); svPanel = sv;
        sv.addView(panel);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(sv, pp);
        setContentView(root);
    }

    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }
    LinearLayout.LayoutParams w1() { return new LinearLayout.LayoutParams(0, -2, 1f); }

    Button mkButton(String text, String desc, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(text);
        bt.setContentDescription(desc);
        bt.setTextSize(16);
        bt.setOnClickListener(l);
        return bt;
    }

    // ---------- gallery (photos and videos saved by this app) ----------
    void markSelfie(String name) {
        if (!useFront) return;
        java.util.Set<String> cur = new java.util.HashSet<>(prefs.getStringSet("selfie", new java.util.HashSet<String>()));
        cur.add(name);
        prefs.edit().putStringSet("selfie", cur).apply();
    }

    static final String[] DAYS = {"الأحد", "الاتنين", "التلات", "الأربع", "الخميس", "الجمعة", "السبت"};
    static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    String whenText(long ms) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ms);
        int h = c.get(java.util.Calendar.HOUR_OF_DAY), m = c.get(java.util.Calendar.MINUTE);
        String ap = h < 12 ? "الصبح" : h < 17 ? "بعد الضهر" : h < 20 ? "المغرب" : "بالليل";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return "يوم " + DAYS[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " " + c.get(java.util.Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(java.util.Calendar.MONTH)]
                + " " + c.get(java.util.Calendar.YEAR) + " الساعة " + h12 + ":" + (m < 10 ? "0" : "") + m + " " + ap;
    }

    // item: {Uri, Boolean video, Long ms, Boolean selfie, Long durMs}
    void loadGallery() {
        gal.clear();
        java.util.Set<String> selfies = prefs.getStringSet("selfie", new java.util.HashSet<String>());
        for (int k = 0; k < 2; k++) {
            boolean video = k == 1;
            Uri base = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            String path = video ? "Movies/Photoblind%" : "Pictures/Photoblind%";
            String[] cols = video
                    ? new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED, MediaStore.Video.Media.DURATION}
                    : new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED};
            android.database.Cursor cu = null;
            try {
                cu = getContentResolver().query(base, cols, MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", new String[]{path}, null);
                while (cu != null && cu.moveToNext()) {
                    long id = cu.getLong(0);
                    String name = cu.getString(1);
                    long ms = cu.getLong(2) * 1000L;
                    long dur = video ? cu.getLong(3) : 0;
                    gal.add(new Object[]{android.content.ContentUris.withAppendedId(base, id), video, ms, selfies.contains(name), dur});
                }
            } catch (Exception e) {
            } finally { if (cu != null) cu.close(); }
        }
        java.util.Collections.sort(gal, (a, b) -> Long.compare((Long) b[2], (Long) a[2]));
    }

    String galText() {
        if (gal.isEmpty()) return "مفيش صور أو فيديوهات متسجلة بالتطبيق";
        Object[] it = gal.get(galIdx);
        boolean video = (Boolean) it[1];
        boolean selfie = (Boolean) it[3];
        String t = (video ? "فيديو " : "صورة ") + (selfie ? "سيلفي" : "عادية") + "، " + (galIdx + 1) + " من " + gal.size()
                + ". اتصورت " + whenText((Long) it[2]);
        if (video && (Long) it[4] > 0) t += ". مدته " + Math.max(1, (Long) it[4] / 1000) + " ثانية";
        return t;
    }

    void showGalItem(boolean speak) {
        String t = galText();
        galInfo.setText(t);
        galImg.setImageBitmap(null);
        if (!gal.isEmpty()) {
            try {
                Bitmap b = getContentResolver().loadThumbnail((Uri) gal.get(galIdx)[0], new android.util.Size(700, 700), null);
                galImg.setImageBitmap(b);
            } catch (Exception e) {}
        }
        if (speak) say(t, true);
    }

    void galMove(int d) {
        if (gal.isEmpty()) { say("مفيش صور أو فيديوهات متسجلة بالتطبيق", true); return; }
        int n = galIdx + d;
        if (n < 0) { say("دي أحدث واحدة", true); return; }
        if (n >= gal.size()) { say("دي آخر واحدة، أقدم حاجة", true); return; }
        galIdx = n;
        showGalItem(true);
    }

    void galOpenExternal() {
        if (gal.isEmpty()) { say("مفيش حاجة تتفتح", true); return; }
        Object[] it = gal.get(galIdx);
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType((Uri) it[0], (Boolean) it[1] ? "video/mp4" : "image/jpeg");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) { say("تعذر فتح الملف", true); }
    }

    void galShare() {
        if (gal.isEmpty()) { say("مفيش حاجة تتشارك", true); return; }
        Object[] it = gal.get(galIdx);
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType((Boolean) it[1] ? "video/mp4" : "image/jpeg");
            i.putExtra(Intent.EXTRA_STREAM, (Uri) it[0]);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "مشاركة");
            c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(c);
        } catch (Exception e) { say("تعذرت المشاركة", true); }
    }

    void openGallery() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (galleryOpen) return;
        loadGallery();
        galIdx = 0;
        galleryOpen = true;
        if (galleryView == null) {
            galleryView = new LinearLayout(this);
            galleryView.setOrientation(LinearLayout.VERTICAL);
            galleryView.setBackgroundColor(Color.BLACK);
            galleryView.setPadding(16, 32, 16, 16);
            galInfo = new android.widget.TextView(this);
            galInfo.setTextColor(Color.WHITE);
            galInfo.setTextSize(22);
            galInfo.setFocusable(true);
            galInfo.setContentDescription(null);
            galInfo.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
            galInfo.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo ni) {
                    super.onInitializeAccessibilityNodeInfo(host, ni);
                    ni.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
                    ni.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
                }
                @Override public boolean performAccessibilityAction(View host, int action, Bundle args) {
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { galMove(1); return true; }
                    if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { galMove(-1); return true; }
                    return super.performAccessibilityAction(host, action, args);
                }
            });
            galImg = new android.widget.ImageView(this);
            galImg.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            galImg.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            Button bn = mkButton("التالي، الأقدم", "التالية، الأقدم", v -> galMove(1));
            Button bp = mkButton("السابق، الأحدث", "السابقة، الأحدث", v -> galMove(-1));
            Button bo = mkButton("فتح", "فتح الصورة أو الفيديو للمشاهدة أو التشغيل", v -> galOpenExternal());
            Button bs = mkButton("مشاركة", "مشاركة الصورة أو الفيديو", v -> galShare());
            Button bb = mkButton("رجوع للكاميرا", "رجوع للكاميرا", v -> closeGallery());
            galleryView.addView(galInfo, new LinearLayout.LayoutParams(-1, -2));
            galleryView.addView(galImg, new LinearLayout.LayoutParams(-1, 0, 1f));
            LinearLayout r1 = row(); r1.addView(bp, w1()); r1.addView(bn, w1());
            LinearLayout r2 = row(); r2.addView(bo, w1()); r2.addView(bs, w1());
            galleryView.addView(r1); galleryView.addView(r2); galleryView.addView(bb, new LinearLayout.LayoutParams(-1, -2));
            final android.view.GestureDetector gd = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onFling(android.view.MotionEvent a, android.view.MotionEvent b, float vx, float vy) {
                    if (a == null || b == null) return false;
                    float dx = b.getX() - a.getX();
                    if (Math.abs(dx) > 150 && Math.abs(vx) > Math.abs(vy)) { galMove(dx < 0 ? 1 : -1); return true; }
                    return false;
                }
            });
            galImg.setOnTouchListener((v, ev) -> { gd.onTouchEvent(ev); return true; });
        }
        root.addView(galleryView, new FrameLayout.LayoutParams(-1, -1));
        svPanel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        showGalItem(false);
        say("المعرض. " + (gal.isEmpty() ? "مفيش صور أو فيديوهات متسجلة بالتطبيق" : "في " + gal.size() + " ملف. " + galText()), true);
        galInfo.post(() -> galInfo.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED));
    }

    void closeGallery() {
        if (!galleryOpen) return;
        galleryOpen = false;
        try { root.removeView(galleryView); } catch (Exception e) {}
        svPanel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        lastMsg = "";
        say("رجعت للكاميرا", true);
    }

    @Override public void onBackPressed() {
        if (galleryOpen) { closeGallery(); return; }
        super.onBackPressed();
    }

    // ---------- shutter sound ----------
    // returns true when the sound is in the state the checkbox asks for
    boolean applyShutter() {
        if (camera == null) return true;
        try {
            boolean wantOff = chkShutter.isChecked();
            if (!wantOff) { if (info.canDisableShutterSound) camera.enableShutterSound(true); return true; }
            if (!info.canDisableShutterSound) return false;
            return camera.enableShutterSound(false);
        } catch (Exception e) { return !chkShutter.isChecked(); }
    }

    // ---------- launcher shortcuts (long-press the app icon) ----------
    void setupShortcuts() {
        try {
            android.content.pm.ShortcutManager sm2 = getSystemService(android.content.pm.ShortcutManager.class);
            if (sm2 == null) return;
            List<android.content.pm.ShortcutInfo> l = new ArrayList<>();
            String[][] defs = {{"selfie", "سيلفي", "تصوير سيلفي بتوجيه صوتي"}, {"video", "تصوير فيديو", "بدء تسجيل فيديو"}, {"photo", "صورة عادية", "تصوير صورة عادية بالكاميرا الخلفية"}};
            for (String[] d : defs) {
                Intent it = new Intent(this, MainActivity.class).setAction("com.hassan.murshid.SHORTCUT").putExtra("mode", d[0]);
                l.add(new android.content.pm.ShortcutInfo.Builder(this, d[0]).setShortLabel(d[1]).setLongLabel(d[2]).setIntent(it).build());
            }
            sm2.setDynamicShortcuts(l);
        } catch (Exception e) {}
    }

    void handleShortcutIntent(Intent i) {
        if (i == null || !"com.hassan.murshid.SHORTCUT".equals(i.getAction())) return;
        String m = i.getStringExtra("mode");
        if (m == null) return;
        i.setAction(null);
        pendingShortcut = m; shortcutTries = 0;
        ui.postDelayed(this::runPendingShortcut, 1500);
    }

    void retryShortcut() {
        if (++shortcutTries < 8) ui.postDelayed(this::runPendingShortcut, 1500); else pendingShortcut = null;
    }

    void runPendingShortcut() {
        if (pendingShortcut == null) return;
        if (camera == null || !resumed) { retryShortcut(); return; }
        if (galleryOpen) closeGallery();
        if (recording) { pendingShortcut = null; return; }
        String a = pendingShortcut;
        if (a.equals("selfie")) {
            pendingShortcut = null;
            if (!selfieOn) toggleSelfie(); else say("وضع السيلفي شغال", true);
            return;
        }
        if (selfieOn) { toggleSelfie(); retryShortcut(); return; }
        if (useFront) {
            closeCamera(); useFront = false; prefs.edit().putBoolean("front", false).apply(); openCamera();
            retryShortcut(); return;
        }
        pendingShortcut = null;
        if (a.equals("video")) startVideo(); else startTimer(3);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        handleShortcutIntent(i);
    }

    // ---------- settings ----------
    void refreshSettingsUi() {
        String vn = volMode == 0 ? "زيادة صورة ونقص فيديو" : "الاتنين صورة";
        btnVol.setText("زراير الصوت: " + vn);
        btnVol.setContentDescription("وظيفة زراير الصوت. الآن " + vn + ". اضغط للتغيير");
    }
    void cycleVol() {
        volMode = (volMode + 1) % 2;
        prefs.edit().putInt("vol", volMode).apply();
        refreshSettingsUi();
        say(volMode == 0 ? "زيادة الصوت تصوّر صورة، ونقص الصوت يبدأ أو يوقف فيديو" : "زيادة ونقص الصوت الاتنين بيصوّروا صورة", true);
    }

    // ---------- speech ----------
    boolean headphones() {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            for (android.media.AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int t = d.getType();
                if (t == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET || t == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                        || t == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || t == android.media.AudioDeviceInfo.TYPE_USB_HEADSET) return true;
            }
        } catch (Exception e) {}
        return false;
    }
    // while recording video, sound would be captured by the mic: only play tracking sound/speech with headphones (or when allowed)
    boolean recSoundOK() { return !recording || chkRecSound.isChecked() || headphones(); }
    void sayRec(String s) { bypassRec = true; try { say(s, true); } finally { bypassRec = false; } }

    void say(String s, boolean force) {
        if (galleryOpen && !force) return;
        if (recording && !bypassRec && !recSoundOK()) return;
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastSpoken < 2200) return;
        lastSpoken = now;
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am != null && am.isEnabled() && am.isTouchExplorationEnabled()) {
            root.announceForAccessibility(s);
        } else if (ttsReady) {
            tts.speak(s, TextToSpeech.QUEUE_FLUSH, null, "m");
        }
    }

    // ---------- permissions / lifecycle ----------
    boolean hasPerms() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sm != null) {
            Sensor g = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE), a = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (g != null) sm.registerListener(this, g, SensorManager.SENSOR_DELAY_GAME);
            if (a != null) sm.registerListener(this, a, SensorManager.SENSOR_DELAY_UI);
        }
        if (oel == null) oel = new android.view.OrientationEventListener(this, SensorManager.SENSOR_DELAY_UI) {
            @Override public void onOrientationChanged(int deg) {
                if (deg == ORIENTATION_UNKNOWN) return;
                deviceRot = ((deg + 45) / 90 % 4) * 90;
            }
        };
        if (oel.canDetectOrientation()) oel.enable();
        if (!hasPerms()) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, REQ_PERM);
        } else if (surfaceReady) {
            openCamera();
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (hasPerms()) {
            if (surfaceReady && resumed) openCamera();
        } else {
            say("لازم تسمح للتطبيق بالكاميرا والميكروفون عشان يشتغل", true);
        }
    }

    @Override protected void onPause() {
        resumed = false;
        if (oel != null) oel.disable();
        if (sm != null) sm.unregisterListener(this);
        if (recording) stopVideo(false);
        closeCamera();
        super.onPause();
    }

    @Override protected void onDestroy() {
        trackOn = false;
        try { if (installReceiver != null) unregisterReceiver(installReceiver); } catch (Exception e) {}
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }

    @Override public void surfaceCreated(SurfaceHolder h) { surfaceReady = true; if (resumed && hasPerms()) openCamera(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {}
    @Override public void surfaceDestroyed(SurfaceHolder h) { surfaceReady = false; closeCamera(); }

    // ---------- camera ----------
    void openCamera() {
        if (camera != null) return;
        try {
            int n = Camera.getNumberOfCameras();
            camId = -1;
            int want = useFront ? Camera.CameraInfo.CAMERA_FACING_FRONT : Camera.CameraInfo.CAMERA_FACING_BACK;
            for (int i = 0; i < n; i++) {
                Camera.getCameraInfo(i, info);
                if (info.facing == want) { camId = i; break; }
            }
            if (camId < 0) { say("الكاميرا دي مش موجودة في الموبايل", true); useFront = !useFront; return; }
            Camera.getCameraInfo(camId, info);
            camera = Camera.open(camId);
            Camera.Parameters p = camera.getParameters();

            CamcorderProfile prof = videoProfile();
            Camera.Size ps = pickPreview(p, prof);
            p.setPreviewSize(ps.width, ps.height);
            previewW = ps.width; previewH = ps.height;
            Camera.Size pic = pickPicture(p, ps);
            if (pic != null) p.setPictureSize(pic.width, pic.height);
            List<String> fm = p.getSupportedFocusModes();
            if (fm != null && fm.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            p.setRotation(info.orientation % 360);
            boolean flashOk = p.getSupportedFlashModes() != null && p.getSupportedFlashModes().contains(Camera.Parameters.FLASH_MODE_TORCH);
            chkFlash.setEnabled(flashOk);
            boolean autoFlashOk = p.getSupportedFlashModes() != null && p.getSupportedFlashModes().contains(Camera.Parameters.FLASH_MODE_AUTO);
            chkAutoFlash.setEnabled(autoFlashOk);
            if (flashOk && chkFlash.isChecked()) p.setFlashMode(Camera.Parameters.FLASH_MODE_TORCH);
            else if (autoFlashOk && chkAutoFlash.isChecked()) p.setFlashMode(Camera.Parameters.FLASH_MODE_AUTO);
            if (p.isZoomSupported()) { int mz = p.getMaxZoom(); p.setZoom(Math.min(mz, zoomStep * Math.max(1, mz / 5))); }
            camera.setParameters(p);
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
            int sw = root.getWidth();
            if (sw > 0) {
                lp = new FrameLayout.LayoutParams(sw, (int) (sw * (double) ps.width / ps.height), Gravity.TOP);
                surface.setLayoutParams(lp);
            }

            int sz = previewW * previewH * 3 / 2;
            buf1 = new byte[sz]; buf2 = new byte[sz];
            camera.addCallbackBuffer(buf1);
            camera.addCallbackBuffer(buf2);
            camera.setPreviewCallbackWithBuffer(previewCb);
            camera.startPreview();

            hwFaces = p.getMaxNumDetectedFaces() > 0;
            if (hwFaces) {
                camera.setFaceDetectionListener((faces, c) -> {
                    List<float[]> l = new ArrayList<>();
                    if (faces != null) for (Camera.Face f : faces) {
                        if (f.score < 30) continue;
                        float cx = (f.rect.centerX() + 1000f) / 2000f;
                        float cy = (f.rect.centerY() + 1000f) / 2000f;
                        float w = f.rect.width() / 2000f;
                        float h = f.rect.height() / 2000f;
                        l.add(new float[]{cx, cy, w, h});
                    }
                    hwFaceList = l;
                    hwFaceTime = SystemClock.elapsedRealtime();
                });
                try { camera.startFaceDetection(); } catch (Exception e) { hwFaces = false; }
            }
            btnSwitch.setText(useFront ? "تبديل الكاميرا: الأمامية" : "تبديل الكاميرا: الخلفية");
            btnSwitch.setContentDescription("تبديل الكاميرا بين الخلفية والأمامية. الآن " + (useFront ? "الأمامية" : "الخلفية"));
            lastMsg = ""; noFaceCount = 0; okCount = 0;
            applyShutter();
        } catch (Exception e) {
            closeCamera();
            say("تعذر فتح الكاميرا", true);
        }
    }

    // rotation tag for saved photos/videos: follows how the phone is actually held
    int captureRotation() {
        if (useFront) return (info.orientation + deviceRot) % 360;
        return (info.orientation - deviceRot + 360) % 360;
    }

    void closeCamera() {
        if (camera != null) {
            try { camera.setPreviewCallbackWithBuffer(null); } catch (Exception e) {}
            try { camera.setFaceDetectionListener(null); camera.stopFaceDetection(); } catch (Exception e) {}
            try { camera.stopPreview(); } catch (Exception e) {}
            try { camera.release(); } catch (Exception e) {}
            camera = null;
        }
    }

    CamcorderProfile videoProfile() {
        if (CamcorderProfile.hasProfile(camId, CamcorderProfile.QUALITY_720P)) return CamcorderProfile.get(camId, CamcorderProfile.QUALITY_720P);
        return CamcorderProfile.get(camId, CamcorderProfile.QUALITY_HIGH);
    }

    Camera.Size pickPreview(Camera.Parameters p, CamcorderProfile prof) {
        List<Camera.Size> l = p.getSupportedPreviewSizes();
        if (prof != null) for (Camera.Size s : l) if (s.width == prof.videoFrameWidth && s.height == prof.videoFrameHeight) return s;
        Camera.Size best = null;
        for (Camera.Size s : l) {
            if (Math.abs(s.width / (double) s.height - 16.0 / 9) < 0.03 && s.width <= 1280) {
                if (best == null || s.width > best.width) best = s;
            }
        }
        if (best != null) return best;
        for (Camera.Size s : l) if (s.width <= 1280 && (best == null || s.width > best.width)) best = s;
        return best != null ? best : l.get(0);
    }

    Camera.Size pickPicture(Camera.Parameters p, Camera.Size ps) {
        double ratio = ps.width / (double) ps.height;
        Camera.Size best = null;
        for (Camera.Size s : p.getSupportedPictureSizes()) {
            if (Math.abs(s.width / (double) s.height - ratio) < 0.03 && (long) s.width * s.height <= 12_000_000L) {
                if (best == null || (long) s.width * s.height > (long) best.width * best.height) best = s;
            }
        }
        return best;
    }

    void applyFlash(boolean on) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            List<String> m = p.getSupportedFlashModes();
            if (m == null || !m.contains(Camera.Parameters.FLASH_MODE_TORCH)) { say("الفلاش مش متاح في الكاميرا دي", true); return; }
            if (!on && chkAutoFlash.isChecked() && m.contains(Camera.Parameters.FLASH_MODE_AUTO)) p.setFlashMode(Camera.Parameters.FLASH_MODE_AUTO);
            else p.setFlashMode(on ? Camera.Parameters.FLASH_MODE_TORCH : Camera.Parameters.FLASH_MODE_OFF);
            camera.setParameters(p);
        } catch (Exception e) { say("تعذر تغيير الفلاش", true); }
    }

    void applyAutoFlash(boolean on) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            List<String> m = p.getSupportedFlashModes();
            if (m == null || !m.contains(Camera.Parameters.FLASH_MODE_AUTO)) { if (on) say("الفلاش التلقائي مش متاح في الكاميرا دي", true); return; }
            if (chkFlash.isChecked()) return; // the manual torch wins while it is on
            p.setFlashMode(on ? Camera.Parameters.FLASH_MODE_AUTO : Camera.Parameters.FLASH_MODE_OFF);
            camera.setParameters(p);
        } catch (Exception e) { say("تعذر تغيير الفلاش", true); }
    }

    void setZoomIdx(int n) throws Exception {
        Camera.Parameters p = camera.getParameters();
        int mz = p.getMaxZoom();
        n = Math.max(0, Math.min(mz, n));
        p.setZoom(n);
        camera.setParameters(p);
        zoomStep = Math.min(5, Math.round(n / (float) Math.max(1, mz / 5)));
        lastZoomAt = SystemClock.elapsedRealtime();
        lastMsg = ""; okCount = 0;
    }

    void toggleAutoZoom() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        try {
            if (!camera.getParameters().isZoomSupported()) { say("التقريب مش متاح على الكاميرا دي", true); return; }
        } catch (Exception e) { say("تعذر تشغيل التقريب التلقائي", true); return; }
        autoZoomOn = !autoZoomOn;
        btnAutoZoom.setText(autoZoomOn ? "التقريب التلقائي: شغال" : "التقريب التلقائي: مقفول");
        btnAutoZoom.setContentDescription("التقريب التلقائي على الوش. الآن " + (autoZoomOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
        if (autoZoomOn) {
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            clearMotion();
            chkGuide.setChecked(true);
            if (!chkAuto.isChecked()) chkAuto.setChecked(true);
            lastMsg = ""; okCount = 0; noFaceCount = 0;
            say("التقريب التلقائي شغال. هقرّب على الوش لوحدي، وبعدين أقول تمام جاهز وأصور", true);
        } else {
            try { setZoomIdx(0); } catch (Exception e) {}
            say("التقريب التلقائي اتقفل. رجّعت التقريب للوضع العادي", true);
        }
    }

    void toggleTrack() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        trackOn = !trackOn;
        if (trackOn) clearMotion();
        updateTrackUi();
        if (trackOn) {
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            chkGuide.setChecked(true);
            lastMsg = ""; okCount = 0; noFaceCount = 0; wasFace = false;
            say("التتبع الحي شغال. هسمعك صوت بيتحرك مع الوش: لو الوش ناحية الشمال الصوت في السماعة الشمال، ولو فوق النغمة أعلى. لما الوش يبقى في النص هقولك تمام. استخدم سماعة لو تقدر", true);
        } else {
            say("التتبع الحي اتقفل", true);
        }
    }

    void updateTrackUi() {
        btnTrack.setText(trackOn ? "التتبع الحي: شغال" : "التتبع الحي: مقفول");
        btnTrack.setContentDescription("التتبع الحي للوش. الآن " + (trackOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    void clearTrack() { if (trackOn) { trackOn = false; updateTrackUi(); } }
    void clearMotion() { if (motionOn) { motionOn = false; prevLum = null; updateMotionUi(); } }

    void toggleMotion() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        motionOn = !motionOn;
        if (motionOn) {
            clearTrack();
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            chkGuide.setChecked(true);
            prevLum = null; motFound = false; motTooBig = false; wasFace = false; lastMsg = ""; noFaceCount = 0; okCount = 0;
            say("تتبع هدف متحرك شغال. وجّه الكاميرا لحاجة بتتحرك، شخص ماشي أو حيوان، وهتابعها وأقولك مكانها، وبصوت بيتحرك معاها زي التتبع الحي. لو وش ظهر هتابع الوش. لازم الحاجة تفضل بتتحرك، لو وقفت خالص هقولك مفيش حركة", true);
        } else {
            say("تتبع الهدف المتحرك اتقفل", true);
        }
        updateMotionUi();
    }

    void updateMotionUi() {
        btnMotion.setText(motionOn ? "تتبع هدف متحرك: شغال" : "تتبع هدف متحرك: مقفول");
        btnMotion.setContentDescription("تتبع هدف متحرك زي شخص ماشي أو حيوان. الآن " + (motionOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    void toggleAutoVid() {
        autoVidOn = !autoVidOn;
        prefs.edit().putBoolean("autovid", autoVidOn).apply();
        updateAutoVidUi();
        if (autoVidOn) { chkGuide.setChecked(true); lastMsg = ""; okCount = 0; }
        say(autoVidOn ? "تسجيل الفيديو التلقائي شغال. لما الكادر يتظبط والموبايل يثبت هعلن وأعد تلاتة وأبدأ التسجيل لوحدي. التسجيل مش بيقف لوحده: وقّفه بزرار إيقاف التسجيل أو زرار الصوت" : "تسجيل الفيديو التلقائي اتقفل", true);
    }

    void updateAutoVidUi() {
        btnAutoVid.setText(autoVidOn ? "تسجيل فيديو تلقائي: شغال" : "تسجيل فيديو تلقائي: مقفول");
        btnAutoVid.setContentDescription("تسجيل فيديو تلقائي لما الكادر يتظبط والموبايل يثبت. الآن " + (autoVidOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    // automatic video: announce, count down from three, wait for steadiness, then start recording
    void autoVidStart() {
        if (countdownRunning || recording || camera == null) return;
        if (SystemClock.elapsedRealtime() < autoVidCooldownUntil) return;
        autoVidCooldownUntil = SystemClock.elapsedRealtime() + 15000;
        countdownRunning = true;
        say("الكادر مظبوط وثابت، هبدأ تسجيل فيديو بعد تلاتة", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) startVidWhenSteady(); else countdownRunning = false; }, 3500);
    }

    void startVidWhenSteady() {
        if (!countdownRunning || camera == null || recording) { countdownRunning = false; return; }
        if (shakeLevel <= 0.35f) { countdownRunning = false; toggleVideo(); return; }
        say("ثبّت إيدك", true);
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null || recording) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 7000;
                if (shakeLevel <= 0.3f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 3) { countdownRunning = false; toggleVideo(); return; }
                if (timeout) { countdownRunning = false; say("الموبايل لسه بيهتز، هحاول تاني لما الكادر يتظبط", true); return; }
                if (SystemClock.elapsedRealtime() - lastSpoken > 3500) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    // appearance trigger shared by the photo and video auto modes: fires once when a face shows up after the frame was empty for a while
    void appearanceTick(List<float[]> faces) {
        if (camera == null) return;
        long nowAF = SystemClock.elapsedRealtime();
        if (!faces.isEmpty()) {
            if (!hadFace && nowAF - faceLostAt >= 2500 && !countdownRunning && !recording) {
                if (chkAutoVidFace.isChecked() && nowAF >= autoVidFaceCooldownUntil) {
                    autoVidFaceCooldownUntil = nowAF + 15000;
                    autoVidFaceStart();
                } else if (chkAutoFace.isChecked() && nowAF >= autoFaceCooldownUntil) {
                    autoFaceCooldownUntil = nowAF + 12000;
                    autoFaceShot();
                }
            }
            hadFace = true;
        } else if (hadFace) {
            hadFace = false; faceLostAt = nowAF;
        }
    }

    // auto-start video when a person appears: announce, count down from three, wait for steadiness, start recording
    void autoVidFaceStart() {
        if (countdownRunning || recording || camera == null) return;
        countdownRunning = true;
        say("ظهر شخص في الكادر، هبدأ تسجيل فيديو بعد تلاتة", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) startVidWhenSteady(); else countdownRunning = false; }, 3500);
    }

    // auto capture on person appearing: announce, count down from three, wait for steadiness, shoot
    void autoFaceShot() {
        if (countdownRunning || recording || camera == null) return;
        countdownRunning = true;
        say("ظهر شخص في الكادر، هصور بعد تلاتة، ثبّت", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) shootWhenSteady(); }, 3500);
    }

    void toggleNight() {
        nightOn = !nightOn;
        prefs.edit().putBoolean("night", nightOn).apply();
        updateNightUi();
        say(nightOn ? "وضع الليل شغال. في الإضاءة الضعيفة هقولك ثبّت إيدك وأستنى الموبايل يهدى قبل ما أصور" : "وضع الليل اتقفل", true);
    }

    void updateNightUi() {
        btnNight.setText(nightOn ? "وضع الليل: شغال" : "وضع الليل: مقفول");
        btnNight.setContentDescription("وضع الليل. في الإضاءة الضعيفة يستنى الموبايل يثبت قبل التصوير. الآن " + (nightOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
    }

    // night mode: stricter steadiness wait before the shot in low light
    void shootWhenSteadyNight() {
        if (shakeLevel <= 0.22f) { countdownRunning = false; shootNow(); return; }
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 12000;
                if (shakeLevel <= 0.2f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 4 || timeout) {
                    say("تمام، بصور", true);
                    ui.postDelayed(() -> { countdownRunning = false; shootNow(); }, 400);
                    return;
                }
                if (SystemClock.elapsedRealtime() - lastSpoken > 4000) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    // stereo beep: pan = where the face is horizontally, pitch = how high it is, centred = double high-low chime
    void trackBeep(float cx, float cy, boolean centred) {
        long now = SystemClock.elapsedRealtime();
        if (beepBusy || now - lastBeep < 600) return;
        lastBeep = now; beepBusy = true;
        final float pan = Math.max(-1f, Math.min(1f, (cx - 0.5f) * 3f));
        final float freq = centred ? 880f : 440f + (0.5f - cy) * 900f;
        final boolean ctr = centred;
        new Thread(() -> {
            AudioTrack at = null;
            try {
                int sr = 22050, n = sr * (ctr ? 260 : 110) / 1000;
                short[] d = new short[n * 2];
                float lg = pan <= 0 ? 1f : 1f - pan, rg = pan >= 0 ? 1f : 1f + pan;
                if (ctr) { lg = 1f; rg = 1f; }
                for (int i = 0; i < n; i++) {
                    float f = ctr ? (i < n / 2 ? 880f : 1175f) : freq;
                    float env = Math.min(1f, Math.min(i, n - i) / (sr * 0.008f));
                    short v = (short) (Math.sin(2 * Math.PI * f * i / sr) * 9000 * env);
                    d[2 * i] = (short) (v * lg); d[2 * i + 1] = (short) (v * rg);
                }
                at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, d.length * 2, AudioTrack.MODE_STATIC);
                at.write(d, 0, d.length);
                at.play();
                Thread.sleep(n * 1000L / sr + 40);
            } catch (Exception e) {
            } finally { try { if (at != null) { at.stop(); at.release(); } } catch (Exception e) {} beepBusy = false; }
        }).start();
    }

    // vibration rhythm: far = one slow tick, closer = two ticks, near = fast triple, centred = long steady buzz
    void trackVibe(float cx, float cy, boolean centred) {
        if (!chkVib.isChecked()) return;
        long now = SystemClock.elapsedRealtime();
        float d = Math.max(Math.abs(cx - 0.5f), Math.abs(cy - 0.44f) * 0.8f);
        long gap; long[] pat;
        if (centred) { gap = 1100; pat = new long[]{0, 600}; }
        else if (d < 0.14f) { gap = 600; pat = new long[]{0, 35, 60, 35, 60, 35}; }
        else if (d < 0.25f) { gap = 900; pat = new long[]{0, 40, 90, 40}; }
        else { gap = 1300; pat = new long[]{0, 60}; }
        if (now - lastVib < gap) return;
        lastVib = now;
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createWaveform(pat, -1));
        } catch (Exception e) {}
    }

    String amount(float err) { float a = Math.abs(err); return a < 0.12f ? " شوية صغيرة" : a < 0.25f ? "" : " كتير"; }

    // returns true when it changed the zoom (or is waiting for it to settle), so guidance should skip this round
    boolean autoZoomTick() {
        if (camera == null || recording || countdownRunning || sceneMode) return false;
        long now = SystemClock.elapsedRealtime();
        if (now - lastZoomAt < 1400) return true;
        try {
            Camera.Parameters p = camera.getParameters();
            if (!p.isZoomSupported()) return false;
            int mz = p.getMaxZoom(), cur = p.getZoom();
            List<Integer> zr = p.getZoomRatios();
            int step = Math.max(1, mz / 10);
            int cap = mz;
            if (zr != null) { cap = 0; for (int i = 0; i < zr.size(); i++) if (zr.get(i) <= 300) cap = i; }
            if (lastFaces.isEmpty()) {
                if (noFaceCount >= 3 && cur > 0) { setZoomIdx(cur - step * 2); say("بوسّع الكادر عشان ألاقي الوش", false); return true; }
                return false;
            }
            float l = 9, r = -9, t = 9, b = -9;
            for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
            float w = r - l;
            if (trackOn && (Math.abs((l + r) / 2 - 0.5f) > 0.12f || Math.abs((t + b) / 2 - 0.45f) > 0.18f)) return false;
            if (w < 0.28f && cur < cap) {
                int nxt = Math.min(cap, cur + step);
                float ratio = zr != null ? zr.get(nxt) / (float) zr.get(cur) : 1.2f;
                boolean fits = 0.5f + (l - 0.5f) * ratio >= 0.04f && 0.5f + (r - 0.5f) * ratio <= 0.96f
                        && 0.5f + (t - 0.5f) * ratio >= 0.03f && 0.5f + (b - 0.5f) * ratio <= 0.97f;
                if (fits) { setZoomIdx(nxt); say("بقرّب على الوش", false); return true; }
            } else if (w > 0.7f && cur > 0) {
                setZoomIdx(cur - step); say("بوسّع الكادر شوية", false); return true;
            }
        } catch (Exception e) {}
        return false;
    }

    void toggleGroup() {
        groupOn = !groupOn;
        if (groupOn) clearMotion();
        if (groupOn && sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
        btnGroup.setText(groupOn ? "وضع الصورة الجماعية: شغال" : "وضع الصورة الجماعية: مقفول");
        btnGroup.setContentDescription("وضع الصورة الجماعية. الآن " + (groupOn ? "شغال. اضغط لإيقافه" : "مقفول. اضغط لتشغيله"));
        lastMsg = ""; noFaceCount = 0; okCount = 0;
        say(groupOn ? "وضع الصورة الجماعية شغال. هقولك لما الكل يبقى في الكادر، أو مين مقطوع من أنهي ناحية" : "وضع الصورة الجماعية اتقفل", true);
    }

    String groupMessage() {
        int n = lastFaces.size();
        if (n == 0) return "مفيش وشوش في الكادر";
        float l = 9, r = -9, t = 9, b = -9;
        for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
        boolean cutL = l < 0.03f, cutR = r > 0.97f;
        if (cutL && cutR) return "في ناس مقطوعين من الناحيتين، ابعد الموبايل شوية";
        if (cutL) return "في حد مقطوع من ناحية الشمال، حرّك الموبايل ناحية الشمال";
        if (cutR) return "في حد مقطوع من ناحية اليمين، حرّك الموبايل ناحية اليمين";
        if (t < 0.02f) return "في حد مقطوع من فوق، ارفع الموبايل لفوق شوية";
        if (b > 0.98f) return "في حد مقطوع من تحت، نزّل الموبايل شوية";
        if (r - l < 0.25f) return "قرّب الموبايل شوية";
        return null;
    }

    void toggleSelfie() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        selfieOn = !selfieOn;
        if (selfieOn) {
            selfiePrevFront = useFront;
            if (sceneMode) { sceneMode = false; prefs.edit().putBoolean("scene", false).apply(); updateModeUi(); }
            clearMotion();
            if (!useFront) { closeCamera(); useFront = true; prefs.edit().putBoolean("front", true).apply(); openCamera(); }
            chkGuide.setChecked(true);
            chkAuto.setOnCheckedChangeListener(null);
            chkAuto.setChecked(true);
            chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
            btnSelfie.setText("وضع السيلفي: شغال");
            btnSelfie.setContentDescription("وضع السيلفي. الآن شغال. اضغط لإيقافه");
            lastMsg = ""; noFaceCount = 0; okCount = 0;
            say("وضع السيلفي شغال. الكاميرا الأمامية. هوجهك لحد ما وشك يتظبط، وبعدين هعد تلاتة وأصور", true);
        } else {
            chkAuto.setOnCheckedChangeListener(null);
            chkAuto.setChecked(false);
            chkAuto.setOnCheckedChangeListener((c, on) -> { prefs.edit().putBoolean("auto", on).apply(); say(on ? "التقاط تلقائي شغال. لما الكادر يتظبط هعد تلاتة وأصور" : "التقاط تلقائي مقفول", true); });
            prefs.edit().putBoolean("auto", false).apply();
            if (!selfiePrevFront) { closeCamera(); useFront = false; prefs.edit().putBoolean("front", false).apply(); openCamera(); }
            btnSelfie.setText("وضع السيلفي: مقفول");
            btnSelfie.setContentDescription("وضع السيلفي. الآن مقفول. اضغط لتشغيله");
            say("وضع السيلفي اتقفل", true);
        }
    }

    // shake check before the shot: say hold steady, wait until the hand is still, say OK, shoot
    void shootWhenSteady() {
        if (shakeLevel <= 0.35f) { countdownRunning = false; shootNow(); return; }
        say("ثبّت إيدك", true);
        final long t0 = SystemClock.elapsedRealtime();
        final int[] calm = {0};
        ui.postDelayed(new Runnable() {
            @Override public void run() {
                if (!countdownRunning || camera == null) { countdownRunning = false; return; }
                boolean timeout = SystemClock.elapsedRealtime() - t0 > 7000;
                if (shakeLevel <= 0.3f) calm[0]++; else calm[0] = 0;
                if (calm[0] >= 3 || timeout) {
                    say("تمام", true);
                    ui.postDelayed(() -> { countdownRunning = false; shootNow(); }, 500);
                    return;
                }
                if (SystemClock.elapsedRealtime() - lastSpoken > 3500) say("ثبّت إيدك", true);
                ui.postDelayed(this, 300);
            }
        }, 300);
    }

    void switchCamera() {
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (selfieOn) { selfieOn = false; btnSelfie.setText("وضع السيلفي: مقفول"); btnSelfie.setContentDescription("وضع السيلفي. الآن مقفول. اضغط لتشغيله"); }
        closeCamera();
        useFront = !useFront;
        prefs.edit().putBoolean("front", useFront).apply();
        openCamera();
        say(useFront ? "الكاميرا الأمامية" : "الكاميرا الخلفية", true);
    }

    // ---------- shooting ----------
    @Override public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_VOLUME_UP) { if (e.getRepeatCount() == 0) takePhoto(); return true; }
        if (code == KeyEvent.KEYCODE_VOLUME_DOWN) { if (e.getRepeatCount() == 0) { if (volMode == 1) takePhoto(); else toggleVideo(); } return true; }
        return super.onKeyDown(code, e);
    }
    @Override public boolean onKeyUp(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) return true;
        return super.onKeyUp(code, e);
    }

    void takePhoto() {
        if (nightOn && camera != null && !recording && !countdownRunning && lastMean < 60) {
            countdownRunning = true;
            say("إضاءة ضعيفة. ثبّت إيدك كويس، هصور أول ما الموبايل يهدى", true);
            shootWhenSteadyNight();
            return;
        }
        shootNow();
    }
    void shootNow() { retryN = 0; bestData = null; bestScore = -1; burstN = 0; takePhotoOnce(); }

    // quality: {mean brightness, sharpness (variance of Laplacian on ~600px gray image)}
    float[] photoQuality(byte[] d) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        int ss = 1; while (Math.max(o.outWidth, o.outHeight) / ss > 1300) ss *= 2;
        o = new android.graphics.BitmapFactory.Options(); o.inSampleSize = ss;
        Bitmap bm = android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        if (bm == null) return new float[]{128, 999};
        int w = bm.getWidth(), h = bm.getHeight();
        int[] px = new int[w * h];
        bm.getPixels(px, 0, w, 0, 0, w, h);
        bm.recycle();
        float[] g = new float[w * h];
        double sum = 0;
        for (int i = 0; i < px.length; i++) { int c = px[i]; g[i] = 0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255); sum += g[i]; }
        double ls = 0, ls2 = 0; long n = 0;
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) {
            int i = y * w + x;
            double l = 4 * g[i] - g[i - 1] - g[i + 1] - g[i - w] - g[i + w];
            ls += l; ls2 += l * l; n++;
        }
        double var = n > 0 ? ls2 / n - (ls / n) * (ls / n) : 999;
        // scale by size so the number does not depend on the photo resolution
        float sharp = (float) (var * (1300f / Math.max(w, h)) * 0.5f);
        return new float[]{(float) (sum / (w * h)), sharp};
    }

    void takePhotoOnce() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        try {
            try { Camera.Parameters cp = camera.getParameters(); cp.setRotation(captureRotation()); camera.setParameters(cp); } catch (Exception e) {}
            camera.takePicture(null, null, (data, c) -> {
                try { c.startPreview(); } catch (Exception e) {}
                try { if (hwFaces) c.startFaceDetection(); } catch (Exception e) {}
                try { c.setPreviewCallbackWithBuffer(previewCb); c.addCallbackBuffer(buf1); c.addCallbackBuffer(buf2); } catch (Exception e) {}
                if (chkBurst.isChecked()) {
                    float[] bq;
                    try { bq = photoQuality(data); } catch (Throwable t) { bq = new float[]{128, 999}; }
                    float bscore = bq[1] * (bq[0] < 45 || bq[0] > 225 ? 0.3f : 1f);
                    if (bscore > bestScore) { bestScore = bscore; bestData = data; }
                    burstN++;
                    if (burstN < 3) {
                        ui.postDelayed(() -> { if (camera != null && !recording) takePhotoOnce(); }, 600);
                    } else {
                        boolean ok = savePhoto(bestData != null ? bestData : data);
                        burstN = 0; bestData = null; bestScore = -1;
                        say(ok ? "صورت تلات لقطات وحفظت الأوضح فيهم" : "فشل حفظ الصورة", true);
                    }
                    return;
                }
                if (!chkCheck.isChecked()) {
                    boolean ok = savePhoto(data);
                    say(ok ? "تم التقاط الصورة وحفظها" : "فشل حفظ الصورة", true);
                    return;
                }
                float[] q;
                try { q = photoQuality(data); } catch (Throwable t) { q = new float[]{128, 999}; }
                String bad = q[0] < 45 ? "مظلمة" : q[0] > 225 ? "مضيئة أوي" : q[1] < 25 ? "مهزوزة أو مش واضحة" : null;
                float score = q[1] * (q[0] < 45 || q[0] > 225 ? 0.3f : 1f);
                if (score > bestScore) { bestScore = score; bestData = data; }
                if (bad == null) {
                    boolean ok = savePhoto(data);
                    retryN = 0; bestData = null; bestScore = -1;
                    say(ok ? "الصورة كويسة وواضحة، واتحفظت" : "فشل حفظ الصورة", true);
                } else if (retryN < 2) {
                    retryN++;
                    say("الصورة " + bad + ". هصور تاني، ثبّت إيدك" + (q[0] < 45 ? " وزوّد النور" : ""), true);
                    ui.postDelayed(() -> { if (camera != null && !recording) takePhotoOnce(); }, 2500);
                } else {
                    boolean ok = savePhoto(bestData != null ? bestData : data);
                    retryN = 0; bestData = null; bestScore = -1;
                    say("صورت تلات مرات والصورة لسه " + bad + ". حفظت أحسن واحدة" + (ok ? "" : " بس فشل الحفظ"), true);
                }
            });
        } catch (Exception e) { say("تعذر التقاط الصورة", true); }
    }

    boolean savePhoto(byte[] data) {
        try {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            String name = "Photoblind_" + System.currentTimeMillis() + ".jpg";
            v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Photoblind");
            Uri u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            OutputStream os = cr.openOutputStream(u);
            os.write(data); os.close();
            lastMedia = u; lastMediaType = "image/jpeg";
            markSelfie(name);
            return true;
        } catch (Exception e) { return false; }
    }

    void toggleVideo() {
        if (recording) stopVideo(true); else startVideo();
    }

    void startVideo() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            if (dir != null && !dir.exists()) dir.mkdirs();
            videoFile = new File(dir, "Photoblind_" + System.currentTimeMillis() + ".mp4");
            markSelfie(videoFile.getName());
            camera.unlock();
            recorder = new MediaRecorder();
            recorder.setCamera(camera);
            recorder.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
            recorder.setVideoSource(MediaRecorder.VideoSource.CAMERA);
            recorder.setProfile(videoProfile());
            recorder.setOutputFile(videoFile.getAbsolutePath());
            recorder.setOrientationHint(captureRotation());
            recorder.setPreviewDisplay(holder.getSurface());
            recorder.prepare();
            recorder.start();
            recording = true;
            recSeconds = 0; lowAmpCount = 0; lastMicWarn = 0;
            ui.postDelayed(recTick, 1000);
            btnVideo.setText("إيقاف التسجيل");
            btnVideo.setContentDescription("إيقاف تسجيل الفيديو");
            sayRec(trackOn ? (recSoundOK() ? "بدأ التسجيل، التتبع الحي شغال" : "بدأ التسجيل، التتبع الحي بالاهتزاز بس") : "بدأ التسجيل");
            trackWarned = false;
        } catch (Exception e) {
            cleanupRecorder(true);
            try { camera.lock(); } catch (Exception x) {}
            say("تعذر بدء التسجيل", true);
        }
    }

    void stopVideo(boolean announce) {
        autoVidCooldownUntil = SystemClock.elapsedRealtime() + 30000;
        autoVidFaceCooldownUntil = SystemClock.elapsedRealtime() + 30000;
        boolean ok = true;
        ui.removeCallbacks(recTick);
        try { recorder.stop(); } catch (RuntimeException e) { ok = false; }
        try { recorder.reset(); recorder.release(); } catch (Exception e) {}
        recorder = null;
        final File f = videoFile;
        videoFile = null;
        recording = false;
        btnVideo.setText("بدء تسجيل فيديو");
        btnVideo.setContentDescription("بدء تسجيل فيديو");
        closeCamera();
        if (resumed && surfaceReady) openCamera();
        if (!ok || f == null) {
            if (f != null) f.delete();
            if (announce) say("التسجيل كان قصير جدا ولم يُحفظ", true);
            return;
        }
        if (announce) say(trackWarned ? "جاري حفظ الفيديو. التتبع مكانش شغال أثناء التسجيل على التليفون ده" : "جاري حفظ الفيديو", true);
        new Thread(() -> finishVideo(f, announce)).start();
    }

    // verify the finished file, then publish it to the gallery in one piece
    void finishVideo(File f, boolean announce) {
        long durMs = 0;
        try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(f.getAbsolutePath());
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String hv = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO);
            r.release();
            durMs = d == null ? 0 : Long.parseLong(d);
            if (!"yes".equals(hv)) durMs = 0;
        } catch (Exception e) { durMs = 0; }
        if (durMs < 300 || f.length() < 2000) {
            f.delete();
            if (announce) ui.post(() -> say("الفيديو ما اتسجلش صح ولم يُحفظ", true));
            return;
        }
        Uri u = null;
        boolean ok = false;
        try {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.Video.Media.DISPLAY_NAME, f.getName());
            v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            v.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Photoblind");
            v.put(MediaStore.Video.Media.IS_PENDING, 1);
            u = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
            ParcelFileDescriptor pfd = cr.openFileDescriptor(u, "w");
            java.io.FileOutputStream os = new java.io.FileOutputStream(pfd.getFileDescriptor());
            FileInputStream is = new FileInputStream(f);
            byte[] b = new byte[64 * 1024];
            int n;
            long total = 0;
            while ((n = is.read(b)) > 0) { os.write(b, 0, n); total += n; }
            os.flush();
            try { pfd.getFileDescriptor().sync(); } catch (Exception e) {}
            os.close(); is.close(); pfd.close();
            ok = total == f.length();
            ContentValues v2 = new ContentValues();
            v2.put(MediaStore.Video.Media.IS_PENDING, 0);
            cr.update(u, v2, null, null);
        } catch (Exception e) { ok = false; }
        if (ok) {
            f.delete();
            lastMedia = u; lastMediaType = "video/mp4";
            final long sec = durMs / 1000;
            if (announce) ui.post(() -> say("تم حفظ الفيديو كامل، مدته " + sec + " ثانية", true));
        } else {
            try { if (u != null) getContentResolver().delete(u, null, null); } catch (Exception e) {}
            if (announce) ui.post(() -> say("فشل حفظ الفيديو في المعرض، النسخة محفوظة جوه التطبيق", true));
        }
    }

    void cleanupRecorder(boolean delete) {
        try { if (recorder != null) { recorder.reset(); recorder.release(); } } catch (Exception e) {}
        recorder = null;
        if (delete && videoFile != null) { videoFile.delete(); }
        videoFile = null;
    }

    void shareLast() {
        if (lastMedia == null) { say("مفيش صورة أو فيديو اتحفظ في الجلسة دي", true); return; }
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(lastMediaType);
            i.putExtra(Intent.EXTRA_STREAM, lastMedia);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "مشاركة");
            c.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(c);
        } catch (Exception e) { say("تعذرت المشاركة", true); }
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            gyroSum += (float) Math.sqrt(e.values[0]*e.values[0] + e.values[1]*e.values[1] + e.values[2]*e.values[2]);
            gyroN++;
            shakeLevel = 0.9f * shakeLevel + 0.1f * (float) Math.sqrt(e.values[0]*e.values[0] + e.values[1]*e.values[1] + e.values[2]*e.values[2]);
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            gAx = 0.8f * gAx + 0.2f * e.values[0];
            gAy = 0.8f * gAy + 0.2f * e.values[1];
        }
    }
    @Override public void onAccuracyChanged(Sensor s, int a) {}

    void switchMode() {
        sceneMode = !sceneMode;
        if (sceneMode) clearMotion();
        prefs.edit().putBoolean("scene", sceneMode).apply();
        updateModeUi();
        lastMsg = ""; noFaceCount = 0;
        say(sceneMode ? "وضع المشهد. هوجهك في الإضاءة وثبات الموبايل" : "وضع أنا. هوجهك في الوجه والزاوية", true);
    }

    void updateModeUi() {
        String t = sceneMode ? "الوضع: مشهد (إضاءة وثبات)" : "الوضع: أنا (وجه وزاوية)";
        btnMode.setText(t);
        btnMode.setContentDescription("تبديل الوضع. الآن " + (sceneMode ? "وضع مشهد، توجيه الإضاءة والثبات" : "وضع أنا، توجيه الوجه والزاوية"));
    }

    // tilt: null if upright. The phone leans left when roll > 0, so say which way to tilt it back.
    String tiltMessage() {
        if (Math.abs(gAy) < 5) return null;
        double roll = Math.toDegrees(Math.atan2(gAx, gAy));
        if (roll > 8) return "الموبايل مايل شمال، ميّله يمين شوية";
        if (roll < -8) return "الموبايل مايل يمين، ميّله شمال شوية";
        return null;
    }

    String posWord(float x) { return x < 0.4f ? "ناحية الشمال" : (x > 0.6f ? "ناحية اليمين" : "في النص"); }

    String facesDescription() {
        int n = lastFaces.size();
        if (n == 0) return "مفيش وش في الكادر";
        if (n == 1) return "في وش واحد " + posWord(lastFaces.get(0)[0]);
        List<float[]> sorted = new ArrayList<>(lastFaces);
        java.util.Collections.sort(sorted, (a, b) -> Float.compare(a[0], b[0]));
        StringBuilder sb = new StringBuilder(n == 2 ? "في وشين: " : "في " + n + " وشوش: ");
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) sb.append("، ");
            sb.append(posWord(sorted.get(i)[0]));
        }
        return sb.toString();
    }

    // scene mode: steadiness + tilt + light
    String sceneMessage() {
        float shake = gyroN > 0 ? gyroSum / gyroN : 0;
        gyroSum = 0; gyroN = 0;
        double roll = Math.toDegrees(Math.atan2(gAx, gAy));
        if (shake > 0.35f) return "الموبايل بيهتز، ثبّته";
        String tm = tiltMessage();
        if (tm != null) return tm;
        float[] f = biggest(lastFaces);
        if (f != null) {
            float l = f[0] - f[2] / 2, r = f[0] + f[2] / 2, t = f[1] - f[3] / 2, b = f[1] + f[3] / 2;
            if (l < 0.01f) return "الشخص مقصوص من الشمال، حرّك الموبايل شمال شوية";
            if (r > 0.99f) return "الشخص مقصوص من اليمين، حرّك الموبايل يمين شوية";
            if (t < 0.01f) return "الشخص مقصوص من فوق، ارفع الموبايل شوية";
            if (b > 0.99f) return "الشخص مقصوص من تحت، نزّل الموبايل شوية";
        }
        if (chkDist.isChecked()) {
            if (f != null) {
                if (f[3] > 0.65f) return "الشخص قريب أوي، ابعد الموبايل شوية";
                if (f[3] < 0.25f) return "الشخص بعيد، قرّب الموبايل شوية";
            }
        }
        return lightIssue();
    }

    // ---------- analysis ----------
    final Camera.PreviewCallback previewCb = (data, c) -> {
        long now = SystemClock.elapsedRealtime();
        if (now - lastAnalysis >= (trackOn || motionOn ? 350 : 700) && !recordingBusy()) {
            lastAnalysis = now;
            try { analyze(data); } catch (Exception e) {}
        }
        try { c.addCallbackBuffer(data); } catch (Exception e) {}
    };
    boolean recordingBusy() { return recording && !(trackOn || motionOn); }

    // result of last analysis
    float lastMean = 128, lastFaceLuma = 0, lastBgLuma = 0;
    List<float[]> lastFaces = new ArrayList<>();

    void analyze(byte[] nv21) {
        if (galleryOpen) return;
        final int W = previewW, H = previewH;
        final int step = 4;
        final int dw = H / step / 2 * 2; // rotated width
        final int dh = W / step;         // rotated height
        short[] px = new short[dw * dh];
        int[] lum = new int[dw * dh];
        long sum = 0;
        for (int sy = 0; sy < H / step * step && sy / step < dw; sy++) {
            if (sy % step != 0) continue;
            for (int sx = 0; sx < W / step * step; sx++) {
                if (sx % step != 0) continue;
                int y = nv21[sy * W + sx] & 0xFF;
                int x2 = dw - 1 - (sy / step); // rotate 90 CW
                int y2 = sx / step;
                if (x2 < 0 || x2 >= dw || y2 >= dh) continue;
                if (useFront) x2 = dw - 1 - x2; // mirror to match the preview
                px[y2 * dw + x2] = (short) (((y >> 3) << 11) | ((y >> 2) << 5) | (y >> 3));
                lum[y2 * dw + x2] = y;
                sum += y;
            }
        }
        lastMean = sum / (float) (dw * dh);

        if (motionOn) computeMotion(lum, dw, dh);
        List<float[]> faces = new ArrayList<>();
        long nowT = SystemClock.elapsedRealtime();
        boolean hwOk = false;
        if (hwFaces && nowT - hwFaceTime < 1500 && !hwFaceList.isEmpty()) {
            faces.addAll(hwFaceList);
            hwOk = true;
        }
        if (!hwOk) {
            // software fallback, also when the hardware detector misses: the detector only
            // finds upright faces, so try the rotation matching how the phone is held first,
            // then the other rotations, so a sideways or upside-down face is still found
            Bitmap bmp = Bitmap.createBitmap(dw, dh, Bitmap.Config.RGB_565);
            bmp.copyPixelsFromBuffer(ShortBuffer.wrap(px));
            int expected = ((deviceRot + 45) / 90) % 4;
            int[] order = {expected, 0, 1, 2, 3};
            for (int oi = 0; oi < order.length; oi++) {
                int r = order[oi];
                if (oi > 0 && r == expected) continue;
                Bitmap rb = bmp;
                if (r != 0) {
                    android.graphics.Matrix mx = new android.graphics.Matrix();
                    mx.postRotate(r * 90);
                    try { rb = Bitmap.createBitmap(bmp, 0, 0, dw, dh, mx, false); } catch (Exception e) { continue; }
                }
                int rw = rb.getWidth(), rh = rb.getHeight();
                FaceDetector fd = new FaceDetector(rw, rh, 6);
                FaceDetector.Face[] fs = new FaceDetector.Face[6];
                int n = fd.findFaces(rb, fs);
                for (int i = 0; i < n; i++) {
                    if (fs[i] == null || fs[i].confidence() < 0.4f) continue;
                    PointF m = new PointF();
                    fs[i].getMidPoint(m);
                    float len = fs[i].eyesDistance() * 2.4f;
                    float cxn = m.x / rw, cyn = m.y / rh;
                    float axn, ayn, fw, fh;
                    if (r == 0) { axn = cxn; ayn = cyn; fw = len / rw; fh = len / rh * 1.3f; }
                    else if (r == 2) { axn = 1 - cxn; ayn = 1 - cyn; fw = len / rw; fh = len / rh * 1.3f; }
                    else if (r == 1) { axn = cyn; ayn = 1 - cxn; fw = len / rh; fh = len / rw * 1.3f; }
                    else { axn = 1 - cyn; ayn = cxn; fw = len / rh; fh = len / rw * 1.3f; }
                    faces.add(new float[]{axn, ayn + fh * 0.1f, fw, fh});
                }
                if (rb != bmp) rb.recycle();
                if (!faces.isEmpty()) break;
            }
            bmp.recycle();
        }
        lastFaces = faces;
        if (sceneMode) {
            // scene mode now detects faces too, so the appearance triggers work when filming other people
            lastFaceLuma = 0; lastBgLuma = lastMean;
            appearanceTick(faces);
            if (chkGuide.isChecked()) guideScene(false);
            return;
        }
        appearanceTick(faces);
        // luminance inside the biggest face vs outside
        lastFaceLuma = 0; lastBgLuma = lastMean;
        float[] big = biggest(faces);
        if (big != null) {
            int x0 = Math.max(0, (int) ((big[0] - big[2] / 2) * dw)), x1 = Math.min(dw, (int) ((big[0] + big[2] / 2) * dw));
            int y0 = Math.max(0, (int) ((big[1] - big[3] / 2) * dh)), y1 = Math.min(dh, (int) ((big[1] + big[3] / 2) * dh));
            long fs2 = 0; int fc = 0;
            for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) { fs2 += lum[y * dw + x]; fc++; }
            if (fc > 20) {
                lastFaceLuma = fs2 / (float) fc;
                int bc = dw * dh - fc;
                if (bc > 0) lastBgLuma = (sum - fs2) / (float) bc;
            }
        }
        if (trackOn && !countdownRunning) {
            float[] tb = biggest(faces);
            if (faces.size() > 1) { float l = 9, r = -9, t = 9, b = -9; for (float[] q : faces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); } tb = new float[]{(l + r) / 2, (t + b) / 2, r - l, b - t}; }
            if (tb != null) {
                lastSeenCx = tb[0]; wasFace = true;
                boolean ctr = Math.abs(tb[0] - 0.5f) <= 0.1f && tb[1] > 0.3f && tb[1] < 0.58f;
                if (recSoundOK()) trackBeep(tb[0], tb[1], ctr);
                trackVibe(tb[0], tb[1], ctr);
            } else if (wasFace && noFaceCount >= 1) {
                wasFace = false;
                if (recording) { try { Vibrator vv = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (vv != null) vv.vibrate(VibrationEffect.createWaveform(new long[]{0, 300, 150, 300}, -1)); } catch (Exception e) {} }
                say("الوش راح ناحية " + (lastSeenCx < 0.5f ? "الشمال" : "اليمين") + "، لف الموبايل ناحيتها", true);
            }
        }
        if (motionOn && !countdownRunning) {
            float[] fb = biggest(faces);
            float mx, my; boolean have;
            if (fb != null) { mx = fb[0]; my = fb[1]; have = true; }
            else if (motFound) { mx = motCx; my = motCy; have = true; }
            else { mx = 0; my = 0; have = false; }
            if (have) {
                lastSeenCx = mx; wasFace = true;
                boolean ctr = Math.abs(mx - 0.5f) <= 0.12f && my > 0.3f && my < 0.6f;
                if (recSoundOK()) trackBeep(mx, my, ctr);
                trackVibe(mx, my, ctr);
            } else if (wasFace) {
                wasFace = false;
                if (recording) { try { Vibrator vv = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (vv != null) vv.vibrate(VibrationEffect.createWaveform(new long[]{0, 300, 150, 300}, -1)); } catch (Exception e) {} }
                say(motTooBig ? "الكادر كله بيتحرك، ثبّت الموبايل شوية" : "الهدف بطل يتحرك أو راح من الكادر", true);
            }
        }
        if (chkGuide.isChecked()) guide(false);
    }

    // moving-subject tracking: frame differencing on the luma grid
    void computeMotion(int[] lum, int dw, int dh) {
        int n = dw * dh;
        if (prevLum == null || prevLum.length != n) {
            prevLum = new int[n];
            System.arraycopy(lum, 0, prevLum, 0, n);
            motFound = false; motTooBig = false;
            return;
        }
        int[] xs = new int[n], ys = new int[n];
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            int d = lum[i] - prevLum[i]; if (d < 0) d = -d;
            prevLum[i] = lum[i];
            if (d > 26) { xs[cnt] = i % dw; ys[cnt] = i / dw; cnt++; }
        }
        if (cnt < n * 0.004f) { motFound = false; motTooBig = false; return; }
        if (cnt > n * 0.5f) { motFound = false; motTooBig = true; return; }
        motTooBig = false;
        int[] sx = java.util.Arrays.copyOf(xs, cnt); java.util.Arrays.sort(sx);
        int[] sy = java.util.Arrays.copyOf(ys, cnt); java.util.Arrays.sort(sy);
        int lo = (int) (cnt * 0.05f), hi = Math.max(lo, (int) (cnt * 0.95f) - 1);
        int minx = sx[lo], maxx = sx[hi], miny = sy[lo], maxy = sy[hi];
        motCx = (minx + maxx + 1) / 2f / dw; motCy = (miny + maxy + 1) / 2f / dh;
        motCov = ((float) (maxx - minx + 1) / dw) * ((maxy - miny + 1) / dh);
        motFound = true;
    }

    String motionMessage() {
        if (motTooBig) return "الكادر كله بيتحرك، ثبّت الموبايل شوية";
        if (!motFound) return "مفيش حركة واضحة في الكادر";
        if (motCx < 0.38f) return "الهدف ناحية الشمال، حرّك الموبايل ناحية الشمال" + amount(motCx - 0.5f);
        if (motCx > 0.62f) return "الهدف ناحية اليمين، حرّك الموبايل ناحية اليمين" + amount(motCx - 0.5f);
        if (motCy < 0.3f) return "الهدف فوق، ارفع الموبايل" + amount(motCy - 0.45f);
        if (motCy > 0.62f) return "الهدف تحت، نزّل الموبايل" + amount(motCy - 0.45f);
        return null;
    }

    float[] biggest(List<float[]> faces) {
        float[] b = null;
        for (float[] f : faces) if (b == null || f[2] > b[2]) b = f;
        return b;
    }

    String lightIssue() {
        if (lastMean < 50) return "الإضاءة ضعيفة، افتح نور أو شغّل الفلاش";
        if (lastMean > 205) return "الإضاءة قوية أوي";
        if (lastFaceLuma > 0 && lastBgLuma > 90 && lastFaceLuma < lastBgLuma * 0.6f) return "النور جاي من ورا، لف ناحية النور";
        if (lastFaceLuma > 0 && lastFaceLuma < 55) return "الوش مضلم، زوّد النور";
        return null;
    }

    // returns the guidance sentence for the current state (null = all good)
    String framingMessage() {
        if (groupOn) return groupMessage();
        if (motionOn && biggest(lastFaces) == null) return motionMessage();
        float[] f = biggest(lastFaces);
        if (f == null) return "مفيش وش في الكادر";
        if (lastFaces.size() > 1) {
            float l = 9, r = -9, t = 9, b = -9;
            for (float[] q : lastFaces) { l = Math.min(l, q[0] - q[2] / 2); r = Math.max(r, q[0] + q[2] / 2); t = Math.min(t, q[1] - q[3] / 2); b = Math.max(b, q[1] + q[3] / 2); }
            f = new float[]{(l + r) / 2, (t + b) / 2, r - l, b - t};
        }
        float cx = f[0], cy = f[1], fw = f[2], fh = f[3];
        float left = cx - fw / 2, right = cx + fw / 2, top = cy - fh / 2, bottom = cy + fh / 2;
        // part of the face outside the frame: fix that before any distance advice
        if (left < 0.01f) return "الوش مقصوص من الشمال، حرّك الموبايل ناحية الشمال شوية";
        if (right > 0.99f) return "الوش مقصوص من اليمين، حرّك الموبايل ناحية اليمين شوية";
        if (top < 0.01f) return "الوش مقصوص من فوق، ارفع الموبايل شوية";
        if (bottom > 0.99f) return "الوش مقصوص من تحت، نزّل الموبايل شوية";
        if (chkDist.isChecked()) {
            // target: the whole head fits with margin, face height about 50-65% of frame height
            if (fh > 0.65f) return "قريب أوي، ابعد الموبايل شوية عشان الوش كله يدخل في الكادر";
            if (fh < 0.5f) return "بعيد، قرّب الموبايل شوية";
        } else {
            if (fw > 0.75f) return "قريب أوي، ابعد الموبايل شوية";
            if (fw < 0.2f) return "بعيد، قرّب الموبايل";
        }
        if (trackOn) {
            if (left < 0.02f || cx < 0.4f) return "حرّك الموبايل ناحية الشمال" + amount(cx - 0.5f);
            if (right > 0.98f || cx > 0.6f) return "حرّك الموبايل ناحية اليمين" + amount(cx - 0.5f);
            if (top < 0.02f || cy < 0.3f) return "ارفع الموبايل لفوق" + amount(cy - 0.45f);
            if (bottom > 0.98f || cy > 0.58f) return "نزّل الموبايل لتحت" + amount(cy - 0.45f);
            return null;
        }
        if (left < 0.02f || cx < 0.35f) return "حرّك الموبايل ناحية الشمال";
        if (right > 0.98f || cx > 0.65f) return "حرّك الموبايل ناحية اليمين";
        if (top < 0.02f || cy < 0.28f) return "ارفع الموبايل لفوق شوية";
        if (bottom > 0.98f || cy > 0.6f) return "نزّل الموبايل لتحت شوية";
        return null;
    }

    void guide(boolean describe) {
        if (describe) {
            String fm = framingMessage();
            String li = lightIssue();
            int n = lastFaces.size();
            StringBuilder sb = new StringBuilder();
            sb.append(facesDescription()).append(". ");
            if (n > 0) sb.append(fm == null ? "الكادر مظبوط. " : fm + ". ");
            String tm0 = tiltMessage();
            if (tm0 != null) sb.append(tm0).append(". ");
            sb.append(li == null ? "الإضاءة كويسة." : li);
            say(sb.toString(), true);
            return;
        }
        if (autoZoomOn && autoZoomTick()) return;
        String fm = framingMessage();
        if (fm != null && fm.startsWith("مفيش")) {
            noFaceCount++;
            if (noFaceCount < 2) return;
        } else noFaceCount = 0;
        String li = lightIssue();
        String tm = tiltMessage();
        String msg;
        if (fm != null) { msg = fm; okCount = 0; }
        else if (tm != null) { msg = tm; okCount = 0; }
        else if (li != null) { msg = li; okCount = 0; }
        else { okCount++; msg = (autoZoomOn && !groupOn) ? "تمام جاهز" : groupOn ? "تمام، الكل في الكادر، " + (lastFaces.size() == 1 ? "وش واحد" : lastFaces.size() + " وشوش") : "تمام، الكادر مظبوط"; if (okCount >= 3 && autoVidOn) { okCount = 0; autoVidStart(); return; } if (chkAuto.isChecked() && !motionOn && okCount >= 3) { okCount = 0; autoShot(); return; } }
        // announce a change in the number of faces (needs two matching readings in a row)
        int nf = lastFaces.size();
        if (nf == pendCount) pendRuns++; else { pendCount = nf; pendRuns = 1; }
        if (pendRuns >= 2 && nf != lastAnnCount) {
            boolean first = lastAnnCount == -1 && nf == 1;
            lastAnnCount = nf;
            if (nf >= 1 && !first) { say(facesDescription(), true); lastMsg = msg; return; }
        }
        boolean changed = !msg.equals(lastMsg);
        boolean repeat = !msg.startsWith("تمام") && SystemClock.elapsedRealtime() - lastSpoken > 5000;
        if (msg.startsWith("تمام") && changed) {
            vibrate();
            say(msg, false);
            lastMsg = msg;
        } else if (changed || repeat) {
            if (!msg.startsWith("تمام")) { say(msg, false); }
            lastMsg = msg;
        }
    }

    void guideScene(boolean describe) {
        String m = sceneMessage();
        if (describe) { say(m == null ? "المشهد تمام، الإضاءة كويسة والموبايل ثابت" : m, true); return; }
        String msg = m == null ? "تمام، المشهد مظبوط" : m;
        boolean changed = !msg.equals(lastMsg);
        boolean repeat = m != null && SystemClock.elapsedRealtime() - lastSpoken > 5000;
        if (changed || repeat) {
            if (m == null) { if (changed) { vibrate(); say(msg, false); } }
            else say(msg, false);
            lastMsg = msg;
        }
    }

    void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception e) {}
    }

    void zoom(int d) {
        if (camera == null) return;
        try {
            Camera.Parameters p = camera.getParameters();
            if (!p.isZoomSupported()) { say("التقريب مش متاح هنا", true); return; }
            int mz = p.getMaxZoom();
            int unit = Math.max(1, mz / 5);
            int n = Math.max(0, Math.min(5, zoomStep + d));
            if (n == zoomStep) { say(d > 0 ? "ده أقصى تقريب" : "ده أقل تقريب", true); return; }
            zoomStep = n;
            p.setZoom(Math.min(mz, zoomStep * unit));
            camera.setParameters(p);
            say(zoomStep == 0 ? "من غير تقريب" : "تقريب " + zoomStep + " من 5", true);
        } catch (Exception e) { say("تعذر تغيير التقريب", true); }
    }

    // countdown then photo
    void startTimer(int secs) {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        if (recording) { sayRec("وقّف التسجيل الأول"); return; }
        if (countdownRunning) { say("العد شغال", true); return; }
        countdownRunning = true;
        say("هصور بعد " + secs + " ثواني", true);
        tick(secs - 1, secs);
    }
    void tick(int left, int total) {
        ui.postDelayed(() -> {
            if (!countdownRunning || camera == null) { countdownRunning = false; return; }
            if (left <= 0) { shootWhenSteady(); return; }
            if (left <= 3) say(String.valueOf(left), true);
            tick(left - 1, total);
        }, 1000);
    }
    void autoShot() {
        if (countdownRunning || recording || camera == null) return;
        if (SystemClock.elapsedRealtime() < autoCooldownUntil) return;
        autoCooldownUntil = SystemClock.elapsedRealtime() + 9000;
        countdownRunning = true;
        say("الكادر مظبوط، ثبّت، هصور بعد تلاتة", true);
        ui.postDelayed(() -> { if (countdownRunning) say("اتنين", true); }, 1500);
        ui.postDelayed(() -> { if (countdownRunning) say("واحد", true); }, 2500);
        ui.postDelayed(() -> { if (countdownRunning) shootWhenSteady(); }, 3500);
    }

    // recording monitor: time + mic level
    final Runnable recTick = new Runnable() {
        @Override public void run() {
            if (!recording) return;
            recSeconds++;
            try {
                int amp = recorder != null ? recorder.getMaxAmplitude() : 0;
                if (recSeconds > 1) {
                    if (amp < 700) lowAmpCount++; else lowAmpCount = 0;
                    long now = SystemClock.elapsedRealtime();
                    if (lowAmpCount >= 6 && now - lastMicWarn > 15000) {
                        lastMicWarn = now; lowAmpCount = 0;
                        sayRec("مفيش صوت واضح، قرّب من الميكروفون أو اتأكد إنه مش مغطى");
                    } else if (amp > 31000 && now - lastMicWarn > 8000) {
                        lastMicWarn = now;
                        sayRec("الصوت عالي أوي، ابعد عن الميكروفون شوية");
                    }
                }
            } catch (Exception e) {}
            if ((trackOn || motionOn) && recSeconds == 5 && SystemClock.elapsedRealtime() - lastAnalysis > 3000) {
                trackWarned = true;
                try { Vibrator vv = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (vv != null) vv.vibrate(VibrationEffect.createWaveform(new long[]{0, 200, 120, 200, 120, 200}, -1)); } catch (Exception e) {}
                if (recSoundOK()) sayRec("التتبع مش شغال أثناء التسجيل على التليفون ده");
            }
            if (recSeconds % 60 == 0) say("مرّ " + (recSeconds / 60) + " دقيقة", false);
            ui.postDelayed(this, 1000);
        }
    };
    void sayRecTime() {
        if (!recording) { say("مفيش تسجيل شغال", true); return; }
        int m = recSeconds / 60, sec = recSeconds % 60;
        sayRec("مدة التسجيل " + (m > 0 ? m + " دقيقة و " : "") + sec + " ثانية");
    }

    void describeNow() {
        if (camera == null) { say("الكاميرا لسه مفتحتش", true); return; }
        if (sceneMode) { analyzeSceneNow(); } else guide(true);
    }
    void analyzeSceneNow() { guideScene(true); }
                        }
