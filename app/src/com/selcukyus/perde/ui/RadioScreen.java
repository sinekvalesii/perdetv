package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

public final class RadioScreen extends Screen {
    private static final String[] TABS = {"Popüler", "Favoriler", "Spor ve haber", "Türkü ve arabesk", "Yabancı"};
    private static final String[] MATCH = {null, null, "spor|haber|news|sport|talk|ntv|cnn|radyo 1", "türkü|turku|arabesk|damar|sanat|folk|halk|anadolu|nostalji", "rock|jazz|caz|dance|fm 100|metro|power|joy|fenomen|classic|klasik|house|electro|foreign|yabancı"};
    private static final Locale TR = new Locale("tr");
    private final List<Site> favs; private List<Site> all = new ArrayList<Site>(), cur = new ArrayList<Site>();
    private int tab, top; public String status = "Radyolar yükleniyor…", playing, state = "";
    public RadioScreen(Host h, List<Site> favs) { host = h; this.favs = favs; filter(); }
    public void load(List<Site> l) { all = l; status = null; filter(); if (row == 0 && !cur.isEmpty()) { row = 1; col = 0; } }
    private void filter() {
        cur = new ArrayList<Site>();
        if (tab == 1) cur.addAll(favs);
        else for (Site s : all) if (MATCH[tab] == null || java.util.regex.Pattern.compile(MATCH[tab]).matcher((s.title + " " + s.sub).toLowerCase(TR)).find()) cur.add(s);
        top = 0;
    }
    private boolean fav(String url) { for (Site s : favs) if (s.url.equals(url)) return true; return false; }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Radyo", 64, 84, 46, true, G.TEXT, 0);
        float x = 64;
        for (int i = 0; i < TABS.length; i++) {
            float w = G.width(TABS[i], 23, true) + 48; boolean f = hit(x, 112, x + w, 166, 0, i);
            G.rect(c, x, 112, x + w, 166, 27, f ? G.FOCUS : i == tab ? G.HIGH : G.SURF); G.text(c, TABS[i], x + w / 2, 147, 23, true, f ? G.ONFOCUS : G.TEXT, 1); x += w + 12;
        }
        if (cur.isEmpty()) G.text(c, status != null && tab != 1 ? status : tab == 1 ? "Bir radyonun üzerinde ENTER'a basılı tut, buraya eklensin." : "Bu grupta radyo bulunamadı.", 64, 230, 24, false, G.MUTED, 0);
        if (row > 0) { if (row - 1 < top) top = row - 1; if (row - 1 > top + 3) top = row - 4; }
        for (int r = top; r < top + 4; r++) for (int k = 0; k < 3; k++) {
            int i = r * 3 + k; if (i >= cur.size()) break;
            float l = 64 + k * 390, t = 192 + (r - top) * 100; Site s = cur.get(i); boolean f = hit(l, t, l + 372, t + 88, r + 1, k), on = s.url.equals(playingUrl);
            G.rect(c, l, t, l + 372, t + 88, 20, f ? G.FOCUS : on ? G.HIGH : G.SURF);
            G.text(c, G.fit(s.title, 23, true, fav(s.url) ? 296 : 330), l + 22, t + 38, 23, true, f ? G.ONFOCUS : G.TEXT, 0);
            G.text(c, G.fit(on ? state : s.sub, 18, false, 330), l + 22, t + 66, 18, false, f ? G.ONFOCUS2 : on ? G.ACCENT : G.MUTED, 0);
            if (fav(s.url)) G.rect(c, l + 338, t + 22, l + 350, t + 34, 6, f ? G.ONFOCUS : G.ACCENT);
        }
        G.text(c, G.fit(playing == null ? "ENTER: çal   •   ENTER basılı: favori" : L.f("Çalıyor: %s", playing), 20, false, 800), 64, 672, 20, false, playing == null ? G.MUTED : G.TEXT, 0);
        G.text(c, "İstasyon listesi: radio-browser.info", 1216, 672, 18, false, G.MUTED, 2);
    }
    public String playingUrl = "";
    public boolean holdable() { return true; }
    public boolean key(int k) {
        int rows = (cur.size() + 2) / 3, n = row == 0 ? TABS.length : Math.min(3, cur.size() - (row - 1) * 3);
        switch (k) {
            case LEFT: if (col > 0) col--; return true;
            case RIGHT: if (col < n - 1) col++; return true;
            case UP: if (row > 0) { row--; if (row == 0) col = tab; } return true;
            case DOWN: if (row < rows) { if (row == 0) col = 0; row++; col = Math.min(col, Math.min(3, cur.size() - (row - 1) * 3) - 1); } return true;
            case OK: case HOLD:
                if (row == 0) { tab = col; filter(); return true; }
                int i = (row - 1) * 3 + col; if (i >= cur.size()) return true;
                Site s = cur.get(i);
                if (k == OK) host.act("radioPlay", s); else { host.act("radioFav", s); if (tab == 1) { filter(); if (cur.isEmpty()) { row = 0; col = 1; } else { row = 1; col = 0; } } }
                return true;
        }
        return false;
    }
}
