package com.selcukyus.yansit;
import com.dd.plist.*;
import java.io.*;
import java.net.*;
import java.util.*;

/** iPhone'un Ekran Yansitma'sini karsilayan sunucu. Goruntu TCP, ses UDP ile gelir; hicbir sey biriktirilmeden cihaza verilir. */
final class Receiver {
    interface Out {
        void started(String phone); void stopped();
        /** Yeni goruntu bicimi; sps ve pps basliksizdir. */
        void config(byte[] sps, byte[] pps);
        /** Uzunluk onekleri 00000001'e cevrilmis kare. data yalnizca cagri suresince gecerlidir. */
        void frame(byte[] data, int n);
        void audioConfig(int type, int rate, int spf); void audio(byte[] aac); void audioStop(); void volume(float v); void log(String s);
    }
    static final String MODEL = "AppleTV3,2", VERSION = "220.68"; static final long FEATURES = mask(2, 7, 9, 12, 14, 19, 20, 21, 27, 30);
    private static long mask(int... b) { long m = 0; for (int i : b) m |= 1L << i; return m; }
    static String features() { return String.format(Locale.ROOT, "0x%X,0x%X", (int) FEATURES, (int) (FEATURES >>> 32)); }

    final byte[] seed; final String name, id; private final int w, h, fps; private final Out out; private ServerSocket main; private volatile boolean on = true;
    private final LinkedHashMap<String, Session> known = new LinkedHashMap<String, Session>();
    private Live live;
    Receiver(byte[] seed, String name, String id, int w, int h, int fps, Out out) { this.seed = seed; this.name = name; this.id = id; this.w = w; this.h = h; this.fps = fps; this.out = out; }
    String pk() { StringBuilder b = new StringBuilder(); for (byte x : new Session(seed).pub) b.append(String.format("%02x", x)); return b.toString(); }
    int start() throws IOException {
        ServerSocket s = new ServerSocket(); s.setReuseAddress(true); try { s.bind(new InetSocketAddress(7000)); } catch (IOException e) { s.close(); s = new ServerSocket(0); }
        main = s; thread("kapi", new Runnable() { public void run() { while (on) try { final Socket c = main.accept(); thread("kontrol", new Runnable() { public void run() { serve(c); } }); } catch (IOException e) { if (!on) return; } } }); return s.getLocalPort();
    }
    void stop() { on = false; close(main); end(null); }
    /** Yansitmayi bitirir; telefon baglantinin koptugunu gorur. */
    void disconnect() { end(null); }
    private static void close(Closeable c) { if (c != null) try { c.close(); } catch (IOException e) { /* zaten kapali */ } }
    private static Thread thread(String n, Runnable r) { Thread t = new Thread(r, n); t.setDaemon(true); t.start(); return t; }

    /** Suren tek yansitma. */
    private final class Live {
        final Session s; final Socket ctrl; volatile ServerSocket vs; volatile Socket vc; volatile DatagramSocket as, ac; volatile boolean dead;
        Live(Session s, Socket ctrl) { this.s = s; this.ctrl = ctrl; }
        /** Once isaret kalkar, sonra soket kapanir; boylece okuyan is parcacigi bunu kopma sanmaz. */
        synchronized void stopVideo() { ServerSocket a = vs; Socket b = vc; vs = null; vc = null; close(a); close(b); }
        synchronized void stopAudio() { DatagramSocket a = as, b = ac; as = ac = null; if (a != null) { a.close(); b.close(); out.audioStop(); } }
    }
    private synchronized Live live(Session s, Socket c) { if (live == null || live.s != s || live.ctrl != c) { end(null); live = new Live(s, c); } return live; }
    private void end(Socket ctrl) {
        Live l; synchronized (this) { l = live; if (l == null || ctrl != null && l.ctrl != ctrl) return; live = null; }
        l.dead = true; l.stopVideo(); l.stopAudio(); close(l.ctrl); out.stopped();
    }

    private static String line(InputStream in) throws IOException { StringBuilder b = new StringBuilder(); int c; while ((c = in.read()) != '\n') { if (c < 0) throw new EOFException(); if (b.length() > 4096) throw new IOException("uzun"); if (c != '\r') b.append((char) c); } return b.toString(); }
    private void serve(Socket c) {
        try {
            c.setTcpNoDelay(true); c.setKeepAlive(true); BufferedInputStream in = new BufferedInputStream(c.getInputStream()); OutputStream o = c.getOutputStream(); Session own = null;
            while (on) {
                String l = line(in); if (l.isEmpty()) continue; String[] q = l.split(" "); if (q.length < 3) return;
                Map<String, String> hd = new HashMap<String, String>(); while (!(l = line(in)).isEmpty()) { int i = l.indexOf(':'); if (i > 0) hd.put(l.substring(0, i).trim().toLowerCase(Locale.ROOT), l.substring(i + 1).trim()); }
                int n = hd.containsKey("content-length") ? Integer.parseInt(hd.get("content-length")) : 0; if (n < 0 || n > 4000000) return; byte[] body = new byte[n]; new DataInputStream(in).readFully(body);
                String key = hd.get("active-remote"); Session s;
                if (key == null) s = own == null ? own = new Session(seed) : own;
                else synchronized (known) { s = known.get(key); if (s == null) { known.put(key, s = new Session(seed)); if (known.size() > 8) known.remove(known.keySet().iterator().next()); } }
                Reply r = new Reply(); handle(q[0], q[1], hd, body, s, c, r);
                StringBuilder b = new StringBuilder(q[2]).append(r.code == 200 ? " 200 OK\r\n" : " 404 Not Found\r\n");
                if (hd.containsKey("cseq")) b.append("CSeq: ").append(hd.get("cseq")).append("\r\nServer: AirTunes/").append(VERSION).append("\r\n"); b.append(r.head);
                if (r.type != null) b.append("Content-Type: ").append(r.type).append("\r\n"); b.append("Content-Length: ").append(r.body.length).append("\r\n\r\n");
                byte[] hb = b.toString().getBytes("UTF-8"), all = Session.cat(hb, r.body); o.write(all); o.flush(); if (r.close) return;
                // yansitma surerken telefon iki saniyede bir haber verir; 20 saniye ses cikmazsa baglanti kopmustur
                Live v = live; if (v != null && v.ctrl == c) c.setSoTimeout(20000);
            }
        } catch (Exception e) { out.log("kontrol: " + e); } finally { close(c); end(c); }
    }
    private static final class Reply { int code = 200; String type; byte[] body = new byte[0]; String head = ""; boolean close; void plist(NSDictionary d) throws IOException { type = "application/x-apple-binary-plist"; body = BinaryPropertyListWriter.writeToArray(d); } }
    private static long num(NSDictionary d, String k, long def) { NSObject o = d.objectForKey(k); return o instanceof NSNumber ? ((NSNumber) o).longValue() : def; }

    private void handle(String m, String path, Map<String, String> hd, byte[] body, final Session s, Socket c, Reply r) throws Exception {
        if (path.equals("/info")) r.plist(info(s));
        else if (path.equals("/pair-setup")) { r.type = "application/octet-stream"; r.body = s.pub; }
        else if (path.equals("/pair-verify")) { r.type = "application/octet-stream"; r.body = s.verify(body); }
        else if (path.equals("/fp-setup")) { r.type = "application/octet-stream"; r.body = s.fp.setup(body); }
        else if (m.equals("SETUP")) setup((NSDictionary) PropertyListParser.parse(body), s, c, r);
        else if (m.equals("TEARDOWN")) teardown(body, s, r);
        else if (m.equals("RECORD")) r.head = "Audio-Latency: 11025\r\nAudio-Jack-Status: connected; type=analog\r\n";
        else if (m.equals("GET_PARAMETER")) { r.type = "text/parameters"; r.body = "volume: 0.000000\r\n".getBytes("US-ASCII"); }
        else if (m.equals("SET_PARAMETER")) {
            r.head = "Audio-Jack-Status: connected; type=analog\r\n"; String t = hd.get("content-type");
            if (t != null && t.contains("text/parameters")) for (String l : new String(body, "US-ASCII").split("\r?\n")) if (l.toLowerCase(Locale.ROOT).startsWith("volume:")) try { double db = Double.parseDouble(l.substring(7).trim()); out.volume(db <= -144 ? 0 : (float) Math.pow(10, Math.max(-30, Math.min(0, db)) / 20)); } catch (NumberFormatException e) { /* yok say */ }
        }
        else if (m.equals("OPTIONS")) r.head = "Public: ANNOUNCE, SETUP, RECORD, FLUSH, TEARDOWN, OPTIONS, GET_PARAMETER, SET_PARAMETER, POST, GET\r\n";
        else if (m.equals("FLUSH") || path.equals("/feedback") || path.equals("/audioMode") || path.equals("/command")) { /* yalnizca onay */ }
        else { r.code = 404; out.log("bilinmeyen istek " + m + " " + path); }
    }
    private NSDictionary info(Session s) {
        NSDictionary d = new NSDictionary(); NSArray af = new NSArray(2), al = new NSArray(2);
        for (int i = 0; i < 2; i++) {
            NSDictionary f = new NSDictionary(); f.put("audioInputFormats", 0x3FFFFFC); f.put("audioOutputFormats", 0x3FFFFFC); f.put("type", 100 + i); af.setValue(i, f);
            NSDictionary l = new NSDictionary(); l.put("audioType", "default"); l.put("inputLatencyMicros", false); l.put("type", 100 + i); al.setValue(i, l);
        }
        NSDictionary p = new NSDictionary(); p.put("features", 0xE); p.put("height", h); p.put("heightPhysical", false); p.put("heightPixels", h); p.put("maxFPS", fps); p.put("overscanned", false); p.put("refreshRate", 60); p.put("rotation", false);
        p.put("uuid", "e5f7a68d-7b0f-4305-984b-" + id.replace(":", "").toLowerCase(Locale.ROOT)); p.put("width", w); p.put("widthPhysical", false); p.put("widthPixels", w); NSArray ds = new NSArray(1); ds.setValue(0, p);
        d.put("audioFormats", af); d.put("audioLatencies", al); d.put("displays", ds); d.put("features", FEATURES); d.put("keepAliveSendStatsAsBody", 1); d.put("deviceID", id); d.put("macAddress", id); d.put("model", MODEL); d.put("name", name);
        d.put("pi", "b08f5a79-db29-4384-b456-" + id.replace(":", "").toLowerCase(Locale.ROOT)); d.put("sourceVersion", VERSION); d.put("statusFlags", 0x44); d.put("vv", 2); d.put("pk", new NSData(s.pub)); return d;
    }
    private static NSDictionary stream(NSDictionary d) { NSObject a = d.objectForKey("streams"); return a instanceof NSArray && ((NSArray) a).count() > 0 ? (NSDictionary) ((NSArray) a).objectAtIndex(0) : null; }
    private String phone = "iPhone";
    private void setup(NSDictionary d, Session s, Socket c, Reply r) throws Exception {
        if (d.containsKey("ekey") && d.containsKey("eiv")) { s.keys(((NSData) d.objectForKey("ekey")).bytes(), ((NSData) d.objectForKey("eiv")).bytes()); if (d.containsKey("name")) phone = d.objectForKey("name").toString(); r.type = "application/x-apple-binary-plist"; return; }
        NSDictionary st = stream(d); if (st == null || !s.ready()) { r.code = 404; return; } long type = num(st, "type", 0); NSDictionary o = new NSDictionary(), os = new NSDictionary(); os.put("type", type);
        if (type == 110) {
            Live l = live(s, c); l.stopVideo(); l.vs = new ServerSocket(0); final Live fl = l; final ServerSocket fs = l.vs; final Session.Video dec = s.video(unsigned(num(st, "streamConnectionID", 0)));
            thread("goruntu", new Runnable() { public void run() { video(fl, fs, dec); } }); os.put("dataPort", l.vs.getLocalPort()); o.put("eventPort", main.getLocalPort()); o.put("timingPort", 0); out.started(phone);
        } else if (type == 96) {
            Live l = live(s, c); l.stopAudio(); int ct = (int) num(st, "ct", 8), spf = (int) num(st, "spf", 480); long fmt = num(st, "audioFormat", 0x1000000) & 0xFFFFFFFFL; int rate = (int) num(st, "sr", fmt == 0x2000000 || fmt == 0x800000 ? 48000 : 44100);
            l.as = new DatagramSocket(0); l.ac = new DatagramSocket(0); l.as.setReceiveBufferSize(65536); final Live fl = l; final DatagramSocket fa = l.as, fc = l.ac; final Session.Audio dec = s.audio(); out.audioConfig(ct, rate, spf);
            thread("ses", new Runnable() { public void run() { audio(fl, fa, dec); } }); thread("ses-kontrol", new Runnable() { public void run() { byte[] b = new byte[2048]; try { while (true) fc.receive(new DatagramPacket(b, b.length)); } catch (IOException e) { /* kapandi */ } } });
            os.put("dataPort", fa.getLocalPort()); os.put("controlPort", fc.getLocalPort());
        } else { r.code = 404; out.log("bilinmeyen akis " + type); return; }
        NSArray a = new NSArray(1); a.setValue(0, os); o.put("streams", a); r.plist(o);
    }
    private void teardown(byte[] body, Session s, Reply r) throws Exception {
        NSDictionary st = body.length == 0 ? null : stream((NSDictionary) PropertyListParser.parse(body)); Live l = live; if (l == null || l.s != s) return;
        long t = st == null ? 0 : num(st, "type", 0); if (t == 96) l.stopAudio(); else if (t == 110) { l.stopVideo(); if (l.as == null) { r.close = true; } out.stopped(); } else r.close = true;
    }

    /** Long.toUnsignedString Android 8 oncesinde yok. */
    static String unsigned(long v) { java.math.BigInteger b = java.math.BigInteger.valueOf(v); return (v < 0 ? b.add(java.math.BigInteger.ONE.shiftLeft(64)) : b).toString(); }
    static int be(byte[] b, int i) { return (b[i] & 255) << 24 | (b[i + 1] & 255) << 16 | (b[i + 2] & 255) << 8 | b[i + 3] & 255; }
    /** Uzunluk oneklerini baslangic koduna cevirir; bozuksa false. */
    static boolean annexB(byte[] b, int n) { int i = 0; while (i + 4 <= n) { int k = be(b, i); if (k <= 0 || k > n - i - 4) return false; b[i] = b[i + 1] = b[i + 2] = 0; b[i + 3] = 1; i += 4 + k; } return i == n; }
    private void video(Live l, ServerSocket ss, Session.Video dec) {
        Socket c = null; int bad = 0;
        try {
            ss.setSoTimeout(15000); c = ss.accept(); synchronized (l) { if (l.vs != ss) return; l.vc = c; } c.setTcpNoDelay(true); DataInputStream in = new DataInputStream(new BufferedInputStream(c.getInputStream(), 65536)); byte[] head = new byte[128], buf = new byte[262144]; byte[] last = null;
            while (on && !l.dead) {
                in.readFully(head); int n = head[0] & 255 | (head[1] & 255) << 8 | (head[2] & 255) << 16 | (head[3] & 255) << 24, t = head[4] & 255; if (n < 0 || n > 12000000) throw new IOException("bozuk paket");
                if (n > buf.length) buf = new byte[n + n / 4]; in.readFully(buf, 0, n);
                if (t == 0) { dec.crypt(buf, n); if (annexB(buf, n)) { bad = 0; out.frame(buf, n); } else if (++bad == 30) throw new IOException("goruntu cozulemedi"); }
                else if (t == 1 && n >= 11) {
                    int sl = (buf[6] & 255) << 8 | buf[7] & 255, p = 8 + sl; if (sl <= 0 || p + 3 > n) continue; int pl = (buf[p + 1] & 255) << 8 | buf[p + 2] & 255; if (pl <= 0 || p + 3 + pl > n) continue;
                    byte[] all = Arrays.copyOf(buf, n); if (Arrays.equals(all, last)) continue; last = all; out.config(Arrays.copyOfRange(buf, 8, p), Arrays.copyOfRange(buf, p + 3, p + 3 + pl));
                }
            }
        } catch (Exception e) { if (!l.dead && l.vs == ss) out.log("goruntu: " + e); } finally { close(c); close(ss); if (l.vs == ss && !l.dead) end(l.ctrl); }
    }
    /** UDP ses: kucuk sira bozukluklari duzeltilir, kayip paket beklenmez. */
    private void audio(Live l, DatagramSocket s, Session.Audio dec) {
        byte[] b = new byte[4096]; DatagramPacket p = new DatagramPacket(b, b.length); int next = -1; TreeMap<Integer, byte[]> wait = new TreeMap<Integer, byte[]>();
        try {
            while (!l.dead) {
                p.setLength(b.length); s.receive(p); int n = p.getLength(); if (n <= 16 || (b[0] & 0xC0) != 0x80) continue; int seq = (b[2] & 255) << 8 | b[3] & 255;
                if (next < 0) next = seq; int d = (short) (seq - next); if (d < 0) { if (d > -200) continue; next = seq; wait.clear(); d = 0; } if (d > 60) { wait.clear(); next = seq; d = 0; }
                wait.put(next + d, dec.open(b, 12, n - 12));
                if (d > 4) next = wait.firstKey(); // dort paket (yaklasik 45 ms) gelmediyse kayip say
                byte[] a; while ((a = wait.remove(next)) != null) { out.audio(a); next++; } // anahtarlar sarmadan buyur
                if (next > 60000 && wait.isEmpty()) next &= 0xFFFF; if (next > 0xFFFF && wait.isEmpty()) next &= 0xFFFF;
            }
        } catch (Exception e) { if (!l.dead && l.as == s) out.log("ses: " + e); }
    }
}
