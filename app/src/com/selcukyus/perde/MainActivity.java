package com.selcukyus.perde;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.net.http.SslError;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.VideoView;
import com.selcukyus.perde.ui.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.JSONObject;

@SuppressLint("SetJavaScriptEnabled")
public final class MainActivity extends Activity implements Screen.Host {
    private static final int LONG = 600;
    private static final String HIDE = ".adsbygoogle,ins.adsbygoogle,[id^=google_ads],[id^=div-gpt-ad],[id^=taboola-],.OUTBRAIN,"
        + "iframe[src*=doubleclick],iframe[src*=googlesyndication],iframe[id^=aswift],#tads,#tadsb,#bottomads{display:none!important}";
    private static final String LIGHT = "*,*::before,*::after{animation:none!important;transition:none!important;box-shadow:none!important;"
        + "text-shadow:none!important;-webkit-backdrop-filter:none!important;backdrop-filter:none!important;scroll-behavior:auto!important}";

    private final Handler ui = new Handler(Looper.getMainLooper());
    static final String VER = "2.4";
    private Updater updater;
    private final android.content.BroadcastReceiver installed = new android.content.BroadcastReceiver() { @Override public void onReceive(android.content.Context c, Intent i) { if (updater != null) updater.result(i); } };
    private final Blocker blocker = new Blocker();
    private FrameLayout outer, root, webBox, fullBox, videoBox;
    private View progress; private UiView view; private CursorView cursor; private HomeScreen home;
    private Store store; private WebView web; private String baseUa, pageJs, ytJs;

    // Ag is parcaciginda da okunur
    private volatile String site = ""; private volatile boolean shield = true, yt; private volatile int blocked;
    private volatile String pageUrl = "";

    private boolean styled, webMode, loading, wipe, failed; private long lastClick, finishedAt, lastPopup; private String popupUrl = "";
    private View custom; private WebChromeClient.CustomViewCallback customCb;
    private float cx, cy, vel, scale; private int dirs; private long lastFrame, lastHover; private boolean looping;

    private static final class Stream { String url; Map<String, String> headers; int rank; long at; }
    private Stream stream;
    private VideoView player; private PlayerScreen osd; private int seekTo = -1; private long barUntil;

    // ------------------------------------------------------------------ kurulum
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        try { G.mid = Typeface.createFromAsset(getAssets(), "m.ttf"); G.bold = Typeface.createFromAsset(getAssets(), "b.ttf"); }
        catch (RuntimeException e) { G.bold = Typeface.DEFAULT_BOLD; }
        G.theme(getSharedPreferences("perde", 0).getInt("look", 0));
        L.en = store0().getString("lang", Locale.getDefault().getLanguage().equals("tr") ? "tr" : "en").equals("en");
        pageJs = asset("page.js"); ytJs = asset("yt.js");
        store = new Store(this, ytApp() != null); buildChannels();
        listFile = new File(getFilesDir(), "liste.m3u");
        new Thread(new Runnable() { public void run() {
            final List<Site> old = store.oldMine(), l = old.isEmpty() ? Playlist.load(listFile, 1) : old;
            if (!old.isEmpty()) try { Playlist.save(listFile, old); } catch (IOException e) { /* bir dahaki yuklemede */ }
            if (!l.isEmpty()) ui.post(new Runnable() { public void run() { if (store.mine.isEmpty()) setMine(l); } });
        } }).start();
        new Thread(new Runnable() { public void run() {
            try { blocker.load(getAssets().open("hosts.bin")); } catch (IOException e) { /* liste yoksa yol kurallari calisir */ }
        } }).start();

        scale = getResources().getDisplayMetrics().widthPixels / 1280f;
        root = new FrameLayout(this); root.setBackgroundColor(G.BG);
        webBox = new FrameLayout(this); fullBox = new FrameLayout(this); videoBox = new FrameLayout(this);
        fullBox.setBackgroundColor(Color.BLACK); fullBox.setVisibility(View.GONE); videoBox.setVisibility(View.GONE); webBox.setVisibility(View.GONE);
        progress = new View(this); progress.setBackgroundColor(G.ACCENT); progress.setPivotX(0); progress.setVisibility(View.GONE);
        cursor = new CursorView(this, scale); cursor.setVisibility(View.GONE);
        view = new UiView(this);
        FrameLayout.LayoutParams wrap = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        root.addView(webBox, -1, -1); root.addView(fullBox, -1, -1); root.addView(videoBox, -1, -1);
        root.addView(progress, -1, Math.max(3, (int) (5 * scale)));
        root.addView(cursor, wrap); root.addView(view, -1, -1);
        root.setFocusable(true); root.setFocusableInTouchMode(true);
        outer = new FrameLayout(this); outer.setBackgroundColor(Color.BLACK); outer.addView(root, new FrameLayout.LayoutParams(-1, -1));
        setContentView(outer); fitScreen();

        home = new HomeScreen(this, store.sites, store.recent);
        updater = new Updater(this, new Updater.Ui() {
            public void found(String v) { home.update = v; if (!v.equals(store.p.getString("updSeen", ""))) { store.p.edit().putString("updSeen", v).apply(); view.toast(L.f("Perde TV %s hazır. Ana ekrandaki Güncelle düğmesine bas", v)); } view.invalidate(); }
            public void say(String t) { view.toast(t); }
            public void busy(boolean on) { home.updating = on; if (!on && tvUi != null && view.stack.contains(tvUi)) tvUi.set(tvItems()); view.invalidate(); }
        });
        registerReceiver(installed, new android.content.IntentFilter(Updater.ACTION));
        final File old = new File(getFilesDir(), "logos"); if (old.exists()) new Thread(new Runnable() { public void run() { File[] l = old.listFiles(); if (l != null) for (File f : l) f.delete(); old.delete(); } }).start(); // eski surumlerin logo dosyalari
        showHome();
        if (!store.on("guide", false)) { store.flip("guide", false); view.push(InfoScreen.guide(this)); view.push(new LangScreen(this)); }
        if (b == null && store.on("stage", false)) view.openStage();
        fromIntent(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); fromIntent(i); }
    private void fromIntent(Intent i) {
        if (i != null && i.hasCategory(Intent.CATEGORY_HOME) && view.top() != home && webMode) { showHome(); return; }
        String u = i == null ? null : i.getDataString();
        if (u != null && (u.startsWith("http://") || u.startsWith("https://"))) open(u);
    }
    private android.content.SharedPreferences store0() { return getSharedPreferences("perde", 0); }
    private String asset(String n) {
        try {
            InputStream in = getAssets().open(n); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int k;
            while ((k = in.read(b)) > 0) o.write(b, 0, k);
            in.close(); return o.toString("UTF-8");
        } catch (IOException e) { return ""; }
    }
    private Intent ytApp() {
        PackageManager pm = getPackageManager();
        for (String p : new String[]{"com.google.android.youtube.tv", "com.google.android.youtube.googletv", "com.google.android.youtube"}) {
            Intent i = pm.getLeanbackLaunchIntentForPackage(p);
            if (i == null) i = pm.getLaunchIntentForPackage(p);
            if (i != null) return i;
        }
        return null;
    }
    /** Reklamsiz yerel istemci; eski "com.teamsmart" paketi bilerek disarida (2025'te ele gecirildi). */
    private Intent smartTube() {
        for (String p : new String[]{"app.smarttube.fdroid", "org.smarttube.stable", "org.smarttube.beta"}) {
            Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(p); if (i == null) i = getPackageManager().getLaunchIntentForPackage(p);
            if (i != null) return i;
        }
        return null;
    }
    private android.net.wifi.WifiManager.WifiLock wifiLock;
    /** -1 yok, 0-3 Wi-Fi gucu, 4 kablo veya diger */
    private int netLevel() {
        try {
            android.net.NetworkInfo i = ((android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
            if (i == null || !i.isConnected()) return -1;
            if (i.getType() != android.net.ConnectivityManager.TYPE_WIFI) return 4;
            return android.net.wifi.WifiManager.calculateSignalLevel(((android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).getConnectionInfo().getRssi(), 4);
        } catch (RuntimeException e) { return -1; }
    }
    private int btState() {
        try {
            android.bluetooth.BluetoothAdapter a = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if (a == null || !a.isEnabled()) return 0;
            for (int p : new int[]{2, 1, 4}) if (a.getProfileConnectionState(p) == android.bluetooth.BluetoothAdapter.STATE_CONNECTED) return 2;
            return 1;
        } catch (RuntimeException e) { return 0; }
    }
    private boolean netError; private int retry; private boolean bad;
    private final android.content.BroadcastReceiver netWatch = new android.content.BroadcastReceiver() { @Override public void onReceive(android.content.Context c, Intent i) {
        if (view.stack.contains(home)) { ui.removeCallbacks(tick); tick.run(); }
        // baglanti geri geldiginde hata ekranindaki sayfayi kendiliginden yenile
        if (failed && netError && webMode && netLevel() >= 0 && view.top() instanceof InfoScreen) ui.postDelayed(new Runnable() { public void run() { if (failed && netError && webMode) act("reload", null); } }, 1500);
    } };
    private void keepOn(boolean on) {
        try {
            if (wifiLock == null) { wifiLock = ((android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "perde"); wifiLock.setReferenceCounted(false); }
            if (on) wifiLock.acquire(); else if (wifiLock.isHeld()) wifiLock.release();
        } catch (RuntimeException e) { /* Wi-Fi yok */ }
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    // ------------------------------------------------------------------ ana ekran
    private final Runnable tick = new Runnable() { public void run() {
        Date now = new Date(); home.clock = new SimpleDateFormat("HH:mm", L.loc()).format(now); home.date = new SimpleDateFormat(L.en ? "EEE, d MMM" : "d MMMM EEEE", L.loc()).format(now); home.net = netLevel(); home.bt = btState();
        if (view.stack.contains(home)) { view.invalidate(); ui.postDelayed(this, 15000); if (updater != null) updater.check(); }
    } };
    private void showHome() {
        stopPlayer(); hideCustom();
        if (web != null && webMode) { js("__perde.stop()"); web.stopLoading(); web.loadUrl("about:blank"); ui.postDelayed(new Runnable() { public void run() { if (web != null && !webMode) web.onPause(); } }, 700); }
        live = false; livePage = false; digits = ""; ui.removeCallbacks(liveGo); ui.removeCallbacks(liveGiveUp); ui.removeCallbacks(liveNumber);
        webMode = false; yt = false; stream = null; pageUrl = ""; ui.removeCallbacks(freeWeb); ui.postDelayed(freeWeb, 120000); ui.removeCallbacks(ytCheck);
        webBox.setVisibility(View.GONE); progress.setVisibility(View.GONE); cursor.setVisibility(View.GONE); dirs = 0;
        keepOn(station != null);
        view.stack.clear(); view.push(home);
        ui.removeCallbacks(tick); tick.run();
    }
    private final Runnable freeWeb = new Runnable() { public void run() { dropWeb(); } };
    private void dropWeb() { if (!webMode && web != null) { webBox.removeAllViews(); web.destroy(); web = null; } }
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) dropWeb();
    }

    // ------------------------------------------------------------------ web motoru
    private WebView makeWeb() {
        final WebView w = new WebView(this);
        w.setBackgroundColor(Color.WHITE);
        w.setVerticalScrollBarEnabled(false); w.setHorizontalScrollBarEnabled(false); w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setBuiltInZoomControls(false);
        s.setSupportMultipleWindows(true); s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setGeolocationEnabled(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        baseUa = s.getUserAgentString();
        w.setWebViewClient(new Client()); w.setWebChromeClient(new Chrome());
        w.setDownloadListener(new DownloadListener() {
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                if (mime != null && (mime.startsWith("video/") || mime.contains("mpegurl"))) play(direct(url));
                else download(url, ua, cd, mime, len);
            }
        });
        return w;
    }
    private int engine() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Chrome/(\\d+)").matcher(baseUa == null ? "" : baseUa);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }
    private boolean ensureWeb() {
        if (web != null) return true;
        try { web = makeWeb(); } catch (RuntimeException e) {
            view.push(new InfoScreen(this, "Web motoru bulunamadı", "Bu TV'de Android System WebView kurulu veya etkin değil. Play Store'dan kurup yeniden dene.", null, new String[][]{{"home", "Ana ekran"}}));
            return false;
        }
        webBox.addView(web, -1, -1);
        return true;
    }
    private String ua() {
        String v = "79.0.3945.79"; java.util.regex.Matcher m = java.util.regex.Pattern.compile("Chrome/([\\d.]+)").matcher(baseUa);
        if (m.find()) v = m.group(1);
        // YouTube eski TV'lere eski soz dizimiyle hazirlanmis surumu kimlige gore verir (webOS 3: 38, webOS 4: 53)
        int e = engine(); if (yt && e > 0 && e < 53) v = "38.0.2125.122"; else if (yt && e >= 53 && e < 68) v = "53.0.2785.34";
        if (yt) return "Mozilla/5.0 (Web0S; Linux/SmartTV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + v + " Safari/537.36 WebAppManager";
        String sb = Urls.base(site); boolean pc = live || sb.equals("netflix.com") || sb.equals("primevideo.com") || sb.equals("hbomax.com");
        if (pc || store.on("desktop", false)) return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + v + " Safari/537.36";
        return "Mozilla/5.0 (Linux; Android " + Build.VERSION.RELEASE + "; Awox TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + v + " Mobile Safari/537.36";
    }
    private void applySettings() {
        WebSettings s = web.getSettings();
        s.setUserAgentString(ua());
        s.setTextZoom(yt ? 100 : store.p.getInt("zoom", 100));
        web.setInitialScale(yt ? 0 : store.p.getInt("pscale", 0));
        s.setLoadsImagesAutomatically(yt || store.on("images", true)); s.setBlockNetworkImage(!yt && !store.on("images", true));
        s.setMediaPlaybackRequiresUserGesture(!yt && !live);
    }
    /** YouTube normal sayfayla mi acilsin (TV gorunumu yerine). */
    private boolean ytWeb() { return store.on("ytWeb", false); }
    private static boolean isYtTv(String u) { return Urls.host(u).equals("www.youtube.com") && u.startsWith("https://www.youtube.com/tv"); }
    // atv ve A Haber, engelleyici acikken yayini baslatmiyor
    private boolean shieldFor(String host) { if (live && (Urls.base(host).equals("atv.com.tr") || Urls.base(host).equals("ahaber.com.tr"))) return false; return store.on("shield", true) && !store.on("off_" + Urls.base(host), false); }

    static final String[][] SV = { // ad, web adresi, bilinen paketler
        {"netflix", "Netflix", "https://www.netflix.com/", "com.netflix.ninja", "com.netflix.mediaclient"},
        {"hbomax", "HBO Max", "https://play.hbomax.com/", "com.wbd.stream"},
        {"prime", "Prime Video", "https://www.primevideo.com/", "com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"},
        {"play", "Google Play", "https://play.google.com/store/apps?device=tv", "com.android.vending"}};
    private static String[] sv(String id) { for (String[] s : SV) if (s[0].equals(id)) return s; return null; }
    private void service(String id) {
        String[] s = sv(id); if (s == null) return;
        for (int i = 3; i < s.length; i++) { Intent x = launcher(s[i]); if (x != null) { stopRadio(); if (start(x)) return; } }
        if (id.equals("play")) { view.toast("Bu TV'de Play Store bulunamadı, tarayıcıda açılıyor"); open(s[2]); return; }
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>(); l.add(it("store", "Play Store'dan yükle", null)); l.add(it("web", "Tarayıcıda aç", null)); l.add(it("no", "Vazgeç", null));
        push(new MenuScreen(this, "sv", s[1], "Uygulama bu TV'de yüklü değil", l, id));
    }
    private void serviceWeb(String id) { open(sv(id)[2]); if (!id.equals("play")) view.toast("Video açılmazsa uygulamasını yükle"); }
    private void open(String url) {
        if (Urls.pretty(url).matches("(m\\.)?youtube\\.com") && url.matches("https?://[^/]+/?") && !ytWeb()) url = Defaults.YT;
        if (isYtTv(url) && ytWeb()) { int q = url.indexOf("#/search?q="); url = "https://m.youtube.com/" + (q < 0 ? "" : "results?search_query=" + url.substring(q + 11)); }
        if (url.startsWith("pkg:")) { Intent x = launcher(url.substring(4)); if (x == null) { view.toast("Bu uygulama TV'de yüklü değil"); return; } stopRadio(); start(x); return; }
        if (url.equals(Defaults.YT_APP)) {
            Intent i = ytApp();
            if (i == null) { view.toast("TV'de YouTube uygulaması bulunamadı"); return; }
            try { startActivity(i); } catch (RuntimeException e) { view.toast("YouTube uygulaması açılamadı"); }
            return;
        }
        if (url.startsWith("app:")) { service(url.substring(4)); return; }
        if (isYtTv(url)) { Intent i = smartTube(); if (i != null) { stopRadio(); try { startActivity(i); return; } catch (RuntimeException e) { /* web ile dene */ } } }
        if (!ensureWeb()) return;
        if (isYtTv(url)) {
            if (store.p.getInt("ytFail", 0) == Math.max(1, engine())) { ytFailed(); return; }
            ui.removeCallbacks(ytCheck); ui.postDelayed(ytCheck, 35000); ytStart = SystemClock.uptimeMillis();
        }
        stopRadio(); live = nextLive; if (!live) { ui.removeCallbacks(liveGo); ui.removeCallbacks(liveGiveUp); }
        ui.removeCallbacks(freeWeb); boolean fresh = !webMode, wasYt = yt;
        webMode = true; yt = isYtTv(url); wipe = fresh || wasYt != yt; failed = false; retry = 0;
        site = Urls.host(url); shield = shieldFor(site);
        view.stack.clear(); view.sync(); ui.removeCallbacks(tick);
        web.onResume(); applySettings(); webBox.setVisibility(View.VISIBLE); web.requestFocus(); keepOn(true);
        if (fresh) { cx = root.getWidth() / 2f; cy = root.getHeight() / 2f; if (cx == 0) { cx = 640 * scale; cy = 360 * scale; } }
        showCursor(); loading = true;
        web.loadUrl(url);
    }
    private long ytStart;
    private final Runnable ytCheck = new Runnable() { public void run() {
        if (!yt || web == null || failed) return;
        js("document.getElementsByTagName('*').length", new ValueCallback<String>() { public void onReceiveValue(String r) {
            int n = 999; try { n = Integer.parseInt(r); } catch (NumberFormatException e) { if ("null".equals(r)) n = 0; }
            if (yt && n < 80) ytFailed();
        } });
    } };
    private void ytFailed() {
        store.p.edit().putInt("ytFail", Math.max(1, engine())).apply(); ui.removeCallbacks(ytCheck);
        int e = engine(); showHome();
        push(new InfoScreen(this, "YouTube bu web motorunda açılmıyor", L.f("TV'deki web motoru (sürüm %d) YouTube için yetersiz kaldı. Reklamsız izlemek için SmartTube uygulamasını kur. Perde onu kendiliğinden bulur ve YouTube kutusundan açar. Kurana kadar TV'deki uygulamayı kullanabilirsin.", e), null,
            new String[][]{{"ytApp", "TV'deki uygulama"}, {"ytNormal", "Normal sayfayı dene"}, {"home", "Ana ekran"}}));
    }
    private void js(String code) { if (web != null) web.evaluateJavascript("(function(){try{" + pageJs + ";return " + code + "}catch(e){return null}})()", null); }
    private void js(String code, ValueCallback<String> cb) { if (web != null) web.evaluateJavascript("(function(){try{" + pageJs + ";return " + code + "}catch(e){return null}})()", cb); }
    private void style() {
        if (yt || !webMode) return;
        String css = (shield ? HIDE : "") + (store.on("light", true) ? LIGHT : "");
        js("__perde.css('perde-css'," + JSONObject.quote(css) + ")");
    }
    private static WebResourceResponse empty() { return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0])); }

    private final class Client extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            final String url = r.getUrl().toString();
            if (!url.startsWith("http")) return null;
            if (r.isForMainFrame()) {
                if (isYtTv(url) && "GET".equals(r.getMethod())) {
                    String ua = r.getRequestHeaders().get("User-Agent");
                    return YtPage.load(r, ua == null ? "Mozilla/5.0 (Web0S; Linux/SmartTV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/79.0.3945.79 Safari/537.36 WebAppManager" : ua, ytJs.replace("__CAP__", String.valueOf(ytq())).replace("__ADS__", String.valueOf(shield)));
                }
                return null;
            }
            // YouTube'un gunluk/olcum trafigi goruntuye ait degil; zayif islemciyi ve agi mesgul eder
            if (yt && (url.contains("/youtubei/v1/log_event") || url.contains("/api/stats/qoe") || url.contains("/csi_204"))) return new WebResourceResponse("application/json", "utf-8", new ByteArrayInputStream(new byte[]{'{', '}'}));
            if (shield && blocker.blocked(url, site)) { blocked++; return empty(); }
            if (!yt && Urls.isStream(url)) {
                final Stream s = new Stream(); s.url = url; s.rank = Urls.streamRank(url); s.at = SystemClock.uptimeMillis();
                s.headers = new HashMap<String, String>();
                String ref = r.getRequestHeaders().get("Referer"), or = r.getRequestHeaders().get("Origin"), ua = r.getRequestHeaders().get("User-Agent");
                s.headers.put("Referer", ref != null ? ref : pageUrl); if (or != null) s.headers.put("Origin", or); if (ua != null) s.headers.put("User-Agent", ua);
                ui.post(new Runnable() { public void run() { found(s); } });
            }
            return null;
        }
        // API 24+: derleme paketi API 23 oldugu icin @Override yazilamaz, calisma aninda gecerlidir
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return decide(r.getUrl().toString(), r.isForMainFrame(), r.hasGesture()); }
        @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return decide(url, true, false); }

        private boolean decide(String url, boolean main, boolean gesture) {
            if (url.startsWith("about:") || url.startsWith("data:") || url.startsWith("blob:") || url.startsWith("javascript:")) return false;
            if (url.startsWith("market://") && SystemClock.uptimeMillis() - lastClick < 4000) { start(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); return true; }
            if (!url.startsWith("http://") && !url.startsWith("https://")) { view.toast("Sayfa başka bir uygulama açmak istedi, engellendi"); return true; }
            String h = Urls.host(url);
            boolean other = !Urls.base(h).equals(Urls.base(site));
            if (shield && other && blocker.blockedHost(h)) { if (main) view.toast("Reklam yönlendirmesi engellendi"); return true; }
            if (!main) return false;
            long now = SystemClock.uptimeMillis();
            if (shield && other && !loading && !gesture && now - lastClick > 4000 && now - finishedAt > 1500) {
                view.toast(L.f("Sayfa seni %s adresine götürmek istedi, engellendi", Urls.pretty(url))); return true;
            }
            if (yt && !isYtTv(url) && h.endsWith("youtube.com") && now - ytStart < 35000) { ui.post(new Runnable() { public void run() { ytFailed(); } }); return true; }
            if (isYtTv(url) != yt) { open(url); return true; }
            loading = true; return false;
        }
        @Override public void onPageStarted(WebView v, String url, Bitmap icon) {
            if (!webMode || url.startsWith("about:")) return;
            liveReady = true; pageUrl = url; site = Urls.host(url); shield = shieldFor(site); blocked = 0; stream = null; styled = false; loading = true; failed = false; bad = false;
            progress.setScaleX(.08f); progress.setVisibility(yt ? View.GONE : View.VISIBLE);
        }
        /** Islenmeyen ESC tusu sistemde GERI tusuna donusup donguye girmesin. */
        @Override public void onUnhandledKeyEvent(WebView v, KeyEvent e) { }
        @Override public void onPageCommitVisible(WebView v, String url) { style(); }
        @Override public void onPageFinished(WebView v, String url) {
            progress.setVisibility(View.GONE); loading = false; finishedAt = SystemClock.uptimeMillis();
            if (!webMode || url.startsWith("about:")) return;
            if (wipe) { wipe = false; v.clearHistory(); }
            pageUrl = url; style();
            if (live && !failed && !bad && player == null && stream == null && !livePage) { ui.removeCallbacks(liveGiveUp); ui.postDelayed(liveGiveUp, 9000); }
            if (!failed && !bad && !yt && !live && store.p.getInt("favTip", 0) < 3 && store.find(url) == null) { store.p.edit().putInt("favTip", store.p.getInt("favTip", 0) + 1).apply(); view.toast("Bu sayfayı ana ekrana eklemek için MENU tuşuna bas"); }
            if (!failed && !bad && !yt && !live && !url.equals(Defaults.PIN.url)) store.visit(v.getTitle(), url);
        }
        @Override public void doUpdateVisitedHistory(WebView v, String url, boolean reload) { if (webMode && !url.startsWith("about:")) pageUrl = url; }
        @SuppressWarnings("deprecation")
        @Override public void onReceivedError(WebView v, int code, String desc, String url) {
            if (!webMode || url == null || url.startsWith("about:")) return;
            bad = true;
            if (retry == 0 && (code == ERROR_TIMEOUT || code == ERROR_CONNECT || code == ERROR_IO || code == ERROR_HOST_LOOKUP || code == ERROR_UNKNOWN)) {
                retry = 1; view.toast("Bağlantı yenileniyor…");
                ui.postDelayed(new Runnable() { public void run() { if (webMode && bad && web != null && (view.top() == null || view.top() instanceof TuneScreen)) { loading = true; web.reload(); } } }, 1300); return;
            }
            error(L.f("%s adresine ulaşılamadı. TV'nin internet bağlantısını ve adresin doğru yazıldığını kontrol et. Bağlantı gelince sayfa kendiliğinden yenilenir.", Urls.pretty(url))); netError = true;
        }
        @Override public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
            h.cancel();
            if (webMode && loading && Urls.host(e.getUrl()).equals(site))
{
                int t = e.getPrimaryError(); String n = Urls.pretty(e.getUrl());
                error(t == SslError.SSL_EXPIRED || t == SslError.SSL_NOTYETVALID || t == SslError.SSL_DATE_INVALID
                    ? L.f("%s sertifikasının tarihi geçersiz görünüyor. TV'nin tarih ve saatini kontrol et. Doğruysa sorun sitenin kendisinde.", n)
                    : L.f("%s adresinden gelen sertifika bu siteye ait değil veya güvenilir değil. Site erişime engellenmiş, taşınmış ya da taklit edilmiş olabilir. Seni korumak için açılmadı.", n));
            }
        }
    }
    private void error(String msg) {
        if (failed) return;
        failed = true; netError = false; hideCustom(); cursor.setVisibility(View.GONE); view.stack.clear();
        view.push(new InfoScreen(this, "Sayfa açılamadı", msg, null, new String[][]{{"reload", "Tekrar dene"}, {"search", "Yeni arama"}, {"home", "Ana ekran"}}));
    }
    private void found(Stream s) {
        if (!webMode || player != null) return;
        if (live) {
            if (livePage || !liveReady || s.rank < 2 || (stream != null && s.rank <= stream.rank)) return;
            stream = s; ui.removeCallbacks(liveGo); ui.postDelayed(liveGo, 700); return;
        }
        if (stream != null && s.at - stream.at < 15000 && s.rank <= stream.rank) return;
        boolean first = stream == null; stream = s;
        if (first) view.toast("Video bulundu. Takılırsa sarı tuş veya MENU ile hafif oynatıcıda aç");
    }

    private final class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView v, int p) { progress.setScaleX(Math.max(.08f, p / 100f)); if (p > 35 && !styled) { styled = true; style(); } }
        @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.RGB_565); }
        @Override public void onShowCustomView(View v, CustomViewCallback cb) {
            if (custom != null) { cb.onCustomViewHidden(); return; }
            custom = v; customCb = cb; fullBox.addView(v, -1, -1); fullBox.setVisibility(View.VISIBLE); web.setVisibility(View.INVISIBLE); showCursor();
        }
        @Override public void onHideCustomView() { hideCustom(); }
        @Override public void onCloseWindow(WebView w) { if (yt) showHome(); }
        @Override public void onPermissionRequest(PermissionRequest r) {
            String[] q = r.getResources();
            if (q.length == 1 && PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID.equals(q[0])) r.grant(q); else r.deny();
        }
        @Override public boolean onCreateWindow(final WebView v, boolean dialog, boolean gesture, Message result) {
            if (!shield && !live) {
                final WebView t = new WebView(MainActivity.this);
                t.setWebViewClient(new WebViewClient() { @SuppressWarnings("deprecation") @Override public boolean shouldOverrideUrlLoading(WebView x, String u) {
                    if (u.startsWith("http")) { loading = true; web.loadUrl(u); }
                    ui.post(new Runnable() { public void run() { t.destroy(); } }); return true; } });
                ((WebView.WebViewTransport) result.obj).setWebView(t); result.sendToTarget(); return true;
            }
            // Acilir pencerenin kendi adresi degil, kullanicinin gercekten tikladigi baglanti acilir.
            Handler h = new Handler(Looper.getMainLooper()) { @Override public void handleMessage(Message m) {
                String u = m.getData() == null ? null : m.getData().getString("url"); long now = SystemClock.uptimeMillis();
                if (u != null && u.startsWith("http") && !blocker.blockedHost(Urls.host(u))) {
                    if (u.equals(popupUrl) && now - lastPopup < 1500) return;
                    popupUrl = u; lastPopup = now; loading = true; web.loadUrl(u);
                } else view.toast("Açılır pencere engellendi");
            } };
            v.requestFocusNodeHref(h.obtainMessage());
            return false;
        }
    }
    private void hideCustom() {
        if (custom == null) return;
        fullBox.removeAllViews(); fullBox.setVisibility(View.GONE); custom = null; if (web != null) web.setVisibility(View.VISIBLE);
        fireCustom(); showCursor();
    }
    private void fireCustom() { WebChromeClient.CustomViewCallback c = customCb; customCb = null; if (c != null) c.onCustomViewHidden(); }

    // ------------------------------------------------------------------ imlec
    private final Runnable hideCursor = new Runnable() { public void run() { cursor.setVisibility(View.GONE); } };
    private void showCursor() {
        ui.removeCallbacks(hideCursor);
        boolean on = webMode && !yt && player == null && view.top() == null;
        cursor.setVisibility(on ? View.VISIBLE : View.GONE);
        cursor.setTranslationX(cx - 3 * scale); cursor.setTranslationY(cy - 3 * scale);
        if (on && custom != null) ui.postDelayed(hideCursor, 3000);
    }
    private View target() { return custom != null ? custom : web; }
    private final Runnable frame = new Runnable() { public void run() {
        if (dirs == 0 || !webMode || view.top() != null) { looping = false; vel = 0; dirs = 0; hover(true); return; }
        long now = SystemClock.uptimeMillis(); float dt = Math.min(50, now - lastFrame) / 1000f; lastFrame = now;
        vel = Math.min(1250, vel + 1300 * dt); step(vel * dt * scale * SPEED[speed()]); hover(false);
        cursor.postOnAnimation(this);
    } };
    private void step(float d) {
        float w = root.getWidth(), h = root.getHeight(), nx = cx, ny = cy;
        if ((dirs & 1) != 0) ny -= d; if ((dirs & 2) != 0) ny += d; if ((dirs & 4) != 0) nx -= d; if ((dirs & 8) != 0) nx += d;
        float my = 34 * scale, sy = ny < my ? ny - my : ny > h - my ? ny - (h - my) : 0;
        if (sy != 0 && custom == null) scroll(sy * 1.15f);
        cx = Math.max(4, Math.min(w - 6, nx)); cy = Math.max(custom == null ? my : 4, Math.min(custom == null ? h - my : h - 6, ny));
        showCursor();
    }
    private void scroll(float px) {
        int dir = px > 0 ? 1 : -1;
        if (web.canScrollVertically(dir)) { web.scrollBy(0, Math.round(px)); return; }
        MotionEvent.PointerProperties p = new MotionEvent.PointerProperties(); p.id = 0; p.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords c = new MotionEvent.PointerCoords(); c.x = cx; c.y = cy; c.setAxisValue(MotionEvent.AXIS_VSCROLL, -px / (64 * getResources().getDisplayMetrics().density));
        long t = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(t, t, MotionEvent.ACTION_SCROLL, 1, new MotionEvent.PointerProperties[]{p}, new MotionEvent.PointerCoords[]{c}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        web.dispatchGenericMotionEvent(e); e.recycle();
    }
    private void hover(boolean force) {
        long t = SystemClock.uptimeMillis(); if (web == null || !webMode || yt || (!force && t - lastHover < 120)) return; lastHover = t;
        MotionEvent e = MotionEvent.obtain(t, t, MotionEvent.ACTION_HOVER_MOVE, cx, cy, 0); e.setSource(InputDevice.SOURCE_MOUSE);
        target().dispatchGenericMotionEvent(e); e.recycle();
    }
    private void click() {
        final View v = target(); final long t = SystemClock.uptimeMillis(); lastClick = t; retry = 0; showCursor();
        touch(v, t, MotionEvent.ACTION_DOWN);
        ui.postDelayed(new Runnable() { public void run() { touch(v, t, MotionEvent.ACTION_UP); } }, 70);
        if (custom == null) ui.postDelayed(new Runnable() { public void run() { checkInput(); } }, 420);
    }
    private void touch(View v, long down, int action) {
        MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, cx, cy, 0); e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        v.dispatchTouchEvent(e); e.recycle();
    }
    private void checkInput() {
        if (!webMode || web == null || view.top() != null || !store.on("kb", true)) return;
        js("__perde.input(" + cx / root.getWidth() + "," + cy / root.getHeight() + ")", new ValueCallback<String>() { public void onReceiveValue(String r) {
            if (r == null || r.equals("null") || view.top() != null || !webMode) return;
            try {
                JSONObject o = new JSONObject(new org.json.JSONTokener(r).nextValue().toString());
                android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                im.hideSoftInputFromWindow(web.getWindowToken(), 0);
                String hint = o.optString("h"); push(new KeyboardScreen(MainActivity.this, "pageText", hint.isEmpty() ? "Yaz" : hint, o.optString("v"), o.optBoolean("s"), null));
            } catch (org.json.JSONException e) { /* kutu degil */ }
        } });
    }
    private void push(Screen s) { dirs = 0; cursor.setVisibility(View.GONE); view.push(s); }
    private void pop() { view.pop(); if (view.top() == null && webMode) { showCursor(); web.requestFocus(); } else if (view.top() == null) showHome(); }

    // ------------------------------------------------------------------ hafif oynatici
    private Stream direct(String url) {
        Stream s = new Stream(); s.url = url; s.headers = new HashMap<String, String>(); s.headers.put("Referer", pageUrl); s.headers.put("User-Agent", ua()); return s;
    }
    private void play(final Stream s) {
        if (s != null) stopRadio();
        if (s == null) { view.toast("Bu sayfada henüz video bulunamadı. Önce videoyu sayfada başlat"); return; }
        String title = web == null ? null : web.getTitle(); js("__perde.stop()"); hideCustom(); view.stack.clear();
        String ck = live && (liveDirect || mine(channels.get(liveIdx))) ? null : CookieManager.getInstance().getCookie(s.url); if (ck != null) s.headers.put("Cookie", ck);
        osd = new PlayerScreen(this); osd.title = live ? channels.get(liveIdx).tint + "   " + channels.get(liveIdx).title : title == null || title.isEmpty() ? Urls.pretty(s.url) : title; osd.live = live; seekTo = -1;
        player = new VideoView(this);
        player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer m) { if (osd == null) return; osd.loading = false; osd.ready = true; showBar(); view.invalidate(); if (live && web != null) web.loadUrl("about:blank"); } });
        player.setOnInfoListener(new MediaPlayer.OnInfoListener() { public boolean onInfo(MediaPlayer m, int w, int x) {
            if (osd == null) return false;
            if (w == MediaPlayer.MEDIA_INFO_BUFFERING_START) osd.loading = true; else if (w == MediaPlayer.MEDIA_INFO_BUFFERING_END || w == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) osd.loading = false;
            view.invalidate(); return false; } });
        player.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer m, int a, int b) {
            ui.post(new Runnable() { public void run() { if (player == null) return; if (live) { liveBroken(); return; } stopPlayer(); pop(); view.toast("Bu video hafif oynatıcıda açılamadı, sayfadan izlemeye devam et"); } }); return true; } });
        player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { public void onCompletion(MediaPlayer m) { ui.post(new Runnable() { public void run() { if (player == null) return; if (live) { liveBroken(); return; } stopPlayer(); pop(); } }); } });
        videoBox.addView(player, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)); videoBox.setVisibility(View.VISIBLE);
        videoBox.setBackgroundColor(Color.TRANSPARENT); root.setBackgroundColor(Color.BLACK);
        ui.postDelayed(new Runnable() { public void run() { if (player != null && web != null) web.onPause(); } }, 400);
        webBox.setVisibility(View.INVISIBLE); progress.setVisibility(View.GONE);
        push(osd); showBar();
        player.setVideoURI(Uri.parse(s.url), s.headers); player.start();
        ui.removeCallbacks(osdTick); ui.post(osdTick);
    }
    private final Runnable osdTick = new Runnable() { public void run() {
        if (player == null || osd == null) return;
        osd.bar = SystemClock.uptimeMillis() < barUntil;
        if (seekTo < 0) osd.pos = player.getCurrentPosition();
        osd.dur = live ? 0 : Math.max(0, player.getDuration()); osd.buffered = player.getBufferPercentage();
        // cubuk gizliyken goruntunun ustu bosuna yeniden cizilmez
        if (osd.bar || osd.loading || barShown || osd.flash != null) view.invalidate(); barShown = osd.bar; ui.postDelayed(this, 500);
    } };
    private boolean barShown;
    private void showBar() { barUntil = SystemClock.uptimeMillis() + 3500; if (osd != null) osd.bar = true; view.invalidate(); }
    private final Runnable doSeek = new Runnable() { public void run() { if (player != null && seekTo >= 0) { player.seekTo(seekTo); seekTo = -1; osd.flash = null; view.invalidate(); } } };
    private int seekFrom;
    private void seek(int d) {
        if (player == null || osd.loading && seekTo < 0) return;
        if (osd.dur <= 0) { view.toast("Canlı yayında ileri/geri sarılamaz"); return; }
        if (seekTo < 0) { seekFrom = player.getCurrentPosition(); seekTo = seekFrom; }
        seekTo = Math.max(0, Math.min(osd.dur - 1500, seekTo + d)); osd.pos = seekTo;
        int n = Math.round((seekTo - seekFrom) / 1000f); osd.flash = L.f("%s sn", (n > 0 ? "+" : "") + n);
        showBar(); ui.removeCallbacks(doSeek); ui.postDelayed(doSeek, 550);
    }
    private void toggle() {
        if (player == null) return;
        if (player.isPlaying()) { player.pause(); osd.paused = true; } else { player.start(); osd.paused = false; }
        showBar();
    }
    private void stopPlayer() {
        if (player == null) return;
        ui.removeCallbacks(osdTick); ui.removeCallbacks(doSeek);
        VideoView p = player; player = null; osd = null; p.stopPlayback(); videoBox.removeAllViews(); videoBox.setVisibility(View.GONE);
        root.setBackgroundColor(G.BG);
        if (webMode && web != null) { webBox.setVisibility(View.VISIBLE); web.onResume(); }
    }

    // ------------------------------------------------------------------ uygulamalar
    private AppsScreen appsUi; private Site removing;
    private static boolean isEngine(String p) { return p.equals("com.android.chrome") || p.endsWith(".webview"); }
    private Intent launcher(String p) { Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(p); return i != null ? i : getPackageManager().getLaunchIntentForPackage(p); }
    private boolean start(Intent i) { try { if (i != null) { startActivity(i); return true; } } catch (RuntimeException e) { /* asagida */ } view.toast("Bu TV'de açılamadı"); return false; }
    private List<Site> apps() {
        PackageManager pm = getPackageManager(); List<Site> l = new ArrayList<Site>();
        for (android.content.pm.ApplicationInfo a : pm.getInstalledApplications(0)) {
            boolean sys = (a.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
            if (a.packageName.equals(getPackageName()) || (sys && launcher(a.packageName) == null)) continue;
            long mb = 0; try { mb = new File(a.sourceDir).length() >> 20; } catch (RuntimeException e) { /* boyut bilinmiyor */ }
            String sub = !a.enabled ? "Devre dışı" : isEngine(a.packageName) ? "Web motoru, kaldırma" : mb > 0 ? L.f("Uygulama dosyası %d MB", mb) : a.packageName;
            l.add(new Site(String.valueOf(pm.getApplicationLabel(a)), a.packageName, sub, sys ? 0 : 1));
        }
        final java.text.Collator k = java.text.Collator.getInstance(new Locale("tr"));
        Collections.sort(l, new Comparator<Site>() { public int compare(Site x, Site y) { return k.compare(x.title, y.title); } });
        return l;
    }
    private void loadApps() {
        final AppsScreen t = appsUi; if (t == null || !view.stack.contains(t)) return;
        new Thread(new Runnable() { public void run() {
            final List<Site> l = apps(); ui.post(new Runnable() { public void run() { if (view.stack.contains(t)) { t.load(l, space()); view.invalidate(); } } });
        } }).start();
    }
    private String space() {
        try { StatFs f = new StatFs(Environment.getDataDirectory().getPath()); return L.f("Boş alan %.1f GB / %.1f GB", f.getAvailableBytes() / 1e9, f.getTotalBytes() / 1e9); }
        catch (RuntimeException e) { return ""; }
    }
    /** Silme onayini Android'in kendi penceresi sorar. */
    private void uninstall(Site s) {
        removing = s; Uri u = Uri.parse("package:" + s.url);
        for (Intent i : new Intent[]{new Intent(Intent.ACTION_UNINSTALL_PACKAGE, u).putExtra(Intent.EXTRA_RETURN_RESULT, true), new Intent(Intent.ACTION_DELETE, u)})
            try { startActivityForResult(i, 7); return; } catch (RuntimeException e) { /* sonrakini dene */ }
        details(s.url);
    }
    private void details(String p) {
        try { startActivityForResult(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + p)), 8); }
        catch (RuntimeException e) { view.toast("TV'nin uygulama ayarları açılamadı"); }
    }
    @Override protected void onActivityResult(int rq, int rs, Intent d) {
        super.onActivityResult(rq, rs, d);
        if (rq == 42) {
            java.util.ArrayList<String> r = rs == RESULT_OK && d != null ? d.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS) : null;
            if (r != null && !r.isEmpty()) runVoice(r.get(0)); else if (rs == RESULT_OK) view.toast("Ses anlaşılamadı, yeniden dene");
            return;
        }
        if (rq != 7 && rq != 8) return;
        final Site s = removing; removing = null;
        ui.postDelayed(new Runnable() { public void run() {
            loadApps();
            if (s == null) return;
            boolean there = true; try { getPackageManager().getApplicationInfo(s.url, 0); } catch (PackageManager.NameNotFoundException e) { there = false; }
            view.toast(L.f(there ? "%s kaldırılmadı. Depolama ve ayrıntılar bölümünden de deneyebilirsin" : "%s kaldırıldı", s.title));
        } }, 900);
    }

    // ------------------------------------------------------------------ televizyon
    private TvScreen tvUi;
    private static final String[][] TV = {
        {"android.settings.SYSTEM_UPDATE_SETTINGS", "Sistem güncellemesi", "Üreticinin güncellemesini denetle"}, {"android.settings.WIFI_SETTINGS", "Wi-Fi", "Ağ seç veya değiştir"}, {"android.settings.BLUETOOTH_SETTINGS", "Bluetooth", "Kulaklık, hoparlör, klavye eşle"},
        {"android.settings.DISPLAY_SETTINGS", "Görüntü", "Parlaklık ve ekran"}, {"android.settings.SOUND_SETTINGS", "Ses", "Ses ayarları"}, {"android.settings.DATE_SETTINGS", "Tarih ve saat", "Yanlışsa siteler açılmaz"},
        {"android.settings.INTERNAL_STORAGE_SETTINGS", "Depolama", null}, {"android.settings.LOCALE_SETTINGS", "TV dili", "Sistem dilini değiştir"}, {"android.settings.DEVICE_INFO_SETTINGS", "Cihaz hakkında", "Model ve sürüm bilgisi"},
        {"android.settings.SETTINGS", "Tüm TV ayarları", "Televizyonun kendi ayarları"}};
    private android.content.ComponentName alias() { return new android.content.ComponentName(getPackageName(), getPackageName() + ".Launcher"); }
    private boolean isLauncher() { return getPackageManager().getComponentEnabledSetting(alias()) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED; }
    private List<Site> tvItems() {
        List<Site> l = new ArrayList<Site>();
        for (String[] t : TV) if (new Intent(t[0]).resolveActivity(getPackageManager()) != null) l.add(new Site(t[1], t[0], t[2] == null ? space() : t[2], 0));
        l.add(new Site("TV açılınca aç", "boot", store.on("boot", false) ? "Açık: TV açılınca Perde TV başlar" : "Kapalı: TV açılınca Perde TV başlasın", 0));
        l.add(new Site("TV listesinde göster", "tile", Updater.hasShortcut(this) ? "Ekli: Perde TV uygulama listesinde" : "Uygulama listesinde yoksa ekle", 0));
        l.add(new Site("Açılış ekranı", "home", isLauncher() ? "Perde TV: açık. Kapatmak için seç" : "Home tuşu Perde TV'yi açsın", 0));
        return l;
    }
    private String tvInfo() {
        android.app.ActivityManager.MemoryInfo m = new android.app.ActivityManager.MemoryInfo(); ((android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        return L.f("Android %s   •   Bellek %.1f GB   •   %s", Build.VERSION.RELEASE, m.totalMem / 1e9, Build.MANUFACTURER + " " + Build.MODEL);
    }
    private void tvSet(String a) {
        if (a.equals("boot")) { boolean b = store.flip("boot", false); tvUi.set(tvItems()); view.toast(b ? "TV açılınca Perde TV başlayacak" : "Açılışta başlatma kapatıldı"); return; }
        if (a.equals("tile")) { if (Updater.hasShortcut(this)) view.toast("Perde TV zaten listede"); else if (updater != null) updater.installShortcut(); return; }
        if (!a.equals("home")) { start(new Intent(a)); return; }
        boolean on = !isLauncher();
        getPackageManager().setComponentEnabledSetting(alias(), on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        tvUi.set(tvItems());
        if (!on) { view.toast("Açılış ekranı eski haline döndü"); return; }
        view.toast("Listeden Perde TV'yi ve Her zaman'ı seç");
        ui.postDelayed(new Runnable() { public void run() { try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { /* Home tusu sorar */ } } }, 1800);
    }

    // ------------------------------------------------------------------ canli tv
    private final List<Site> channels = new ArrayList<Site>();
    private void buildChannels() { channels.clear(); channels.addAll(Defaults.channels()); int n = channels.size(); for (int i = 0; i < store.mine.size(); i++) { Site m = store.mine.get(i); channels.add(new Site(m.title, m.url, Playlist.MINE, n + i + 1)); } }
    private File listFile;
    private void setMine(List<Site> l) { store.mine.clear(); store.mine.addAll(l); buildChannels(); if (view != null) { for (Screen s : view.stack) if (s instanceof LiveScreen) ((LiveScreen) s).refresh(); view.invalidate(); } }
    private static boolean mine(Site s) { return Playlist.MINE.equals(s.sub); }
    private boolean live, nextLive, livePage, liveReady; private int liveIdx, liveTry; private boolean liveDirect; private long liveAt; private String digits = "";
    private void showLive() { push(new LiveScreen(this, channels, store.tvs, store.p.getInt("ch", 0))); }
    /** i: 0 tabanli kanal sirasi */
    private void tune(int i, boolean again) {
        i = (i % channels.size() + channels.size()) % channels.size();
        if (!again) liveTry = 0;
        ui.removeCallbacks(liveGo); ui.removeCallbacks(liveGiveUp); ui.removeCallbacks(directLate); stopPlayer(); hideCustom();
        liveIdx = i; liveDirect = false; livePage = false; liveReady = false; stream = null; store.p.edit().putInt("ch", i).apply(); Site s = channels.get(i);
        if (mine(s)) {
            // kendi listesi dogrudan oynatilir; web motoru hic yuklenmez
            if (webMode) showHome(); ui.removeCallbacks(tick); stopRadio(); live = true; keepOn(true); view.stack.clear();
            Stream st = new Stream(); st.url = s.url; st.headers = new HashMap<String, String>(); st.headers.put("User-Agent", "Perde/" + VER);
            liveAt = SystemClock.uptimeMillis(); stream = st; play(st); phoneSync(); return;
        }
        String own = again ? null : Defaults.direct(s.url); liveDirect = own != null;
        if (own != null) {
            // kanalin kendi acik yayini: sayfa ve web motoru gerekmez; 15 saniyede acilmazsa sayfa denenir
            if (webMode) showHome(); ui.removeCallbacks(tick); stopRadio(); live = true; keepOn(true); view.stack.clear();
            Stream st = new Stream(); st.url = own; st.headers = new HashMap<String, String>(); st.headers.put("User-Agent", "Perde/" + VER);
            liveAt = SystemClock.uptimeMillis(); stream = st; play(st); ui.postDelayed(directLate, 15000); phoneSync(); return;
        }
        nextLive = true; open(s.url); nextLive = false;
        if (!live) return; // web motoru yok
        push(new TuneScreen(this, s)); ui.postDelayed(liveGiveUp, 25000); phoneSync();
    }
    private final Runnable directLate = new Runnable() { public void run() { if (live && liveDirect && player != null && osd != null && !osd.ready) liveBroken(); } };
    private void endLive() { showHome(); showLive(); }
    /** Yayin adresi bulundu: sayfayi birak, dogrudan oynat. */
    private final Runnable liveGo = new Runnable() { public void run() { if (live && !livePage && player == null && stream != null) { ui.removeCallbacks(liveGiveUp); liveAt = SystemClock.uptimeMillis(); play(stream); } } };
    /** Adres bulunamadi veya oynatilamadi: kanalin kendi oynaticisini tam ekran goster. */
    private final Runnable liveGiveUp = new Runnable() { public void run() {
        if (!live || failed || player != null) return;
        livePage = true; ui.removeCallbacks(liveGo); view.stack.clear(); view.sync(); showCursor(); js("__perde.full()");
        ui.postDelayed(new Runnable() { public void run() { if (live && livePage) js("__perde.full()"); } }, 3000);
        int e = engine(); view.toast(e > 0 && e < 60 ? L.f("TV'nin web motoru eski (sürüm %d); bu kanal açılmayabilir", e) : "Yayın kanalın sayfasından açıldı. Başlamazsa ENTER'a bas");
    } };
    /** Yayin koptu: uzun suredir calisiyorsa yeniden baglan, hemen koptuysa bir kez dene, sonra sayfaya don. */
    private void liveBroken() {
        if (SystemClock.uptimeMillis() - liveAt > 60000) { liveTry = 0; if (liveDirect) { view.toast("Bağlantı yenileniyor…"); tune(liveIdx, false); return; } }
        if (liveDirect) { liveDirect = false; tune(liveIdx, true); return; }
        if (mine(channels.get(liveIdx))) { if (liveTry++ < 1) { view.toast("Bağlantı yenileniyor…"); tune(liveIdx, true); } else { endLive(); view.toast("Bu kanal açılamadı. Listedeki adres çalışmıyor olabilir"); } return; }
        if (liveTry++ < 1) { view.toast("Bağlantı yenileniyor…"); tune(liveIdx, true); return; }
        tune(liveIdx, true); livePage = true; ui.removeCallbacks(liveGiveUp); ui.postDelayed(liveGiveUp, 12000);
    }
    private final Runnable liveNumber = new Runnable() { public void run() {
        int n = 0; try { n = Integer.parseInt(digits); } catch (NumberFormatException e) { /* bos */ } digits = "";
        if (n >= 1 && n <= channels.size()) tune(n - 1, false); else view.toast("Bu numarada kanal yok");
    } };
    private void digit(int d) {
        if (digits.length() >= Math.max(2, String.valueOf(channels.size()).length())) digits = ""; digits += d; view.toast(digits); ui.removeCallbacks(liveNumber); ui.postDelayed(liveNumber, 1400);
    }

    /** TV'nin kendi uydu/anten uygulamasi. Yayin TV'nin alicisindan gelir; diger uygulamalara kapali oldugu icin o uygulama acilir. */
    private static final String[] TUNERS = {"com.mstar.tv.tvplayer.ui", "com.mstar.tvplayer", "com.mediatek.wwtv.tvcenter", "com.hisilicon.tvui", "com.hisi.tv", "com.cvte.tv", "com.cultraview.tv", "com.ktc.tvplayer", "com.realtek.tv", "com.rtk.tv", "com.droidlogic.tv", "com.droidlogic.tvsource", "com.google.android.tv", "com.android.tv"};
    private void satellite(boolean pick) {
        String saved = store.p.getString("sat", "");
        if (!pick) {
            if (!saved.isEmpty() && launcher(saved) != null) { goSat(launcher(saved)); return; }
            for (String t : TUNERS) if (launcher(t) != null) { goSat(launcher(t)); return; }
            Intent v = new Intent(Intent.ACTION_VIEW, Uri.parse("content://android.media.tv/channel"));
            if (v.resolveActivity(getPackageManager()) != null) { goSat(v); return; }
        }
        // bulunamadi: kullanici bir kez secer. Adi TV'yi cagristiranlar ustte.
        final PackageManager pm = getPackageManager(); List<MenuScreen.Item> top = new ArrayList<MenuScreen.Item>(), rest = new ArrayList<MenuScreen.Item>();
        for (android.content.pm.ApplicationInfo a : pm.getInstalledApplications(0)) {
            if (a.packageName.equals(getPackageName()) || a.packageName.equals(Updater.TILE) || launcher(a.packageName) == null) continue;
            String n = String.valueOf(pm.getApplicationLabel(a)); boolean sys = (a.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0;
            String q = (n + " " + a.packageName).toLowerCase(Locale.ROOT); (sys && (q.contains("tv") || q.contains("dvb") || q.contains("source") || q.contains("kaynak")) ? top : rest).add(it(a.packageName, n, null));
        }
        top.addAll(rest); push(new MenuScreen(this, "sat", "Kanalları hangi uygulama açıyor?", "Bir kez seç, Perde hatırlar", top, null));
    }
    private void goSat(Intent i) { stopRadio(); if (start(i)) view.toast("Dönmek için Perde TV'yi yeniden aç"); }

    // ------------------------------------------------------------------ oyunlar
    private int bestOf(String g) { return store.p.getInt("best_" + g, g.equals("snake") ? store.p.getInt("best", 0) : 0); }
    private void game(String g) {
        long sd = System.nanoTime(); Screen x;
        if (g.equals("race")) x = new RaceScreen(this, bestOf(g), phoneUrl(), sd);
        else if (g.equals("brick")) x = new BrickScreen(this, bestOf(g), sd);
        else if (g.equals("memory")) x = new MemoryScreen(this, bestOf(g), sd);
        else if (g.equals("number")) x = new NumberScreen(this, bestOf(g), sd);
        else x = new SnakeScreen(this, bestOf(g), sd);
        pads.clear(); push(x); phoneSync(); ui.removeCallbacks(padWatch); if (x.pad() != null) ui.post(padWatch);
    }
    private final ArrayList<String> pads = new ArrayList<String>(); private final long[] padAt = new long[2];
    private final Runnable padWatch = new Runnable() { public void run() {
        Screen t = view.top(); if (t == null || t.pad() == null) return; long now = SystemClock.uptimeMillis(); boolean lobby = !(t instanceof RaceScreen) || t.every() > 100;
        for (int i = pads.size() - 1; i >= 0; i--) if (now - padAt[i] > 2500) { t.pad(i, 0, false, false); if (lobby) { pads.remove(i); padAt[0] = padAt[1]; } }
        if (t instanceof RaceScreen) ((RaceScreen) t).pads = pads.size(); phoneSync(); ui.postDelayed(this, 1000);
    } };
    /** v: kimlik,direksiyon(-100..100),fren,nitro */
    private void padInput(String v) {
        Screen t = view.top(); if (t == null || t.pad() == null) return; String[] p = v.split(","); if (p.length != 4 || p[0].length() > 12) return;
        int i = pads.indexOf(p[0]); if (i < 0) { if (pads.size() >= 2) return; pads.add(p[0]); i = pads.size() - 1; if (t instanceof RaceScreen) ((RaceScreen) t).pads = pads.size(); phoneSync(); view.invalidate(); }
        padAt[i] = SystemClock.uptimeMillis(); t.pad(i, Math.max(-1, Math.min(1, Integer.parseInt(p[1]) / 100f)), p[2].equals("1"), p[3].equals("1"));
    }

    // ------------------------------------------------------------------ radyo
    private MediaPlayer radio; private Site station; private RadioScreen radioUi; private List<Site> stations; private boolean radioBusy;
    private void showRadio() {
        radioUi = new RadioScreen(this, store.radios); syncRadio(); push(radioUi);
        if (stations != null) { radioUi.load(stations); return; }
        if (radioBusy) return; radioBusy = true;
        new Thread(new Runnable() { public void run() {
            final List<Site> l = fetchStations();
            ui.post(new Runnable() { public void run() {
                radioBusy = false; if (l != null) stations = l;
                if (radioUi == null) return;
                if (l != null) radioUi.load(l); else radioUi.status = "Radyo listesi alınamadı. İnternet bağlantısını kontrol edip yeniden aç.";
                view.invalidate();
            } });
        } }).start();
    }
    private static List<Site> fetchStations() {
        for (String h : new String[]{"de1", "nl1", "at1", "all", "de2", "fi1"}) {
            java.net.HttpURLConnection c = null;
            try {
                c = (java.net.HttpURLConnection) new java.net.URL("https://" + h + ".api.radio-browser.info/json/stations/search?countrycode=TR&hidebroken=true&order=clickcount&reverse=true&limit=300").openConnection();
                c.setConnectTimeout(7000); c.setReadTimeout(12000); c.setRequestProperty("User-Agent", "Perde/" + VER);
                if (c.getResponseCode() != 200) continue;
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; InputStream in = c.getInputStream(); while ((n = in.read(b)) > 0) o.write(b, 0, n);
                org.json.JSONArray a = new org.json.JSONArray(o.toString("UTF-8")); List<Site> l = new ArrayList<Site>(); Set<String> seen = new HashSet<String>();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject s = a.getJSONObject(i); String name = s.optString("name").trim().replaceAll("\\s+", " "), u = s.optString("url_resolved");
                    if (u.isEmpty()) u = s.optString("url");
                    if (name.isEmpty() || !u.startsWith("http") || !seen.add(name.toLowerCase(new Locale("tr")))) continue;
                    String t = s.optString("tags").replace(",", ", "); l.add(new Site(name, u, t.isEmpty() ? "Türkiye" : t, 0));
                }
                if (!l.isEmpty()) return l;
            } catch (IOException | org.json.JSONException | RuntimeException e) { /* sonraki sunucu */ }
            finally { if (c != null) c.disconnect(); }
        }
        return null;
    }
    private void radio(Site s) {
        if (station != null && station.url.equals(s.url)) { stopRadio(); return; }
        stopRadio(); station = s; final MediaPlayer m = new MediaPlayer(); radio = m; radioState = "Bağlanıyor…"; keepOn(true);
        m.setAudioStreamType(android.media.AudioManager.STREAM_MUSIC);
        m.setOnPreparedListener(new MediaPlayer.OnPreparedListener() { public void onPrepared(MediaPlayer x) { if (radio != x) return; x.start(); radioState = "Çalıyor"; syncRadio(); idle(); } });
        m.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer x, int a, int b) { if (radio == x) radioFail(); return true; } });
        m.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { public void onCompletion(MediaPlayer x) { if (radio == x) radioFail(); } });
        try { Map<String, String> h = new HashMap<String, String>(); h.put("User-Agent", "Perde/" + VER); m.setDataSource(this, Uri.parse(s.url), h); m.prepareAsync(); }
        catch (IOException | RuntimeException e) { radioFail(); }
        syncRadio();
    }
    private String radioState = "";
    private void radioFail() { String n = station == null ? "Radyo" : station.title; stopRadio(); view.toast(L.f("%s yayınına ulaşılamadı, başka bir radyo dene", n)); }
    private void stopRadio() {
        if (radio != null) { try { radio.release(); } catch (RuntimeException e) { /* zaten kapali */ } if (!webMode) keepOn(false); }
        radio = null; station = null; radioState = ""; ui.removeCallbacks(sky);
        if (view.top() instanceof SkyScreen) view.pop();
        syncRadio();
    }
    private void syncRadio() {
        String t = station == null ? null : station.title; home.playing = t;
        if (radioUi != null) { radioUi.playing = t; radioUi.playingUrl = station == null ? "" : station.url; radioUi.state = radioState; }
        view.invalidate();
    }
    private final Runnable sky = new Runnable() { public void run() {
        if (station == null || webMode || player != null) return;
        Screen t = view.top(); if (t == home || t instanceof RadioScreen) push(new SkyScreen(MainActivity.this, station.title));
    } };
    private void idle() { ui.removeCallbacks(sky); if (station != null) ui.postDelayed(sky, 30000); }

    // ------------------------------------------------------------------ telefondan kumanda
    private PhoneServer server; private volatile String phoneState = "{}"; private PhoneScreen phoneUi; private boolean phoneSeen;
    private String phoneKey() {
        String k = store.p.getString("phoneKey", "");
        if (k.isEmpty()) {
            java.security.SecureRandom r = new java.security.SecureRandom(); StringBuilder b = new StringBuilder(); String abc = "abcdefghjkmnpqrstuvwxyz23456789";
            for (int i = 0; i < 8; i++) b.append(abc.charAt(r.nextInt(abc.length())));
            k = b.toString(); store.p.edit().putString("phoneKey", k).apply();
        }
        return k;
    }
    private boolean startServer() {
        if (server != null) return true;
        try {
            server = new PhoneServer(8787, phoneKey(), asset("phone.html").getBytes("UTF-8"), new PhoneServer.Handler() {
                public void command(final String a, final String v) { ui.post(new Runnable() { public void run() { phone(a, v); } }); }
                public String state() { return phoneState; }
            });
            return true;
        } catch (IOException e) { return false; }
    }
    private void stopServer() { if (server != null) { server.stop(); server = null; } phoneSeen = false; }
    private String phoneUrl() {
        String ip = PhoneServer.localIp(); if (ip == null || !startServer()) return null;
        store.p.edit().putBoolean("phone", true).apply(); return "http://" + ip + ":8787/?k=" + phoneKey();
    }
    private void showPhone() {
        phoneUi = new PhoneScreen(this, phoneUrl()); phoneUi.linked = phoneSeen; push(phoneUi); phoneSync();
    }
    private void phoneSync() {
        Screen t = view.top(); boolean kb = t instanceof KeyboardScreen;
        try {
            String gp = t == null ? null : t.pad();
            phoneState = new JSONObject().put("game", gp == null ? "" : gp).put("pads", new org.json.JSONArray(pads)).put("live", live).put("web", webMode && !yt && t == null).put("kb", kb).put("video", webMode && !yt && stream != null && player == null).put("secret", kb && ((KeyboardScreen) t).secret())
                .put("title", live ? channels.get(liveIdx).title : player != null ? L.t("Film oynuyor") : webMode ? (yt ? "YouTube" : Urls.pretty(pageUrl)) : station != null ? station.title : L.t("TV bağlı")).put("en", L.en).toString();
        } catch (org.json.JSONException e) { phoneState = "{}"; }
    }
    private void tap(final int code) {
        long t = SystemClock.uptimeMillis(); dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
        ui.postDelayed(new Runnable() { public void run() { long n = SystemClock.uptimeMillis(); dispatchKeyEvent(new KeyEvent(n, n, KeyEvent.ACTION_UP, code, 0)); } }, 45);
    }
    private void phone(String a, String v) {
        if (server == null || paused) return;
        phoneSeen = true; if (phoneUi != null && !phoneUi.linked) { phoneUi.linked = true; view.invalidate(); }
        if (a.equals("pad")) { try { padInput(v); } catch (NumberFormatException e) { /* bozuk */ } return; }
        try {
            if (a.equals("key")) {
                if (v.equals("volup") || v.equals("voldown")) ((android.media.AudioManager) getSystemService(AUDIO_SERVICE)).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,
                    v.equals("volup") ? android.media.AudioManager.ADJUST_RAISE : android.media.AudioManager.ADJUST_LOWER, android.media.AudioManager.FLAG_SHOW_UI);
                else if (v.equals("home")) showHome(); else if (v.equals("player")) { if (webMode && !yt && player == null) play(stream); }
                else if (v.equals("hold")) { Screen t = view.top(); if (t != null) { t.key(Screen.HOLD); view.invalidate(); } else menu(); }
                else {
                    int k = v.equals("up") ? KeyEvent.KEYCODE_DPAD_UP : v.equals("down") ? KeyEvent.KEYCODE_DPAD_DOWN : v.equals("left") ? KeyEvent.KEYCODE_DPAD_LEFT : v.equals("right") ? KeyEvent.KEYCODE_DPAD_RIGHT
                        : v.equals("ok") ? KeyEvent.KEYCODE_DPAD_CENTER : v.equals("back") ? KeyEvent.KEYCODE_BACK : v.equals("menu") ? KeyEvent.KEYCODE_MENU : v.equals("play") ? KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                        : v.equals("rew") ? KeyEvent.KEYCODE_MEDIA_REWIND : v.equals("ff") ? KeyEvent.KEYCODE_MEDIA_FAST_FORWARD : v.equals("chup") ? KeyEvent.KEYCODE_CHANNEL_UP : v.equals("chdown") ? KeyEvent.KEYCODE_CHANNEL_DOWN : 0;
                    if (k != 0) tap(k);
                }
            } else if (a.equals("text")) {
                Screen t = view.top();
                if (t instanceof KeyboardScreen) { ((KeyboardScreen) t).set(v); ((KeyboardScreen) t).submit(); } else { if (player != null) stopPlayer(); act("go", v); }
            } else if (a.equals("voice")) { runVoice(v);
            } else if (a.equals("type")) { if (view.top() instanceof KeyboardScreen) { ((KeyboardScreen) view.top()).set(v); view.invalidate(); } }
            else if (a.equals("move") && webMode && !yt && view.top() == null) {
                String[] p = v.split(","); float x = Integer.parseInt(p[0]) * scale, y = Integer.parseInt(p[1]) * scale;
                cx = Math.max(4, Math.min(root.getWidth() - 6, cx + x)); cy = Math.max(4, Math.min(root.getHeight() - 6, cy + y)); showCursor(); hover(false);
            } else if (a.equals("scroll") && webMode && !yt && view.top() == null && custom == null) scroll(Integer.parseInt(v) * scale);
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) { /* bozuk komut */ }
        phoneSync(); ui.postDelayed(new Runnable() { public void run() { phoneSync(); } }, 60);
    }

    // ------------------------------------------------------------------ menuler
    private static String yn(boolean b) { return b ? "Açık" : "Kapalı"; }
    private static MenuScreen.Item it(String id, String l, String v) { return new MenuScreen.Item(id, l, v); }
    private String pageSub() { return !shield ? "Reklam engelleme bu sitede kapalı" : blocked == 0 ? "Reklam engelleme açık" : L.f("Bu sayfada %d reklam ve izleyici engellendi", blocked); }
    private List<MenuScreen.Item> pageItems() {
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>();
        if (!yt && stream != null) l.add(it("play", "Videoyu hafif oynatıcıda aç", null));
        if (!yt) l.add(it("fav", store.find(pageUrl) == null ? "Ana ekrana ekle" : "Ana ekrandan kaldır", null));
        l.add(it("search", "Yeni arama", null)); l.add(it("home", "Ana ekran", null)); if (!yt) l.add(it("back", "Geri", null)); l.add(it("reload", "Yenile", null));
        if (!yt) {
            if (web.canGoForward()) l.add(it("fwd", "İleri", null));
            l.add(it("mspeed", "İmleç hızı", SPEEDS[speed()]));
            l.add(it("zoom", "Yazı boyutu", "%" + store.p.getInt("zoom", 100)));
        }
        l.add(it("site", "Bu sitede reklam engelleme", yn(shield)));
        if (!yt) { l.add(it("desktop", "Site görünümü", store.on("desktop", false) ? "Masaüstü" : "Mobil")); l.add(it("light", "Hafif mod", yn(store.on("light", true)))); l.add(it("images", "Resimler", yn(store.on("images", true)))); }
        return l;
    }
    private static final String[] EK = {"google", "ddg", "yandex", "bing"}, EN = {"Google", "DuckDuckGo", "Yandex", "Bing"};
    private int eng() { return Math.max(0, Arrays.asList(EK).indexOf(store.p.getString("search", "google"))); }
    private static final String[] SPEEDS = {"Yavaş", "Normal", "Hızlı", "Çok hızlı"}; private static final float[] SPEED = {.55f, 1f, 1.6f, 2.4f};
    private int speed() { return Math.max(0, Math.min(3, store.p.getInt("mspeed", 1))); }
    private int ytq() { return store.p.getInt("ytq", 720); }
    private List<MenuScreen.Item> setItems() {
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>();
        l.add(it("langs", "Dil", L.en ? "flag:en" : "flag:tr")); l.add(it("tvs", "Televizyon ayarları", null)); l.add(it("guide", "Kumanda rehberi", null));
        l.add(it("theme", "Görünüm", G.THEMES[store.p.getInt("look", 0) % G.THEMES.length]));
        l.add(it("stage", "Açılış perdesi", yn(store.on("stage", false))));
        l.add(it("engine", "Arama motoru", EN[eng()]));
        l.add(it("ytWeb", "YouTube görünümü", ytWeb() ? "Normal sayfa" : "TV")); l.add(it("mspeed", "İmleç hızı", SPEEDS[speed()]));
        l.add(it("ytq", "YouTube kalitesi", ytq() == 480 ? "Akıcı 480p" : ytq() == 720 ? "Dengeli 720p" : "Yüksek 1080p"));
        l.add(it("shield", "Reklam engelleme", yn(store.on("shield", true)))); l.add(it("light", "Hafif mod", yn(store.on("light", true))));
        l.add(it("images", "Resimler", yn(store.on("images", true)))); l.add(it("desktop", "Site görünümü", store.on("desktop", false) ? "Masaüstü" : "Mobil"));
        l.add(it("zoom", "Yazı boyutu", "%" + store.p.getInt("zoom", 100)));
        l.add(it("fit", "Ekran boyutu", "%" + store.p.getInt("fit", 100)));
        l.add(it("pscale", "Sayfa ölçeği", store.p.getInt("pscale", 0) == 0 ? L.t("Otomatik") : "%" + store.p.getInt("pscale", 0)));
        l.add(it("res", "Ekran çözünürlüğü", resText()));
        l.add(it("kb", "Sayfa içi klavye", store.on("kb", true) ? "Perde" : "TV klavyesi"));
        l.add(it("clearHist", "Geçmişi sil", null)); l.add(it("clearAll", "Çerez ve önbelleği sil", null));
        l.add(it("tvlist", "Canlı TV listesi", store.mine.isEmpty() ? L.t("Ekle") : L.f("%d kanal", store.mine.size())));
        l.add(it("colorKeys", "Renkli tuş kısayolları", yn(store.on("colorKeys", true))));
        l.add(it("holdBack", "Geri basılı: ana ekran", yn(store.on("holdBack", true))));
        l.add(it("about", "Hakkında", "Perde TV " + VER + "  •  selcukyus"));
        return l;
    }
    private String setSub() {
        if (baseUa == null) try { baseUa = WebSettings.getDefaultUserAgent(this); } catch (RuntimeException e) { baseUa = ""; }
        return L.f("Sürüm %s   •   Web motoru %s", VER, engine() == 0 ? L.t("bulunamadı") : String.valueOf(engine()));
    }
    private void menu() {
        if (view.top() instanceof MenuScreen) { pop(); return; }
        if (webMode && view.top() == null) push(new MenuScreen(this, "page", yt ? "YouTube" : Urls.pretty(pageUrl), pageSub(), pageItems(), null));
        else if (view.top() == home) push(new MenuScreen(this, "set", "Ayarlar", setSub(), setItems(), null));
        else if (player != null) showBar();
    }
    private void search() {
        if (live) showHome();
        if (player != null) { stopPlayer(); }
        if (webMode) { view.stack.clear(); } else if (view.top() != home) { view.stack.clear(); view.push(home); }
        List<Site> pool = new ArrayList<Site>(store.sites); pool.addAll(store.recent);
        for (Iterator<Site> i = pool.iterator(); i.hasNext();) if (!i.next().url.startsWith("http")) i.remove();
        push(new KeyboardScreen(this, "go", "Ara veya adres yaz", "", false, pool));
    }
    private void menuAct(MenuScreen m, String id) {
        if (m.tag.equals("rm")) {
            Site s = (Site) m.data;
            if (id.equals("left") || id.equals("right")) { int j = store.move(s, id.equals("left") ? -1 : 1); if (j < 0) view.toast(id.equals("left") ? "Zaten en başta" : "Zaten en sonda"); else home.focusSite(j); return; }
            pop(); if (id.equals("yes")) store.remove(s); else if (id.equals("web")) serviceWeb(s.url.substring(4)); return;
        }
        if (m.tag.equals("tvl")) {
            pop();
            if (id.equals("m3u")) push(new KeyboardScreen(this, "m3uUrl", "M3U liste adresi (http ile başlar)", "", false, null));
            else if (id.equals("xt")) push(new KeyboardScreen(this, "xtHost", "Xtream sunucu adresi, örneğin http://sunucu.com:8080", "", false, null));
            else if (id.equals("reload")) loadList(store.p.getString("listUrl", ""));
            else if (id.equals("del")) { listFile.delete(); store.p.edit().remove("listUrl").apply(); setMine(new ArrayList<Site>()); view.toast("Liste kaldırıldı"); }
            else if (id.equals("open")) { showLive(); }
            return;
        }
        if (m.tag.equals("dl")) { String[] d = (String[]) m.data; pop(); if (id.equals("yes")) { if (d[4] != null) updater.installUrl(d[0], null, d[1], d[2], d[3], false); else saveFile(d); } return; }
        if (m.tag.equals("app")) {
            Site s = (Site) m.data; pop();
            if (id.equals("home")) { Site t = store.find("pkg:" + s.url); if (t != null) store.remove(t); else { store.sites.add(new Site(s.title, "pkg:" + s.url, "Uygulama", 0)); store.save(); } view.toast(t != null ? "Ana ekrandan kaldırıldı" : "Ana ekrana eklendi"); }
            else if (id.equals("run")) { stopRadio(); start(launcher(s.url)); } else if (id.equals("del")) uninstall(s); else if (id.equals("info")) details(s.url);
            return;
        }
        if (m.tag.equals("sv")) {
            String k = (String) m.data; pop();
            if (id.equals("web")) serviceWeb(k);
            else if (id.equals("store")) { Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(sv(k)[1]) + "&c=apps")); try { startActivity(i); } catch (RuntimeException e) { view.toast("Bu TV'de Play Store bulunamadı, tarayıcıda açılıyor"); open("https://play.google.com/store/search?c=apps&q=" + Uri.encode(sv(k)[1])); } }
            return;
        }
        if (m.tag.equals("sat")) { pop(); store.p.edit().putString("sat", id).apply(); goSat(launcher(id)); return; }
        if (m.tag.equals("add")) { pop(); if (id.equals("site")) act("addSiteUrl", null); else if (id.equals("app")) { act("apps", null); view.toast("Uygulamayı seç, sonra Ana ekrana ekle'ye bas"); } return; }
        if (m.tag.equals("more")) { pop(); act(id, null); return; }
        if (m.tag.equals("ch")) { if (id.equals("yes")) { store.recent.clear(); store.save(); view.toast("Geçmiş silindi"); } pop(); return; }
        if (id.equals("play")) { play(stream); return; }
        if (id.equals("search")) { search(); return; }
        if (id.equals("home")) { showHome(); return; }
        if (id.equals("reload")) { pop(); loading = true; web.reload(); return; }
        if (id.equals("back")) { pop(); back(); return; }
        if (id.equals("fwd")) { pop(); loading = true; web.goForward(); return; }
        if (id.equals("fav")) { pop(); fav(); return; }
        if (id.equals("tvlist")) { view.pop(); listMenu(); return; }
        if (id.equals("colorKeys") || id.equals("holdBack")) { boolean v = store.flip(id, true); m.set("Ayarlar", setSub(), setItems()); view.toast(id.equals("colorKeys") ? (v ? "Renkli tuşlar Perde TV kısayolu" : "Renkli tuşlar televizyonun kendi işlevinde") : (v ? "Geri tuşuna basılı tutmak ana ekrana döner" : "Geri tuşuna basılı tutmak kapatıldı")); return; }
        if (id.equals("about")) { view.pop(); open(Defaults.PIN.url); return; }
        if (id.equals("tvs")) { view.pop(); act("tv", null); return; }
        if (id.equals("langs")) { view.pop(); push(new LangScreen(this)); return; }
        if (id.equals("guide")) { view.pop(); push(InfoScreen.guide(this)); return; }
        if (id.equals("clearHist")) { store.recent.clear(); store.save(); pop(); view.toast("Geçmiş silindi"); return; }
        if (id.equals("clearAll")) {
            CookieManager.getInstance().removeAllCookies(null); WebStorage.getInstance().deleteAllData(); if (ensureWeb()) web.clearCache(true);
            pop(); view.toast("Çerezler ve önbellek silindi"); return;
        }
        if (id.equals("zoom")) { int z = store.p.getInt("zoom", 100); z = z >= 175 ? 75 : z + 25; store.p.edit().putInt("zoom", z).apply(); }
        else if (id.equals("fit")) { int f = store.p.getInt("fit", 100); f = f <= 86 ? 100 : f - 3; store.p.edit().putInt("fit", f).apply(); fitScreen(); }
        else if (id.equals("pscale")) { int[] o = {0, 75, 90, 110, 125, 150}; int v = store.p.getInt("pscale", 0), i = 0; while (i < o.length && o[i] != v) i++; store.p.edit().putInt("pscale", o[(i + 1) % o.length]).apply(); if (webMode && web != null) { applySettings(); web.reload(); } }
        else if (id.equals("res")) { view.toast(L.f("Ekran %s. Görüntü taşıyorsa Ekran boyutunu küçült, yazılar çok küçükse Sayfa ölçeğini büyüt", resText())); return; }
        else if (id.equals("mspeed")) store.p.edit().putInt("mspeed", (speed() + 1) % SPEEDS.length).apply();
        else if (id.equals("engine")) store.p.edit().putString("search", EK[(eng() + 1) % EK.length]).apply();
        else if (id.equals("ytq")) { int q = ytq(); store.p.edit().putInt("ytq", q == 480 ? 720 : q == 720 ? 1080 : 480).apply(); }
        else if (id.equals("theme")) { int t = (store.p.getInt("look", 0) + 1) % G.THEMES.length; store.p.edit().putInt("look", t).apply(); G.theme(t); root.setBackgroundColor(G.BG); progress.setBackgroundColor(G.ACCENT); }
        else if (id.equals("site")) {
            boolean now = !shield; store.p.edit().putBoolean("off_" + Urls.base(site), !now).apply();
            if (now && !store.on("shield", true)) store.p.edit().putBoolean("shield", true).apply();
            shield = now; loading = true; pop(); web.reload(); view.toast(now ? "Bu sitede reklam engelleme açıldı" : "Bu sitede reklam engelleme kapatıldı"); return;
        }
        else if (id.equals("desktop") || id.equals("stage") || id.equals("ytWeb")) store.flip(id, false);
        else store.flip(id, true); // shield, light, images, kb
        if (webMode) { applySettings(); if (id.equals("desktop") || id.equals("images")) { loading = true; web.reload(); } else style(); }
        if (m.tag.equals("page")) m.set(yt ? "YouTube" : Urls.pretty(pageUrl), pageSub(), pageItems()); else m.set("Ayarlar", setSub(), setItems());
        view.invalidate();
    }
    private void fav() {
        if (!webMode || yt || pageUrl.isEmpty()) return;
        Site s = store.find(pageUrl);
        if (s != null) view.toast(store.remove(s) ? "Ana ekrandan kaldırıldı" : "Bu site kalıcıdır, kaldırılamaz"); else { store.sites.add(Store.make(web.getTitle(), pageUrl)); view.toast("Ana ekrana eklendi"); }
        store.save();
    }
    @Override public void act(String c, Object a) {
        if (c.startsWith("menu:")) menuAct((MenuScreen) view.top(), (String) a);
        else if (c.equals("open")) open((String) a);
        else if (c.equals("update")) { if (updater != null && !updater.working()) updater.install(); }
        else if (c.equals("suggest")) open(((Site) a).url);
        else if (c.equals("search")) search();
        else if (c.equals("settings")) menu();
        else if (c.equals("more")) push(new MenuScreen(this, "more", "Diğer", "Radyo, oyunlar ve uygulamalar", Arrays.asList(it("radio", "Radyo", null), it("game", "Oyunlar", null), it("apps", "Uygulamalar", null)), null));
        else if (c.equals("close")) pop();
        else if (c.equals("home")) showHome();
        else if (c.equals("reload") && live) tune(liveIdx, false);
        else if (c.equals("reload")) { failed = false; view.stack.clear(); view.sync(); showCursor(); loading = true; web.reload(); }
        else if (c.equals("ytApp")) { showHome(); open(Defaults.YT_APP); }
        else if (c.equals("ytNormal")) { store.p.edit().putBoolean("ytWeb", true).apply(); showHome(); open(Defaults.YT); }
        else if (c.equals("ytForce")) { store.p.edit().remove("ytFail").apply(); open(Defaults.YT); }
        else if (c.equals("addSite")) push(new MenuScreen(this, "add", "Ana ekrana ekle", "Ne eklemek istersin?", Arrays.asList(it("site", "Site adresi", null), it("app", "TV'deki bir uygulama", null), it("no", "Vazgeç", null)), null));
        else if (c.equals("addSiteUrl")) push(new KeyboardScreen(this, "addUrl", "Site adresi, örneğin trthaber.com", "", false, null));
        else if (c.equals("m3uUrl")) { pop(); loadList(((String) a).trim()); }
        else if (c.equals("xtHost")) { pop(); xt[0] = ((String) a).trim(); if (xt[0].isEmpty()) return; push(new KeyboardScreen(this, "xtUser", "Xtream kullanıcı adı", "", false, null)); }
        else if (c.equals("xtUser")) { pop(); xt[1] = ((String) a).trim(); push(new KeyboardScreen(this, "xtPass", "Xtream şifresi", "", true, null)); }
        else if (c.equals("xtPass")) { pop(); loadList(Playlist.xtream(xt[0], xt[1], (String) a)); xt[1] = null; }
        else if (c.equals("addUrl")) {
            String u = Urls.resolve((String) a, "google");
            if (u == null || u.contains("google.com/search?")) { view.toast("Geçerli bir adres yaz, örneğin trthaber.com"); return; }
            if (store.find(u) == null) { store.sites.add(Store.make(null, u)); store.save(); }
            pop(); view.toast("Ana ekrana eklendi");
        }
        else if (c.equals("askRemoveSite")) { Site st = (Site) a; push(new MenuScreen(this, "rm", st.title, "Ne yapılsın?", siteItems(st), st)); }
        else if (c.equals("askClearHist")) {
            List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>(); l.add(it("yes", "Geçmişi temizle", null)); l.add(it("no", "Vazgeç", null));
            push(new MenuScreen(this, "ch", "Geçmiş silinsin mi?", L.f("%d kayıt silinecek", store.recent.size()), l, null));
        }
        else if (c.equals("radio")) showRadio();
        else if (c.equals("voice")) voice();
        else if (c.equals("tvlist")) listMenu();
        else if (c.equals("radioPlay")) radio((Site) a);
        else if (c.equals("radioFav")) {
            Site f = null; for (Site x : store.radios) if (x.url.equals(((Site) a).url)) f = x;
            if (f != null) store.radios.remove(f); else store.radios.add(0, (Site) a);
            store.save(); view.toast(f != null ? "Favorilerden çıkarıldı" : "Favorilere eklendi");
        }
        else if (c.equals("lang")) { L.en = "en".equals(a); store.p.edit().putString("lang", (String) a).apply(); view.pop(); ui.removeCallbacks(tick); tick.run(); phoneSync(); }
        else if (c.equals("game")) push(new GamesScreen(this, new int[]{bestOf("race"), bestOf("brick"), bestOf("snake"), bestOf("memory"), bestOf("number")}));
        else if (c.equals("play:")) game((String) a);
        else if (c.equals("toast")) view.toast((String) a);
        else if (c.equals("best")) { String g = (String) ((Object[]) a)[0]; int v = (Integer) ((Object[]) a)[1]; store.p.edit().putInt("best_" + g, v).apply(); for (Screen x : view.stack) if (x instanceof GamesScreen) ((GamesScreen) x).set(g, v); }
        else if (c.equals("sat")) satellite(false);
        else if (c.equals("satPick")) satellite(true);
        else if (c.equals("phone")) showPhone();
        else if (c.equals("cast")) { stopRadio(); if (webMode || live) showHome(); start(new Intent(this, com.selcukyus.yansit.CastActivity.class)); }
        else if (c.equals("livetv")) showLive();
        else if (c.equals("live")) tune((Integer) a - 1, false);
        else if (c.equals("zap")) { if (live) tune(liveIdx + (Integer) a, false); }
        else if (c.equals("liveFav")) {
            Site f = null; for (Site x : store.tvs) if (x.url.equals(((Site) a).url)) f = x;
            if (f != null) store.tvs.remove(f); else store.tvs.add((Site) a); store.save(); view.toast(f != null ? "Favorilerden çıkarıldı" : "Favorilere eklendi");
        }
        else if (c.equals("tv")) push(tvUi = new TvScreen(this, tvItems(), tvInfo()));
        else if (c.equals("tvset")) tvSet((String) a);
        else if (c.equals("apps")) { appsUi = new AppsScreen(this, new ArrayList<Site>(), space()); push(appsUi); loadApps(); }
        else if (c.equals("app")) {
            Site s = (Site) a; List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>();
            if (launcher(s.url) != null) { l.add(it("run", "Aç", null)); l.add(it("home", store.find("pkg:" + s.url) == null ? "Ana ekrana ekle" : "Ana ekrandan kaldır", null)); }
            if (s.tint == 1) l.add(it("del", "Kaldır", null));
            l.add(it("info", s.tint == 1 ? "Depolama ve ayrıntılar" : "Devre dışı bırak veya ayrıntılar", null)); l.add(it("no", "Vazgeç", null));
            push(new MenuScreen(this, "app", s.title, isEngine(s.url) ? "Dikkat: tarayıcın bunun web motorunu kullanıyor olabilir" : s.url, l, s));
        }
        else if (c.equals("phoneOff")) { store.p.edit().putBoolean("phone", false).remove("phoneKey").apply(); stopServer(); pop(); view.toast("Telefon bağlantısı kapatıldı"); }
        else if (c.equals("removeRecent")) { store.recent.remove(a); store.save(); }
        else if (c.equals("go")) { String u = Urls.resolve((String) a, store.p.getString("search", "google")); if (u != null) open(u); }
        else if (c.equals("pageText")) { pop(); loading = true; js("__perde.set(" + JSONObject.quote((String) a) + ")"); ui.postDelayed(new Runnable() { public void run() { if (progress.getVisibility() != View.VISIBLE) loading = false; } }, 5000); }
        else if (c.equals("pToggle")) toggle();
        else if (c.equals("pSeek")) seek((Integer) a);
        else if (c.equals("pBar")) showBar();
        view.invalidate();
    }

    // ------------------------------------------------------------------ kumanda
    private int held; private boolean fired;
    private final Runnable longPress = new Runnable() { public void run() {
        fired = true;
        if (held == 1) { if (view.top() != null) { view.top().key(Screen.HOLD); view.invalidate(); } else menu(); }
        else if (held == 2) { if (store.on("holdBack", true)) showHome(); else { fired = false; held = 0; back(); } }
    } };
    private void back() {
        Screen s = view.top();
        if (live && !(s instanceof MenuScreen) && !(s instanceof KeyboardScreen)) { endLive(); return; }
        if (s != null) {
            if (s.back()) { view.invalidate(); return; }
            if (s == home) { if (!isLauncher()) moveTaskToBack(true); return; }
            if (player != null) { stopPlayer(); pop(); return; }
            if (failed) { showHome(); return; }
            pop(); return;
        }
        if (custom != null) { hideCustom(); return; }
        if (yt) { ytKey(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ESCAPE, 0); ytKey(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ESCAPE, 0); return; }
        if (web != null && !wipe && web.canGoBack()) { loading = true; web.goBack(); } else showHome();
    }
    private void ytKey(int action, int code, int rep) { long t = SystemClock.uptimeMillis(); if (web != null) web.dispatchKeyEvent(new KeyEvent(t, t, action, code, rep)); }
    private void media(String c) { js("__perde.media('" + c + "')"); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(), act = e.getAction(); boolean down = act == KeyEvent.ACTION_DOWN, first = down && e.getRepeatCount() == 0;
        Screen top = view.top();
        if (first) InfoScreen.lastKey = k;
        idle();
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER || k == KeyEvent.KEYCODE_BUTTON_A;
        boolean bk = k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE || k == KeyEvent.KEYCODE_LAST_CHANNEL;

        if (ok && top == null && webMode && yt) { ytKey(act, KeyEvent.KEYCODE_ENTER, e.getRepeatCount()); return true; }
        if (ok && top != null && (first || act == KeyEvent.ACTION_UP)) top.hold(Screen.OK, down);
        if (ok || bk) {
            int id = ok ? 1 : 2;
            if (first) { held = id; fired = false; ui.removeCallbacks(longPress); ui.postDelayed(longPress, LONG); }
            else if (act == KeyEvent.ACTION_UP && held == id) {
                ui.removeCallbacks(longPress); held = 0;
                if (!fired) { if (bk) back(); else if (top != null) { top.key(Screen.OK); view.invalidate(); } else if (webMode) click(); }
            }
            return true;
        }
        int s = k == KeyEvent.KEYCODE_DPAD_UP ? Screen.UP : k == KeyEvent.KEYCODE_DPAD_DOWN ? Screen.DOWN : k == KeyEvent.KEYCODE_DPAD_LEFT ? Screen.LEFT : k == KeyEvent.KEYCODE_DPAD_RIGHT ? Screen.RIGHT : 0;
        if (s != 0) {
            if (top != null) { if (first || !down) top.hold(s, down); if (down) { top.key(s); view.invalidate(); } return true; }
            if (!webMode) return true;
            if (yt) { ytKey(act, k, e.getRepeatCount()); return true; }
            int bit = 1 << (s - 1);
            if (down) {
                dirs |= bit; showCursor();
                if (!looping) { looping = true; vel = 150; lastFrame = SystemClock.uptimeMillis(); step(9 * scale); cursor.postOnAnimation(frame); }
            } else dirs &= ~bit;
            return true;
        }
        switch (k) {
            case KeyEvent.KEYCODE_MENU: if (first) menu(); return true;
            case KeyEvent.KEYCODE_PROG_BLUE: if (!store.on("colorKeys", true)) return super.dispatchKeyEvent(e); if (first) menu(); return true;
            case KeyEvent.KEYCODE_PROG_RED: if (!store.on("colorKeys", true)) return super.dispatchKeyEvent(e); if (first) showHome(); return true;
            case KeyEvent.KEYCODE_PROG_GREEN: if (!store.on("colorKeys", true)) return super.dispatchKeyEvent(e); if (first) search(); return true;
            case KeyEvent.KEYCODE_SEARCH: if (first) search(); return true;
            case KeyEvent.KEYCODE_VOICE_ASSIST: case KeyEvent.KEYCODE_ASSIST: if (first) voice(); return true;
            case KeyEvent.KEYCODE_PROG_YELLOW: if (!store.on("colorKeys", true)) return super.dispatchKeyEvent(e); if (first && webMode && !yt && player == null) play(stream); return true;
            case KeyEvent.KEYCODE_BOOKMARK: if (first && top == null) fav(); return true;
            case KeyEvent.KEYCODE_CHANNEL_UP: case KeyEvent.KEYCODE_PAGE_UP: if (live) { if (first) tune(liveIdx + 1, false); return true; } if (down && webMode && top == null && !yt) scroll(-.7f * root.getHeight()); return true;
            case KeyEvent.KEYCODE_CHANNEL_DOWN: case KeyEvent.KEYCODE_PAGE_DOWN: if (live) { if (first) tune(liveIdx - 1, false); return true; } if (down && webMode && top == null && !yt) scroll(.7f * root.getHeight()); return true;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_MEDIA_PLAY: case KeyEvent.KEYCODE_MEDIA_PAUSE: case KeyEvent.KEYCODE_MEDIA_STOP:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD: case KeyEvent.KEYCODE_MEDIA_REWIND: case KeyEvent.KEYCODE_MEDIA_NEXT: case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                if (down && first && station != null) { stopRadio(); return true; }
                if (!down || !webMode) return true;
                boolean fwd = k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD || k == KeyEvent.KEYCODE_MEDIA_NEXT, big = k == KeyEvent.KEYCODE_MEDIA_NEXT || k == KeyEvent.KEYCODE_MEDIA_PREVIOUS;
                boolean sk = fwd || k == KeyEvent.KEYCODE_MEDIA_REWIND || k == KeyEvent.KEYCODE_MEDIA_PREVIOUS; int d = (fwd ? 1 : -1) * (big ? 60 : 10);
                if (player != null) { if (sk) seek(d * 1000); else if (first && k == KeyEvent.KEYCODE_MEDIA_STOP) back(); else if (first) toggle(); }
                else if (top == null) { if (sk) media(String.valueOf(d)); else if (first) media(k == KeyEvent.KEYCODE_MEDIA_STOP ? "pause" : "toggle"); }
                return true;
        }
        if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9 && ((live && !(top instanceof KeyboardScreen)) || top instanceof LiveScreen)) { if (first) digit(k - KeyEvent.KEYCODE_0); return true; }
        if (top instanceof KeyboardScreen) {
            KeyboardScreen kb = (KeyboardScreen) top; int u = e.getUnicodeChar();
            if (k == KeyEvent.KEYCODE_DEL) { if (down) { kb.erase(); view.invalidate(); } return true; }
            if (u >= 32 && (u & KeyCharacterMap.COMBINING_ACCENT) == 0) { if (down) { kb.type(new String(Character.toChars(u))); view.invalidate(); } return true; }
        }
        if (top instanceof InfoScreen) view.invalidate();
        return super.dispatchKeyEvent(e);
    }
    /** Kumandanin kendi fare modu veya USB fare: sistem imleci gorunur, bizimki gizlenir. */
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_MOUSE) && cursor.getVisibility() == View.VISIBLE) cursor.setVisibility(View.GONE);
        if (e.isFromSource(InputDevice.SOURCE_MOUSE) && !Screen.mouse) { Screen.mouse = true; view.invalidate(); }
        if (view.top() != null && e.getActionMasked() == MotionEvent.ACTION_SCROLL) { float v = e.getAxisValue(MotionEvent.AXIS_VSCROLL); if (v == 0) v = -e.getAxisValue(MotionEvent.AXIS_HSCROLL); if (v != 0) { idle(); int[] o = new int[2]; view.getLocationInWindow(o); view.wheel(v < 0 ? 1 : -1, e.getX() - o[0], e.getY() - o[1]); } return true; }
        if (Build.VERSION.SDK_INT >= 23 && e.isFromSource(InputDevice.SOURCE_MOUSE) && (e.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS || e.getActionMasked() == MotionEvent.ACTION_BUTTON_RELEASE) && e.getActionButton() == MotionEvent.BUTTON_SECONDARY) return true;
        return super.dispatchGenericMotionEvent(e);
    }
    private boolean rightDown;
    /** Fare sag tusu: bir onceki ekrana doner. Sayfadaki yazi kutulari Perde TV klavyesiyle acildigi icin catisma olmaz. */
    private boolean rightClick(MotionEvent e) {
        boolean sec = (e.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN && sec) { rightDown = true; tap(KeyEvent.KEYCODE_BACK); return true; }
        if (rightDown) { if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) rightDown = false; return true; }
        return false;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_MOUSE) && rightClick(e)) return true;
        if (view.top() == null && webMode) {
            lastClick = SystemClock.uptimeMillis();
            if (e.getAction() == MotionEvent.ACTION_UP && !yt && custom == null) { cx = e.getX(); cy = e.getY(); ui.postDelayed(new Runnable() { public void run() { checkInput(); } }, 420); }
        }
        return super.dispatchTouchEvent(e);
    }

    // ------------------------------------------------------------------ yasam dongusu
    private boolean paused; private long leftAt;
    @Override protected void onPause() {
        super.onPause(); paused = true; leftAt = SystemClock.uptimeMillis(); try { unregisterReceiver(netWatch); } catch (RuntimeException e) { /* kayitli degil */ } keepOn(false); dirs = 0; stopRadio(); stopServer(); ui.removeCallbacks(longPress); held = 0;
        if (player != null && player.isPlaying()) { player.pause(); osd.paused = true; }
        if (web != null) { if (webMode) js("__perde.stop()"); web.onPause(); }
        if (web != null) CookieManager.getInstance().flush(); // sayfa acilmadiysa agir web motoru bosuna yuklenmesin
    }
    @Override protected void onResume() {
        super.onResume(); paused = false; registerReceiver(netWatch, new android.content.IntentFilter(android.net.ConnectivityManager.CONNECTIVITY_ACTION)); if (webMode) keepOn(true); if (live && leftAt > 0 && SystemClock.uptimeMillis() - leftAt > 5000) { leftAt = 0; ui.post(new Runnable() { public void run() { if (live) tune(liveIdx, false); } }); } if (store.on("phone", false)) startServer(); if (web != null && webMode && player == null) web.onResume();
        if (view.stack.contains(home)) { ui.removeCallbacks(tick); tick.run(); }
        if (updater != null) updater.check(); if (tvUi != null && view.stack.contains(tvUi)) tvUi.set(tvItems());
    }
    private List<MenuScreen.Item> siteItems(Site st) {
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>(); l.add(it("no", "Vazgeç", null));
        l.add(it("left", "Sola taşı", null)); l.add(it("right", "Sağa taşı", null));
        if (st.url.startsWith("app:") && !st.url.equals(Defaults.YT_APP)) l.add(it("web", "Tarayıcıda aç", null));
        l.add(it("yes", "Ana ekrandan kaldır", null));
        return l;
    }

    /** Sayfadan gelen indirme: APK ise sorup kurar, digerlerini Indirilenler klasorune kaydeder. */
    private void download(String url, String ua, String cd, String mime, long len) {
        if (!url.startsWith("http")) { view.toast("Bu indirme açılamıyor"); return; }
        String name = URLUtil.guessFileName(url, cd, mime); boolean apk = "application/vnd.android.package-archive".equals(mime) || name.toLowerCase(Locale.ROOT).endsWith(".apk");
        if (apk && !name.toLowerCase(Locale.ROOT).endsWith(".apk")) name = name.replaceAll("\\.[^.]*$", "") + ".apk";
        String size = len > 0 ? String.format(Locale.ROOT, "%.1f MB", len / 1048576.0) : L.t("boyut bilinmiyor");
        String cookie = CookieManager.getInstance().getCookie(url);
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>();
        l.add(it("yes", apk ? "İndir ve kur" : "İndir", null)); l.add(it("no", "Vazgeç", null));
        push(new MenuScreen(this, "dl", name, apk ? L.f("%s  •  %s. Yalnızca güvendiğin sitelerden kur", size, Urls.host(url)) : L.f("%s  •  %s. İndirilenler klasörüne kaydedilir", size, Urls.host(url)), l,
            new String[]{url, name, cookie, ua, apk ? "apk" : null, mime}));
    }
    private String[] pendingSave;
    private void saveFile(String[] d) {
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pendingSave = d; requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 7); return;
        }
        enqueue(d, true);
    }
    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code == 7 && pendingSave != null) { String[] d = pendingSave; pendingSave = null; enqueue(d, r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED); }
    }
    private void enqueue(String[] d, boolean pub) {
        try {
            android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm == null) { view.toast("Bu televizyon dosya indirmeyi desteklemiyor"); return; }
            android.app.DownloadManager.Request q = new android.app.DownloadManager.Request(Uri.parse(d[0]));
            if (d[2] != null) q.addRequestHeader("Cookie", d[2]); if (d[3] != null) q.addRequestHeader("User-Agent", d[3]); if (d[5] != null) q.setMimeType(d[5]);
            q.setTitle(d[1]); q.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            if (pub) q.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, d[1]); else q.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, d[1]);
            dm.enqueue(q); view.toast(pub ? L.f("İndiriliyor: %s. İndirilenler klasörüne kaydedilecek", d[1]) : L.f("İndiriliyor: %s. Android/data/com.selcukyus.perde klasörüne kaydedilecek", d[1]));
        } catch (RuntimeException e) { view.toast("Dosya indirilemedi"); }
    }

    private String resText() { android.util.DisplayMetrics m = new android.util.DisplayMetrics(); getWindowManager().getDefaultDisplay().getRealMetrics(m); return m.widthPixels + "×" + m.heightPixels; }

    /** Ekran boyutu ayari: tasan kenarlar icin tum goruntuyu ortalayip kucultur. */
    private void fitScreen() {
        if (outer == null) return;
        final int f = store.p.getInt("fit", 100);
        outer.post(new Runnable() { public void run() {
            int w = outer.getWidth(), h = outer.getHeight(); if (w == 0) { android.util.DisplayMetrics m = getResources().getDisplayMetrics(); w = m.widthPixels; h = m.heightPixels; }
            int mx = Math.round(w * (100 - f) / 200f), my = Math.round(h * (100 - f) / 200f);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) root.getLayoutParams(); lp.setMargins(mx, my, mx, my); root.setLayoutParams(lp);
            scale = (w - 2 * mx) / 1280f;
        } });
    }

    /** Kumandadaki mikrofon ya da ana ekrandaki Sesli dugmesi: TV'nin ses tanimasini acar. */
    private void voice() {
        Intent i = new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, L.en ? "en-US" : "tr-TR");
        i.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, L.t("Ne yapayım? Örnek: YouTube'da kedi videoları"));
        i.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        if (getPackageManager().resolveActivity(i, 0) == null) { view.toast("Bu TV'de ses tanıma yok. Telefon kumandasındaki Sesli komut kutusunu kullan"); return; }
        try { startActivityForResult(i, 42); } catch (RuntimeException e) { view.toast("Ses tanıma açılamadı. Telefon kumandasını kullan"); }
    }

    private void runVoice(String said) {
        if (said == null || said.trim().isEmpty()) return;
        final android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
        String r = Voice.run(said, channels, store.sites, new Voice.Act() {
            public void home() { if (player != null) stopPlayer(); showHome(); }
            public void back() { tap(KeyEvent.KEYCODE_BACK); }
            public void volume(int n) { for (int i = 0; i < Math.abs(n); i++) am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, n > 0 ? android.media.AudioManager.ADJUST_RAISE : android.media.AudioManager.ADJUST_LOWER, i == Math.abs(n) - 1 ? android.media.AudioManager.FLAG_SHOW_UI : 0); }
            public void mute() { if (Build.VERSION.SDK_INT >= 23) am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_TOGGLE_MUTE, android.media.AudioManager.FLAG_SHOW_UI); }
            public void youtube(String q) { if (player != null) stopPlayer(); showHome(); try { open(q == null ? Defaults.YT : Defaults.YT + "#/search?q=" + java.net.URLEncoder.encode(q, "UTF-8")); } catch (java.io.UnsupportedEncodingException e) { open(Defaults.YT); } }
            public void channel(int i) { if (player != null && !live) stopPlayer(); tune(i, false); }
            public void site(Site s) { if (player != null) stopPlayer(); showHome(); act("open", s.url); }
            public void screen(String id) { if (player != null) stopPlayer(); showHome(); act(id, null); }
            public void search(String q) { if (player != null) stopPlayer(); act("go", q); }
        });
        if (r != null) view.toast(L.t("Sesli komut") + ": " + L.t(r.startsWith("Ara: ") ? "Aranıyor" : r.startsWith("YouTube: ") ? "YouTube'da aranıyor" : r) + (r.contains(": ") ? ": " + r.substring(r.indexOf(": ") + 2) : ""));
    }

    private final String[] xt = new String[2];
    private void listMenu() {
        List<MenuScreen.Item> l = new ArrayList<MenuScreen.Item>();
        boolean has = !store.mine.isEmpty();
        if (has) l.add(it("open", "Kanalları aç", L.f("%d kanal", store.mine.size())));
        l.add(it("m3u", "M3U adresi ekle", null)); l.add(it("xt", "Xtream hesabı ekle", null));
        if (store.p.contains("listUrl")) l.add(it("reload", "Listeyi yenile", null));
        if (has) l.add(it("del", "Listeyi kaldır", null));
        l.add(it("no", "Vazgeç", null));
        push(new MenuScreen(this, "tvl", "Canlı TV listesi", has ? Playlist.safe(store.p.getString("listUrl", "")) : "Kendi M3U ya da Xtream listeni ekle. Kanallar Canlı TV'de Listem sekmesinde görünür", l, null));
    }
    /** Kullanicinin listesini indirir; kanallar Canli TV > Listem sekmesine eklenir. */
    private void loadList(final String url) {
        if (!url.matches("(?i)^https?://.+")) { view.toast("Adres http:// ya da https:// ile başlamalı"); return; }
        view.toast("Liste indiriliyor…");
        new Thread(new Runnable() { public void run() {
            String err = null; List<Site> got = null;
            try {
                java.net.HttpURLConnection c = Net.get(url, null, "Perde/" + VER);
                try { got = Playlist.parse(new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8")), 1); } finally { c.disconnect(); }
                if (!got.isEmpty()) Playlist.save(listFile, got);
            } catch (Exception e) { err = "Liste indirilemedi. Adresi ve internet bağlantısını kontrol et"; }
            final String fe = err; final List<Site> fg = got;
            ui.post(new Runnable() { public void run() {
                if (fe != null) { view.toast(fe); return; }
                if (fg == null || fg.isEmpty()) { view.toast("Listede kanal bulunamadı"); return; }
                store.p.edit().putString("listUrl", url).apply(); setMine(fg);
                view.toast(L.f("%d kanal eklendi. Canlı TV › Listem", fg.size()));
            } });
        } }).start();
    }

    @Override protected void onDestroy() { try { unregisterReceiver(installed); } catch (RuntimeException e) { /* kayitli degil */ } stopServer(); ui.removeCallbacksAndMessages(null); if (web != null) { webBox.removeAllViews(); web.destroy(); web = null; } super.onDestroy(); }
}
