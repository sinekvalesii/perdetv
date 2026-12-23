package com.selcukyus.perde.ui;
import android.graphics.Canvas;

/** Dil secimi: yalnizca bayraklar. */
public final class LangScreen extends Screen {
    public LangScreen(Host h) { host = h; col = L.en ? 1 : 0; }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c);
        for (int i = 0; i < 2; i++) {
            float x = 208 + i * 474, y = 230, w = 390, h = 260; boolean f = hit(x, y, x + w, y + h, 0, i);
            if (f) G.rect(c, x - 14, y - 14, x + w + 14, y + h + 14, 20, G.FOCUS);
            Icons.flag(c, i == 1, x, y, h);
        }
    }
    public boolean key(int k) { if (k == LEFT) col = 0; else if (k == RIGHT) col = 1; else if (k == OK || k == HOLD) host.act("lang", col == 1 ? "en" : "tr"); return true; }
}
