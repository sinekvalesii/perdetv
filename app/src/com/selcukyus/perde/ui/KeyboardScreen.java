package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Turkce Q klavye; adres cubugu ve sayfa ici kutular icin ortak. */
public final class KeyboardScreen extends Screen {
    private static final Locale TR = new Locale("tr");
    private static final String[] ABC = {"1234567890-_", "qwertyuıopğü", "asdfghjklşi:", "zxcvbnmöç./@"};
    private static final String[] SYM = {"1234567890-_", "!?&=+%*#$()~", "<>[]{}|\\^€₺;", ",'\"`´¨§°./@:"};
    private static final String[] SP = {"Büyük", "?#&", ".com", "Boşluk", "Sil", "Git"};
    private static final int[] SPW = {2, 1, 1, 3, 2, 3};
    private static final float KW = (1152 - 110) / 12f;
    private final String hint, okCmd; private final boolean secret;
    private final StringBuilder text; private final List<Site> pool; private List<Site> sug = new ArrayList<Site>();
    private boolean upper, sym;

    public KeyboardScreen(Host h, String okCmd, String hint, String initial, boolean secret, List<Site> pool) {
        host = h; this.okCmd = okCmd; this.hint = hint; this.secret = secret; text = new StringBuilder(initial == null ? "" : initial);
        this.pool = pool == null ? new ArrayList<Site>() : pool; row = 2; col = 5; refresh();
    }
    public String value() { return text.toString(); }
    public void set(String s) { text.setLength(0); text.append(s); refresh(); }
    public boolean secret() { return secret; }
    private void refresh() {
        sug = new ArrayList<Site>(); String q = text.toString().trim().toLowerCase(TR);
        for (Site s : pool) {
            if (sug.size() == 4) break;
            boolean dup = false; for (Site o : sug) if (o.url.equals(s.url)) dup = true;
            if (!dup && (q.isEmpty() || s.title.toLowerCase(TR).contains(q) || s.url.toLowerCase(Locale.ROOT).contains(q))) sug.add(s);
        }
        if (row == 0) { if (sug.isEmpty()) row = 1; else col = Math.min(col, sug.size() - 1); }
    }
    public void type(String s) { text.append(s); refresh(); }
    public void erase() {
        int n = text.length(); if (n > 0) text.setLength(text.offsetByCodePoints(n, -1)); refresh();
    }
    private float spX(int i) { int u = 0; for (int j = 0; j < i; j++) u += SPW[j]; return 64 + u * (KW + 10); }
    private float spR(int i) { return spX(i) + SPW[i] * KW + (SPW[i] - 1) * 10; }
    private static float keyX(int i) { return 64 + i * (KW + 10); }

    public void draw(Canvas c) {
        clearHits(); G.curtain(c);
        G.rect(c, 64, 48, 1216, 124, 20, G.SURF);
        String v = text.toString();
        if (secret) { StringBuilder d = new StringBuilder(); for (int i = 0; i < v.length(); i++) d.append('•'); v = d.toString(); }
        if (v.isEmpty()) { G.rect(c, 90, 66, 93, 106, 1, G.ACCENT); G.text(c, hint, 104, 97, 30, false, G.MUTED, 0); }
        else {
            int st = 0; while (G.width(v.substring(st), 30, false) > 1080) st++;
            v = v.substring(st); G.text(c, v, 92, 97, 30, false, G.TEXT, 0);
            float w = 96 + G.width(v, 30, false); G.rect(c, w, 66, w + 3, 106, 1, G.ACCENT);
        }
        for (int i = 0; i < sug.size(); i++) {
            float x = 64 + i * 291; boolean f = hit(x, 142, x + 279, 206, 0, i);
            G.rect(c, x, 142, x + 279, 206, 12, f ? G.FOCUS : (G.SURF & 0xFFFFFF) | 0x99000000);
            G.text(c, G.fit(sug.get(i).title, 20, true, 250), x + 14, 169, 20, true, f ? G.ONFOCUS : G.TEXT, 0);
            G.text(c, G.fit(sug.get(i).sub, 17, false, 250), x + 14, 193, 17, false, f ? G.ONFOCUS2 : G.MUTED, 0);
        }
        for (int r = 0; r < 4; r++) for (int i = 0; i < 12; i++) {
            float x = keyX(i), y = 228 + r * 88; boolean f = hit(x, y, x + KW, y + 78, r + 1, i);
            G.rect(c, x, y, x + KW, y + 78, 12, f ? G.FOCUS : G.SURF);
            G.text(c, ch(r, i), x + KW / 2, y + 50, 32, false, f ? G.ONFOCUS : G.TEXT, 1);
        }
        for (int i = 0; i < SP.length; i++) {
            float x = spX(i), r = spR(i), y = 580; boolean f = hit(x, y, r, y + 78, 5, i);
            boolean on = (i == 0 && upper) || (i == 1 && sym);
            G.rect(c, x, y, r, y + 78, 12, f ? G.FOCUS : on || i == 5 ? G.HIGH : G.SURF);
            G.text(c, i == 1 && sym ? "abc" : SP[i], (x + r) / 2, y + 48, 25, true, f ? G.ONFOCUS : G.TEXT, 1);
        }
        G.text(c, "Sil üzerinde ENTER basılı: tümünü temizler   •   Rakamlar kumandadan da yazılır", 64, 694, 19, false, G.MUTED, 0);
    }
    private String ch(int r, int i) {
        String s = String.valueOf((sym ? SYM : ABC)[r].charAt(i)); return upper && !sym ? s.toUpperCase(L.loc()) : s;
    }
    private float center() { return row == 0 ? 64 + col * 291 + 140 : row == 5 ? (spX(col) + spR(col)) / 2 : keyX(col) + KW / 2; }
    private void move(int to) {
        float cx = center(); int n = to == 0 ? sug.size() : to == 5 ? SP.length : 12; int old = row; row = to; int best = 0; float bd = 1e9f;
        for (int i = 0; i < n; i++) {
            col = i; float d = Math.abs(center() - cx);
            if (to == 5 && cx >= spX(i) && cx <= spR(i)) d = 0;
            if (d < bd) { bd = d; best = i; }
        }
        if (n == 0) { row = old; return; } col = best;
    }
    public boolean key(int k) {
        int n = row == 0 ? sug.size() : row == 5 ? SP.length : 12;
        switch (k) {
            case LEFT: col = (col + n - 1) % n; return true;
            case RIGHT: col = (col + 1) % n; return true;
            case UP: if (row > 1 || (row == 1 && !sug.isEmpty())) move(row - 1); return true;
            case DOWN: if (row < 5) move(row + 1); return true;
            case HOLD: if (row == 5 && col == 4) { text.setLength(0); refresh(); return true; } return key(OK);
            case OK:
                if (row == 0) { host.act("suggest", sug.get(col)); return true; }
                if (row < 5) { type(ch(row - 1, col)); return true; }
                if (col == 0) { upper = !upper; sym = false; }
                else if (col == 1) sym = !sym;
                else if (col == 2) type(".com");
                else if (col == 3) type(" ");
                else if (col == 4) erase();
                else submit();
                return true;
        }
        return false;
    }
    public boolean wheel(int d, float x, float y) { return false; }
    public void submit() { host.act(okCmd, text.toString()); }
}
