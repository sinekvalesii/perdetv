package com.selcukyus.yansit;
import java.io.ByteArrayOutputStream;

/** H.264 SPS okur; boyutu verir ve cozucuye "kare sirasi degismez, bekletme" bilgisini ekler. Bu bilgi yoksa cogu TV cozucusu birkac kare bekletir. */
final class Sps {
    int width, height; byte[] fast;
    private byte[] in; private int pos; private final ByteArrayOutputStream out = new ByteArrayOutputStream(); private int cur, bits;
    private int bit() { if (pos >= in.length * 8) throw new IllegalStateException("kisa"); int v = in[pos >> 3] >> (7 - (pos & 7)) & 1; pos++; return v; }
    private int u(int n) { int v = 0; for (int i = 0; i < n; i++) { int b = bit(); w(b); v = v << 1 | b; } return v; }
    private int ue() { int z = 0; while (u(1) == 0) if (++z > 31) throw new IllegalStateException("ue"); return z == 0 ? 0 : (1 << z) - 1 + u(z); }
    private int se() { int k = ue() + 1; return (k & 1) == 0 ? k / 2 : -(k / 2); }
    private void w(int b) { cur = cur << 1 | b; if (++bits == 8) { out.write(cur); cur = bits = 0; } }
    private void wu(int v, int n) { for (int i = n - 1; i >= 0; i--) w(v >> i & 1); }
    private void wue(int v) { int x = v + 1, n = 32 - Integer.numberOfLeadingZeros(x); wu(0, n - 1); wu(x, n); }

    /** nal: basindaki 00000001 olmadan. Okunamazsa fast=null kalir. */
    static Sps parse(byte[] nal) { Sps s = new Sps(); try { s.run(nal); } catch (RuntimeException e) { s.fast = null; } return s; }
    private void hrd() { int n = ue(); u(8); for (int i = 0; i <= n; i++) { ue(); ue(); u(1); } u(20); }
    private void run(byte[] nal) {
        ByteArrayOutputStream r = new ByteArrayOutputStream(); int z = 0;
        for (byte b : nal) { if (z >= 2 && b == 3) { z = 0; continue; } r.write(b); z = b == 0 ? z + 1 : 0; }
        in = r.toByteArray(); u(8); int profile = u(8); u(16); ue(); int chroma = 1;
        if (profile == 100 || profile == 110 || profile == 122 || profile == 244 || profile == 44 || profile == 83 || profile == 86 || profile == 118 || profile == 128) {
            chroma = ue(); if (chroma == 3) u(1); ue(); ue(); u(1);
            if (u(1) == 1) for (int i = 0; i < (chroma == 3 ? 12 : 8); i++) if (u(1) == 1) { int last = 8, next = 8; for (int j = 0; j < (i < 6 ? 16 : 64); j++) { if (next != 0) next = (last + se() + 256) % 256; if (next != 0) last = next; } }
        }
        ue(); int poc = ue(); if (poc == 0) ue(); else if (poc == 1) { u(1); se(); se(); int n = ue(); for (int i = 0; i < n; i++) se(); }
        int refs = ue(); u(1); int mw = ue() + 1, mh = ue() + 1, fmo = u(1); if (fmo == 0) u(1); u(1);
        int cl = 0, cr = 0, ct = 0, cb = 0; if (u(1) == 1) { cl = ue(); cr = ue(); ct = ue(); cb = ue(); }
        int sx = chroma == 1 || chroma == 2 ? 2 : 1, sy = (chroma == 1 ? 2 : 1) * (2 - fmo);
        width = mw * 16 - (cl + cr) * sx; height = mh * 16 * (2 - fmo) - (ct + cb) * sy;
        int vui = bit(); w(1);
        if (vui == 1) {
            if (u(1) == 1 && u(8) == 255) u(32);
            if (u(1) == 1) u(1);
            if (u(1) == 1) { u(4); if (u(1) == 1) u(24); }
            if (u(1) == 1) { ue(); ue(); }
            if (u(1) == 1) { u(32); u(32); u(1); }
            int a = u(1); if (a == 1) hrd(); int b = u(1); if (b == 1) hrd(); if (a == 1 || b == 1) u(1);
            u(1); bit(); // eski kisitlama bilgisinin yerine yenisi yazilir
        } else { wu(0, 8); } // aspect, overscan, video_signal, chroma, timing, nal_hrd, vcl_hrd, pic_struct
        w(1); w(1); wue(0); wue(0); wue(16); wue(16); wue(0); wue(Math.max(1, refs));
        w(1); while (bits != 0) w(0);
        byte[] raw = out.toByteArray(); ByteArrayOutputStream e = new ByteArrayOutputStream(); z = 0;
        for (byte b : raw) { if (z >= 2 && (b & 0xFF) <= 3) { e.write(3); z = 0; } e.write(b); z = b == 0 ? z + 1 : 0; }
        fast = e.toByteArray();
    }
}
