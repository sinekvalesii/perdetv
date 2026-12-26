package com.selcukyus.perde;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import com.selcukyus.perde.ui.G;
import com.selcukyus.perde.ui.HomeScreen;
import com.selcukyus.perde.ui.Site;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

/** Site kutulari icin logo: once TV'de yuklu uygulamanin kendi simgesi, yoksa sitenin kendi simgesi. Diskte saklanir. */
final class Logos implements HomeScreen.Logos {
    private final Context ctx; private final Runnable done; private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, Bitmap> got = new HashMap<String, Bitmap>(); private final Set<String> asked = new HashSet<String>();
    private final Paint pic = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF(); private final File dir;
    private final Thread worker; private final LinkedList<Site> queue = new LinkedList<Site>();

    Logos(Context c, Runnable done) {
        ctx = c; this.done = done; dir = new File(c.getFilesDir(), "logos"); dir.mkdirs();
        worker = new Thread(new Runnable() { public void run() { loop(); } }); worker.setDaemon(true); worker.setPriority(Thread.MIN_PRIORITY); worker.start();
    }

    private static String domain(Site s) {
        String u = s.url;
        if (u.equals(Defaults.YT_APP)) return "youtube.com";
        if (u.equals("app:play")) return "play.google.com";
        if (u.equals("app:hbomax")) return "hbomax.com";
        if (u.startsWith("app:")) { for (String[] v : MainActivity.SV) if (u.substring(4).equals(v[0])) return Urls.base(Urls.host(v[2])); return null; }
        if (u.startsWith("pkg:")) return u;
        if (!u.startsWith("http")) return null;
        String h = Urls.host(u); if (h.startsWith("www.")) h = h.substring(4);
        return h.length() == 0 ? null : h;
    }
    private static String[] packages(Site s) {
        if (s.url.equals(Defaults.YT_APP)) return new String[]{"com.google.android.youtube.tv", "com.google.android.youtube.googletv", "com.google.android.youtube"};
        if (s.url.startsWith("pkg:")) return new String[]{s.url.substring(4)};
        if (s.url.startsWith("app:")) for (String[] v : MainActivity.SV) if (s.url.substring(4).equals(v[0])) return Arrays.copyOfRange(v, 3, v.length);
        return new String[0];
    }
    private static String key(Site s) { String d = domain(s); return d == null ? null : (s.url.startsWith("app:") ? s.url : d); }

    public boolean draw(Canvas c, Site s, float cx, float cy, float size) {
        String k = key(s); if (k == null) return false;
        Bitmap b = got.get(k);
        if (b == null) { if (asked.add(k)) synchronized (queue) { queue.add(s); queue.notify(); } return false; }
        float h = size / 2;
        G.rect(c, cx - h, cy - h + 3, cx + h, cy + h + 3, size * .23f, 0x40000000);
        r.set(cx - h, cy - h, cx + h, cy + h);
        c.drawBitmap(b, null, r, pic);
        return true;
    }

    /** Her logoyu ayni bicime getirir: bos kenarlar kirpilir, 128 piksellik, koseleri yuvarlak, tam dolu bir uygulama simgesi olur. */
    static Bitmap normalize(Bitmap src) {
        int w = src.getWidth(), hh = src.getHeight(); int[] px = new int[w * hh]; src.getPixels(px, 0, w, 0, 0, w, hh);
        int l = w, t = hh, rr = -1, bb = -1;
        for (int y = 0; y < hh; y++) for (int x = 0; x < w; x++) if ((px[y * w + x] >>> 24) > 24) { if (x < l) l = x; if (x > rr) rr = x; if (y < t) t = y; if (y > bb) bb = y; }
        if (rr < l || bb < t) return null;
        int bw = rr - l + 1, bh = bb - t + 1, opaque = 0;
        for (int y = t; y <= bb; y++) for (int x = l; x <= rr; x++) if ((px[y * w + x] >>> 24) > 200) opaque++;
        boolean full = opaque >= bw * bh * .80f && Math.abs(bw - bh) <= Math.max(bw, bh) / 6;
        int bg;
        if (full) bg = edge(px, w, l, t, rr, bb);
        else { long lum = 0; int n = 0; for (int i = 0; i < px.length; i++) if ((px[i] >>> 24) > 200) { int p = px[i]; lum += ((p >> 16 & 255) * 3 + (p >> 8 & 255) * 6 + (p & 255)) / 10; n++; } bg = n > 0 && lum / n > 225 ? 0xFF15171C : 0xFFFFFFFF; }
        final int S = 128; Bitmap out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG); p.setColor(bg);
        RectF all = new RectF(0, 0, S, S); c.drawRoundRect(all, S * .23f, S * .23f, p);
        float box = full ? S * 1.0f : S * .66f, sc = box / Math.max(bw, bh), dw = bw * sc, dh = bh * sc;
        RectF dst = new RectF((S - dw) / 2, (S - dh) / 2, (S + dw) / 2, (S + dh) / 2);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)); p.setColor(0xFFFFFFFF);
        c.drawBitmap(src, new Rect(l, t, rr + 1, bb + 1), dst, p);
        p.setXfermode(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0x1F000000);
        all.inset(1, 1); c.drawRoundRect(all, S * .23f - 1, S * .23f - 1, p);
        return out;
    }
    /** Dolu simgenin zemin rengi: kenar ortalarindaki opak piksellerin ortalamasi. */
    private static int edge(int[] px, int w, int l, int t, int r, int b) {
        int[][] pts = {{(l + r) / 2, t + 1}, {(l + r) / 2, b - 1}, {l + 1, (t + b) / 2}, {r - 1, (t + b) / 2}, {l + 2, t + 2}, {r - 2, b - 2}};
        long R = 0, Gr = 0, B = 0; int n = 0;
        for (int[] q : pts) { int x = Math.max(l, Math.min(r, q[0])), y = Math.max(t, Math.min(b, q[1])); int v = px[y * w + x]; if ((v >>> 24) > 200) { R += v >> 16 & 255; Gr += v >> 8 & 255; B += v & 255; n++; } }
        return n == 0 ? 0xFFFFFFFF : 0xFF000000 | (int) (R / n) << 16 | (int) (Gr / n) << 8 | (int) (B / n);
    }

    private void loop() {
        while (true) {
            Site s; synchronized (queue) { while (queue.isEmpty()) try { queue.wait(); } catch (InterruptedException e) { return; } s = queue.removeFirst(); }
            final String k = key(s); Bitmap raw = fetch(s, k); final Bitmap b = raw == null ? null : normalize(raw);
            if (b != null) ui.post(new Runnable() { public void run() { got.put(k, b); done.run(); } });
        }
    }

    private Bitmap fetch(Site s, String k) {
        PackageManager pm = ctx.getPackageManager();
        for (String p : packages(s)) {
            try { Drawable d = pm.getApplicationIcon(p); Bitmap b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); d.setBounds(0, 0, 192, 192); d.draw(c); return b; }
            catch (PackageManager.NameNotFoundException e) { /* yuklu degil */ } catch (RuntimeException e) { /* simge cizilemedi */ }
        }
        if (s.url.startsWith("pkg:")) return null;
        File f = new File(dir, k.replaceAll("[^a-zA-Z0-9.-]", "_") + ".256.png");
        if (f.length() > 0 && System.currentTimeMillis() - f.lastModified() < 30L * 86400000L) { Bitmap b = BitmapFactory.decodeFile(f.getPath()); if (b != null) return b; }
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL("https://www.google.com/s2/favicons?sz=256&domain=" + domain(s)).openConnection();
            h.setConnectTimeout(6000); h.setReadTimeout(8000); h.setInstanceFollowRedirects(true);
            if (h.getResponseCode() != 200) return old(f);
            InputStream in = h.getInputStream(); ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0 && o.size() < 400000) o.write(buf, 0, n);
            in.close(); byte[] d = o.toByteArray();
            Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length);
            if (b == null || b.getWidth() < 32) return old(f); // bulunamayinca Google 16 piksellik dunya simgesi doner
            FileOutputStream out = new FileOutputStream(f); out.write(d); out.close();
            return b;
        } catch (IOException e) { return old(f); } catch (RuntimeException e) { return old(f); }
        finally { if (h != null) h.disconnect(); }
    }
    private static Bitmap old(File f) { return f.length() > 0 ? BitmapFactory.decodeFile(f.getPath()) : null; }
}
