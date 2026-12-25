package com.selcukyus.perde.ui;
import android.graphics.*;

/** Bayraklar ve durum simgeleri; resim dosyasi kullanmaz. */
public final class Icons {
    static void tr(Canvas c, float x, float y, float h) {
        float w = h * 1.5f, ox = x, cy = y + h / 2; G.rect(c, x, y, x + w, y + h, 0, 0xFFE30A17);
        disc(c, ox + .5f * h, cy, .25f * h, 0xFFFFFFFF); disc(c, ox + .5625f * h, cy, .2f * h, 0xFFE30A17);
        float sx = ox + .8208f * h, R = .125f * h, r = R * .382f; float[] p = new float[20];
        for (int i = 0; i < 10; i++) { double a = Math.PI + i * Math.PI / 5; float q = i % 2 == 0 ? R : r; p[i * 2] = sx + (float) Math.cos(a) * q; p[i * 2 + 1] = cy + (float) Math.sin(a) * q; }
        G.poly(c, 0xFFFFFFFF, p);
    }
    static void uk(Canvas c, float x, float y, float h) {
        float w = h * 1.5f, r = x + w, b = y + h, cx = x + w / 2, cy = y + h / 2, n = h * .11f, m = n * w / h, k = h * .075f, j = k * w / h; int W = 0xFFFFFFFF, R = 0xFFC8102E;
        G.rect(c, x, y, r, b, 0, 0xFF012169);
        G.poly(c, W, x, y, x + m, y, r, b - n, r, b, r - m, b, x, y + n); G.poly(c, W, r, y, r, y + n, x + m, b, x, b, x, b - n, r - m, y);
        G.poly(c, R, x, y, cx, cy, cx - j, cy, x, y + k); G.poly(c, R, r, b, cx, cy, cx + j, cy, r, b - k);
        G.poly(c, R, r, y, cx, cy, cx, cy - k, r - j, y); G.poly(c, R, x, b, cx, cy, cx, cy + k, x + j, b);
        G.rect(c, x, cy - h / 6, r, cy + h / 6, 0, W); G.rect(c, cx - h / 6, y, cx + h / 6, b, 0, W); G.rect(c, x, cy - h / 10, r, cy + h / 10, 0, R); G.rect(c, cx - h / 10, y, cx + h / 10, b, 0, R);
    }
    public static void flag(Canvas c, boolean en, float x, float y, float h) { if (en) uk(c, x, y, h); else tr(c, x, y, h); }
    private static void disc(Canvas c, float x, float y, float r, int col) { G.rect(c, x - r, y - r, x + r, y + r, r, col); }
    private static void line(Canvas c, int col, float w, float a, float b, float x, float y) {
        float dx = x - a, dy = y - b, l = (float) Math.sqrt(dx * dx + dy * dy), u = -dy / l * w / 2, v = dx / l * w / 2; G.poly(c, col, a + u, b + v, x + u, y + v, x - u, y - v, a - u, b - v);
    }
    /** lv: -1 baglanti yok, 0-3 Wi-Fi gucu, 4 kablo. (x,y) sol ust, 30x24 */
    public static void net(Canvas c, int lv, float x, float y) {
        int on = G.TEXT, off = G.HIGH; float bx = x + 15, by = y + 22;
        if (lv == 4) { G.rect(c, x + 3, y + 2, x + 27, y + 22, 4, on); G.rect(c, x + 7, y + 6, x + 23, y + 16, 1, G.BG); G.rect(c, x + 12, y + 15, x + 18, y + 23, 0, G.BG); return; }
        for (int i = 2; i >= 0; i--) {
            float R = 9 + i * 6.5f, r = R - 3.6f; float[] p = new float[36];
            for (int k = 0; k < 9; k++) { double a = Math.toRadians(-135 + k * 90 / 8.0); p[k * 2] = bx + (float) Math.cos(a) * R; p[k * 2 + 1] = by + (float) Math.sin(a) * R; p[34 - k * 2] = bx + (float) Math.cos(a) * r; p[35 - k * 2] = by + (float) Math.sin(a) * r; }
            G.poly(c, lv > i ? on : off, p);
        }
        disc(c, bx, by - 1, 2.6f, lv >= 0 ? on : off);
        if (lv < 0) { line(c, G.BG, 6, x + 4, y, x + 27, y + 23); line(c, G.ACCENT, 3, x + 4, y, x + 27, y + 23); }
    }
    /** Buyutec; (x,y) orta nokta. */
    public static void find(Canvas c, int k, float x, float y) {
        float R = 9.5f, r = 6.7f; float[] p = new float[100]; x -= 2; y -= 2;
        for (int i = 0; i < 25; i++) { double a = Math.PI * 2 * i / 24 + Math.PI / 4; float s = (float) Math.sin(a), o = (float) Math.cos(a); p[i * 2] = x + o * R; p[i * 2 + 1] = y + s * R; p[98 - i * 2] = x + o * r; p[99 - i * 2] = y + s * r; }
        G.poly(c, k, p); line(c, k, 3.2f, x + 5.8f, y + 5.8f, x + 13, y + 13);
    }
    /** Mikrofon; bg, arkasindaki zeminin rengi. */
    public static void mic(Canvas c, int k, int bg, float x, float y) {
        G.rect(c, x - 10, y - 8, x + 10, y + 8, 10, k); G.rect(c, x - 7.4f, y - 9, x + 7.4f, y + 5.4f, 7.4f, bg); G.rect(c, x - 11, y - 10, x + 11, y - 1, 0, bg);
        G.rect(c, x - 5, y - 14, x + 5, y + 3, 5, k); G.rect(c, x - 1.3f, y + 7, x + 1.3f, y + 13, 0, k); G.rect(c, x - 6, y + 11.6f, x + 6, y + 14.2f, 1.3f, k);
    }
    /** st: 1 acik, 2 cihaz bagli. 16x24 */
    public static void bt(Canvas c, int st, float x, float y) {
        int k = st == 2 ? G.ACCENT : G.TEXT; float m = x + 8, w = 2.4f;
        line(c, k, w, m, y + 1, m, y + 23); line(c, k, w, m, y + 1, x + 14, y + 7); line(c, k, w, x + 14, y + 7, x + 2, y + 17.5f); line(c, k, w, m, y + 23, x + 14, y + 17); line(c, k, w, x + 14, y + 17, x + 2, y + 6.5f);
    }
}
