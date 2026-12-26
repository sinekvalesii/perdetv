package com.selcukyus.perde.ui;
import android.graphics.Canvas;

/** Kanal acilirken gosterilen sade ekran. */
public final class TuneScreen extends Screen {
    private final Site ch;
    public TuneScreen(Host h, Site ch) { host = h; this.ch = ch; }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c);
        G.text(c, String.valueOf(ch.tint), 640, 270, 30, false, G.MUTED, 1); G.text(c, ch.title, 640, 366, 76, true, G.TEXT, 1);
        G.text(c, "Yayın açılıyor…", 640, 424, 25, false, G.MUTED, 1);
        G.text(c, "CH veya Yukarı/Aşağı: kanal değiştir   •   EXIT: kanal listesi", 640, 674, 18, false, G.MUTED, 1);
    }
    public boolean wheel(int d, float x, float y) { return false; }
    public boolean key(int k) { if (k == UP || k == DOWN) host.act("zap", k == UP ? 1 : -1); return true; }
}
