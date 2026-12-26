package com.selcukyus.perde.ui;
import android.graphics.Canvas;
import java.util.ArrayList;

public abstract class Screen {
    public static final int UP = 1, DOWN = 2, LEFT = 3, RIGHT = 4, OK = 5, HOLD = 6;
    /** Ekranin komut gonderdigi yer. */
    public interface Host { void act(String cmd, Object arg); }
    protected Host host;
    protected int row, col;
    private final ArrayList<float[]> hits = new ArrayList<float[]>();

    public abstract void draw(Canvas c);
    /** @return tus kullanildi mi */
    public abstract boolean key(int k);
    /** Geri tusu: true ise ekran kendisi tuketti. */
    public boolean back() { return false; }
    public boolean opaque() { return true; }
    /** Canlandirma araligi (ms); 0 ise duragan ekran. */
    public int every() { return 0; }
    public void tick() { }
    /** Ok ve ENTER tuslarinin basili/birakildi hali (oyunlar icin). */
    public void hold(int k, boolean down) { }
    /** Telefon oyun kolu: "race", "brick" veya null. */
    public String pad() { return null; }
    public void pad(int slot, float steer, boolean brake, boolean go) { }

    /** Fare kullaniliyor mu: tasan satirlarda sag/sol oklari gosterilir. */
    public static boolean mouse;
    /** Fare tekerlegi. d: 1 asagi, -1 yukari; x,y imlecin yeri. Oyunlar ve oynatici kullanmaz. */
    public boolean wheel(int d, float x, float y) { return pad() == null && every() == 0 && opaque() && key(d > 0 ? DOWN : UP); }
    /** Fareyle basili tutmak kumandadaki ENTER basili ile ayni mi? */
    public boolean holdable() { return false; }

    protected void clearHits() { hits.clear(); }
    protected boolean hit(float l, float t, float r, float b, int row, int col) {
        hits.add(new float[]{l, t, r, b, row, col});
        return this.row == row && this.col == col;
    }
    public boolean click(float x, float y) { return press(x, y, OK); }
    public boolean press(float x, float y, int k) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            float[] h = hits.get(i);
            if (x >= h[0] && x <= h[2] && y >= h[1] && y <= h[3]) { row = (int) h[4]; col = (int) h[5]; return key(k); }
        }
        return false;
    }
}
