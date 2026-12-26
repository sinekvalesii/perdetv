package com.selcukyus.yansit;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import net.i2p.crypto.eddsa.*;
import net.i2p.crypto.eddsa.spec.*;

/** Bir telefon baglantisinin kimlik dogrulamasi ve sifre cozme durumu. */
final class Session {
    private final EdDSAPrivateKey priv; final byte[] pub;
    private byte[] theirEd, ours, theirs, secret; private byte[] ekey, eiv;
    final Fp fp = new Fp(); boolean verified;
    /** seed: 32 bayt; TV'nin degismeyen kimligi. */
    Session(byte[] seed) { EdDSAPrivateKeySpec s = new EdDSAPrivateKeySpec(seed, EdDSANamedCurveTable.getByName("Ed25519")); priv = new EdDSAPrivateKey(s); pub = s.getA().toByteArray(); }
    static byte[] sha(byte[]... p) throws Exception { MessageDigest m = MessageDigest.getInstance("SHA-512"); for (byte[] b : p) m.update(b); return m.digest(); }
    static byte[] utf(String s) throws Exception { return s.getBytes("UTF-8"); }
    private Cipher pairCipher() throws Exception {
        Cipher c = Cipher.getInstance("AES/CTR/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(sha(utf("Pair-Verify-AES-Key"), secret), 0, 16, "AES"), new IvParameterSpec(sha(utf("Pair-Verify-AES-IV"), secret), 0, 16)); return c;
    }
    static byte[] cat(byte[] a, byte[] b) { byte[] o = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); return o; }
    byte[] verify(byte[] d) throws Exception {
        if (d.length < 68) return new byte[0];
        if (d[0] > 0) {
            theirs = Arrays.copyOfRange(d, 4, 36); theirEd = Arrays.copyOfRange(d, 36, 68);
            byte[] k = X25519.secret(); ours = X25519.pub(k); secret = X25519.mul(k, theirs);
            EdDSAEngine e = new EdDSAEngine(MessageDigest.getInstance("SHA-512")); e.initSign(priv);
            return cat(ours, pairCipher().doFinal(e.signOneShot(cat(ours, theirs))));
        }
        if (ours == null) return new byte[0];
        Cipher c = pairCipher(); byte[] all = c.doFinal(cat(new byte[64], Arrays.copyOfRange(d, 4, 68)));
        EdDSAEngine e = new EdDSAEngine(MessageDigest.getInstance("SHA-512")); e.initVerify(new EdDSAPublicKey(new EdDSAPublicKeySpec(theirEd, EdDSANamedCurveTable.getByName("Ed25519"))));
        verified = e.verifyOneShot(cat(theirs, ours), Arrays.copyOfRange(all, 64, 128)); return new byte[0];
    }
    void keys(byte[] ekey, byte[] eiv) { this.ekey = ekey; this.eiv = eiv; }
    boolean ready() { return ekey != null; }
    private byte[] master() throws Exception { byte[] k = fp.key(ekey); return secret == null ? k : Arrays.copyOf(sha(k, secret), 16); }
    Video video(String stream) throws Exception { byte[] m = master(); return new Video(Arrays.copyOf(sha(utf("AirPlayStreamKey" + stream), m), 16), Arrays.copyOf(sha(utf("AirPlayStreamIV" + stream), m), 16)); }
    Audio audio() throws Exception { return new Audio(master(), eiv); }

    /** AES-CTR; blok artigi paketler arasinda tasinir. */
    static final class Video {
        private final Cipher c; private final byte[] og = new byte[16]; private int left;
        Video(byte[] key, byte[] iv) throws Exception { c = Cipher.getInstance("AES/CTR/NoPadding"); c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv)); }
        void crypt(byte[] v, int n) throws Exception {
            int p = Math.min(left, n); for (int i = 0; i < p; i++) v[i] ^= og[16 - left + i]; left -= p; if (p == n) return;
            int full = (n - p) / 16 * 16, rest = n - p - full; if (full > 0) c.update(v, p, full, v, p);
            if (rest > 0) { Arrays.fill(og, (byte) 0); System.arraycopy(v, n - rest, og, 0, rest); byte[] k = c.update(og, 0, 16); System.arraycopy(k, 0, og, 0, 16); System.arraycopy(og, 0, v, n - rest, rest); left = 16 - rest; }
        }
    }
    static final class Audio {
        private final Cipher c; private final SecretKeySpec k; private final IvParameterSpec iv;
        Audio(byte[] key, byte[] iv) throws Exception { k = new SecretKeySpec(key, 0, 16, "AES"); this.iv = new IvParameterSpec(iv); c = Cipher.getInstance("AES/CBC/NoPadding"); }
        byte[] open(byte[] d, int off, int n) throws Exception { c.init(Cipher.DECRYPT_MODE, k, iv); byte[] o = Arrays.copyOfRange(d, off, off + n); int full = n / 16 * 16; if (full > 0) { byte[] x = c.doFinal(o, 0, full); System.arraycopy(x, 0, o, 0, full); } return o; }
    }
}
