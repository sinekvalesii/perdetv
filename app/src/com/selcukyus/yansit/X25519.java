package com.selcukyus.yansit;
import java.math.BigInteger;
import java.security.SecureRandom;

/** RFC 7748 X25519 anahtar anlasmasi. Baglanti basina iki kez calisir; anahtar tek kullanimliktir. */
final class X25519 {
    private static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19)), A24 = BigInteger.valueOf(121665), TWO = BigInteger.valueOf(2);
    static byte[] secret() { byte[] b = new byte[32]; new SecureRandom().nextBytes(b); return b; }
    static byte[] pub(byte[] secret) { byte[] g = new byte[32]; g[0] = 9; return mul(secret, g); }
    private static BigInteger num(byte[] le) { byte[] b = new byte[33]; for (int i = 0; i < 32; i++) b[32 - i] = le[i]; return new BigInteger(b); }
    static byte[] mul(byte[] secret, byte[] point) {
        byte[] k = secret.clone(), u = point.clone(); k[0] &= 248; k[31] &= 127; k[31] |= 64; u[31] &= 127;
        BigInteger x1 = num(u).mod(P), x2 = BigInteger.ONE, z2 = BigInteger.ZERO, x3 = x1, z3 = BigInteger.ONE; int swap = 0;
        for (int t = 254; t >= 0; t--) {
            int b = k[t >> 3] >> (t & 7) & 1; if ((swap ^ b) == 1) { BigInteger q = x2; x2 = x3; x3 = q; q = z2; z2 = z3; z3 = q; } swap = b;
            BigInteger a = x2.add(z2), aa = a.multiply(a).mod(P), c = x2.subtract(z2), bb = c.multiply(c).mod(P), e = aa.subtract(bb), da = x3.subtract(z3).multiply(a).mod(P), cb = x3.add(z3).multiply(c).mod(P);
            BigInteger s = da.add(cb), d = da.subtract(cb); x3 = s.multiply(s).mod(P); z3 = d.multiply(d).mod(P).multiply(x1).mod(P); x2 = aa.multiply(bb).mod(P); z2 = e.multiply(aa.add(A24.multiply(e))).mod(P);
        }
        if (swap == 1) { x2 = x3; z2 = z3; }
        byte[] be = x2.multiply(z2.modPow(P.subtract(TWO), P)).mod(P).toByteArray(), o = new byte[32]; for (int i = 0; i < 32 && i < be.length; i++) o[i] = be[be.length - 1 - i]; return o;
    }
}
