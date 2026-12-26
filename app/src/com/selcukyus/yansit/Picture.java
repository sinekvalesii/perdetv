package com.selcukyus.yansit;
import android.media.*;
import android.os.Build;
import android.view.Surface;
import java.nio.ByteBuffer;

/** Donanim cozucu: kare gelir gelmez cozulur, ekrana yalnizca en yenisi basilir. */
final class Picture {
    private final Surface surface; private MediaCodec codec; private Thread drain; private volatile boolean run;
    volatile int width, height, shown, dropped; volatile long delayUs; volatile String decoder = "";
    Picture(Surface s) { surface = s; }
    private static void put(byte[] x, MediaFormat f, String k) { ByteBuffer b = ByteBuffer.allocate(x.length + 4); b.put(new byte[]{0, 0, 0, 1}).put(x); b.flip(); f.setByteBuffer(k, b); }
    synchronized void config(byte[] sps, byte[] pps) throws Exception {
        stop(); Sps s = Sps.parse(sps); width = s.width > 0 ? s.width : 1280; height = s.height > 0 ? s.height : 720; Exception last = null;
        for (int k = 0; k < 3; k++) { // en hizli ayarla basla, cihaz kabul etmezse sadelestir
            if (k < 2 && s.fast == null && k == 1) continue; MediaFormat f = MediaFormat.createVideoFormat("video/avc", width, height); put(k < 2 && s.fast != null ? s.fast : sps, f, "csd-0"); put(pps, f, "csd-1"); f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1500000);
            if (k == 0) { if (Build.VERSION.SDK_INT >= 23) { f.setInteger("priority", 0); f.setInteger("operating-rate", 120); } if (Build.VERSION.SDK_INT >= 30) f.setInteger("low-latency", 1); }
            MediaCodec c = null;
            try { c = MediaCodec.createDecoderByType("video/avc"); c.configure(f, surface, null, 0); c.start(); c.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT); codec = c; decoder = c.getName(); last = null; break; } catch (Exception e) { last = e; if (c != null) c.release(); }
        }
        if (last != null) throw last; run = true; final MediaCodec c = codec; drain = new Thread(new Runnable() { public void run() { drain(c); } }, "cizim"); drain.setPriority(Thread.MAX_PRIORITY); drain.start();
    }
    @SuppressWarnings("deprecation") void frame(byte[] d, int n) {
        MediaCodec c = codec; if (c == null) return;
        while (run) { int i = c.dequeueInputBuffer(20000); if (i < 0) continue; ByteBuffer b = c.getInputBuffer(i); b.clear(); if (n > b.capacity()) { c.queueInputBuffer(i, 0, 0, 0, 0); return; } b.put(d, 0, n); c.queueInputBuffer(i, 0, n, System.nanoTime() / 1000, 0); return; }
    }
    private void drain(MediaCodec c) {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        try {
            while (run) {
                int i = c.dequeueOutputBuffer(info, 10000); if (i < 0) continue; long pts = info.presentationTimeUs;
                while (true) { int j = c.dequeueOutputBuffer(info, 0); if (j == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED || j == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) continue; if (j < 0) break; c.releaseOutputBuffer(i, false); dropped++; i = j; pts = info.presentationTimeUs; }
                c.releaseOutputBuffer(i, true); shown++; long x = System.nanoTime() / 1000 - pts; delayUs = delayUs == 0 ? x : (delayUs * 9 + x) / 10;
            }
        } catch (IllegalStateException e) { /* cozucu kapandi */ }
    }
    /** Kapatilmadigi halde calismiyor. */
    boolean broken() { return run && codec != null; }
    synchronized void stop() {
        run = false; MediaCodec c = codec; codec = null; if (c == null) return; try { if (drain != null) drain.join(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        try { c.stop(); } catch (IllegalStateException e) { /* zaten durmus */ } c.release(); delayUs = 0;
    }
}
