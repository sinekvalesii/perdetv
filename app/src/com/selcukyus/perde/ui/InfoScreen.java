package com.selcukyus.perde.ui;
import android.graphics.Canvas;

/** Kumanda rehberi ve hata ekranlari. */
public final class InfoScreen extends Screen {
    /** Kumanda tusu teshisi icin. */
    public static int lastKey;
    private final String title, body; private final String[][] rows, buttons;
    public InfoScreen(Host h, String title, String body, String[][] rows, String[][] buttons) {
        host = h; this.title = title; this.body = body; this.rows = rows; this.buttons = buttons;
    }
    public static InfoScreen guide(Host h) {
        return new InfoScreen(h, "Kumandayla kullanım", null, new String[][]{
            {"Oklar", "İmleci gezdirir. Ekranın kenarında sayfayı kaydırır."}, {"ENTER", "Tıklar. Yazı kutusunda klavyeyi açar."},
            {"MENU", "Menüyü açar. ENTER'a basılı tutmak da aynı işi görür."}, {"EXIT", "Geri döner. Basılı tutunca ana ekrana gider."},
            {"CH", "Sayfayı hızlı kaydırır. Canlı TV'de kanal değiştirir."}, {"Renkli tuşlar", "Kırmızı: ana ekran   Yeşil: arama   Sarı: hafif oynatıcı   Mavi: menü"},
            {"Oynatma tuşları", "Videoyu ve radyoyu duraklatır, ileri geri sarar."},
            {"Telefon", "Ana ekrandaki Telefon düğmesiyle telefonun kumanda ve klavye olur."}},
            new String[][]{{"close", "Anladım"}});
    }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, title, 64, 108, 44, true, G.TEXT, 0); float y = 170;
        if (body != null) { G.wrap(c, body, 64, y, 26, G.MUTED, 1080, 38); y += 170; }
        if (rows != null) for (String[] r : rows) {
            G.text(c, r[0], 64, y + 34, 24, true, G.ACCENT, 0); G.text(c, r[1], 300, y + 34, 23, false, G.TEXT, 0); y += 51;
        }
        if (rows != null && lastKey > 0) G.text(c, L.f("Son basılan tuşun kodu: %d", lastKey), 1216, 634, 20, false, G.MUTED, 2);
        float x = 64;
        for (int i = 0; i < buttons.length; i++) {
            float w = G.width(buttons[i][1], 26, true) + 64; boolean f = hit(x, 590, x + w, 660, 0, i);
            G.rect(c, x, 590, x + w, 660, 20, f ? G.FOCUS : G.SURF); G.text(c, buttons[i][1], x + w / 2, 634, 26, true, f ? G.ONFOCUS : G.TEXT, 1); x += w + 18;
        }
    }
    public boolean key(int k) {
        if (k == LEFT && col > 0) col--; else if (k == RIGHT && col < buttons.length - 1) col++;
        else if (k == OK || k == HOLD) host.act(buttons[col][0], null);
        return true;
    }
}
