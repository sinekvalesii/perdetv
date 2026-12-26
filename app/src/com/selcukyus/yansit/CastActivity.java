package com.selcukyus.yansit;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.text.InputType;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import com.selcukyus.perde.ui.L;
import java.net.InetAddress;
import java.security.SecureRandom;
import java.util.*;

/** Telefon ekranini TV'de gosterir. Yalnizca bu ekran acikken agda gorunur. */
public final class CastActivity extends Activity implements SurfaceHolder.Callback, Receiver.Out {
    private final Handler ui = new Handler(Looper.getMainLooper()); private SharedPreferences p; private float k; private Typeface bold, mid;
    private FrameLayout root; private SurfaceView surface; private View idle; private TextView state, stats; private Button quality, rename; private boolean ready, live, showStats; private long backAt;
    private Receiver rx; private final Discovery dns = new Discovery(); private volatile Picture pic; private final Sound sound = new Sound(); private WifiManager.MulticastLock lock; private WifiManager.WifiLock fast; private final Object net = new Object(); private String shownAt = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN); p = getSharedPreferences("yansit", 0);
        android.util.DisplayMetrics m = getResources().getDisplayMetrics(); k = Math.min(m.widthPixels / 1280f, m.heightPixels / 720f); bold = Typeface.createFromAsset(getAssets(), "b.ttf"); mid = Typeface.createFromAsset(getAssets(), "m.ttf");
        root = new FrameLayout(this); root.setBackgroundColor(Color.BLACK); surface = new SurfaceView(this); root.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)); surface.getHolder().addCallback(this);
        root.addView(idle = idle(), new FrameLayout.LayoutParams(-1, -1)); stats = text("", 18, false, 0xFFFFFFFF); stats.setBackground(box(0xB0000000, 12)); stats.setPadding(d(14), d(8), d(14), d(8)); FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START); sp.setMargins(d(28), d(24), 0, 0); stats.setVisibility(View.GONE); root.addView(stats, sp); setContentView(root);
        WifiManager w = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE); if (w != null) { lock = w.createMulticastLock("yansit"); lock.setReferenceCounted(false); fast = w.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "yansit"); fast.setReferenceCounted(false); }
    }
    private int d(float v) { return Math.round(v * k); }
    private static Drawable box(int c, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(r); return g; }
    private TextView text(String s, float size, boolean b, int c) { TextView t = new TextView(this); t.setText(s == null ? "" : L.t(s)); t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * k); t.setTypeface(b ? bold : mid); t.setTextColor(c); return t; }
    private Button button() {
        Button b = new Button(this); b.setAllCaps(false); b.setTypeface(bold); b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 21 * k); b.setPadding(d(26), 0, d(26), 0); b.setMinWidth(0); b.setMinimumWidth(0); b.setStateListAnimator(null); StateListDrawable s = new StateListDrawable(); s.addState(new int[]{android.R.attr.state_focused}, box(0xFFFFFFFF, 60 * k)); s.addState(new int[]{android.R.attr.state_pressed}, box(0xFFFFFFFF, 60 * k)); s.addState(new int[0], box(0xFF2A2A2E, 60 * k)); b.setBackground(s);
        b.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}}, new int[]{0xFF141416, 0xFF141416, 0xFFF5F5F7})); return b;
    }
    private View idle() {
        FrameLayout f = new FrameLayout(this); f.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF1D1D21, 0xFF0C0C0E})); LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.addView(text("Ekran yansıtma", 28, true, 0xFF9A9AA0)); TextView t = text("iPhone ekranın burada görünsün.", 54, true, 0xFFF5F5F7); t.setPadding(0, d(10), 0, d(26)); t.setSingleLine(true); l.addView(t, new LinearLayout.LayoutParams(-2, -2));
        String[] s = {"Telefon ve TV aynı Wi-Fi ağında olsun.", "iPhone'da Denetim Merkezi'ni aç, Ekran Yansıtma'ya dokun.", null};
        for (int i = 0; i < 3; i++) { LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); TextView n = text(String.valueOf(i + 1), 20, true, 0xFFF5F5F7); n.setGravity(Gravity.CENTER); n.setBackground(box(0xFF2A2A2E, 40 * k)); r.addView(n, new LinearLayout.LayoutParams(d(40), d(40))); TextView x = text(s[i], 25, false, 0xFFD6D6DA); x.setPadding(d(18), 0, 0, 0); if (s[i] == null) pick = x; r.addView(x); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-2, -2); q.setMargins(0, d(9), 0, d(9)); l.addView(r, q); }
        LinearLayout r = new LinearLayout(this); quality = button(); rename = button(); LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-2, d(60)); q.setMargins(0, d(30), d(14), 0); r.addView(quality, q); r.addView(rename, new LinearLayout.LayoutParams(q)); l.addView(r); state = text("", 20, false, 0xFF9A9AA0); state.setPadding(0, d(24), 0, 0); l.addView(state);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL | Gravity.START); lp.leftMargin = d(96); f.addView(l, lp); FrameLayout.LayoutParams c = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END); c.setMargins(0, 0, d(64), d(36)); f.addView(text("selcukyus", 18, true, 0xFF6E6E74), c);
        quality.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { p.edit().putBoolean("sharp", !p.getBoolean("sharp", false)).apply(); label(); restart(); } });
        rename.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ask(); } }); quality.requestFocus(); return f;
    }
    private TextView pick;
    private String name() { return p.getString("name", "Perde TV"); }
    private void label() { quality.setText(L.t(p.getBoolean("sharp", false) ? "Görüntü: Keskin (1080p)" : "Görüntü: En az gecikme (720p)")); rename.setText(L.f("TV adı: %s", name())); pick.setText(L.f("Listeden %s adını seç.", name())); }
    private void ask() {
        final EditText e = new EditText(this); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS); e.setText(name()); e.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(L.t("Telefonda görünecek ad")).setView(e).setNegativeButton(L.t("Vazgeç"), null).setPositiveButton(L.t("Kaydet"), new DialogInterface.OnClickListener() { public void onClick(DialogInterface i, int w) { String s = e.getText().toString().replaceAll("[^\\p{L}\\p{N} ._-]", "").trim(); if (s.length() > 30) s = s.substring(0, 30).trim(); if (!s.isEmpty()) { p.edit().putString("name", s).apply(); label(); restart(); } } }).show();
    }

    private final BroadcastReceiver watch = new BroadcastReceiver() { public void onReceive(Context c, Intent i) { ui.removeCallbacks(check); ui.postDelayed(check, 1500); } };
    /** Ag degistiyse (Wi-Fi yeni baglandi, adres degisti) TV yeniden duyurulur. */
    private final Runnable check = new Runnable() { public void run() { if (!ready || live) return; if (!Discovery.addresses().toString().equals(shownAt)) restart(); } };
    @Override protected void onStart() { super.onStart(); label(); if (lock != null) lock.acquire(); if (fast != null) fast.acquire(); ready = true; registerReceiver(watch, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)); restart(); }
    @Override protected void onStop() { super.onStop(); ready = false; unregisterReceiver(watch); ui.removeCallbacks(check); closeAll(); if (lock != null) lock.release(); if (fast != null) fast.release(); }
    private void closeAll() { final Receiver r = rx; rx = null; new Thread(new Runnable() { public void run() { synchronized (net) { if (r != null) r.stop(); dns.stop(); } } }).start(); }
    private byte[] keep(String key, int n) { String s = p.getString(key, null); if (s != null) return Base64.decode(s, 0); byte[] b = new byte[n]; new SecureRandom().nextBytes(b); p.edit().putString(key, Base64.encodeToString(b, Base64.NO_WRAP)).apply(); return b; }
    private void restart() {
        if (!ready) return; final Receiver old = rx; boolean s = p.getBoolean("sharp", false); byte[] m = keep("mac", 6); m[0] = (byte) (m[0] & 0xFC | 2); StringBuilder id = new StringBuilder(); for (byte x : m) id.append(id.length() == 0 ? "" : ":").append(String.format("%02X", x));
        final Receiver r = rx = new Receiver(keep("kimlik", 32), name(), id.toString(), s ? 1920 : 1280, s ? 1080 : 720, 60, this); final List<InetAddress> at = Discovery.addresses(); shownAt = at.toString(); state.setText(L.t(at.isEmpty() ? "Ağ bağlantısı yok. TV'yi Wi-Fi'a bağla." : "Hazırlanıyor…"));
        new Thread(new Runnable() { public void run() { synchronized (net) {
            if (old != null) old.stop(); if (rx != r) return; try { int port = r.start(); dns.start(r, port, at); say(at.isEmpty() ? null : "Hazır. Telefonunda TV'yi arayabilirsin."); } catch (final Throwable e) { log("baslatma: " + e); say("Başlatılamadı. Uygulamayı kapatıp yeniden aç."); }
        } } }).start();
    }
    private void say(final String s) { if (s != null) ui.post(new Runnable() { public void run() { state.setText(L.t(s)); } }); }

    @Override public void surfaceCreated(SurfaceHolder h) { pic = new Picture(h.getSurface()); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { Picture x = pic; pic = null; if (rx != null) { final Receiver r = rx; new Thread(new Runnable() { public void run() { r.disconnect(); } }).start(); } if (x != null) x.stop(); }

    @Override public void started(final String phone) { ui.post(new Runnable() { public void run() { live = true; idle.setVisibility(View.GONE); showStats = false; stats.setVisibility(View.GONE); if (!p.getBoolean("tip", false)) { p.edit().putBoolean("tip", true).apply(); Toast.makeText(CastActivity.this, L.t("OK: gecikme bilgisi   •   Geri: bitir"), Toast.LENGTH_LONG).show(); } } }); }
    @Override public void stopped() { Picture x = pic; if (x != null) x.stop(); ui.post(new Runnable() { public void run() { if (!live) return; live = false; ui.removeCallbacks(tick); stats.setVisibility(View.GONE); idle.setVisibility(View.VISIBLE); quality.requestFocus(); check.run(); } }); }
    @Override public void config(byte[] sps, byte[] pps) {
        final Picture x = pic; if (x == null) return; try { x.config(sps, pps); } catch (Exception e) { log("cozucu: " + e); say("Bu TV görüntüyü çözemedi. Görüntü ayarını değiştirip yeniden dene."); final Receiver r = rx; if (r != null) r.disconnect(); return; }
        ui.post(new Runnable() { public void run() { int W = root.getWidth(), H = root.getHeight(); if (W == 0 || x.width == 0) return; float s = Math.min(W / (float) x.width, H / (float) x.height); FrameLayout.LayoutParams l = (FrameLayout.LayoutParams) surface.getLayoutParams(); l.width = Math.round(x.width * s); l.height = Math.round(x.height * s); surface.setLayoutParams(l); } });
    }
    @Override public void frame(byte[] d, int n) { Picture x = pic; if (x != null) try { x.frame(d, n); } catch (IllegalStateException e) { log("kare: " + e); if (x == pic && x.broken()) { say("TV'nin görüntü çözücüsü durdu. Telefondan yeniden bağlan."); final Receiver r = rx; if (r != null) r.disconnect(); } } }
    @Override public void audioConfig(int type, int rate, int spf) { sf = new int[]{type, rate, spf}; try { sound.start(type, rate, spf); } catch (Exception e) { log("ses: " + e); } }
    @Override public void audio(byte[] a) { try { sound.play(a); } catch (IllegalStateException e) { long n = SystemClock.uptimeMillis(); if (n - soundAt < 2000) return; soundAt = n; log("ses yeniden aciliyor: " + e); audioConfig(sf[0], sf[1], sf[2]); } }
    @Override public void audioStop() { sound.stop(); }
    @Override public void volume(float v) { sound.volume(v); }
    @Override public void log(String s) { android.util.Log.i("yansit", s); }

    private int[] sf = {8, 44100, 480}; private long soundAt; private int lastShown; private final Runnable tick = new Runnable() { public void run() { Picture x = pic; if (x == null || !live || !showStats) return; int f = x.shown - lastShown; lastShown = x.shown; stats.setText(x.width + "×" + x.height + "   •   " + f + L.t(" kare/sn   •   TV içi gecikme ") + x.delayUs / 1000 + L.t(" ms   •   ses kuyruğu ") + sound.queuedMs + " ms\n" + x.decoder); stats.setVisibility(View.VISIBLE); ui.removeCallbacks(this); ui.postDelayed(this, 1000); } };
    /** Yansitma surerken OK tusu gecikme bilgisini acar, kapatir. */
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int c = e.getKeyCode(); if (c == KeyEvent.KEYCODE_ESCAPE) { if (e.getAction() == KeyEvent.ACTION_UP) onBackPressed(); return true; } if (!live || c != KeyEvent.KEYCODE_DPAD_CENTER && c != KeyEvent.KEYCODE_ENTER && c != KeyEvent.KEYCODE_MENU) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) { showStats = !showStats; if (showStats) { lastShown = pic == null ? 0 : pic.shown; tick.run(); } else { ui.removeCallbacks(tick); stats.setVisibility(View.GONE); } } return true;
    }
    @Override public void onBackPressed() {
        if (!live) { finish(); return; } long n = SystemClock.uptimeMillis(); if (n - backAt > 2500) { backAt = n; Toast.makeText(this, L.t("Yansıtmayı bitirmek için bir daha bas"), Toast.LENGTH_SHORT).show(); return; }
        final Receiver r = rx; if (r != null) new Thread(new Runnable() { public void run() { r.disconnect(); } }).start();
    }
}
