package com.selcukyus.perde;
import android.webkit.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

/** YouTube TV sayfasini indirip reklam filtresini sayfanin ilk betigi olarak ekler. */
final class YtPage {
    static WebResourceResponse load(WebResourceRequest rq, String ua, String script) {
        HttpURLConnection c = null;
        try {
            String url = rq.getUrl().toString();
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000); c.setReadTimeout(20000);
            for (Map.Entry<String, String> h : rq.getRequestHeaders().entrySet())
                if (!h.getKey().equalsIgnoreCase("Accept-Encoding")) c.setRequestProperty(h.getKey(), h.getValue());
            c.setRequestProperty("User-Agent", ua);
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null) c.setRequestProperty("Cookie", ck);
            if (c.getResponseCode() != 200 || c.getContentType() == null || !c.getContentType().contains("html")) return null;
            for (Map.Entry<String, List<String>> h : c.getHeaderFields().entrySet())
                if ("Set-Cookie".equalsIgnoreCase(h.getKey())) for (String v : h.getValue()) CookieManager.getInstance().setCookie(url, v);
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; InputStream in = c.getInputStream();
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            String html = o.toString("UTF-8");
            int h = html.indexOf("<head"), e = h < 0 ? -1 : html.indexOf('>', h);
            if (e < 0) return null;
            html = html.substring(0, e + 1) + "<script>" + script + "</script>" + html.substring(e + 1);
            return new WebResourceResponse("text/html", "utf-8", new ByteArrayInputStream(html.getBytes("UTF-8")));
        } catch (IOException | RuntimeException x) { return null; }
        finally { if (c != null) c.disconnect(); }
    }
}
