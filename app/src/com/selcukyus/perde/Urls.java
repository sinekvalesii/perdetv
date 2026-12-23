package com.selcukyus.perde;
import java.net.URLEncoder;
import java.util.*;

public final class Urls {
    private static final Set<String> SLD = new HashSet<String>(Arrays.asList(
        "com", "net", "org", "gov", "edu", "gen", "web", "info", "bel", "pol", "k12", "av", "dr", "tv", "co", "ac", "biz", "name", "tel", "bbs"));

    public static String host(String url) {
        if (url == null) return "";
        int i = url.indexOf("://");
        if (i < 0) return "";
        int s = i + 3, e = s;
        while (e < url.length() && "/?#".indexOf(url.charAt(e)) < 0) e++;
        String h = url.substring(s, e);
        int at = h.lastIndexOf('@'); if (at >= 0) h = h.substring(at + 1);
        if (!h.startsWith("[")) { int c = h.indexOf(':'); if (c >= 0) h = h.substring(0, c); }
        return h.toLowerCase(Locale.ROOT);
    }
    /** "m.site.com.tr" -> "site.com.tr" */
    public static String base(String host) {
        String[] p = host.split("\\.");
        int n = p.length;
        if (n <= 2) return host;
        int keep = p[n - 1].length() == 2 && SLD.contains(p[n - 2]) ? 3 : 2;
        StringBuilder b = new StringBuilder();
        for (int i = Math.max(0, n - keep); i < n; i++) { if (b.length() > 0) b.append('.'); b.append(p[i]); }
        return b.toString();
    }
    public static String pretty(String url) {
        String h = host(url);
        return h.startsWith("www.") ? h.substring(4) : h;
    }
    public static String resolve(String input, String engine) {
        String t = input.trim();
        if (t.isEmpty()) return null;
        String l = t.toLowerCase(Locale.ROOT);
        if (l.startsWith("http://") || l.startsWith("https://")) return t;
        boolean hasSpace = t.indexOf(' ') >= 0;
        if (!hasSpace && t.matches("[^/?#]+\\.[\\p{L}]{2,}(:\\d+)?([/?#].*)?")) return "https://" + t;
        if (!hasSpace && t.matches("\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?")) return "http://" + t;
        try {
            String q = URLEncoder.encode(t, "UTF-8");
            if ("yandex".equals(engine)) return "https://yandex.com.tr/search/?text=" + q;
            if ("bing".equals(engine)) return "https://www.bing.com/search?setlang=tr&q=" + q;
            return "ddg".equals(engine) ? "https://duckduckgo.com/?kp=-1&kl=tr-tr&q=" + q : "https://www.google.com/search?q=" + q;
        } catch (Exception e) { return null; }
    }
    /** Dogrudan oynatilabilir video akisi mi? */
    public static boolean isStream(String url) {
        String l = url.toLowerCase(Locale.ROOT);
        if (!l.startsWith("http")) return false;
        String h = host(l);
        int sl = l.indexOf("?") < 0 ? l.length() : l.indexOf("?"); String file = l.substring(l.lastIndexOf("/", sl - 1) + 1, sl);
        if (file.matches("(init|seg|chunk|frag).*") && !file.endsWith(".m3u8")) return false;
        if (h.endsWith("googlevideo.com") || h.endsWith("youtube.com")) return false;
        int q = l.indexOf('?'); String path = q < 0 ? l : l.substring(0, q);
        return path.endsWith(".m3u8") || path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mkv")
            || path.endsWith("/master.txt") || l.contains(".m3u8?") ;
    }
    /** Ana listeyi (master) alt kalite listelerine tercih et. */
    public static int streamRank(String url) {
        String l = url.toLowerCase(Locale.ROOT);
        int r = l.contains(".m3u8") || l.contains("master.txt") ? 2 : 1;
        if (l.contains("master") || l.contains("playlist.m3u8")) r += 2;
        return r;
    }
}
