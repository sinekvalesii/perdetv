package com.selcukyus.perde.ui;
import java.io.*;
import java.util.*;

/** Kullanicinin kendi M3U / Xtream listesini kanal listesine cevirir. Perde TV icinde hazir liste yoktur. */
public final class Playlist {
    public static final String MINE = "Listem";
    public static final int MAX = 3000;

    /** #EXTM3U metnini okur: her kanal icin ad, adres ve grup. */
    public static List<Site> parse(String text, int firstNumber) { try { return parse(new BufferedReader(new StringReader(text)), firstNumber); } catch (IOException e) { return new ArrayList<Site>(); } }
    /** Satir satir okur: cok buyuk listeler de bellegi doldurmaz, MAX kanalda okuma biter. */
    public static List<Site> parse(BufferedReader in, int firstNumber) throws IOException {
        List<Site> out = new ArrayList<Site>(); String name = null, raw;
        while ((raw = in.readLine()) != null) {
            String l = raw.trim(); if (l.isEmpty()) continue;
            if (l.startsWith("#EXTINF")) { int c = comma(l); name = c >= 0 && c < l.length() - 1 ? l.substring(c + 1).trim() : attr(l, "tvg-name"); continue; }
            if (l.startsWith("#")) continue;
            if (!(l.startsWith("http://") || l.startsWith("https://") || l.startsWith("rtmp://") || l.startsWith("rtsp://"))) { name = null; continue; }
            String t = name == null || name.isEmpty() ? host(l) : name;
            if (t.length() > 60) t = t.substring(0, 60);
            out.add(new Site(t, l, MINE, firstNumber + out.size())); name = null;
            if (out.size() >= MAX) break;
        }
        return out;
    }
    /** Adin basladigi virgul: tirnak disindaki ilk virgul (adin kendisinde de virgul olabilir). */
    private static int comma(String l) {
        boolean q = false;
        for (int i = 0; i < l.length(); i++) { char c = l.charAt(i); if (c == '"') q = !q; else if (c == ',' && !q) return i; }
        return l.lastIndexOf(',');
    }
    /** Liste ayarlardan ayri bir dosyada durur; ayar kaydi buyumez. */
    public static void save(File f, List<Site> l) throws IOException {
        File t = new File(f.getPath() + ".tmp"); Writer w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(t), "UTF-8"));
        try { for (Site s : l) w.write("#EXTINF:-1," + s.title.replaceAll("[\\r\\n]", " ") + "\n" + s.url + "\n"); } finally { w.close(); }
        if (!t.renameTo(f)) { f.delete(); if (!t.renameTo(f)) throw new IOException("kayit"); }
    }
    public static List<Site> load(File f, int firstNumber) {
        if (!f.exists()) return new ArrayList<Site>();
        try { BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8")); try { return parse(r, firstNumber); } finally { r.close(); } } catch (IOException e) { return new ArrayList<Site>(); }
    }
    private static String attr(String l, String k) { int i = l.indexOf(k + "=\""); if (i < 0) return ""; int j = l.indexOf('"', i + k.length() + 2); return j < 0 ? "" : l.substring(i + k.length() + 2, j); }
    private static String host(String u) { String h = u.replaceFirst("^[a-z]+://", ""); int s = h.indexOf('/'); return s > 0 ? h.substring(0, s) : h; }

    /** Xtream hesabini M3U adresine cevirir. */
    public static String xtream(String server, String user, String pass) {
        String s = server.trim(); if (!s.matches("(?i)^https?://.*")) s = "http://" + s; while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s + "/get.php?username=" + enc(user.trim()) + "&password=" + enc(pass.trim()) + "&type=m3u_plus&output=m3u8";
    }
    private static String enc(String v) { try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { return v; } }

    /** Ekranda gosterilecek adres: Xtream sifresi gizlenir. */
    public static String safe(String url) { return url == null ? "" : url.replaceAll("(?i)(password=)[^&]*", "$1•••"); }
}
