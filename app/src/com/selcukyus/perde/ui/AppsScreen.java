package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Yuklu uygulamalar. Site: title=ad, url=paket, sub=aciklama, tint: 1 sonradan yuklenen, 0 fabrika. */
public final class AppsScreen extends Screen {
    private static final String[] TABS = {"Yüklediklerim", "Fabrika uygulamaları"};
    private List<Site> all, cur; private int tab, top; private String space; private boolean ready;
    public AppsScreen(Host h, List<Site> l, String space) { host = h; this.space = space; set(l); if (!cur.isEmpty()) { row = 1; ready = true; } }
    public void load(List<Site> l, String space) { boolean first = !ready; ready = true; this.space = space; set(l); if (first && row == 0 && !cur.isEmpty()) { row = 1; col = 0; } }
    public void set(List<Site> l) { all = l; filter(); int rows = (cur.size() + 2) / 3; if (row > rows) row = rows; if (row > 0) col = Math.min(col, n() - 1); }
    private void filter() { cur = new ArrayList<Site>(); for (Site s : all) if ((s.tint == 1) == (tab == 0)) cur.add(s); }
    private int n() { return row == 0 ? 2 : Math.min(3, cur.size() - (row - 1) * 3); }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Uygulamalar", 64, 84, 46, true, G.TEXT, 0); G.text(c, space, 1216, 82, 24, false, G.MUTED, 2);
        float x = 64;
        for (int i = 0; i < 2; i++) {
            float w = G.width(TABS[i], 23, true) + 48; boolean f = hit(x, 112, x + w, 166, 0, i);
            G.rect(c, x, 112, x + w, 166, 27, f ? G.FOCUS : i == tab ? G.HIGH : G.SURF); G.text(c, TABS[i], x + w / 2, 147, 23, true, f ? G.ONFOCUS : G.TEXT, 1); x += w + 12;
        }
        if (cur.isEmpty()) G.text(c, ready ? "Bu bölümde uygulama yok." : "Uygulamalar listeleniyor…", 64, 230, 24, false, G.MUTED, 0);
        if (row == 0) top = 0; else { if (row - 1 < top) top = row - 1; if (row - 1 > top + 3) top = row - 4; }
        for (int r = top; r < top + 4; r++) for (int k = 0; k < 3; k++) {
            int i = r * 3 + k; if (i >= cur.size()) break;
            float l = 64 + k * 390, t = 192 + (r - top) * 100; Site s = cur.get(i); boolean f = hit(l, t, l + 372, t + 88, r + 1, k);
            G.rect(c, l, t, l + 372, t + 88, 20, f ? G.FOCUS : G.SURF);
            G.text(c, G.fit(s.title, 23, true, 330), l + 22, t + 38, 23, true, f ? G.ONFOCUS : G.TEXT, 0);
            G.text(c, G.fit(s.sub, 18, false, 330), l + 22, t + 66, 18, false, f ? G.ONFOCUS2 : G.MUTED, 0);
        }
        G.text(c, tab == 0 ? "ENTER: aç veya kaldır" : "Fabrika uygulamaları silinemez, çoğu devre dışı bırakılabilir.", 64, 672, 20, false, G.MUTED, 0);
        G.text(c, L.f("%d uygulama", cur.size()), 1216, 672, 20, false, G.MUTED, 2);
    }
    public boolean key(int k) {
        int rows = (cur.size() + 2) / 3;
        if (k == LEFT) { if (col > 0) col--; } else if (k == RIGHT) { if (col < n() - 1) col++; }
        else if (k == UP) { if (row > 0) { row--; if (row == 0) col = tab; } }
        else if (k == DOWN) { if (row < rows) { if (row == 0) col = 0; row++; col = Math.min(col, n() - 1); } }
        else if (row == 0) { tab = col; filter(); } else host.act("app", cur.get((row - 1) * 3 + col));
        return true;
    }
}
