package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

public final class BrickScreen extends Screen {
    private static final float L0 = 64, R0 = 1216, T0 = 108, PY = 646, BW = 96, BH = 30; private static final int[] C = {0xFFFF6B5E, 0xFFFF9F43, 0xFFFFD34D, 0xFF4CC38A, 0xFF4DA3FF, 0xFFB58CFF, 0xFFE58CC8};
    private static final class Ball { float x, y, vx, vy; boolean stuck = true; } private static final class Drop { float x, y; int kind; }
    private final int[][] b = new int[7][12]; private final ArrayList<Ball> balls = new ArrayList<Ball>(); private final ArrayList<Drop> drops = new ArrayList<Drop>(); private final Random rnd;
    public float fix; float px = 640, pw = 180, wide; int score, best, lives, level, left; boolean over, paused; private boolean kl, kr; private float steer, pv; private long last;
    public BrickScreen(Host h, int best, long seed) { host = h; this.best = best; rnd = new Random(seed); start(); }
    private void start() { score = 0; lives = 3; level = 1; over = paused = false; fill(); }
    private void fill() {
        left = 0; int rows = Math.min(7, 3 + level);
        for (int r = 0; r < 7; r++) for (int c = 0; c < 12; c++) { boolean on = r < rows && !(level % 3 == 2 && (r + c) % 4 == 0) && !(level % 3 == 0 && (c == 3 || c == 8)); b[r][c] = !on ? 0 : level > 2 && r == 0 ? 2 : 1; if (on) left++; }
        drops.clear(); serve();
    }
    private void serve() { balls.clear(); balls.add(new Ball()); wide = 0; }
    private void launch() { float v = 470 + level * 35; for (Ball q : balls) if (q.stuck) { q.stuck = false; q.vx = v * (rnd.nextFloat() - .5f) * .8f; q.vy = -(float) Math.sqrt(v * v - q.vx * q.vx); } }
    public int every() { return 25; }
    public String pad() { return "brick"; }
    public void hold(int k, boolean d) { if (k == LEFT) kl = d; else if (k == RIGHT) kr = d; }
    public void pad(int slot, float s, boolean brake, boolean go) { steer = s; if (go) { if (over) start(); else launch(); } }
    public void tick() {
        long n = System.nanoTime(); float dt = fix > 0 ? fix : last == 0 ? .025f : Math.min(.05f, (n - last) / 1e9f); last = n; if (over || paused) return;
        float want = Math.abs(steer) > .06f ? steer * 1150 : kl ? -900 : kr ? 900 : 0; pv += (want - pv) * Math.min(1, dt * 14); wide = Math.max(0, wide - dt); pw = wide > 0 ? 270 : 180;
        px = Math.max(L0 + pw / 2, Math.min(R0 - pw / 2, px + pv * dt));
        for (int i = balls.size() - 1; i >= 0; i--) {
            Ball q = balls.get(i); if (q.stuck) { q.x = px; q.y = PY - 13; continue; }
            for (int s = 0; s < 4 && i < balls.size() && balls.get(i) == q; s++) step(q, dt / 4);
            if (q.y > 740) balls.remove(i);
        }
        for (int i = drops.size() - 1; i >= 0; i--) { Drop d = drops.get(i); d.y += 210 * dt; if (d.y > PY - 14 && d.y < PY + 24 && Math.abs(d.x - px) < pw / 2 + 18) { take(d.kind); drops.remove(i); } else if (d.y > 740) drops.remove(i); }
        if (left == 0) { level++; score += 100; fill(); }
        else if (balls.isEmpty()) { if (--lives <= 0) { over = true; if (score > best) { best = score; host.act("best", new Object[]{"brick", score}); } } else serve(); }
    }
    private void take(int k) {
        score += 20;
        if (k == 0) wide = 14; else if (k == 1) lives = Math.min(5, lives + 1);
        else { Ball o = null; for (Ball q : balls) if (!q.stuck) o = q; if (o != null && balls.size() < 6) for (int i = -1; i <= 1; i += 2) { Ball n = new Ball(); n.stuck = false; n.x = o.x; n.y = o.y; float v = (float) Math.hypot(o.vx, o.vy); double a = Math.atan2(o.vy, o.vx) + i * .35; n.vx = (float) Math.cos(a) * v; n.vy = (float) Math.sin(a) * v; balls.add(n); } }
    }
    private void step(Ball q, float dt) {
        q.x += q.vx * dt; q.y += q.vy * dt;
        if (q.x < L0 + 10) { q.x = L0 + 10; q.vx = Math.abs(q.vx); } if (q.x > R0 - 10) { q.x = R0 - 10; q.vx = -Math.abs(q.vx); } if (q.y < T0 + 10) { q.y = T0 + 10; q.vy = Math.abs(q.vy); }
        if (q.vy > 0 && q.y > PY - 12 && q.y < PY + 14 && Math.abs(q.x - px) < pw / 2 + 8) {
            float v = Math.min(900, (float) Math.hypot(q.vx, q.vy) * 1.012f), a = Math.max(-1, Math.min(1, (q.x - px) / (pw / 2))) * 1.05f; q.vx = v * (float) Math.sin(a); q.vy = -v * (float) Math.cos(a); q.y = PY - 12;
        }
        // neredeyse yatay giden top sonsuza dek sekmesin
        if (Math.abs(q.vy) < 90) q.vy = q.vy < 0 ? -90 : 90;
        int r = (int) Math.floor((q.y - T0 - 30) / (BH + 6)), c = (int) Math.floor((q.x - L0) / BW);
        if (r >= 0 && r < 7 && c >= 0 && c < 12 && b[r][c] > 0) {
            float top = T0 + 30 + r * (BH + 6), dx = Math.min(q.x - (L0 + c * BW), L0 + (c + 1) * BW - q.x), dy = Math.min(Math.abs(q.y - top), Math.abs(top + BH + 6 - q.y));
            if (dx < dy) { q.vx = -q.vx; q.x += q.vx * dt * 2; } else { q.vy = -q.vy; q.y += q.vy * dt * 2; }
            if (--b[r][c] == 0) { left--; score += 10; if (rnd.nextInt(8) == 0) { Drop d = new Drop(); d.x = L0 + (c + .5f) * BW; d.y = top; d.kind = rnd.nextInt(5) == 0 ? 1 : rnd.nextInt(2) * 2; drops.add(d); } }
        }
    }
    public void draw(Canvas c) {
        G.curtain(c); G.text(c, "Tuğla Kırma", 64, 76, 36, true, G.TEXT, 0);
        G.text(c, L.f("Bölüm %d     Can %d     Skor %d     En iyi %d", level, lives, score, Math.max(best, score)), 1216, 74, 25, true, G.TEXT, 2);
        G.rect(c, L0, T0, R0, 692, 16, 0xFF09090B);
        for (int r = 0; r < 7; r++) for (int k = 0; k < 12; k++) if (b[r][k] > 0) { float x = L0 + k * BW + 3, y = T0 + 30 + r * (BH + 6); G.rect(c, x, y, x + BW - 6, y + BH, 7, b[r][k] == 2 ? 0xFFC9CCD6 : C[r]); }
        for (Drop d : drops) { G.rect(c, d.x - 18, d.y - 12, d.x + 18, d.y + 12, 12, d.kind == 0 ? 0xFF4DA3FF : d.kind == 1 ? 0xFFFF6B8A : 0xFFFFD34D); G.text(c, d.kind == 0 ? "↔" : d.kind == 1 ? "+" : "×", d.x, d.y + 8, 22, true, 0xFF141416, 1); }
        G.rect(c, px - pw / 2, PY, px + pw / 2, PY + 16, 8, wide > 0 ? 0xFF4DA3FF : G.TEXT);
        for (Ball q : balls) G.rect(c, q.x - 10, q.y - 10, q.x + 10, q.y + 10, 10, 0xFFFFFFFF);
        boolean st = !balls.isEmpty() && balls.get(0).stuck;
        if (over || paused || st) { String m = over ? L.f("Oyun bitti: %d", score) : paused ? "Duraklatıldı" : L.f("Bölüm %d", level); G.rect(c, 400, 400, 880, 540, 24, G.HIGH); G.text(c, m, 640, 462, 36, true, G.TEXT, 1); G.text(c, over ? "ENTER: yeniden oyna" : paused ? "ENTER: devam et" : "ENTER: topu fırlat", 640, 506, 22, false, G.TEXT, 1); }
    }
    public boolean key(int k) { if (k == OK) { if (over) start(); else if (paused) paused = false; else if (!balls.isEmpty() && balls.get(0).stuck) launch(); else paused = true; } return true; }
    public boolean click(float x, float y) { return key(OK); }
}
