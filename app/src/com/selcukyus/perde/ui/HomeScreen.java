package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.List;

public final class HomeScreen extends Screen {
    private final List<Site> sites, recent;
    private int scrollS, scrollR;
    public String clock = "", date = "", playing, update; public boolean updating; public int net = -1, bt;
    /** Silinemeyen site. */
    public static final String PIN = "https://sinekvalesii.github.io/selcukyus/";
    private static final String[][] TOP = {{"search", "Ara"}, {"voice", "Sesli"}, {"livetv", "Canlı TV"}, {"radio", "Radyo"}, {"game", "Oyun"}, {"phone", "Telefon"}, {"apps", "Uygulamalar"}, {"settings", "Ayarlar"}};
    private static final float TW = 267, TH = 150, TG = 28, RW = 372, RH = 94;

    /** Site logosu; cizilemezse kutu yalnizca yaziyla gosterilir. */
    public interface Logos { boolean draw(Canvas c, Site s, float cx, float cy, float size); }
    public Logos logos;

    public HomeScreen(Host h, List<Site> sites, List<Site> recent) { host = h; this.sites = sites; this.recent = recent; row = 1; }

    private static final int[] DEEP = {0xFF1F5FBF, 0xFF0E7A5F, 0xFF8A3FA0, 0xFFB4531A, 0xFF3F5272, 0xFF1B7A93};
    private static int deep(Site s) {
        if (s.url.startsWith("https://www.youtube.com")) return 0xFFC0261C; if (s.url.equals(PIN)) return 0xFF1F5FBF; if (s.url.equals("app:youtube")) return 0xFF55555E; if (s.url.startsWith("app:")) return s.tint;
        return DEEP[(s.sub.hashCode() & 0x7fffffff) % DEEP.length];
    }
    public int at() { return col; }
    private int count(int r) { return r == 0 ? TOP.length : r == 1 ? sites.size() + 1 : r == 3 ? (update != null ? 2 : 1) : recent.isEmpty() ? 0 : recent.size() + 1; }

    public void draw(Canvas c) {
        clearHits();
        if (row == 2 && recent.isEmpty()) row = 1;
        col = Math.max(0, Math.min(col, count(row) - 1));
        G.curtain(c);
        G.text(c, "Perde TV", 64, 78, 32, true, G.TEXT, 0);
        G.text(c, clock, 1216, 66, 29, true, G.TEXT, 2); G.text(c, date, 1216, 94, 17, false, G.MUTED, 2);
        float ix = 1216 - G.width(clock, 29, true) - 46; Icons.net(c, net, ix, 43); if (bt > 0) Icons.bt(c, bt, ix - 28, 43);

        // ust cubuk
        float[] w = new float[TOP.length]; float sum = 12; for (int i = 0; i < w.length; i++) { w[i] = G.width(TOP[i][1], 19, true) + 30; sum += w[i]; }
        float bx = 638 - sum / 2; G.rect(c, bx, 38, bx + sum, 98, 30, G.SURF); bx += 6;
        for (int i = 0; i < w.length; i++) {
            boolean f = hit(bx, 44, bx + w[i], 92, 0, i);
            if (f) G.rect(c, bx, 44, bx + w[i], 92, 24, G.FOCUS);
            G.text(c, TOP[i][1], bx + w[i] / 2, 74.5f, 19, true, f ? G.ONFOCUS : G.TEXT, 1); bx += w[i];
        }

        G.text(c, "Siteler", 64, 172, 26, true, G.TEXT, 0);
        if (row == 1) { if (col < scrollS) scrollS = col; if (col > scrollS + 3) scrollS = col - 3; }
        scrollS = Math.max(0, Math.min(scrollS, count(1) - 4));
        int last = Math.min(count(1), scrollS + 5);
        for (int pass = 0; pass < 2; pass++) for (int i = scrollS; i < last; i++) {
            boolean f = row == 1 && col == i; if (f != (pass == 1)) continue; // odaktaki en ustte
            float x = 64 + (i - scrollS) * (TW + TG), y = 200, e = f ? 9 : 0; hit(x, y, x + TW, y + TH, 1, i);
            boolean add = i == sites.size(); Site s = add ? null : sites.get(i);
            if (f) G.rect(c, x - e - 5, y - e - 5, x + TW + e + 5, y + TH + e + 5, 29, G.FOCUS);
            G.rect(c, x - e, y - e, x + TW + e, y + TH + e, 24, add ? G.SURF : G.dim(deep(s), f ? 1 : .86f));
            boolean lg = !add && !s.url.equals(PIN) && logos != null && logos.draw(c, s, x + TW / 2, y + 58 - e * .3f, 80 + e);
            if (lg) G.text(c, G.fit(s.title, 24, true, TW - 36), x + TW / 2, y + TH - 22 + e * .5f, 24, true, 0xFFFFFFFF, 1);
            else G.text(c, add ? "+" : G.fit(s.title, 30, true, TW - 36), x + TW / 2, y + TH / 2 + (add ? 20 : 11), add ? 60 : 30, true, 0xFFFFFFFF, 1);
            G.text(c, G.fit(add ? "Site ekle" : s.sub, 19, f, TW), x + TW / 2, y + TH + (f ? 42 : 32), 19, f, f ? G.TEXT : G.MUTED, 1);
        }

        G.text(c, "Son açılanlar", 64, 468, 26, true, G.TEXT, 0);
        if (recent.isEmpty()) {
            G.text(c, "Açtığın sayfalar burada listelenir.", 64, 512, 21, false, G.MUTED, 0);
        } else {
            if (row == 2) { if (col < scrollR) scrollR = col; if (col > scrollR + 2) scrollR = col - 2; }
            scrollR = Math.max(0, Math.min(scrollR, count(2) - 3));
            for (int i = scrollR; i < count(2) && i < scrollR + 4; i++) {
                float x = 64 + (i - scrollR) * (RW + 18), y = 494, e;
                boolean f = hit(x, y, x + RW, y + RH, 2, i); e = f ? 5 : 0;
                G.rect(c, x - e, y - e, x + RW + e, y + RH + e, 20, f ? G.FOCUS : G.SURF);
                boolean clr = i == recent.size(); Site s = clr ? null : recent.get(i);
                G.text(c, clr ? "Geçmişi temizle" : G.fit(s.title, 22, true, RW - 48), x + 24, y + 42, 22, true, f ? G.ONFOCUS : clr ? G.ACCENT : G.TEXT, 0);
                G.text(c, clr ? L.f("%d kayıt silinir", recent.size()) : G.fit(s.sub, 18, false, RW - 48), x + 24, y + 70, 18, false, f ? G.ONFOCUS2 : G.MUTED, 0);
            }
        }
        boolean up = update != null; float tx = 64;
        if (up) {
            String ul = updating ? L.t("Güncelleniyor…") : L.f("Güncelle: Perde TV %s", update); float uw = G.width(ul, 18, true) + 40; boolean uf = hit(64, 644, 64 + uw, 692, 3, 0);
            G.rect(c, 64, 644, 64 + uw, 692, 24, uf ? G.FOCUS : G.ACCENT); G.text(c, ul, 64 + uw / 2, 674, 18, true, uf ? G.ONFOCUS : 0xFFFFFFFF, 1); tx = 64 + uw + 24;
        }
        String tip = row == 3 && up && col == 0 ? "ENTER: yeni sürümü indir ve kur" : row == 3 ? "ENTER: yapımcının sitesini aç" : row == 1 && col < sites.size() && row == 1 && col < sites.size() ? "ENTER: aç   •   ENTER basılı: taşı veya kaldır" : row == 2 && col < recent.size() ? "ENTER: aç   •   ENTER basılı: listeden sil" : "EXIT basılı: her yerden ana ekrana döner";
        if (playing != null) tip = L.f("Çalıyor: %s   •   Durdur tuşu kapatır", playing);
        G.text(c, G.fit(tip, 18, false, 1040 - tx), tx, 674, 18, false, G.MUTED, 0);
        float mw = G.width("selcukyus", 18, true) + 36; boolean m = hit(1216 - mw, 644, 1216, 692, 3, up ? 1 : 0);
        G.rect(c, 1216 - mw, 644, 1216, 692, 24, m ? G.FOCUS : G.SURF); G.text(c, "selcukyus", 1216 - mw / 2, 674, 18, true, m ? G.ONFOCUS : G.TEXT, 1);
    }

    public void focusSite(int i) { row = 1; col = i; }

    public boolean key(int k) {
        int n = count(row);
        switch (k) {
            case LEFT: if (col > 0) col--; else if (row > 0) col = n - 1; return true;
            case RIGHT: if (col < n - 1) col++; else if (row > 0) col = 0; return true;
            case UP: if (row == 3) { row = recent.isEmpty() ? 1 : 2; col = row == 1 ? scrollS : scrollR; } else if (row > 0) { row--; col = row == 0 ? 0 : scrollS; } return true;
            case DOWN: if (row == 0) { row = 1; col = scrollS; } else if (row == 1 && !recent.isEmpty()) { row = 2; col = scrollR; } else { row = 3; col = 0; } return true;
            case OK:
                if (row == 0) host.act(TOP[col][0], null);
                else if (row == 3) { if (update != null && col == 0) host.act("update", null); else host.act("open", PIN); }
                else if (row == 1) { if (col == sites.size()) host.act("addSite", null); else host.act("open", sites.get(col).url); }
                else if (col == recent.size()) host.act("askClearHist", null); else host.act("open", recent.get(col).url);
                return true;
            case HOLD:
                if (row == 1 && col < sites.size()) host.act("askRemoveSite", sites.get(col));
                else if (row == 2 && col < recent.size()) host.act("removeRecent", recent.get(col));
                else return key(OK);
                return true;
        }
        return false;
    }
}
