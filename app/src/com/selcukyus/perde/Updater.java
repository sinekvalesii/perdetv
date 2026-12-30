package com.selcukyus.perde;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import com.selcukyus.perde.ui.L;

/** Sitedeki version.json'a bakar; yeni surumu indirip imzasini ve SHA-256'sini dogrulayarak Android'in kurulum ekranini acar. */
final class Updater {
    static final String BASE = "https://sinekvalesii.github.io/selcukyus/perde/", ACTION = "com.selcukyus.perde.INSTALLED";
    interface Ui { void found(String version); void say(String text); void busy(boolean on); }
    private final Context ctx; private final Ui ui; private final Handler h = new Handler(Looper.getMainLooper());
    private volatile boolean checking, working; private String apk, sha, version; private volatile long lastCheck, lastTry;

    Updater(Context c, Ui u) { ctx = c; ui = u; }
    boolean working() { return working; }

    static int myCode(Context c) { try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; } catch (Exception e) { return 0; } }

    /** En fazla 6 saatte bir sorar. */
    void check() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (checking || lastCheck > 0 && now - lastCheck < 6 * 3600000L || lastTry > 0 && now - lastTry < 10 * 60000L) return;
        checking = true; lastTry = now;
        new Thread(new Runnable() { public void run() {
            try {
                boolean newer = read(); lastCheck = android.os.SystemClock.elapsedRealtime();
                if (newer) { final String v = version; h.post(new Runnable() { public void run() { ui.found(v); } }); }
            } catch (Exception e) { /* internet yoksa bir dahaki acilista */ }
            checking = false;
        } }).start();
    }

    /** version.json'u okur; bu surumden yenisi varsa true. */
    private synchronized boolean read() throws Exception {
        JSONObject o = new JSONObject(get(BASE + "version.json?t=" + (System.currentTimeMillis() / 60000L)));
        if (o.getInt("code") <= myCode(ctx)) return false;
        String a = o.getString("apk"); apk = a.startsWith("https://") ? a : BASE + a; sha = o.getString("sha256").toLowerCase(java.util.Locale.ROOT); version = o.getString("version");
        return true;
    }
    /** Dugmeye basilinca once son surume yeniden bakar: arada yenisi ciktiysa eski dosya aranmaz. */
    void install() {
        if (working || apk == null) return;
        ui.busy(true);
        new Thread(new Runnable() { public void run() {
            try { read(); } catch (Exception e) { /* eldeki bilgiyle dene */ }
            h.post(new Runnable() { public void run() { installUrl(apk, sha, "Perde TV " + version, null, null, true); } });
        } }).start();
    }

    /** Bir APK'yi indirip Android'in kurulum ekranini acar. sha verilirse dosya onunla dogrulanir. */
    void installUrl(final String url, final String sha, String label, final String cookie, final String ua, final boolean self) {
        if (working) { say("Başka bir kurulum sürüyor"); return; } working = true; ui.busy(true); say(L.f("%s indiriliyor…", label));
        new Thread(new Runnable() { public void run() {
            File f = new File(ctx.getCacheDir(), "update.apk"); HttpURLConnection c = null;
            try {
                c = Net.get(url, cookie, ua);
                long len = c.getContentLength(); MessageDigest md = MessageDigest.getInstance("SHA-256");
                InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f); byte[] b = new byte[32768]; long got = 0; int n, last = 0;
                while ((n = in.read(b)) > 0) {
                    out.write(b, 0, n); md.update(b, 0, n); got += n;
                    if (got > 400L << 20) throw new IOException("buyuk");
                    int p = len > 0 ? (int) (got * 100 / len) : 0; if (p >= last + 25 && p < 100) { last = p; say(L.f("İndiriliyor %%%d", p)); }
                }
                in.close(); out.close();
                StringBuilder hex = new StringBuilder(); for (byte x : md.digest()) hex.append(String.format("%02x", x));
                if (sha != null && !hex.toString().equals(sha)) { f.delete(); fail("Dosya doğrulanamadı, kurulmadı"); return; }
                commit(f, self);
                say("Kurulum ekranında Yükle'ye bas");
            } catch (Exception e) { f.delete(); fail("Dosya indirilemedi, internet bağlantısını kontrol et"); }
            finally { if (c != null) c.disconnect(); }
        } }).start();
    }

    private void commit(File f, boolean self) throws IOException {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        if (self) sp.setAppPackageName(ctx.getPackageName()); sp.setSize(f.length()); // baska uygulamada ad verilmez, yoksa Android kurulumu reddeder
        int n; byte[] b = new byte[32768]; int id = pi.createSession(sp); PackageInstaller.Session s = pi.openSession(id);
        OutputStream so = s.openWrite("perde.apk", 0, f.length()); InputStream fi = new FileInputStream(f);
        while ((n = fi.read(b)) > 0) so.write(b, 0, n);
        s.fsync(so); so.close(); fi.close(); f.delete();
        Intent r = new Intent(ACTION).setPackage(ctx.getPackageName());
        s.commit(PendingIntent.getBroadcast(ctx, id, r, PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender()); s.close();
    }
    /** Uygulama listesi Perde TV'yi gostermeyen televizyonlar icin, APK'nin icindeki kucuk kisayol uygulamasini kurar. */
    void installShortcut() {
        if (working) { say("Başka bir kurulum sürüyor"); return; } working = true; ui.busy(true);
        new Thread(new Runnable() { public void run() {
            File f = new File(ctx.getCacheDir(), "kisayol.apk");
            try { InputStream in = ctx.getAssets().open("kisayol.apk"); OutputStream o = new FileOutputStream(f); byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); in.close(); o.close(); commit(f, false); say("Kurulum ekranında Yükle'ye bas"); }
            catch (Exception e) { f.delete(); fail("Kurulum ekranı açılamadı"); }
        } }).start();
    }
    static final String TILE = "com.selcukyus.yansit";
    /** Surum 1, ayri Perde Yansit uygulamasiydi; 2 ve sonrasi Perde TV kisayoludur. */
    static boolean hasShortcut(Context c) { try { return c.getPackageManager().getPackageInfo(TILE, 0).versionCode >= 2; } catch (Exception e) { return false; } }

    /** Kurulum sonucunu MainActivity buraya iletir. */
    void result(Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent c = (Intent) i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (c != null) try { c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(c); return; } catch (RuntimeException e) { /* asagida */ }
            fail("Kurulum ekranı açılamadı"); return;
        }
        if (st == PackageInstaller.STATUS_SUCCESS) { done(); say("Uygulama kuruldu"); return; }
        fail(st == PackageInstaller.STATUS_FAILURE_CONFLICT ? "Kurulmadı. TV'deki sürüm farklı imzalı, önce onu kaldır" : st == PackageInstaller.STATUS_FAILURE_STORAGE ? "Kurulmadı. TV'de yeterli boş alan yok" : st == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ? "Bu uygulama bu televizyonla uyumlu değil" : st == PackageInstaller.STATUS_FAILURE_ABORTED ? "Kurulum iptal edildi" : "Kurulmadı. Ayarlar › Güvenlik › Bilinmeyen kaynaklar açık olmalı");
    }
    private void say(final String t) { h.post(new Runnable() { public void run() { ui.say(L.t(t)); } }); }
    private void fail(final String t) { h.post(new Runnable() { public void run() { working = false; ui.busy(false); ui.say(L.t(t)); } }); }
    private void done() { working = false; ui.busy(false); }

    private static String get(String u) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(10000);
        try {
            if (c.getResponseCode() != 200) throw new IOException("http " + c.getResponseCode());
            InputStream in = c.getInputStream(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096]; int n;
            while ((n = in.read(b)) > 0 && o.size() < 65536) o.write(b, 0, n);
            in.close(); return o.toString("UTF-8");
        } finally { c.disconnect(); }
    }
}
