package com.selcukyus.yansit;
import android.media.*;
import java.nio.ByteBuffer;

/** AAC ses: cozulup hemen calinir; hoparlor kuyrugu uzarsa paket atilir, boylece ses goruntunun gerisine dusmez. */
final class Sound {
    private MediaCodec codec; private AudioTrack track; private long written, head, wrap; private int limit; private float vol = 1; volatile int queuedMs;
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    @SuppressWarnings("deprecation") synchronized void start(int type, int rate, int spf) throws Exception {
        stop(); if (type != 8 && type != 4) throw new Exception("Bu ses bicimi desteklenmiyor (" + type + ")");
        MediaFormat f = MediaFormat.createAudioFormat("audio/mp4a-latm", rate, 2); int sf = rate == 48000 ? 3 : 4;
        // AudioSpecificConfig: ELD icin nesne turu 39, 480 orneklik kare; LC icin 2
        byte[] csd; if (type == 8) { long v = 31L << 27 | 7L << 21 | (long) sf << 17 | 2L << 13 | (spf == 480 ? 1L : 0L) << 12; csd = new byte[]{(byte) (v >> 24), (byte) (v >> 16), (byte) (v >> 8), (byte) v}; f.setInteger(MediaFormat.KEY_AAC_PROFILE, 39); }
        else { int v = 2 << 11 | sf << 7 | 2 << 3; csd = new byte[]{(byte) (v >> 8), (byte) v}; }
        f.setByteBuffer("csd-0", ByteBuffer.wrap(csd)); codec = MediaCodec.createDecoderByType("audio/mp4a-latm"); codec.configure(f, null, null, 0); codec.start();
        int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
        track = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, min * 2, AudioTrack.MODE_STREAM); track.setVolume(vol); track.play(); written = head = wrap = 0; limit = min / 4 + rate * 90 / 1000; // en kucuk tampon + 90 ms
    }
    synchronized void volume(float v) { vol = v; if (track != null) track.setVolume(v); }
    synchronized void play(byte[] a) {
        if (codec == null || a.length == 0) return; int i = codec.dequeueInputBuffer(5000); if (i >= 0) { ByteBuffer b = codec.getInputBuffer(i); b.clear(); b.put(a, 0, Math.min(a.length, b.capacity())); codec.queueInputBuffer(i, 0, Math.min(a.length, b.capacity()), System.nanoTime() / 1000, 0); }
        int o; while ((o = codec.dequeueOutputBuffer(info, 0)) >= 0 || o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED || o == MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED) {
            if (o < 0) continue; long p = track.getPlaybackHeadPosition() & 0xFFFFFFFFL; if (p < head) wrap += 1L << 32; head = p; long q = written - wrap - p; queuedMs = (int) (q * 1000 / track.getSampleRate());
            if (info.size > 0 && q < limit) { ByteBuffer b = codec.getOutputBuffer(o); byte[] pcm = new byte[info.size]; b.position(info.offset); b.get(pcm); int w = track.write(pcm, 0, pcm.length); if (w > 0) written += w / 4; }
            codec.releaseOutputBuffer(o, false);
        }
    }
    synchronized void stop() { if (codec != null) { try { codec.stop(); } catch (IllegalStateException e) { /* durmus */ } codec.release(); codec = null; } if (track != null) { try { track.pause(); track.flush(); } catch (IllegalStateException e) { /* durmus */ } track.release(); track = null; } }
}
