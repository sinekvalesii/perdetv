package com.selcukyus.perde.ui;
import android.graphics.*;

/** Cizim yardimcilari. Tum koordinatlar 1280x720 sanal ekran uzerindedir. */
public final class G {
    public static final int TEXT = 0xFFF5F5F7, FOCUS = 0xFFFFFFFF, ONFOCUS = 0xFF141416, ONFOCUS2 = 0xFF58585F;
    public static int BG, FOLD, SURF, HIGH, MUTED, ACCENT, VEL1, VEL2;
    public static final String[] THEMES = {"Koyu", "Bordo", "Gece mavisi", "Zümrüt", "Mor"};
    private static final int[][] PAL = {
        {0xFF0D0D0F, 0xFF1D1D21, 0xFF29292D, 0xFF404046, 0xFFA6A6AE, 0xFF4DA3FF, 0xFF1B1B1F, 0xFF45454C},
        {0xFF1A0D13, 0xFF27141D, 0xFF341D28, 0xFF5A3140, 0xFFBFA5AA, 0xFFFF8663, 0xFF4A1020, 0xFF8E2238},
        {0xFF0B1220, 0xFF131D31, 0xFF1D2A43, 0xFF314669, 0xFFA3B0C6, 0xFFFFC061, 0xFF10284F, 0xFF23508F},
        {0xFF0A1814, 0xFF11241E, 0xFF1A342C, 0xFF2B5547, 0xFFA0B9AF, 0xFFF3C35B, 0xFF0B3D2E, 0xFF157055},
        {0xFF150F20, 0xFF20182F, 0xFF2D2340, 0xFF4B3A69, 0xFFB2A7C4, 0xFFFF9EC4, 0xFF341B5C, 0xFF6037A0}};
    static { theme(0); }
    public static void theme(int i) {
        int[] p = PAL[Math.max(0, i) % PAL.length]; flat = i == 0;
        BG = p[0]; FOLD = p[1]; SURF = p[2]; HIGH = p[3]; MUTED = p[4]; ACCENT = p[5]; VEL1 = p[6]; VEL2 = p[7]; folds = veil = velvet = null;
    }
    private static Shader velvet; private static boolean flat;
    public static int dim(int col, float k) { return 0xFF000000 | (int) ((col >> 16 & 255) * k) << 16 | (int) ((col >> 8 & 255) * k) << 8 | (int) ((col & 255) * k); }
    /** Acilis perdesi: t=0 kapali, t=1 acik. */
    public static void stage(Canvas c, float t) {
        if (velvet == null) velvet = new LinearGradient(0, 0, 92, 0, new int[]{VEL1, VEL2, VEL1}, new float[]{0f, .45f, 1f}, Shader.TileMode.REPEAT);
        float e = t * t * (3 - 2 * t), x = 660 * e;
        for (int side = 0; side < 2; side++) {
            c.save();
            // iki yana toplanirken pileler siklasir
            float k = 1 - .45f * e;
            if (side == 0) { c.translate(-x * .72f, 0); c.scale(k, 1); } else { c.translate(1280 + x * .72f, 0); c.scale(-k, 1); }
            s.setShader(velvet); c.drawRect(0, 0, 641, 720, s); s.setShader(null);
            s.setColor(ACCENT); c.drawRect(0, 690, 641, 696, s); s.setColor(0xFF000000);
            c.restore();
        }
    }
    public static Typeface mid = Typeface.DEFAULT, bold = Typeface.DEFAULT;
    private static final Paint f = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG), s = new Paint();
    private static final RectF r = new RectF();
    private static Shader folds, veil;

    public static void curtain(Canvas c) {
        if (folds == null) folds = flat ? new LinearGradient(0, 0, 0, 720, FOLD, BG, Shader.TileMode.CLAMP) : new LinearGradient(0, 0, 80, 0, new int[]{BG, FOLD, BG}, new float[]{0f, .38f, 1f}, Shader.TileMode.REPEAT);
        s.setShader(folds); c.drawRect(0, 0, 1280, 720, s); s.setShader(null);
    }
    public static void veil(Canvas c, float top) {
        if (veil == null) veil = new LinearGradient(0, top, 0, 720, BG & 0xFFFFFF, (BG & 0xFFFFFF) | 0xF2000000, Shader.TileMode.CLAMP);
        s.setShader(veil); c.drawRect(0, top, 1280, 720, s); s.setShader(null);
    }
    public static void rect(Canvas c, float l, float tp, float rt, float b, float rad, int col) {
        if (rad <= 0) { s.setColor(col); c.drawRect(l, tp, rt, b, s); return; }
        f.setColor(col);
        r.set(l, tp, rt, b); c.drawRoundRect(r, rad, rad, f);
    }
    public static float width(String x, float size, boolean b) { return raw(L.t(x), size, b); }
    private static float raw(String x, float size, boolean b) {
        t.setTypeface(b ? bold : mid); t.setTextSize(size); return t.measureText(x);
    }
    public static String fit(String x, float size, boolean b, float max) {
        x = L.t(x); if (raw(x, size, b) <= max) return x;
        int lo = 0, hi = x.length();
        while (lo < hi) { int m = (lo + hi + 1) / 2; if (raw(x.substring(0, m) + "…", size, b) <= max) lo = m; else hi = m - 1; }
        return x.substring(0, lo).trim() + "…";
    }
    private static final Path path = new Path();
    public static void poly(Canvas c, int col, float... p) {
        path.reset(); path.moveTo(p[0], p[1]); for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]); path.close(); f.setColor(col); c.drawPath(path, f);
    }
    /** align: 0 sol, 1 orta, 2 sag; y = taban cizgisi */
    public static void text(Canvas c, String x, float px, float y, float size, boolean b, int col, int align) {
        x = L.t(x); float w = align == 0 ? 0 : raw(x, size, b);
        t.setTypeface(b ? bold : mid); t.setTextSize(size); t.setColor(col);
        c.drawText(x, px - (align == 1 ? w / 2 : align == 2 ? w : 0), y, t);
    }
    public static void wrap(Canvas c, String x, float px, float y, float size, int col, float max, float line) {
        StringBuilder cur = new StringBuilder();
        for (String w : L.t(x).split(" ")) {
            if (cur.length() > 0 && width(cur + " " + w, size, false) > max) { text(c, cur.toString(), px, y, size, false, col, 0); y += line; cur.setLength(0); }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        text(c, cur.toString(), px, y, size, false, col, 0);
    }
}
