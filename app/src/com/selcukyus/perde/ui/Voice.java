package com.selcukyus.perde.ui;
import java.util.*;

/** Konusulan cumleyi Perde TV komutuna cevirir. Turkce ve Ingilizce. */
public final class Voice {
    public interface Act {
        void home(); void back(); void volume(int steps); void mute();
        void youtube(String query); void channel(int index); void site(Site s); void screen(String id); void search(String query);
    }
    private static final Set<String> FILL = new HashSet<String>(Arrays.asList(
        "ac", "acar", "misin", "lutfen", "ara", "izle", "izlet", "oynat", "goster", "bul", "da", "de", "ta", "te", "dan", "den", "a", "e", "ya", "ye", "uzerinde", "icin",
        "video", "videosu", "videolari", "videolarini", "videosunu", "sarki", "sarkisi", "kanali", "kanalini", "kanalina", "gec", "sitesi", "sitesini",
        "u", "i", "yu", "yi", "nu", "ni", "ya", "open", "search", "for", "play", "watch", "show", "find", "on", "the", "please", "videos", "go", "to"));
    private static final String[][] NUM = {{"bir", "1"}, {"iki", "2"}, {"uc", "3"}, {"dort", "4"}, {"bes", "5"}, {"alti", "6"}, {"yedi", "7"}, {"sekiz", "8"}, {"dokuz", "9"},
        {"one", "1"}, {"two", "2"}, {"three", "3"}, {"four", "4"}, {"five", "5"}, {"six", "6"}, {"seven", "7"}, {"eight", "8"}, {"nine", "9"}};

    /** Kucuk harf, Turkce harfler sadelesir, noktalama bosluk olur. */
    public static String norm(String s) {
        StringBuilder b = new StringBuilder(s.length() + 2).append(' ');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'I': case '\u0131': case '\u0130': case '\u00ee': case '\u00ce': c = 'i'; break;
                case '\u015f': case '\u015e': c = 's'; break; case '\u011f': case '\u011e': c = 'g'; break;
                case '\u00fc': case '\u00dc': case '\u00fb': case '\u00db': c = 'u'; break; case '\u00f6': case '\u00d6': c = 'o'; break;
                case '\u00e7': case '\u00c7': c = 'c'; break; case '\u00e2': case '\u00c2': c = 'a'; break; case '\u0307': continue;
                default: if (c >= 'A' && c <= 'Z') c += 32;
            }
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') b.append(c); else if (b.charAt(b.length() - 1) != ' ') b.append(' ');
        }
        if (b.charAt(b.length() - 1) != ' ') b.append(' ');
        return b.toString();
    }
    private static String numbers(String t) { for (String[] n : NUM) t = t.replace(" " + n[0] + " ", " " + n[1] + " "); return t; }
    private static boolean has(String t, String... w) { for (String x : w) if (t.contains(" " + x + " ")) return true; return false; }
    private static String rest(String t, String... drop) {
        StringBuilder b = new StringBuilder(); Set<String> d = new HashSet<String>(Arrays.asList(drop));
        for (String w : t.trim().split(" ")) if (w.length() > 0 && !FILL.contains(w) && !d.contains(w)) b.append(b.length() > 0 ? " " : "").append(w);
        return b.toString();
    }
    /** Baslik metinde ayri kelimeler olarak (bosluklu ya da bitisik) geciyorsa eslesme uzunlugu, yoksa 0. */
    private static int match(String t, String title) {
        String n = norm(title).trim(); if (n.length() < 2) return 0;
        if (t.contains(" " + n + " ")) return n.length();
        String c = n.replace(" ", ""); String[] w = t.trim().split(" ");
        for (int i = 0; i < w.length; i++) { StringBuilder b = new StringBuilder(); for (int j = i; j < w.length && b.length() < c.length(); j++) { b.append(w[j]); if (b.toString().equals(c)) return c.length(); } }
        return 0;
    }

    /** Komutu calistirir; ne anlasildigini kisa bir metinle dondurur. */
    public static String run(String said, List<Site> channels, List<Site> sites, Act a) {
        String t = norm(said), tn = numbers(t);
        if (t.trim().isEmpty()) return null;
        if (has(t, "ana ekran", "ana ekrana", "ana sayfa", "ana sayfaya", "anasayfa", "anasayfaya", "home", "home screen", "eve don", "basa don")) { a.home(); return "Ana ekran"; }
        if (t.trim().equals("geri") || has(t, "geri git", "geri don", "go back", "back")) { a.back(); return "Geri"; }
        if (has(t, "sessiz", "sesi kapat", "sesi kes", "mute", "unmute", "sesi geri ac")) { a.mute(); return "Ses"; }
        if (has(t, "ses", "sesi", "volume", "sound")) {
            int n = 3; for (String w : t.trim().split(" ")) if (w.matches("[0-9]{1,2}")) n = Math.min(15, Integer.parseInt(w));
            if (has(t, "kis", "azalt", "dusur", "asagi", "down", "lower", "biraz kis")) { a.volume(-n); return "Ses kısıldı"; }
            if (has(t, "ac", "artir", "yukselt", "yukari", "up", "louder", "raise", "fazla")) { a.volume(n); return "Ses açıldı"; }
        }
        if (has(t, "youtube", "youtubeda", "youtubede", "yutup", "yutub")) {
            String q = rest(t, "youtube", "youtubeda", "youtubede", "yutup", "yutub", "uygulamasi", "uygulamasini", "app");
            a.youtube(q.isEmpty() ? null : q); return q.isEmpty() ? "YouTube" : "YouTube: " + q;
        }
        if (has(t, "canli tv", "canli yayin", "canli yayinlar", "live tv", "tv kanallari", "kanallar")) { a.screen("livetv"); return "Canlı TV"; }
        int best = 0, bi = -1;
        for (int i = 0; i < channels.size(); i++) { int m = match(tn, channels.get(i).title); if (m > best) { best = m; bi = i; } }
        Site bs = null; int bsl = 0;
        for (Site s : sites) { int m = match(t, s.title); if (m > bsl) { bsl = m; bs = s; } }
        if (bi >= 0 && best >= bsl) { a.channel(bi); return channels.get(bi).title; }
        if (bs != null) { a.site(bs); return bs.title; }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(" (?:kanal|channel) ([0-9]{1,3}) | ([0-9]{1,3}) (?:kanal|kanali|numarali) ").matcher(tn);
        if (m.find()) { int n = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2)); if (n >= 1 && n <= channels.size()) { a.channel(n - 1); return channels.get(n - 1).title; } }
        if (has(t, "radyo", "radio", "radyolar")) { a.screen("radio"); return "Radyo"; }
        if (has(t, "oyun", "oyunlar", "game", "games", "oyna")) { a.screen("game"); return "Oyunlar"; }
        if (has(t, "ayarlar", "ayar", "settings")) { a.screen("settings"); return "Ayarlar"; }
        if (has(t, "uygulamalar", "uygulama", "apps")) { a.screen("apps"); return "Uygulamalar"; }
        if (has(t, "ekran yansit", "ekrani yansit", "ekran yansitma", "ekran paylas", "ekrani paylas", "screen mirroring", "mirror screen")) { a.screen("cast"); return "Ekran yansıtma"; }
        if (has(t, "telefon kumandasi", "phone remote")) { a.screen("phone"); return "Telefon"; }
        String q = rest(t, "google", "googleda", "internette", "webde", "yandex", "yandexte");
        if (q.isEmpty()) q = said.trim();
        a.search(q); return "Ara: " + q;
    }
}
