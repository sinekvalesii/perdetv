package com.selcukyus.perde;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Yalniz yerel agda, anahtar bilen telefona acik kucuk sunucu. */
public final class PhoneServer {
    public interface Handler { void command(String action, String value); String state(); }
    private final ServerSocket ss; private final String key; private final byte[] page; private final Handler h;
    private final ExecutorService pool = new ThreadPoolExecutor(0, 16, 20, TimeUnit.SECONDS, new SynchronousQueue<Runnable>(), new ThreadPoolExecutor.AbortPolicy());
    private final Set<Socket> open = Collections.synchronizedSet(new HashSet<Socket>());

    public PhoneServer(int port, String key, byte[] page, Handler h) throws IOException {
        this.key = key; this.page = page; this.h = h; ss = new ServerSocket(); ss.setReuseAddress(true); ss.bind(new InetSocketAddress(port));
        Thread t = new Thread(new Runnable() { public void run() { accept(); } }, "telefon"); t.setDaemon(true); t.start();
    }
    private void accept() {
        while (!ss.isClosed()) try {
            final Socket s = ss.accept(); InetAddress a = s.getInetAddress();
            if (!a.isSiteLocalAddress() && !a.isLoopbackAddress() && !a.isLinkLocalAddress()) { s.close(); continue; }
            s.setSoTimeout(15000); s.setTcpNoDelay(true); open.add(s);
            try { pool.execute(new Runnable() { public void run() { try { serve(s); } catch (IOException e) { /* baglanti bitti */ } finally { open.remove(s); try { s.close(); } catch (IOException e) { /* kapali */ } } } }); }
            catch (RejectedExecutionException e) { open.remove(s); s.close(); }
        } catch (IOException e) { try { Thread.sleep(100); } catch (InterruptedException x) { return; } }
    }
    public void stop() { try { ss.close(); } catch (IOException e) { /* kapali */ } synchronized (open) { for (Socket s : open) try { s.close(); } catch (IOException e) { /* kapali */ } } pool.shutdownNow(); }

    private static String line(InputStream in) throws IOException {
        StringBuilder b = new StringBuilder(); int c;
        while ((c = in.read()) >= 0 && c != '\n') { if (c != '\r') b.append((char) c); if (b.length() > 8192) throw new IOException(); }
        return c < 0 && b.length() == 0 ? null : b.toString();
    }
    private void serve(Socket s) throws IOException {
        InputStream in = new BufferedInputStream(s.getInputStream()); OutputStream out = s.getOutputStream(); String l;
        while ((l = line(in)) != null) {
            if (l.isEmpty()) continue;
            String[] q = l.split(" "); int len = 0; if (q.length < 2) return;
            while ((l = line(in)) != null && !l.isEmpty()) if (l.toLowerCase(Locale.ROOT).startsWith("content-length:")) try { len = Integer.parseInt(l.substring(15).trim()); } catch (NumberFormatException e) { return; }
            if (len < 0 || len > 20000) return;
            byte[] body = new byte[len]; int n = 0, k; while (n < len && (k = in.read(body, n, len - n)) > 0) n += k;
            int m = q[1].indexOf('?'); String path = m < 0 ? q[1] : q[1].substring(0, m);
            Map<String, String> p = parse(m < 0 ? "" : q[1].substring(m + 1)); p.putAll(parse(new String(body, 0, n, "UTF-8")));
            if (!key.equals(p.get("k"))) reply(out, "403 Forbidden", "text/plain", "TV ekranindaki kareyi yeniden okut".getBytes("UTF-8"));
            else if (path.equals("/")) reply(out, "200 OK", "text/html", page);
            else if (path.equals("/c") && q[0].equals("POST")) { if (p.get("a") != null) h.command(p.get("a"), p.get("v") == null ? "" : p.get("v")); reply(out, "200 OK", "application/json", h.state().getBytes("UTF-8")); }
            else reply(out, "404 Not Found", "text/plain", new byte[0]);
        }
    }
    private static Map<String, String> parse(String s) throws IOException {
        Map<String, String> m = new HashMap<String, String>();
        for (String x : s.split("&")) { int i = x.indexOf('='); if (i > 0) try { m.put(x.substring(0, i), URLDecoder.decode(x.substring(i + 1), "UTF-8")); } catch (IllegalArgumentException e) { /* bozuk alan */ } }
        return m;
    }
    private static void reply(OutputStream o, String st, String type, byte[] b) throws IOException {
        ByteArrayOutputStream x = new ByteArrayOutputStream();
        x.write(("HTTP/1.1 " + st + "\r\nContent-Type: " + type + "; charset=utf-8\r\nContent-Length: " + b.length + "\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Frame-Options: DENY\r\n\r\n").getBytes("UTF-8"));
        x.write(b); o.write(x.toByteArray()); o.flush();
    }
    public static String localIp() {
        String best = null;
        try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!n.isUp() || n.isLoopback()) continue;
            for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address && a.isSiteLocalAddress()) { if (best == null || n.getName().startsWith("wlan") || n.getName().startsWith("eth")) best = a.getHostAddress(); }
        } } catch (SocketException e) { return null; }
        return best;
    }
}
