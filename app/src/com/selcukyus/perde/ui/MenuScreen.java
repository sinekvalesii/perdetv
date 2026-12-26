package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.*;

/** Sagdan acilan liste. */
public final class MenuScreen extends Screen {
    public static final class Item {
        public final String id, label; public String value;
        public Item(String id, String label, String value) { this.id = id; this.label = label; this.value = value; }
    }
    public final String tag; public final Object data;
    private String title, sub; private List<Item> items; private int top;
    private static final int VIS = 9; private static final float H = 58;
    public MenuScreen(Host h, String tag, String title, String sub, List<Item> items, Object data) {
        host = h; this.tag = tag; this.data = data; set(title, sub, items);
    }
    public void set(String title, String sub, List<Item> items) { this.title = title; this.sub = sub; this.items = items; row = Math.min(row, items.size() - 1); }
    public boolean opaque() { return false; }
    public boolean wheel(int d, float x, float y) { int r = row + d; if (r >= 0 && r < items.size()) row = r; return true; }
    public void draw(Canvas c) {
        clearHits();
        G.rect(c, 0, 0, 1280, 720, 0, 0x8C000000);
        G.rect(c, 764, 28, 1256, 692, 32, G.FOLD);
        G.text(c, G.fit(title, 32, true, 440), 796, 82, 32, true, G.TEXT, 0);
        G.text(c, G.fit(sub, 20, false, 440), 796, 114, 20, false, G.MUTED, 0);
        if (row < top) top = row; if (row >= top + VIS) top = row - VIS + 1;
        for (int i = top; i < items.size() && i < top + VIS; i++) {
            float y = 140 + (i - top) * H; Item it = items.get(i); boolean f = hit(782, y, 1238, y + H - 6, i, 0);
            if (f) G.rect(c, 782, y, 1238, y + H - 6, 18, G.FOCUS);
            float vw = it.value == null ? 0 : G.width(it.value, 21, false);
            G.text(c, G.fit(it.label, 24, true, 410 - vw), 802, y + 35, 24, true, f ? G.ONFOCUS : G.TEXT, 0);
            if (it.value != null && it.value.startsWith("flag:")) Icons.flag(c, it.value.endsWith("en"), 1172, y + 11, 30);
            else if (it.value != null) G.text(c, it.value, 1218, y + 34, 21, false, f ? G.ONFOCUS2 : G.ACCENT, 2);
        }
        if (items.size() > VIS) {
            float full = VIS * H - 6, h = full * VIS / items.size(), y = 140 + (full - h) * top / (items.size() - VIS);
            G.rect(c, 1245, y, 1249, y + h, 2, G.MUTED);
        }
    }
    public boolean key(int k) {
        int n = items.size();
        if (k == UP) row = (row + n - 1) % n; else if (k == DOWN) row = (row + 1) % n;
        else if (k == OK || k == HOLD) host.act("menu:" + tag, items.get(row).id);
        else if (k == LEFT) host.act("close", null);
        return true;
    }
}
