package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Ayni sayilari birlestir. */
public final class NumberScreen extends Screen {
    final int[] g = new int[16]; int score, best; boolean over, won; private boolean told; private final Random rnd; private int fresh = -1;
    public NumberScreen(Host h, int best, long seed) { host = h; this.best = best; rnd = new Random(seed); reset(); }
    private void reset() { Arrays.fill(g, 0); score = 0; over = won = told = false; add(); add(); }
    private void add() { int n = 0; for (int v : g) if (v == 0) n++; if (n == 0) return; int k = rnd.nextInt(n); for (int i = 0; i < 16; i++) if (g[i] == 0 && k-- == 0) { g[i] = rnd.nextInt(10) == 0 ? 4 : 2; fresh = i; return; } }
    private static int at(int d, int line, int i) { return d == LEFT ? line * 4 + i : d == RIGHT ? line * 4 + 3 - i : d == UP ? i * 4 + line : (3 - i) * 4 + line; }
    private boolean move(int d) {
        boolean ch = false;
        for (int l = 0; l < 4; l++) {
            int[] o = new int[4]; int n = 0; boolean m = false;
            for (int i = 0; i < 4; i++) { int v = g[at(d, l, i)]; if (v == 0) continue; if (n > 0 && o[n - 1] == v && !m) { o[n - 1] = v * 2; score += v * 2; m = true; if (v == 1024) won = true; } else { o[n++] = v; m = false; } }
            for (int i = 0; i < 4; i++) { int p = at(d, l, i); if (g[p] != o[i]) { g[p] = o[i]; ch = true; } }
        }
        return ch;
    }
    private boolean stuck() { for (int i = 0; i < 16; i++) { if (g[i] == 0) return false; if (i % 4 < 3 && g[i] == g[i + 1]) return false; if (i < 12 && g[i] == g[i + 4]) return false; } return true; }
    private static final int[] C = {0xFF3A3A42, 0xFF46506A, 0xFF2F6DB5, 0xFF1E8C9C, 0xFF1F8A5B, 0xFF6F9A2B, 0xFFC28A12, 0xFFD2691E, 0xFFCF4436, 0xFFB5347F, 0xFF7A3FC0, 0xFFF5F5F7};
    public void draw(Canvas c) {
        G.curtain(c); G.text(c, "Sayı Bulmaca", 64, 108, 44, true, G.TEXT, 0); G.text(c, "Skor", 64, 200, 24, false, G.MUTED, 0); G.text(c, String.valueOf(score), 64, 252, 50, true, G.TEXT, 0); G.text(c, "En iyi", 64, 316, 24, false, G.MUTED, 0); G.text(c, String.valueOf(Math.max(best, score)), 64, 368, 50, true, G.TEXT, 0);
        G.wrap(c, "Oklarla kaydır. Aynı sayılar birleşir. Hedef 2048.", 64, 470, 24, G.MUTED, 330, 36);
        G.rect(c, 460, 44, 1092, 676, 28, G.SURF);
        for (int i = 0; i < 16; i++) {
            float x = 476 + i % 4 * 152, y = 60 + i / 4 * 152; int v = g[i], e = v == 0 ? 0 : Integer.numberOfTrailingZeros(v); G.rect(c, x, y, x + 144, y + 144, 20, v == 0 ? G.BG : C[Math.min(e - 1, 11)]);
            if (i == fresh && v > 0) G.rect(c, x + 60, y + 124, x + 84, y + 130, 3, 0xFFF5F5F7);
            if (v > 0) G.text(c, String.valueOf(v), x + 72, y + 90, v > 999 ? 44 : 54, true, e >= 12 ? 0xFF141416 : 0xFFFFFFFF, 1);
        }
        if (over || won && !told) { G.rect(c, 500, 270, 1052, 450, 24, G.FOCUS); G.text(c, over ? L.f("Oyun bitti: %d", score) : "2048'e ulaştın!", 776, 350, 40, true, G.ONFOCUS, 1); G.text(c, over ? "ENTER: yeniden oyna" : "ENTER: devam et", 776, 402, 24, false, G.ONFOCUS2, 1); }
    }
    public boolean key(int k) {
        if (over) { if (k == OK) reset(); return true; } if (won && !told) { if (k == OK) told = true; return true; }
        if (k <= 4 && move(k)) { add(); if (stuck()) over = true; if (score > best) { best = score; if (over || won) host.act("best", new Object[]{"number", score}); } }
        return true;
    }
    /** Cikarken de skoru sakla. */
    public boolean back() { host.act("best", new Object[]{"number", best}); return false; }
}
