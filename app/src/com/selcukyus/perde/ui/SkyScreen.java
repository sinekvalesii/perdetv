package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.text.SimpleDateFormat;
import java.util.*;

/** Radyo calarken gece gokyuzu ve saat. Herhangi bir tus kapatir. */
public final class SkyScreen extends Screen {
    private final float[] x = new float[90], y = new float[90], r = new float[90], p = new float[90]; private int t; private final Random rnd = new Random();
    private float mx, my; private int mt = -1; public String playing;
    public SkyScreen(Host h, String playing) {
        host = h; this.playing = playing;
        for (int i = 0; i < x.length; i++) { x[i] = rnd.nextFloat() * 1280; y[i] = rnd.nextFloat() * 720; r[i] = .8f + rnd.nextFloat() * rnd.nextFloat() * 2.6f; p[i] = rnd.nextFloat() * 6.28f; }
    }
    public int every() { return 80; }
    public void tick() { t++; if (mt < 0 && rnd.nextInt(150) == 0) { mt = 0; mx = 200 + rnd.nextFloat() * 900; my = rnd.nextFloat() * 200; } else if (mt >= 0 && ++mt > 14) mt = -1; }
    public void draw(Canvas c) {
        G.rect(c, 0, 0, 1280, 720, 0, 0xFF05070F);
        for (int i = 0; i < x.length; i++) {
            int a = (int) (150 + 100 * Math.sin(p[i] + t * .06f * (1 + i % 3)));
            float q = (x[i] + t * .12f * r[i]) % 1280; G.rect(c, q - r[i], y[i] - r[i], q + r[i], y[i] + r[i], r[i], (a << 24) | (i % 7 == 0 ? 0xFFD9A8 : 0xE8EEFF));
        }
        if (mt >= 0) for (int i = 0; i < 9; i++) { float q = mt * 24 - i * 9; if (q >= 0) G.rect(c, mx + q, my + q * .5f, mx + q + 4, my + q * .5f + 4, 2, ((230 - i * 25) << 24) | 0xFFFFFF); }
        Locale tr = L.loc(); Date d = new Date();
        // ekran yanmasina karsi saat yavasca gezinir
        float ox = (float) Math.sin(t * .002) * 60, oy = (float) Math.cos(t * .0027) * 30;
        G.text(c, new SimpleDateFormat("HH:mm", tr).format(d), 640 + ox, 372 + oy, 170, true, G.TEXT, 1);
        G.text(c, new SimpleDateFormat("d MMMM EEEE", tr).format(d), 640 + ox, 430 + oy, 30, false, 0xFFA9B1C9, 1);
        if (playing != null) G.text(c, G.fit(playing, 24, true, 900), 640 + ox, 500 + oy, 24, true, G.ACCENT, 1);
    }
    public boolean key(int k) { host.act("close", null); return true; }
    public boolean click(float a, float b) { return key(OK); }
}
