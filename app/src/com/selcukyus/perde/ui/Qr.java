package com.selcukyus.perde.ui;

/** Surum 3, L duzeyi, maske 0; en fazla 53 bayt. */
public final class Qr {
    public static final int N = 29;
    public static boolean[][] encode(String s) {
        byte[] b = s.getBytes(java.nio.charset.Charset.forName("UTF-8")); if (b.length > 53) throw new IllegalArgumentException();
        int[] d = new int[70]; int[] bit = {0};
        put(d, bit, 4, 4); put(d, bit, b.length, 8); for (byte x : b) put(d, bit, x & 255, 8);
        bit[0] += Math.min(4, 55 * 8 - bit[0]); int n = (bit[0] + 7) / 8;
        for (int i = 0; n < 55; n++, i++) d[n] = i % 2 == 0 ? 0xEC : 0x11;
        // Reed-Solomon, 15 duzeltme baytı
        int[] g = new int[16]; g[0] = 1; int root = 1;
        for (int i = 0; i < 15; i++) { for (int j = i + 1; j > 0; j--) g[j] ^= mul(g[j - 1], root); root = mul(root, 2); }
        int[] r = new int[15];
        for (int i = 0; i < 55; i++) { int f = d[i] ^ r[0]; System.arraycopy(r, 1, r, 0, 14); r[14] = 0; for (int j = 0; j < 15; j++) r[j] ^= mul(g[j + 1], f); }
        System.arraycopy(r, 0, d, 55, 15);
        boolean[][] m = new boolean[N][N], u = new boolean[N][N];
        for (int i = 0; i < N; i++) { set(m, u, 6, i, i % 2 == 0); set(m, u, i, 6, i % 2 == 0); }
        finder(m, u, 3, 3); finder(m, u, 3, N - 4); finder(m, u, N - 4, 3);
        for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) set(m, u, 22 + y, 22 + x, Math.max(Math.abs(x), Math.abs(y)) != 1);
        int f = 0x77C4; // L, maske 0
        for (int i = 0; i < 15; i++) {
            boolean v = (f >> i & 1) != 0;
            if (i < 6) set(m, u, i, 8, v); else if (i < 8) set(m, u, i + 1, 8, v); else if (i == 8) set(m, u, 8, 7, v); else set(m, u, 8, 14 - i, v);
            if (i < 8) set(m, u, 8, N - 1 - i, v); else set(m, u, N - 15 + i, 8, v);
        }
        set(m, u, N - 8, 8, true);
        int k = 0;
        for (int right = N - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int v = 0; v < N; v++) for (int j = 0; j < 2; j++) {
                int x = right - j, y = ((right + 1) & 2) == 0 ? N - 1 - v : v;
                if (!u[y][x]) { boolean on = k < 560 && (d[k >> 3] >> (7 - (k & 7)) & 1) != 0; k++; m[y][x] = on ^ ((x + y) % 2 == 0); }
            }
        }
        return m;
    }
    private static void put(int[] d, int[] p, int v, int n) { for (int i = n - 1; i >= 0; i--) { if ((v >> i & 1) != 0) d[p[0] >> 3] |= 128 >> (p[0] & 7); p[0]++; } }
    private static int mul(int a, int b) { int z = 0; for (int i = 7; i >= 0; i--) { z = (z << 1) ^ ((z >>> 7) * 0x11D); z ^= (b >>> i & 1) * a; } return z; }
    private static void set(boolean[][] m, boolean[][] u, int y, int x, boolean v) { m[y][x] = v; u[y][x] = true; }
    private static void finder(boolean[][] m, boolean[][] u, int cy, int cx) {
        for (int y = -4; y <= 4; y++) for (int x = -4; x <= 4; x++) { int a = cy + y, b = cx + x, d = Math.max(Math.abs(x), Math.abs(y)); if (a >= 0 && a < N && b >= 0 && b < N) set(m, u, a, b, d != 2 && d != 4); }
    }
}
