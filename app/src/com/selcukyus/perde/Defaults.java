package com.selcukyus.perde;
import com.selcukyus.perde.ui.Site;
import java.util.*;
public final class Defaults {
    public static final String YT = "https://www.youtube.com/tv", YT_APP = "app:youtube";
    public static final Site TRT_SPOR = new Site("TRT Spor", "https://www.trtspor.com.tr/", "trtspor.com.tr", 0xFFE7A6D8);
    public static final Site PIN = new Site("selcukyus", com.selcukyus.perde.ui.HomeScreen.PIN, "Yapımcının sitesi", 0xFF8EC5F0);
    public static List<Site> services() {
        return new ArrayList<Site>(Arrays.asList(new Site("Netflix", "app:netflix", "Uygulama veya tarayıcı", 0xFF8E1620), new Site("HBO Max", "app:hbomax", "Eski BluTV", 0xFF5A35A8),
            new Site("Prime Video", "app:prime", "Uygulama veya tarayıcı", 0xFF0B5C8A), new Site("Google Play", "app:play", "Uygulama mağazası", 0xFF0E7A5F)));
    }
    /** Kanallarin kendi resmi canli yayin sayfalari (16.12.2026'da denetlendi). */
    public static List<Site> channels() {
        String t = "https://www.tabii.com/tr/watch/live/";
        String[][] c = {{"TRT 1", t + "trt1?trackId=150002", "Ulusal"}, {"Kanal D", "https://www.kanald.com.tr/canli-yayin", "Ulusal"}, {"Show TV", "https://www.showtv.com.tr/canli-yayin", "Ulusal"}, {"Star TV", "https://www.startv.com.tr/canli-yayin", "Ulusal"},
            {"atv", "https://www.atv.com.tr/canli-yayin", "Ulusal"}, {"NOW", "https://www.nowtv.com.tr/canli-yayin", "Ulusal"}, {"TV8", "https://www.tv8.com.tr/canli-yayin", "Ulusal"}, {"Kanal 7", "https://www.kanal7.com/canli-izle", "Ulusal"}, {"TRT 2", t + "trt2?trackId=150007", "Ulusal"}, {"TRT Türk", t + "trtturk?trackId=150043", "Ulusal"},
            {"TRT Haber", t + "trthaber?trackId=150017", "Haber"}, {"CNN Türk", "https://www.cnnturk.com/canli-yayin", "Haber"}, {"NTV", "https://www.ntv.com.tr/canli-yayin/ntv", "Haber"}, {"Habertürk", "https://www.haberturk.com/canliyayin", "Haber"}, {"A Haber", "https://www.ahaber.com.tr/canli-yayin", "Haber"}, {"TRT World", t + "trtworld?trackId=150063", "Haber"},
            {"TRT Spor", t + "trtspor?trackId=150022", "Spor"}, {"TRT Spor Yıldız", t + "trtsporyildiz?trackId=150028", "Spor"}, {"TRT Çocuk", t + "trtcocuk?trackId=150038", "Çocuk"}, {"TRT Diyanet Çocuk", t + "trtdiyanetcocuk?trackId=171018", "Çocuk"},
            {"TRT Belgesel", t + "trtbelgesel?trackId=150012", "Belgesel ve müzik"}, {"TRT Müzik", t + "trtmuzik?trackId=150033", "Belgesel ve müzik"}, {"TRT Avaz", t + "trtavaz?trackId=150048", "Belgesel ve müzik"}};
        List<Site> l = new ArrayList<Site>(); for (int i = 0; i < c.length; i++) l.add(new Site(c[i][0], c[i][1], c[i][2], i + 1)); return l;
    }
    /** TRT'nin kendi sunucusundaki acik yayinlar (26.12.2026'da denetlendi). Web motoru gerekmez; acilmazsa kanalin sayfasi denenir. */
    public static String direct(String page) {
        String[] k = {"trt1", "trthaber", "trtturk", "trtworld", "trtcocuk", "trtmuzik", "trtavaz"};
        for (String s : k) if (page.contains("/watch/live/" + s + "?")) return "https://tv-" + s + ".medya.trt.com.tr/master.m3u8";
        return null;
    }
    static final int[] TINTS = {0xFFFF8663, 0xFFF2C14E, 0xFF8FD3A8, 0xFF8EC5F0, 0xFFE7A6D8, 0xFFC9B8F5};
    public static int tint(String s) { return TINTS[(s.hashCode() & 0x7fffffff) % TINTS.length]; }
    public static List<Site> sites() {
        List<Site> l = new ArrayList<Site>();
        l.add(new Site("YouTube", YT, "Reklamsız", 0xFFFF6B5E));
        l.add(new Site("YouTube", YT_APP, "TV'deki uygulama", 0xFFBFA5AA));
        l.addAll(services());
        l.add(new Site("Google", "https://www.google.com/?hl=tr", "google.com", 0xFF8EC5F0));
        l.add(new Site("tabii", "https://www.tabii.com/", "tabii.com", 0xFF8FD3A8));
        l.add(TRT_SPOR);
        l.add(new Site("TRT Haber", "https://www.trthaber.com/", "trthaber.com", 0xFFF2C14E));
        l.add(new Site("Vikipedi", "https://tr.wikipedia.org/", "tr.wikipedia.org", 0xFFF6EBDA));
        return l;
    }
}
