package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

public final class MemoryScreen extends Screen {
    private static final int[][] LV = {{4, 3}, {6, 3}, {6, 4}}; private static final int[] C = {0xFFFF6B5E, 0xFF4DA3FF, 0xFFFFC23D, 0xFF3FC08A, 0xFFB58CFF, 0xFFFF8FC7, 0xFF3FD0D8, 0xFFFF9340, 0xFF9BD14B, 0xFFD9DCE6, 0xFF7C8CFF, 0xFFD58A5A};
    int lv, cols, rows, moves, pairs; int[] card; boolean[] open; private int a = -1, b = -1, wait, best; boolean done; private final Random rnd;
    public MemoryScreen(Host h, int best, long seed) { host = h; this.best = best; rnd = new Random(seed); moves = 0; deal(); }
    private void deal() {
        cols = LV[lv][0]; rows = LV[lv][1]; int n = cols * rows; ArrayList<Integer> l = new ArrayList<Integer>(); for (int i = 0; i < n; i++) l.add(i / 2); Collections.shuffle(l, rnd);
        card = new int[n]; for (int i = 0; i < n; i++) card[i] = l.get(i); open = new boolean[n]; pairs = 0; a = b = -1; wait = 0; row = col = 0;
    }
    public int every() { return 100; }
    public void tick() {
        if (wait == 0 || --wait > 0) return;
        if (pairs * 2 == card.length) { if (++lv < LV.length) deal(); else { lv = LV.length - 1; done = true; if (best == 0 || moves < best) { best = moves; host.act("best", new Object[]{"memory", moves}); } } }
        else if (b >= 0) { open[a] = open[b] = false; a = b = -1; }
    }
    static void shape(Canvas c, int id, float x, float y, float r) {
        int k = C[id], n = new int[]{0, 4, 3, 5, 6, 1}[id % 6];
        if (n == 0) { G.rect(c, x - r, y - r, x + r, y + r, r, k); if (id >= 6) G.rect(c, x - r * .5f, y - r * .5f, x + r * .5f, y + r * .5f, r * .5f, 0xFFF5F5F7); return; }
        if (n == 1) { G.rect(c, x - r * .35f, y - r, x + r * .35f, y + r, r * .2f, k); G.rect(c, x - r, y - r * .35f, x + r, y + r * .35f, r * .2f, k); return; }
        boolean star = n == 5; int m = star ? 10 : n; float[] p = new float[m * 2]; float rot = n == 4 && id < 6 ? (float) Math.PI / 4 : 0;
        for (int i = 0; i < m; i++) { double q = -Math.PI / 2 + rot + i * 2 * Math.PI / m; float z = star && i % 2 == 1 ? r * .45f : r * 1.08f; p[i * 2] = x + (float) Math.cos(q) * z; p[i * 2 + 1] = y + (float) Math.sin(q) * z; }
        G.poly(c, k, p);
    }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Hafıza Kartları", 64, 76, 36, true, G.TEXT, 0);
        G.text(c, best > 0 ? L.f("Bölüm %d / 3     Hamle %d     En iyi %d", lv + 1, moves, best) : L.f("Bölüm %d / 3     Hamle %d", lv + 1, moves), 1216, 74, 25, true, G.TEXT, 2);
        float h = (570 - (rows - 1) * 16) / rows, w = Math.min(180, h * 1.1f), x0 = 640 - (cols * w + (cols - 1) * 16) / 2;
        for (int i = 0; i < card.length; i++) {
            float x = x0 + i % cols * (w + 16), y = 112 + i / cols * (h + 16); boolean f = hit(x, y, x + w, y + h, i / cols, i % cols);
            if (f) G.rect(c, x - 6, y - 6, x + w + 6, y + h + 6, 22, G.FOCUS);
            G.rect(c, x, y, x + w, y + h, 18, open[i] ? 0xFF17171B : G.HIGH);
            if (open[i]) shape(c, card[i], x + w / 2, y + h / 2, Math.min(w, h) * .28f); else G.text(c, "?", x + w / 2, y + h / 2 + 13, 38, true, G.MUTED, 1);
        }
        if (done) { G.rect(c, 360, 280, 920, 440, 24, G.HIGH); G.text(c, L.f("Tamamladın: %d hamle", moves), 640, 350, 36, true, G.TEXT, 1); G.text(c, "ENTER: yeniden oyna", 640, 400, 23, false, G.TEXT, 1); }
    }
    public boolean key(int k) {
        if (done) { if (k == OK) { done = false; lv = 0; moves = 0; deal(); } return true; }
        if (k == LEFT) col = (col + cols - 1) % cols; else if (k == RIGHT) col = (col + 1) % cols; else if (k == UP) row = (row + rows - 1) % rows; else if (k == DOWN) row = (row + 1) % rows;
        else if (k == OK) {
            int i = row * cols + col; if (open[i] || (wait > 0 && pairs * 2 == card.length)) return true;
            if (b >= 0) { open[a] = open[b] = false; a = b = -1; wait = 0; }
            open[i] = true;
            if (a < 0) a = i; else { moves++; if (card[a] == card[i]) { pairs++; a = -1; if (pairs * 2 == card.length) wait = 8; } else { b = i; wait = 9; } }
        }
        return true;
    }
}
