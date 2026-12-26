package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Canli TV kanal listesi. Site: title, url=resmi yayin sayfasi, sub=grup, tint=kanal no */
public final class LiveScreen extends Screen {
    public static final String[] TABS = {"Tümü", "Favoriler", "Listem", "Ulusal", "Haber", "Spor", "Çocuk", "Belgesel ve müzik"};
    private final List<Site> all, favs; private List<Site> cur; private int tab, top;
    public LiveScreen(Host h, List<Site> all, List<Site> favs, int last) {
        host = h; this.all = all; this.favs = favs; filter(); int i = Math.max(0, Math.min(last, all.size() - 1)); row = 1 + i / 4; col = i % 4;
    }
    private void filter() {
        cur = new ArrayList<Site>(); top = 0;
        for (Site s : all) if (tab == 0 || (tab == 1 ? fav(s) : s.sub.equals(TABS[tab]))) cur.add(s);
    }
    /** Kanal listesi degisti (kendi listesi eklendi ya da kaldirildi). */
    public void refresh() { filter(); row = 0; col = tab; }
    private boolean fav(Site s) { for (Site f : favs) if (f.url.equals(s.url)) return true; return false; }
    private int n() { return row == 0 ? TABS.length + 1 : Math.min(4, cur.size() - (row - 1) * 4); }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Canlı TV", 64, 84, 46, true, G.TEXT, 0);
        float x = 64;
        for (int i = 0; i < TABS.length; i++) {
            float w = G.width(TABS[i], 19, true) + 30; boolean f = hit(x, 112, x + w, 164, 0, i);
            G.rect(c, x, 112, x + w, 164, 26, f ? G.FOCUS : i == tab ? G.HIGH : G.SURF); G.text(c, TABS[i], x + w / 2, 144.5f, 19, true, f ? G.ONFOCUS : G.TEXT, 1); x += w + 8;
        }
        { float w = G.width("Uydu kanalları", 19, true) + 30; boolean f = hit(1216 - w, 112, 1216, 164, 0, TABS.length); G.rect(c, 1216 - w, 112, 1216, 164, 26, f ? G.FOCUS : 0xFF1F5FBF); G.text(c, "Uydu kanalları", 1216 - w / 2, 144.5f, 19, true, f ? G.ONFOCUS : 0xFFFFFFFF, 1); }
        if (cur.isEmpty()) G.text(c, tab == 2 ? "Kendi M3U ya da Xtream listeni eklemek için ENTER'a bas" : "Bir kanalın üzerinde ENTER'a basılı tut, buraya eklensin.", 64, 230, 24, false, G.MUTED, 0);
        if (row > 0) { if (row - 1 < top) top = row - 1; if (row - 1 > top + 3) top = row - 4; }
        for (int r = top; r < top + 4; r++) for (int k = 0; k < 4; k++) {
            int i = r * 4 + k; if (i >= cur.size()) break;
            float l = 64 + k * 291, t = 194 + (r - top) * 114; Site s = cur.get(i); boolean f = hit(l, t, l + 279, t + 100, r + 1, k);
            G.rect(c, l, t, l + 279, t + 100, 20, f ? G.FOCUS : G.SURF);
            G.text(c, String.valueOf(s.tint), l + 20, t + 59, 21, false, f ? G.ONFOCUS2 : G.MUTED, 0);
            G.text(c, G.fit(s.title, 25, true, fav(s) ? 178 : 200), l + 62, t + 60, 25, true, f ? G.ONFOCUS : G.TEXT, 0);
            if (fav(s)) G.rect(c, l + 249, t + 45, l + 261, t + 57, 6, f ? G.ONFOCUS : G.ACCENT);
        }
        G.text(c, row == 0 && col == TABS.length ? "ENTER: çanak antendeki kanalları aç   •   ENTER basılı: başka uygulama seç" : "ENTER: izle   •   ENTER basılı: favori   •   Kanal numarasını da tuşlayabilirsin", 64, 674, 18, false, G.MUTED, 0);
        G.text(c, tab == 2 ? "Senin eklediğin liste" : "Kanalların kendi resmi yayınları", 1216, 674, 18, false, G.MUTED, 2);
    }
    public boolean holdable() { return true; }
    public boolean key(int k) {
        int rows = (cur.size() + 3) / 4;
        if (k == LEFT) { if (col > 0) col--; } else if (k == RIGHT) { if (col < n() - 1) col++; }
        else if (k == UP) { if (row > 0) { row--; if (row == 0) col = tab; } }
        else if (k == DOWN) { if (row < rows) { if (row == 0) col = 0; row++; col = Math.min(col, n() - 1); } }
        else if (row == 0 && col == TABS.length) host.act(k == HOLD ? "satPick" : "sat", null);
        else if (row == 0) { tab = col; filter(); if (tab == 2 && cur.isEmpty()) host.act("tvlist", null); }
        else {
            Site s = cur.get((row - 1) * 4 + col);
            if (k == OK) host.act("live", s.tint);
            else { host.act("liveFav", s); if (tab == 1) { filter(); if (cur.isEmpty()) { row = 0; col = 1; } else { row = 1; col = 0; } } }
        }
        return true;
    }
}
