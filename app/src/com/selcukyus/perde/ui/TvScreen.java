package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Televizyonun kendi ayarlarina kisayollar. Site: title, url=komut, sub */
public final class TvScreen extends Screen {
    private List<Site> l; private final String info;
    public TvScreen(Host h, List<Site> l, String info) { host = h; this.l = l; this.info = info; }
    public void set(List<Site> n) { l = n; }
    private int n() { return Math.min(3, l.size() - row * 3); }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Televizyon", 64, 84, 46, true, G.TEXT, 0); G.text(c, G.fit(info, 21, false, 1140), 64, 124, 21, false, G.MUTED, 0);
        boolean dar = l.size() > 12; float h = dar ? 90 : 100, d = dar ? 0 : 5; // 5 satir da sigsin
        for (int i = 0; i < l.size(); i++) {
            float x = 64 + i % 3 * 390, y = (dar ? 150 : 164) + i / 3 * (h + (dar ? 10 : 14)); Site s = l.get(i); boolean f = hit(x, y, x + 372, y + h, i / 3, i % 3);
            G.rect(c, x, y, x + 372, y + h, 20, f ? G.FOCUS : G.SURF);
            G.text(c, G.fit(s.title, 23, true, 328), x + 22, y + 38 + d, 23, true, f ? G.ONFOCUS : G.TEXT, 0);
            G.text(c, G.fit(s.sub, 18, false, 328), x + 22, y + 67 + d, 18, false, f ? G.ONFOCUS2 : G.MUTED, 0);
        }
        G.text(c, "Android sürümünü yalnızca üreticinin yayınladığı güncelleme değiştirebilir.", 64, 684, 18, false, G.MUTED, 0);
    }
    public boolean key(int k) {
        int rows = (l.size() + 2) / 3;
        if (k == LEFT) { if (col > 0) col--; } else if (k == RIGHT) { if (col < n() - 1) col++; }
        else if (k == UP) { if (row > 0) row--; } else if (k == DOWN) { if (row < rows - 1) { row++; col = Math.min(col, n() - 1); } }
        else host.act("tvset", l.get(row * 3 + col).url);
        return true;
    }
}
