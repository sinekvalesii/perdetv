package com.selcukyus.perde.ui;
import android.graphics.Canvas;

public final class PhoneScreen extends Screen {
    private final String url; private final boolean[][] qr; public boolean linked;
    public PhoneScreen(Host h, String url) { host = h; this.url = url; qr = url == null ? null : Qr.encode(url); }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Telefonun kumanda olsun", 64, 108, 44, true, G.TEXT, 0);
        if (qr == null) G.wrap(c, "TV bir ağa bağlı görünmüyor. Wi-Fi veya kablo bağlantısını kontrol edip yeniden aç.", 64, 180, 26, G.MUTED, 900, 38);
        else {
            G.rect(c, 64, 160, 464, 560, 20, 0xFFFFFFFF); float s = 12, o = 64 + (400 - 29 * s) / 2, p = 160 + (400 - 29 * s) / 2;
            for (int y = 0; y < 29; y++) for (int x = 0; x < 29; ) { if (!qr[y][x]) { x++; continue; } int e = x; while (e < 29 && qr[y][e]) e++; G.rect(c, o + x * s, p + y * s, o + e * s, p + y * s + s, 0, 0xFF000000); x = e; }
            String[] t = {"Telefonu TV ile aynı Wi-Fi ağına bağla.", "Kamerayı aç ve bu kareyi okut.", "Yazıyı telefondan yaz, imleci parmağınla gezdir."};
            for (int i = 0; i < 3; i++) { G.text(c, String.valueOf(i + 1), 520, 206 + i * 62, 30, true, G.ACCENT, 0); G.text(c, t[i], 560, 205 + i * 62, 26, false, G.TEXT, 0); }
            G.text(c, linked ? "Telefon bağlandı" : "Telefon bekleniyor…", 520, 424, 28, true, linked ? G.ACCENT : G.MUTED, 0);
            G.text(c, "Kamera okumazsa tarayıcıya yaz:", 520, 490, 21, false, G.MUTED, 0); G.text(c, url.replace("http://", ""), 520, 524, 25, true, G.TEXT, 0);
        }
        boolean f = hit(64, 596, 220, 664, 0, 0); G.rect(c, 64, 596, 220, 664, 20, f ? G.FOCUS : G.SURF); G.text(c, "Tamam", 142, 639, 26, true, f ? G.ONFOCUS : G.TEXT, 1);
        f = hit(238, 596, 530, 664, 0, 1); G.rect(c, 238, 596, 530, 664, 20, f ? G.FOCUS : G.SURF); G.text(c, "Bağlantıyı kapat", 384, 639, 26, true, f ? G.ONFOCUS : G.TEXT, 1);
    }
    public boolean key(int k) { if (k == LEFT) col = 0; else if (k == RIGHT) col = 1; else if (k == OK || k == HOLD) host.act(col == 0 ? "close" : "phoneOff", null); return true; }
}
