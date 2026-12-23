package com.selcukyus.perde.ui;
import android.graphics.Canvas;

public final class GamesScreen extends Screen {
    private static final String[] ID = {"race", "brick", "snake", "memory", "number"}, N = {"Gaz Kesme", "Tuğla Kırma", "Mısır Avı", "Hafıza Kartları", "Sayı Bulmaca"}; private static final int[] C = {0xFF7A3354, 0xFF1F5FBF, 0xFFB4531A, 0xFF8A3FA0, 0xFF0E7A5F};
    private final int[] best; public GamesScreen(Host h, int[] best) { host = h; this.best = best; }
    public void set(String id, int v) { for (int i = 0; i < 5; i++) if (ID[i].equals(id)) best[i] = v; }
    private int idx() { return row == 0 ? col : 2 + col; }
    public void draw(Canvas c) {
        clearHits(); G.curtain(c); G.text(c, "Oyunlar", 64, 92, 44, true, G.TEXT, 0);
        for (int p = 0; p < 2; p++) for (int i = 0; i < 5; i++) {
            boolean f = idx() == i; if (f != (p == 1)) continue;
            float x = i == 0 ? 64 : i == 1 ? 844 : 64 + (i - 2) * 390, w = i == 0 ? 762 : 372, y = i < 2 ? 132 : 408, h = 226, e = f ? 8 : 0; hit(x, y, x + w, y + h, i < 2 ? 0 : 1, i < 2 ? i : i - 2);
            if (f) G.rect(c, x - e - 5, y - e - 5, x + w + e + 5, y + h + e + 5, 29, G.FOCUS); G.rect(c, x - e, y - e, x + w + e, y + h + e, 24, G.dim(C[i], f ? 1 : .86f));
            G.text(c, N[i], x + 28, y + h - 58, i == 0 ? 40 : 29, true, 0xFFFFFFFF, 0);
            String s = i == 0 ? (best[0] > 0 ? L.f("En iyi süre %s", RaceScreen.clock(best[0])) : "Tek veya iki kişilik, telefon oyun kolu olur") : best[i] == 0 ? "Henüz skor yok" : i == 3 ? L.f("En iyi %d hamle", best[i]) : L.f("En iyi skor %d", best[i]); G.text(c, G.fit(s, 19, false, w - 50), x + 28, y + h - 26, 19, false, 0xFFEDEDF2, 0);
            art(c, i, x, y, w);
        }
        G.text(c, "ENTER: oyna   •   Telefon kumandasıyla da oynanır", 64, 686, 18, false, G.MUTED, 0);
    }
    private static void art(Canvas c, int i, float x, float y, float w) {
        if (i == 0) { for (int k = 0; k < 3; k++) { float s = 1 + k * .5f, l = x + 420 + k * 112; G.rect(c, l - 34 * s, y + 96 + k * 22 - 30 * s, l + 34 * s, y + 96 + k * 22, 8, new int[]{0xFF4DA3FF, 0xFFFFC23D, 0xFFFF5A4D}[k]); G.rect(c, l - 23 * s, y + 96 + k * 22 - 48 * s, l + 23 * s, y + 96 + k * 22 - 27 * s, 8, 0xFF171A26); G.rect(c, l - 30 * s, y + 88 + k * 22 - 16 * s, l - 16 * s, y + 88 + k * 22 - 9 * s, 2, 0xFFFF2A2A); G.rect(c, l + 16 * s, y + 88 + k * 22 - 16 * s, l + 30 * s, y + 88 + k * 22 - 9 * s, 2, 0xFFFF2A2A); } }
        else if (i == 1) { for (int r = 0; r < 3; r++) for (int k = 0; k < 5 - r; k++) G.rect(c, x + 28 + k * 64, y + 28 + r * 26, x + 86 + k * 64, y + 48 + r * 26, 5, new int[]{0xFFFF6B5E, 0xFFFFD34D, 0xFF4CC38A}[r]); G.rect(c, x + 270, y + 106, x + 288, y + 124, 9, 0xFFFFFFFF); }
        else if (i == 2) { for (int k = 0; k < 5; k++) G.rect(c, x + 28 + k * 38, y + 56, x + 62 + k * 38, y + 90, 10, k == 4 ? 0xFFF5F5F7 : k % 2 == 0 ? 0xFFFFD3A8 : 0xFFE8853F); G.rect(c, x + 270, y + 60, x + 296, y + 86, 13, 0xFFFFE08A); }
        else if (i == 3) for (int k = 0; k < 4; k++) { G.rect(c, x + 28 + k * 78, y + 30, x + 94 + k * 78, y + 108, 12, k == 1 || k == 3 ? 0xFF17171B : 0xFFB98ACB); if (k == 1 || k == 3) MemoryScreen.shape(c, 3, x + 61 + k * 78, y + 69, 19); }
        else for (int k = 0; k < 4; k++) { G.rect(c, x + 28 + k * 78, y + 34, x + 96 + k * 78, y + 102, 12, new int[]{0xFF46506A, 0xFF2F6DB5, 0xFFC28A12, 0xFFCF4436}[k]); G.text(c, new String[]{"2", "8", "128", "512"}[k], x + 62 + k * 78, y + 77, 25, true, 0xFFFFFFFF, 1); }
    }
    public boolean key(int k) {
        if (k == LEFT) { if (col > 0) col--; } else if (k == RIGHT) { if (col < (row == 0 ? 1 : 2)) col++; } else if (k == DOWN) { if (row == 0) { row = 1; col = col == 0 ? 0 : 2; } } else if (k == UP) { if (row == 1) { row = 0; col = col == 2 ? 1 : 0; } } else host.act("play:", ID[idx()]);
        return true;
    }
}
