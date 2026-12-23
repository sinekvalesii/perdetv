package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Perde Arasi: yilan. Kenardan cikan karsidan girer. */
public final class SnakeScreen extends Screen {
    static final int W = 32, H = 15; private static final float S = 36, X = 64, Y = 116;
    final ArrayDeque<int[]> body = new ArrayDeque<int[]>(); private final ArrayDeque<Integer> turns = new ArrayDeque<Integer>(); private final Random rnd;
    int dir, score, best, fx, fy, gold; boolean over, paused, started; private boolean record;
    public SnakeScreen(Host h, int best, long seed) { host = h; this.best = best; rnd = new Random(seed); reset(); }
    private void reset() { body.clear(); turns.clear(); for (int i = 0; i < 4; i++) body.addFirst(new int[]{10 + i, 7}); dir = RIGHT; score = 0; over = paused = started = record = false; food(); }
    private boolean on(int x, int y) { for (int[] b : body) if (b[0] == x && b[1] == y) return true; return false; }
    private void food() { do { fx = rnd.nextInt(W); fy = rnd.nextInt(H); } while (on(fx, fy)); gold = rnd.nextInt(6) == 0 ? 45 : 0; }
    public int every() { return Math.max(75, 150 - score * 2); }
    public void tick() {
        if (!started || over || paused) return;
        if (!turns.isEmpty()) dir = turns.poll();
        int[] h = body.peekFirst(); int x = h[0] + (dir == RIGHT ? 1 : dir == LEFT ? -1 : 0), y = h[1] + (dir == DOWN ? 1 : dir == UP ? -1 : 0);
        x = (x + W) % W; y = (y + H) % H; boolean eat = x == fx && y == fy;
        if (!eat) body.pollLast();
        if (on(x, y)) { over = true; if (score > best) { best = score; record = true; host.act("best", new Object[]{"snake", best}); } return; }
        body.addFirst(new int[]{x, y});
        if (eat) { score += gold > 0 ? 3 : 1; food(); } else if (gold > 0) gold--;
    }
    public void draw(Canvas c) {
        G.curtain(c); G.text(c, "Mısır Avı", 64, 80, 40, true, G.TEXT, 0);
        G.text(c, L.f("Skor %d     En iyi %d", score, Math.max(best, score)), 1216, 78, 28, true, G.TEXT, 2);
        G.rect(c, X - 6, Y - 6, X + W * S + 6, Y + H * S + 6, 16, G.SURF); G.rect(c, X, Y, X + W * S, Y + H * S, 12, G.BG);
        // patlamis misir
        float a = X + fx * S + S / 2, b = Y + fy * S + S / 2; int pc = gold > 0 ? 0xFFFFD34D : 0xFFFFF4D6;
        G.rect(c, a - 12, b - 5, a + 2, b + 9, 7, pc); G.rect(c, a - 2, b - 5, a + 12, b + 9, 7, pc); G.rect(c, a - 8, b - 13, a + 8, b + 3, 8, pc); G.rect(c, a - 3, b - 1, a + 3, b + 5, 3, 0xFFE0A23A);
        int i = 0, n = body.size();
        for (int[] p : body) {
            float m = i == 0 ? 1 : 2 + 5f * i / n, l = X + p[0] * S, t = Y + p[1] * S; G.rect(c, l + m, t + m, l + S - m, t + S - m, 11, i == 0 ? G.TEXT : i % 2 == 0 ? G.VEL2 : G.ACCENT);
            if (i == 0) { boolean v = dir == UP || dir == DOWN; float e = dir == LEFT || dir == UP ? 9 : 21;
                if (v) { G.rect(c, l + 8, t + e, l + 14, t + e + 6, 3, G.ONFOCUS); G.rect(c, l + 22, t + e, l + 28, t + e + 6, 3, G.ONFOCUS); }
                else { G.rect(c, l + e, t + 8, l + e + 6, t + 14, 3, G.ONFOCUS); G.rect(c, l + e, t + 22, l + e + 6, t + 28, 3, G.ONFOCUS); } }
            i++;
        }
        String big = over ? (record ? L.f("Yeni rekor: %d", score) : L.f("Oyun bitti: %d", score)) : paused ? "Duraklatıldı" : !started ? "Mısırları topla" : null;
        if (big != null) {
            G.rect(c, 340, 290, 940, 450, 22, G.HIGH); G.text(c, big, 640, 360, 42, true, G.TEXT, 1);
            G.text(c, over ? "ENTER: yeniden oyna" : paused ? "ENTER: devam et" : "Başlamak için bir ok tuşuna bas", 640, 410, 23, false, G.TEXT, 1);
        }
        G.text(c, "Sarı mısır 3 puan, çabuk davran   •   ENTER: duraklat   •   EXIT: çık", 64, 700, 18, false, G.MUTED, 0);
    }
    public boolean key(int k) {
        if (k == OK || k == HOLD) { if (over) reset(); else if (started) paused = !paused; return true; }
        if (over || paused) return true;
        started = true; int last = turns.isEmpty() ? dir : turns.peekLast();
        boolean opp = (last <= 2) == (k <= 2); if (!opp && turns.size() < 3) turns.add(k);
        return true;
    }
    public boolean click(float x, float y) { return key(OK); }
}
