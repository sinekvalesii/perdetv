package com.selcukyus.perde;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/** 90 bin reklam/izleyici alan adi, sirali 64-bit ozet olarak (~700 KB). Arama: ikili arama. */
public final class Blocker {
    private volatile long[] table = new long[0];

    public void load(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(800000);
        byte[] b = new byte[32768]; int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        in.close();
        long[] t = new long[o.size() / 8];
        ByteBuffer.wrap(o.toByteArray()).asLongBuffer().get(t);
        table = t;
    }
    static long hash(String s) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < s.length(); i++) { h ^= (s.charAt(i) & 0xff); h *= 0x100000001b3L; }
        return h;
    }
    public boolean blockedHost(String host) {
        if (host == null) return false;
        long[] t = table;
        String h = host.toLowerCase(Locale.ROOT);
        while (true) {
            int dot = h.indexOf('.');
            if (dot < 0) return false;
            if (Arrays.binarySearch(t, hash(h)) >= 0) return true;
            h = h.substring(dot + 1);
        }
    }
    private static final String[] PATHS = {"/pagead/", "/adsbygoogle", "/popunder", "/pop-under", "/popads", "/prebid",
        "/vast.xml", "/vast?", "/vpaid", "/ad_status.js", "/api/stats/ads", "/ptracking", "/gampad/", "/adserver"};

    /** site: sayfanin alan adi; ucuncu taraf olmayan isteklerde yalnizca liste uygulanir. */
    public boolean blocked(String url, String site) {
        String host = Urls.host(url);
        if (host.isEmpty()) return false;
        if (Urls.base(host).equals(Urls.base(site == null ? "" : site)) && !host.startsWith("ads.") && !host.startsWith("ad.")) {
            // sitenin kendi ana adi listede olsa bile kullanici siteyi bilerek acmistir
            return url.contains("/pagead/") || url.contains("/api/stats/ads");
        }
        if (blockedHost(host)) return true;
        for (String p : PATHS) if (url.contains(p)) return true;
        return false;
    }
}
