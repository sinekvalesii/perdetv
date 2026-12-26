package com.selcukyus.perde.ui;
import android.graphics.Canvas;

public final class PlayerScreen extends Screen {
    public String title = "", sub = ""; public int pos, dur, buffered; public boolean paused, loading = true, bar = true, ready; public String flash; /** Canli kanal */ public boolean live;
    public PlayerScreen(Host h) { host = h; }
    public boolean opaque() { return false; }
    static String time(int ms) {
        int s = Math.max(0, ms / 1000), h = s / 3600, m = s / 60 % 60; s %= 60;
        return (h > 0 ? h + ":" + (m < 10 ? "0" : "") : "") + m + ":" + (s < 10 ? "0" : "") + s;
    }
    public void draw(Canvas c) {
        String mid = flash != null ? flash : loading ? "Yükleniyor…" : paused ? "Duraklatıldı" : null;
        if (mid != null) {
            float w = G.width(mid, 34, true) / 2 + 34;
            G.rect(c, 640 - w, 318, 640 + w, 394, 38, (G.BG & 0xFFFFFF) | 0xD9000000); G.text(c, mid, 640, 368, 34, true, G.TEXT, 1);
        }
        if (!bar && !paused) return;
        G.veil(c, 470);
        G.text(c, G.fit(title, 28, true, 1000), 64, 598, 28, true, G.TEXT, 0);
        G.rect(c, 64, 624, 1216, 632, 4, 0x55FFFFFF);
        if (dur > 0) {
            G.rect(c, 64, 624, 64 + 1152f * Math.min(100, buffered) / 100, 632, 4, 0x66FFFFFF);
            float x = 64 + 1152f * Math.min(pos, dur) / dur;
            G.rect(c, 64, 624, Math.max(72, x), 632, 4, G.TEXT); G.rect(c, x - 10, 618, x + 10, 638, 10, G.TEXT);
        }
        G.text(c, dur > 0 ? time(pos) + " / " + time(dur) : "Canlı yayın", 64, 674, 22, false, G.TEXT, 0);
        G.text(c, live ? "CH veya Yukarı/Aşağı: kanal değiştir   •   EXIT: kanal listesi" : "ENTER: duraklat   •   Sol/Sağ: 10 sn   •   EXIT: sayfaya dön", 1216, 674, 20, false, G.MUTED, 2);
    }
    public boolean key(int k) {
        if (live && (k == UP || k == DOWN)) host.act("zap", k == UP ? 1 : -1);
        else if (live && k != OK) host.act("pBar", null);
        else if (k == OK) host.act("pToggle", null);
        else if (k == LEFT) host.act("pSeek", -10000); else if (k == RIGHT) host.act("pSeek", 10000);
        else host.act("pBar", null);
        return true;
    }
    public boolean press(float x, float y, int k) { return key(OK); }
}
