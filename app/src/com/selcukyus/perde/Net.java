package com.selcukyus.perde;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/** Ortak indirme: http-https arasi yonlendirmeleri izler; cerezi yalnizca ilk adresin kendi sitesine gonderir. */
final class Net {
    static HttpURLConnection get(String url, String cookie, String ua) throws IOException {
        String first = new URL(url).getHost();
        for (int i = 0; i < 8; i++) {
            URL u = new URL(url); String p = u.getProtocol();
            if (!p.equals("http") && !p.equals("https")) throw new IOException("protokol");
            HttpURLConnection c = (HttpURLConnection) u.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(10000); c.setReadTimeout(20000);
            if (ua != null) c.setRequestProperty("User-Agent", ua);
            if (cookie != null && u.getHost().equalsIgnoreCase(first)) c.setRequestProperty("Cookie", cookie);
            int s = c.getResponseCode();
            if (s == 200) return c;
            String to = s == 301 || s == 302 || s == 303 || s == 307 || s == 308 ? c.getHeaderField("Location") : null;
            c.disconnect();
            if (to == null) throw new IOException("http " + s);
            String next = new URL(u, to).toString();
            if (p.equals("https") && next.startsWith("http://")) throw new IOException("guvensiz yonlendirme");
            url = next;
        }
        throw new IOException("yonlendirme");
    }
}
