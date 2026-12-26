package com.selcukyus.yansit;
import java.io.*;
import java.net.*;
import java.util.*;

/** TV'yi telefonun Ekran Yansitma listesinde gosterir: kucuk bir mDNS / DNS-SD yanitlayicisi (RFC 6762, 6763). */
final class Discovery {
    private static final int A = 1, PTR = 12, TXT = 16, SRV = 33, ANY = 255, FLUSH = 0x8000; private static final String LOCAL = "local", ALL = "_services._dns-sd._udp.local";
    private final List<Node> on = new ArrayList<Node>();
    /** Ev agindaki IPv4 adresleri. */
    static List<InetAddress> addresses() {
        List<InetAddress> l = new ArrayList<InetAddress>();
        try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) { if (!n.isUp() || n.isLoopback() || n.isPointToPoint() || !n.supportsMulticast()) continue; String k = n.getName(); if (k.startsWith("rmnet") || k.startsWith("dummy") || k.startsWith("p2p")) continue; for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address && !a.isLinkLocalAddress()) l.add(a); } } catch (SocketException e) { /* ag yok */ }
        return l;
    }
    synchronized void start(Receiver r, int port, List<InetAddress> where) throws IOException {
        stop(); String pk = r.pk(), f = Receiver.features(), hx = r.id.replace(":", ""), host = "perde-" + hx.substring(6).toLowerCase(Locale.ROOT);
        String[] av = {"deviceid=" + r.id, "features=" + f, "srcvers=" + Receiver.VERSION, "flags=0x44", "vv=2", "model=" + Receiver.MODEL, "rhd=5.6.0.0", "pw=false", "pk=" + pk};
        String[] tv = {"ch=2", "cn=1,3", "da=true", "et=0,3,5", "ek=1", "ft=" + f, "am=" + Receiver.MODEL, "md=0,1,2", "sr=44100", "ss=16", "sv=false", "sm=false", "tp=UDP", "txtvers=1", "sf=0x44", "vs=" + Receiver.VERSION, "vn=65537", "pk=" + pk};
        IOException last = null; for (InetAddress w : where) try { on.add(new Node(w, host, port, new Service(r.name, "_airplay._tcp.local", av), new Service(hx + "@" + r.name, "_raop._tcp.local", tv))); } catch (IOException e) { last = e; }
        if (on.isEmpty() && last != null) throw last;
    }
    synchronized void stop() { for (Node n : on) n.close(); on.clear(); }

    static final class Service { final String name, type; final byte[] txt; Service(String n, String t, String[] kv) throws IOException { name = n; type = t; ByteArrayOutputStream b = new ByteArrayOutputStream(); for (String s : kv) { byte[] x = s.getBytes("UTF-8"); b.write(x.length); b.write(x); } txt = b.toByteArray(); } }

    /** DNS iletisi yazar; adlar sikistirilmaz. label: icinde nokta olabilen ilk etiket ya da null. */
    static final class Msg {
        final ByteArrayOutputStream b = new ByteArrayOutputStream(); final DataOutputStream o = new DataOutputStream(b); int count;
        void name(String label, String rest) throws IOException { if (label != null) { byte[] x = label.getBytes("UTF-8"); int n = x.length; while (n > 63 || n < x.length && (x[n] & 0xC0) == 0x80) n--; o.write(n); o.write(x, 0, n); } for (String s : rest.split("\\.")) { byte[] x = s.getBytes("UTF-8"); o.write(x.length); o.write(x); } o.write(0); }
        void rec(String label, String rest, int type, boolean unique, int ttl, byte[] data) throws IOException { name(label, rest); o.writeShort(type); o.writeShort(1 | (unique ? FLUSH : 0)); o.writeInt(ttl); o.writeShort(data.length); o.write(data); count++; }
        static byte[] nameData(String label, String rest) throws IOException { Msg m = new Msg(); m.name(label, rest); return m.b.toByteArray(); }
        static byte[] srv(int port, String host) throws IOException { Msg m = new Msg(); m.o.writeInt(0); m.o.writeShort(port); m.name(null, host + "." + LOCAL); return m.b.toByteArray(); }
    }
    /** Okunan soru. */
    static final class Ask { List<String> label = new ArrayList<String>(); int type; boolean unicast; }
    /** Sikistirilmis adi okur; bozuk ya da donguye giren iletide hata verir. Donus: addan sonraki yer. */
    static int name(byte[] d, int n, int i, List<String> out) throws IOException {
        int end = -1, hops = 0;
        while (true) {
            if (i >= n) throw new IOException("kisa"); int l = d[i] & 255; if (l == 0) return end < 0 ? i + 1 : end;
            if ((l & 0xC0) == 0xC0) { if (i + 1 >= n || ++hops > 20) throw new IOException("dongu"); if (end < 0) end = i + 2; i = (l & 63) << 8 | d[i + 1] & 255; continue; }
            if (l > 63 || i + 1 + l > n) throw new IOException("etiket"); out.add(new String(d, i + 1, l, "UTF-8")); i += 1 + l;
        }
    }
    static List<Ask> asks(byte[] d, int n) throws IOException {
        List<Ask> l = new ArrayList<Ask>(); if (n < 12 || (d[2] & 0x80) != 0) return l; int q = Math.min(40, (d[4] & 255) << 8 | d[5] & 255), i = 12;
        for (int k = 0; k < q; k++) { Ask a = new Ask(); i = name(d, n, i, a.label); if (i + 4 > n) throw new IOException("kisa"); a.type = (d[i] & 255) << 8 | d[i + 1] & 255; a.unicast = (d[i + 2] & 0x80) != 0; i += 4; l.add(a); } return l;
    }

    private static final class Node implements Runnable {
        final MulticastSocket s; final InetAddress me, group = InetAddress.getByAddress(new byte[]{(byte) 224, 0, 0, (byte) 251}); final String host; final int port; final Service[] sv; volatile boolean dead; private long lastAll;
        Node(InetAddress me, String host, int port, Service... sv) throws IOException {
            this.me = me; this.host = host; this.port = port; this.sv = sv; s = new MulticastSocket(null); s.setReuseAddress(true); s.bind(new InetSocketAddress(5353));
            NetworkInterface n = NetworkInterface.getByInetAddress(me); if (n != null) s.setNetworkInterface(n); s.setTimeToLive(255); if (n != null) s.joinGroup(new InetSocketAddress(group, 5353), n); else s.joinGroup(group);
            Thread t = new Thread(this, "duyuru-dinle"); t.setDaemon(true); t.start();
            t = new Thread(new Runnable() { public void run() { try { for (int w : new int[]{0, 1000, 2000, 8000}) { Thread.sleep(w); if (dead) return; send(reply(null, 0, 4500), group, 5353); } } catch (Exception e) { /* ag degisti; yeniden baslatilir */ } } }, "duyuru"); t.setDaemon(true); t.start();
        }
        private void send(byte[] b, InetAddress to, int p) throws IOException { if (b != null) s.send(new DatagramPacket(b, b.length, to, p)); }
        private boolean is(Ask a, String... n) { if (a.label.size() != n.length) return false; for (int i = 0; i < n.length; i++) if (!a.label.get(i).equalsIgnoreCase(n[i])) return false; return true; }
        /** legacy: sorunun kendisi (5353 disindan soran basit istemciler icin) ya da null. q null ise tam duyuru. */
        private byte[] reply(List<Ask> q, int id, int ttl) throws IOException {
            boolean addr = q == null; boolean[] ptr = new boolean[sv.length], one = new boolean[sv.length]; boolean list = q == null; if (q == null) { Arrays.fill(ptr, true); Arrays.fill(one, true); }
            else for (Ask a : q) {
                boolean any = a.type == ANY; if (is(a, host, LOCAL) && (any || a.type == A)) addr = true; if (is(a, "_services", "_dns-sd", "_udp", LOCAL) && (any || a.type == PTR)) list = true;
                for (int i = 0; i < sv.length; i++) { String[] t = sv[i].type.split("\\."); if (is(a, t) && (any || a.type == PTR)) ptr[i] = one[i] = true; if (is(a, sv[i].name, t[0], t[1], t[2]) && (any || a.type == SRV || a.type == TXT)) one[i] = true; }
            }
            Msg m = new Msg(); boolean legacy = id != 0, u = !legacy; int low = ttl == 0 ? 0 : legacy ? 10 : 120, hi = ttl == 0 ? 0 : legacy ? 10 : ttl;
            for (int i = 0; i < sv.length; i++) { Service v = sv[i]; if (list) m.rec(null, ALL, PTR, false, hi, Msg.nameData(null, v.type)); if (ptr[i]) m.rec(null, v.type, PTR, false, hi, Msg.nameData(v.name, v.type)); if (one[i]) { m.rec(v.name, v.type, SRV, u, low, Msg.srv(port, host)); m.rec(v.name, v.type, TXT, u, hi, v.txt); addr = true; } }
            if (addr) m.rec(null, host + "." + LOCAL, A, u, low, me.getAddress()); if (m.count == 0) return null;
            Msg h = new Msg(); h.o.writeShort(id); h.o.writeShort(0x8400); h.o.writeShort(legacy ? q.size() : 0); h.o.writeShort(m.count); h.o.writeInt(0);
            if (legacy) for (Ask a : q) { for (String l : a.label) { byte[] x = l.getBytes("UTF-8"); h.o.write(x.length); h.o.write(x); } h.o.write(0); h.o.writeShort(a.type); h.o.writeShort(1); }
            h.o.write(m.b.toByteArray()); return h.b.toByteArray();
        }
        public void run() {
            byte[] b = new byte[9000]; DatagramPacket p = new DatagramPacket(b, b.length);
            while (!dead) try {
                p.setLength(b.length); s.receive(p); List<Ask> q; try { q = asks(b, p.getLength()); } catch (IOException e) { continue; } if (q.isEmpty()) continue;
                if (p.getPort() != 5353) { int id = (b[0] & 255) << 8 | b[1] & 255; send(reply(q, id == 0 ? 1 : id, 10), p.getAddress(), p.getPort()); continue; }
                byte[] r = reply(q, 0, 4500); if (r == null) continue; boolean uni = true; for (Ask a : q) uni &= a.unicast; if (uni) send(r, p.getAddress(), 5353);
                long now = System.nanoTime() / 1000000; if (!uni || now - lastAll > 1000) { lastAll = now; send(r, group, 5353); }
            } catch (IOException e) { if (dead) return; try { Thread.sleep(500); } catch (InterruptedException x) { return; } }
        }
        /** Telefonun listesinden hemen silinsin diye veda iletisi gonderir. */
        void close() { try { send(reply(null, 0, 0), group, 5353); } catch (IOException e) { /* ag gitmis */ } dead = true; s.close(); }
    }
}
