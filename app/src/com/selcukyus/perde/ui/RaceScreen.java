package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Gaz Kesme: serit cizgili sozde-3B gece yarisi. Yalniz dikdortgen cizer, zayif TV'de akici kalir. */
public final class RaceScreen extends Screen {
    static final float LAP = 2400, MAX = 100, Z0 = 5.5f, HY = 264; static final int LAPS = 3, N = 76;
    static final class Car { float s, x, v, tx, base, tank = .5f, shake, cool, head; int human = -1, color, place; boolean brake, nitro, traffic, orb; float steer; long ms; }
    final ArrayList<Car> cars = new ArrayList<Car>(), road = new ArrayList<Car>(), orbs = new ArrayList<Car>(); final Car[] me = new Car[2];
    private final float[] curve = new float[240], zs = new float[N], xs = new float[N]; private final int[] city = new int[40]; private final Random rnd;
    public float fix; private long last, overAt; float time, count; int mode = 1, finished, best; boolean racing, over; private boolean kl, kr, kd, ko;
    private final String url; private final boolean[][] qr; private final float[] ps = new float[2]; private final boolean[] pb = new boolean[2], pn = new boolean[2]; public int pads;
    private static final int[] COL = {0xFFFF5A4D, 0xFF4DA3FF, 0xFFFFC23D, 0xFF3FC08A, 0xFFB58CFF, 0xFFFF8FC7, 0xFFE8E8EE, 0xFFFF9340};

    public RaceScreen(Host h, int best, String url, long seed) {
        host = h; this.best = best; this.url = url; qr = url == null ? null : Qr.encode(url); rnd = new Random(seed);
        for (int i = 0; i < 240; i++) { double u = i / 240.0 * 2 * Math.PI, q = Math.sin(u * 2 + .6) + .8 * Math.sin(u * 5 + 1) + .5 * Math.sin(u * 8); curve[i] = Math.abs(q) < .35 ? 0 : (float) (q - Math.signum(q) * .35) * .0011f; }
        for (int i = 0; i < city.length; i++) city[i] = 24 + rnd.nextInt(90);
        row = 0; col = 0;
    }
    float curve(float s) { float f = ((s % LAP) + LAP) % LAP / LAP * 240; int i = (int) f % 240; float t = f - (int) f; return curve[i] * (1 - t) + curve[(i + 1) % 240] * t; }
    public String pad() { return "race"; }
    public int every() { return racing ? 30 : 250; }
    public void hold(int k, boolean d) { if (k == LEFT) kl = d; else if (k == RIGHT) kr = d; else if (k == DOWN) kd = d; else if (k == OK || k == UP) ko = d; }
    public void pad(int slot, float st, boolean brake, boolean go) { if (slot > 1) return; ps[slot] = st; pb[slot] = brake; if (go && !pn[slot] && (!racing || over)) key(OK); pn[slot] = go; }

    void start() {
        cars.clear(); road.clear(); orbs.clear(); finished = 0; time = 0; count = 3.6f; over = false; racing = true; last = 0; me[1] = null;
        for (int i = 0; i < 8; i++) {
            Car c = new Car(); c.color = COL[i]; c.x = c.tx = i % 2 == 0 ? -.45f : .45f; c.s = i < mode ? (mode == 2 ? 0 : 0) : 8 + (i - mode) * 8;
            if (i < mode) { c.human = i; me[i] = c; } else c.base = 80 + (i - mode) * 1.9f;
            cars.add(c);
        }
        for (int i = 0; i < 11; i++) { Car t = new Car(); t.traffic = true; t.color = new int[]{0xFF8D93A3, 0xFF5F7387, 0xFF9A8264, 0xFF6E6E78}[i % 4]; t.s = 160 + i * 46; t.x = (rnd.nextInt(3) - 1) * .62f; t.v = 40 + rnd.nextInt(14); road.add(t); }
        for (int i = 0; i < 7; i++) { Car o = new Car(); o.orb = true; o.s = 110 + i * 70; o.x = (rnd.nextInt(5) - 2) * .36f; orbs.add(o); }
    }
    public void tick() {
        long n = System.nanoTime(); float dt = fix > 0 ? fix : last == 0 ? .03f : Math.min(.07f, (n - last) / 1e9f); last = n; if (!racing || over) return;
        if (count > 0) { count -= dt; if (count > .6f) return; }
        time += dt;
        // girdi
        for (int i = 0; i < mode; i++) {
            Car m = me[i]; int p = mode == 2 && pads == 1 ? i - 1 : i; float st = 0; boolean br = false, nt = false;
            if (p >= 0 && p < pads) { st = ps[p]; br = pb[p]; nt = pn[p]; }
            if (i == 0) { if (kl) st = -1; if (kr) st = 1; br |= kd; nt |= ko; }
            if (m.place > 0) { st = 0; nt = false; }
            m.steer += (st - m.steer) * Math.min(1, dt * 11); m.brake = br; m.nitro = nt && m.tank > 0 && m.place == 0;
        }
        float lead = 0, rear = 1e9f; for (int i = 0; i < mode; i++) { lead = Math.max(lead, me[i].s); rear = Math.min(rear, me[i].s); }
        for (Car c : cars) if (c.human >= 0 && c.place == 0) human(c, dt); else ai(c, dt, lead);
        for (Car t : road) { t.s += t.v * dt; if (t.s < rear - 25) { t.s = lead + 150 + rnd.nextFloat() * 170; t.x = (rnd.nextInt(3) - 1) * .62f; t.v = 40 + rnd.nextInt(14); t.cool = 0; } }
        for (Car o : orbs) if (o.s < rear - 8) { o.s = lead + 130 + rnd.nextFloat() * 300; o.x = (rnd.nextInt(5) - 2) * .36f; }
        for (Car c : cars) if (c.place == 0 && c.s >= LAP * LAPS) { c.place = ++finished; c.ms = (long) (time * 1000); }
        boolean all = true; for (int i = 0; i < mode; i++) if (me[i].place == 0) all = false;
        if (all) { over = true; overAt = System.nanoTime(); for (int i = 0; i < mode; i++) if (best == 0 || me[i].ms < best) { best = (int) me[i].ms; host.act("best", new Object[]{"race", best}); } }
    }
    private void human(Car m, float dt) {
        float c = curve(m.s), off = Math.abs(m.x) > 1.02f ? 1 : 0, top = m.nitro ? 136 : MAX; if (off > 0) top *= .42f;
        if (m.nitro) m.tank = Math.max(0, m.tank - dt * .34f);
        if (m.brake) m.v = Math.max(0, m.v - 95 * dt); else if (m.v < top) m.v = Math.min(top, m.v + (m.nitro ? 60 : 36 * (1.15f - m.v / 130)) * dt); else m.v = Math.max(top, m.v - (off > 0 ? 80 : 26) * dt);
        float k = m.v / MAX; m.x += m.steer * 2.05f * Math.min(1, k * 1.25f) * dt - c * m.v * m.v * .042f * dt; m.x = Math.max(-1.7f, Math.min(1.7f, m.x));
        m.head += c * m.v * dt * 900; m.s += m.v * dt; m.shake = Math.max(0, m.shake - dt * 3); m.cool = Math.max(0, m.cool - dt); if (off > 0 && m.v > 20) m.shake = Math.max(m.shake, .25f);
        for (Car o : road) bump(m, o); for (Car o : cars) if (o != m) bump(m, o);
        for (Car o : orbs) if (Math.abs(o.s - m.s - 1) < 3.2f && Math.abs(o.x - m.x) < .3f) { m.tank = Math.min(1, m.tank + .34f); o.s = m.s - 500; }
    }
    private void bump(Car m, Car o) {
        float d = o.s - m.s, dx = o.x - m.x, w = Math.abs(dx);
        if (d <= 0 && d > -3.4f && w < .37f && o.v > m.v && o.human < 0) { // arkadan gelen yavaslar ve yan seride gecer
            o.v = m.v * .94f; o.s = Math.min(o.s, m.s - 3.2f); o.tx = m.x > 0 ? m.x - .66f : m.x + .66f; return;
        }
        if (d > 0 && d < 3.4f && w < .36f && m.cool <= 0) {
            m.shake = 1; m.cool = .35f;
            if (d > 0 && m.v > o.v) { float ov = o.v; o.v = Math.min(120, o.v + (m.v - o.v) * .35f); m.v = ov * .86f; if (o.traffic) o.v = Math.min(o.v, 70); m.s = Math.min(m.s, o.s - 3.4f); }
            m.x += dx > 0 ? -.09f : .09f; if (!o.traffic && o.human < 0) o.tx = Math.max(-.85f, Math.min(.85f, o.x + (dx > 0 ? .3f : -.3f)));
        } else if (o.traffic && d < 0 && d > -3 && w >= .37f && w < .6f && o.cool == 0) { o.cool = 1; m.tank = Math.min(1, m.tank + .07f); } // kil payi gecis
    }
    private void ai(Car c, float dt, float lead) {
        float b = c.human >= 0 ? 70 : c.base; float rub = Math.max(-.10f, Math.min(.12f, (lead - c.s) / 900)); float top = b * (1 + rub) * (1 - Math.min(.16f, Math.abs(curve(c.s)) * 85));
        Car near = null; float nd = 24;
        for (Car o : road) { float d = o.s - c.s; if (d > 0 && d < nd && Math.abs(o.x - c.x) < .46f) { nd = d; near = o; } }
        for (Car o : cars) if (o != c) { float d = o.s - c.s; if (d > 0 && d < Math.min(nd, 11) && Math.abs(o.x - c.x) < .4f && o.v < c.v + 3) { nd = d; near = o; } }
        if (near != null) { c.tx = near.x > 0 ? near.x - .64f : near.x + .64f; if (nd < 5) top = Math.min(top, near.v); } else if (rnd.nextInt(140) == 0) c.tx = (rnd.nextInt(5) - 2) * .36f;
        c.tx = Math.max(-.85f, Math.min(.85f, c.tx)); c.x += Math.max(-1.1f * dt, Math.min(1.1f * dt, c.tx - c.x)); c.v += Math.max(-70 * dt, Math.min(30 * dt, top - c.v)); c.s += c.v * dt;
    }
    int place(Car m) { if (m.place > 0) return m.place; int p = 1; for (Car o : cars) if (o != m && (o.place > 0 || o.s > m.s)) p++; return p; }

    // ---------------------------------------------------------------- cizim
    private static float b(float y, float st) { return y + st; }
    private static void r(Canvas c, float l, float t, float rr, float b, int k) { G.rect(c, l, t, rr, b, 0, k); }
    private void view(Canvas c, Car m, float x0, float w) {
        c.save(); c.clipRect(x0, 0, x0 + w, 720); float cx = x0 + w / 2, rw = mode == 1 ? 640 : 440, jx = m.shake > 0 ? (rnd.nextFloat() - .5f) * 16 * m.shake : 0; cx += jx;
        int[] sky = {0xFF0B1030, 0xFF151540, 0xFF2A1B52, 0xFF4B2458, 0xFF7A3354}; for (int i = 0; i < 5; i++) r(c, x0, i * HY / 5, x0 + w, (i + 1) * HY / 5 + 1, sky[i]);
        G.rect(c, x0 + w * .72f - 30, 60, x0 + w * .72f + 30, 120, 30, 0xFFF3E9D2);
        float off = ((-m.head * .5f) % 1600 + 1600) % 1600; for (int i = 0; i < 40; i++) { float bx = (i * 40 + off) % 1600 - 100 + x0; if (bx > x0 + w || bx < x0 - 44) continue; r(c, bx, HY - city[i], bx + 37, HY, 0xFF120E26); if (i % 2 == 0) r(c, bx + 9, HY - city[i] + 10, bx + 14, HY - city[i] + 16, 0xFFFFD98A); if (i % 3 == 0) r(c, bx + 22, HY - city[i] + 14, bx + 27, HY - city[i] + 20, 0xFFFFB86B); }
        float st = (720 - HY) / N, X = 0, sl = 0, pz = 0, cam = m.x * .8f;
        for (int i = 0; i < N; i++) {
            float y = 720 - (i + 1) * st, p = (y + st / 2 - HY) / (720 - HY), z = Z0 / p, dz = z - pz, at = m.s + z; sl += curve(m.s + (z + pz) / 2) * dz; X += sl * dz; pz = z; zs[i] = z; xs[i] = X;
            if (i > N - 5) { r(c, x0, y, x0 + w, b(y, st), 0xFF132A21); continue; }
            float mid = cx + (X - cam) * p * rw, h = p * rw, b = y + st; boolean a = ((int) (at / 9) & 1) == 0;
            r(c, x0, y, x0 + w, b, a ? 0xFF10241C : 0xFF142C22); r(c, mid - h * 1.08f, y, mid + h * 1.08f, b, a ? 0xFFE8E8EE : 0xFFD8433A);
            float lp = at % LAP; r(c, mid - h, y, mid + h, b, lp < 5 && at > 20 ? 0xFFE8E8EE : a ? 0xFF2B2B35 : 0xFF2F2F3A);
            if (((int) (at / 6) & 1) == 0) { float q = Math.max(1, h * .016f); r(c, mid - h / 3 - q, y, mid - h / 3 + q, b, 0xFFB9BAC6); r(c, mid + h / 3 - q, y, mid + h / 3 + q, b, 0xFFB9BAC6); }
        }
        // direkler
        int k0 = (int) ((m.s + 150) / 34), k1 = (int) ((m.s + Z0 + 1) / 34) + 1;
        for (int k = k0; k >= k1; k--) { float d = k * 34 - m.s; float p = Z0 / d, y = HY + p * (720 - HY), xx = off(d); for (int s = -1; s <= 1; s += 2) { float px = cx + (xx - cam + s * 1.22f) * p * rw, hh = 330 * p, t = Math.max(1, 9 * p); r(c, px - t / 2, y - hh, px + t / 2, y, 0xFF3C3F52); float lx = px - s * 46 * p; r(c, Math.min(px, lx), y - hh, Math.max(px, lx), y - hh + t, 0xFF3C3F52); float g = 10 * p + 1; G.rect(c, lx - g, y - hh - g / 2, lx + g, y - hh + g * 1.5f, g, 0xFFFFDF9E); } }
        ArrayList<Car> l = new ArrayList<Car>(); for (Car o : road) add(l, o, m); for (Car o : cars) if (o != m) add(l, o, m); for (Car o : orbs) add(l, o, m);
        final float ms = m.s; Collections.sort(l, new Comparator<Car>() { public int compare(Car a, Car b) { return Float.compare(b.s, a.s); } });
        for (Car o : l) { float d = o.s - ms + 5.9f, p = Z0 / d, y = HY + p * (720 - HY), px = cx + (off(d) - cam + o.x) * p * rw; if (o.orb) { float g = 46 * p * rw / 640 + 2; G.rect(c, px - g, y - g * 2.4f, px + g, y - g * .4f, g, 0xFF39E0D0); G.rect(c, px - g * .45f, y - g * 1.85f, px + g * .45f, y - g * .95f, g * .45f, 0xFFEFFFFC); } else car(c, px, y, .34f * rw * p, o.color, o.brake, false, 0, o.traffic); }
        float py = 690 - (m.v > 5 ? rnd.nextFloat() * 2.5f : 0), pp = (690 - HY) / (720 - HY); car(c, cx + (m.x - cam) * pp * rw, py, .34f * rw * pp, m.color, m.brake, m.nitro, m.steer, false);
        if (m.nitro) for (int i = 0; i < 9; i++) { float q = rnd.nextFloat(), sx = x0 + (i % 2 == 0 ? q * w * .22f : w - q * w * .22f), sy = 250 + rnd.nextFloat() * 400; r(c, sx, sy, sx + 3, sy + 40 + q * 70, 0x66FFFFFF); }
        hud(c, m, x0, w); c.restore();
    }
    private void add(ArrayList<Car> l, Car o, Car m) { float d = o.s - m.s; if (d > -2.5f && d < 140) l.add(o); }
    private float off(float d) { if (d <= zs[0]) return 0; for (int i = 1; i < N; i++) if (zs[i] >= d) { float t = (d - zs[i - 1]) / (zs[i] - zs[i - 1]); return xs[i - 1] + (xs[i] - xs[i - 1]) * t; } return xs[N - 1]; }
    private static void car(Canvas c, float x, float y, float w, int col, boolean brake, boolean fire, float tilt, boolean van) {
        if (w < 3) return; float h = w * (van ? .78f : .62f), l = x - w / 2, t = y - h, s = tilt * w * .05f; int dark = G.dim(col, .62f);
        G.rect(c, l - w * .03f, y - h * .14f, l + w * 1.03f, y + h * .05f, h * .09f, 0x88000000); r(c, l + w * .03f, y - h * .26f, l + w * .2f, y, 0xFF0B0B0E); r(c, l + w * .8f, y - h * .26f, l + w * .97f, y, 0xFF0B0B0E);
        G.rect(c, l + w * .14f + s, t, l + w * .86f + s, t + h * .55f, w * .09f, dark); G.rect(c, l + w * .2f + s, t + h * .08f, l + w * .8f + s, t + h * .42f, w * .05f, 0xFF171A26);
        G.rect(c, l, t + h * .4f, l + w, y - h * .1f, w * .07f, col); r(c, l + w * .3f, t + h * .62f, l + w * .7f, t + h * .78f, dark);
        int tl = brake ? 0xFFFF2A2A : 0xFFB3202A; G.rect(c, l + w * .05f, t + h * .5f, l + w * .25f, t + h * .62f, w * .02f, tl); G.rect(c, l + w * .75f, t + h * .5f, l + w * .95f, t + h * .62f, w * .02f, tl);
        if (!van) r(c, l + w * .06f + s, t + h * .34f, l + w * .94f + s, t + h * .4f, dark);
        if (fire) for (int i = 0; i < 2; i++) { float fx = l + w * (i == 0 ? .32f : .68f); G.rect(c, fx - w * .06f, y - h * .14f, fx + w * .06f, y + h * .12f, w * .06f, 0xFFFF9A2E); G.rect(c, fx - w * .03f, y - h * .12f, fx + w * .03f, y + h * .04f, w * .03f, 0xFF9FE8FF); }
    }
    static String clock(long ms) { return ms / 60000 + ":" + (ms / 1000 % 60 < 10 ? "0" : "") + ms / 1000 % 60 + "." + ms / 100 % 10; }
    private void hud(Canvas c, Car m, float x0, float w) {
        float l = x0 + (mode == 1 ? 64 : 34), rr = x0 + w - (mode == 1 ? 64 : 34); G.text(c, place(m) + "/8", l, 84, 56, true, 0xFFFFFFFF, 0);
        G.text(c, L.f("Tur %d/%d", Math.min(LAPS, (int) (m.s / LAP) + 1), LAPS), rr, 62, 26, true, 0xFFFFFFFF, 2); G.text(c, clock(m.place > 0 ? m.ms : (long) (time * 1000)), rr, 96, 23, false, 0xFFE3E3EA, 2);
        G.text(c, String.valueOf((int) (m.v * 2.6f)), rr, 664, 46, true, 0xFFFFFFFF, 2); G.text(c, "km/s", rr, 690, 18, false, 0xFFE3E3EA, 2);
        G.text(c, "Nitro", l, 664, 19, true, 0xFFFFFFFF, 0); G.rect(c, l, 674, l + 170, 688, 7, 0x88000000); if (m.tank > .03f) G.rect(c, l, 674, l + 170 * m.tank, 688, 7, m.nitro ? 0xFFFF9A2E : 0xFF39E0D0);
        String b = count > .6f ? String.valueOf((int) Math.ceil(count - .6f)) : count > 0 ? L.t("BAŞLA") : m.place > 0 && !over ? L.f("%d. oldun", m.place) : null; if (b != null) G.text(c, b, x0 + w / 2, 240, 92, true, 0xFFFFFFFF, 1);
    }
    public void draw(Canvas c) {
        clearHits();
        if (!racing) { lobby(c); return; }
        if (mode == 1) view(c, me[0], 0, 1280); else { view(c, me[0], 0, 638); view(c, me[1], 642, 638); r(c, 638, 0, 642, 720, 0xFF000000); }
        if (over) {
            G.rect(c, 330, 150, 950, 570, 28, 0xF21B1B20); Car m = me[0]; String t = mode == 1 ? L.f("%d. oldun", m.place) : L.f("Oyuncu %d kazandı", me[0].place < me[1].place ? 1 : 2); G.text(c, t, 640, 240, 52, true, G.TEXT, 1);
            for (int i = 0; i < mode; i++) G.text(c, (mode == 2 ? L.f("Oyuncu %d", i + 1) + "   " : "") + me[i].place + "/8   " + clock(me[i].ms), 640, 316 + i * 46, 30, false, G.TEXT, 1);
            G.text(c, L.f("En iyi süre %s", clock(best)), 640, 432, 24, false, G.MUTED, 1); G.text(c, "ENTER: yeniden yarış   •   EXIT: çık", 640, 510, 22, false, G.TEXT, 1);
        }
    }
    private void lobby(Canvas c) {
        G.curtain(c); G.text(c, "Gaz Kesme", 64, 120, 60, true, G.TEXT, 0); G.text(c, "8 araba, 3 tur. Trafiğe çarpma, mavi küreleri topla, nitroyu bas.", 64, 166, 23, false, G.MUTED, 0);
        for (int i = 0; i < 2; i++) { float x = 64 + i * 300; boolean f = hit(x, 204, x + 284, 276, 0, i); G.rect(c, x, 204, x + 284, 276, 20, f ? G.FOCUS : G.SURF); G.text(c, i == 0 ? "Tek kişilik" : "İki kişilik", x + 142, 249, 26, true, f ? G.ONFOCUS : G.TEXT, 1); }
        int m = col + 1; for (int i = 0; i < m; i++) { int p = m == 2 && pads == 1 ? i - 1 : i; boolean ph = p >= 0 && p < pads; float y = 312 + i * 84; G.rect(c, 64, y, 648, y + 70, 20, G.SURF); car(c, 116, y + 56, 64, COL[i], false, false, 0, false); G.text(c, L.f("Oyuncu %d", i + 1), 176, y + 44, 25, true, G.TEXT, 0); G.text(c, ph ? "Telefon hazır" : i == 0 ? "TV kumandası" : "Telefonu okut", 628, y + 44, 22, false, ph || i == 0 ? G.ACCENT : G.MUTED, 2); }
        G.text(c, "ENTER: yarışı başlat", 64, 560, 26, true, G.TEXT, 0); G.text(c, "Kumanda: sol/sağ direksiyon, aşağı fren, ENTER nitro. Gaz kendiliğinden basılı.", 64, 600, 19, false, G.MUTED, 0); if (best > 0) G.text(c, L.f("En iyi süre %s", clock(best)), 64, 674, 20, false, G.MUTED, 0);
        if (qr != null) { G.rect(c, 856, 150, 1216, 510, 20, 0xFFFFFFFF); float s = 11, o = 856 + (360 - 29 * s) / 2, p = 150 + (360 - 29 * s) / 2; for (int y = 0; y < 29; y++) for (int x = 0; x < 29; ) { if (!qr[y][x]) { x++; continue; } int e = x; while (e < 29 && qr[y][e]) e++; r(c, o + x * s, p + y * s, o + e * s, p + y * s + s, 0xFF000000); x = e; }
            G.text(c, "Telefonu oyun koluna çevir", 1036, 552, 22, true, G.TEXT, 1); G.text(c, "Aynı Wi-Fi'da kamerayla okut", 1036, 582, 19, false, G.MUTED, 1); }
    }
    public boolean key(int k) {
        if (racing && !over) return true;
        if (over) { if (k == OK && (fix > 0 || System.nanoTime() - overAt > 1500000000L)) start(); return true; }
        if (k == LEFT) col = 0; else if (k == RIGHT) col = 1; else if (k == OK) { mode = col + 1; if (mode == 2 && pads == 0) { host.act("toast", "İki kişilik yarış için en az bir telefon okut"); return true; } start(); }
        return true;
    }
    public boolean back() { if (racing) { racing = over = false; col = mode - 1; return true; } return false; }
}
