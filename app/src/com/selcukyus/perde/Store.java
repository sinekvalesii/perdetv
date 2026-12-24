package com.selcukyus.perde;
import android.content.*;
import com.selcukyus.perde.ui.Site;
import java.util.*;
import org.json.*;

public final class Store {
    public final SharedPreferences p;
    public final List<Site> sites, recent, radios, tvs, mine;
    public Store(Context c, boolean ytApp) {
        p = c.getSharedPreferences("perde", 0);
        sites = read("sites"); recent = read("recent"); radios = read("radios"); tvs = read("tvs"); mine = new ArrayList<Site>();
        if (!p.contains("sites")) {
            sites.addAll(Defaults.sites());
            if (!ytApp) for (Iterator<Site> i = sites.iterator(); i.hasNext();) if (i.next().url.equals(Defaults.YT_APP)) i.remove();
        } else if (!p.contains("v11")) {
            if (find(Defaults.TRT_SPOR.url) == null) sites.add(Math.min(4, sites.size()), Defaults.TRT_SPOR);
            for (int i = 0; i < sites.size(); i++) if (sites.get(i).url.equals(Defaults.YT)) sites.set(i, Defaults.sites().get(0));
        }
        if (p.contains("sites") && !p.contains("v13")) { int at = 0; for (int i = 0; i < Math.min(3, sites.size()); i++) if (sites.get(i).title.equals("YouTube")) at = i + 1; for (Site s : Defaults.services()) if (find(s.url) == null) sites.add(at++, s); }
        // 1.9.2: yapimcinin sitesi artik ana ekranda degil, Ayarlar > Hakkinda bolumunde
        if (!p.contains("v192")) { Site pin = find(Defaults.PIN.url); if (pin != null) sites.remove(pin); p.edit().putBoolean("v192", true).apply(); }
        p.edit().putBoolean("v11", true).putBoolean("v13", true).apply(); save();
    }
    private List<Site> read(String k) {
        List<Site> l = new ArrayList<Site>();
        try {
            JSONArray a = new JSONArray(p.getString(k, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                l.add(new Site(o.getString("t"), o.getString("u"), o.getString("s"), o.getInt("c")));
            }
        } catch (JSONException e) { /* bozuk kayit: bos liste */ }
        return l;
    }
    private static String json(List<Site> l) {
        JSONArray a = new JSONArray();
        try { for (Site s : l) a.put(new JSONObject().put("t", s.title).put("u", s.url).put("s", s.sub).put("c", s.tint)); } catch (JSONException e) { return "[]"; }
        return a.toString();
    }
    public boolean remove(Site s) { if (s == null) return false; sites.remove(s); save(); return true; }
    public void save() { p.edit().putString("sites", json(sites)).putString("recent", json(recent)).putString("radios", json(radios)).putString("tvs", json(tvs)).apply(); }
    /** 2.0 ve 2.0.1 listeyi ayar kaydinda tutuyordu; bir kez okunup oradan silinir. */
    public List<Site> oldMine() { List<Site> l = read("mine"); if (p.contains("mine")) p.edit().remove("mine").apply(); return l; }
    /** Kutuyu d kadar kaydirir; yeni yerini dondurur, kaymadiysa -1. */
    public int move(Site s, int d) { int i = sites.indexOf(s), j = i + d; if (i < 0 || j < 0 || j >= sites.size()) return -1; sites.set(i, sites.get(j)); sites.set(j, s); save(); return j; }
    public Site find(String url) { for (Site s : sites) if (s.url.equals(url)) return s; return null; }
    public static Site make(String title, String url) {
        String h = Urls.pretty(url);
        return new Site(title == null || title.trim().isEmpty() || title.startsWith("http") ? h : title.trim(), url, h, Defaults.tint(h));
    }
    public void visit(String title, String url) {
        for (Iterator<Site> i = recent.iterator(); i.hasNext();) if (i.next().url.equals(url)) i.remove();
        recent.add(0, make(title, url));
        while (recent.size() > 15) recent.remove(recent.size() - 1);
        save();
    }
    public boolean on(String k, boolean d) { return p.getBoolean(k, d); }
    public boolean flip(String k, boolean d) { boolean v = !p.getBoolean(k, d); p.edit().putBoolean(k, v).apply(); return v; }
}
