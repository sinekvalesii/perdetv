package com.selcukyus.perde;
import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;
import com.selcukyus.perde.ui.*;
import java.util.ArrayList;

/** Arayuz ekranlarini ust uste cizer. Ekran yokken yalnizca bildirim gosterir ve dokunusu alta birakir. */
public final class UiView extends View {
    public final ArrayList<Screen> stack = new ArrayList<Screen>();
    private String toast;
    private final Runnable hide = new Runnable() { public void run() { toast = null; sync(); } };

    private long stage = -1;
    private final Runnable anim = new Runnable() { public void run() {
        Screen t = top(); if (t == null || t.every() <= 0) return;
        t.tick(); invalidate(); postDelayed(this, t.every());
    } };
    public void openStage() { stage = 0; invalidate(); }
    public UiView(Context c) { super(c); setWillNotDraw(false); }
    public Screen top() { return stack.isEmpty() ? null : stack.get(stack.size() - 1); }
    public void push(Screen s) { stack.add(s); sync(); }
    public void pop() { if (!stack.isEmpty()) stack.remove(stack.size() - 1); sync(); }
    public void clear() { stack.clear(); sync(); }
    public void toast(String s) { toast = s; removeCallbacks(hide); postDelayed(hide, 3200); sync(); }
    public void sync() { setKeepScreenOn(top() != null && top().pad() != null); removeCallbacks(anim); Screen t = top(); if (t != null && t.every() > 0) postDelayed(anim, t.every()); setVisibility(stack.isEmpty() && toast == null ? GONE : VISIBLE); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float uk = Math.min(getWidth() / 1280f, getHeight() / 720f), ox = (getWidth() - 1280 * uk) / 2, oy = (getHeight() - 720 * uk) / 2;
        c.save(); c.translate(ox, oy); c.scale(uk, uk);
        int i = stack.size() - 1;
        while (i > 0 && !stack.get(i).opaque()) i--;
        for (i = Math.max(0, i); i < stack.size(); i++) stack.get(i).draw(c);
        if (toast != null) {
            String t = G.fit(toast, 23, true, 1080);
            float w = G.width(t, 23, true) / 2 + 28;
            G.rect(c, 640 - w, 28, 640 + w, 84, 28, 0xF5FFFFFF);
            G.text(c, t, 640, 64, 23, true, G.ONFOCUS, 1);
        }
        if (stage >= 0) {
            long now = android.os.SystemClock.uptimeMillis(); if (stage == 0) stage = now;
            float k = (now - stage - 250) / 1100f;
            if (k < 1) { G.stage(c, Math.max(0, k)); postInvalidateOnAnimation(); } else stage = -1;
        }
        c.restore();
    }
    /** Fare tekerlegi ekrandaki listeyi kaydirir. */
    public void wheel(int d, float px, float py) {
        Screen s = top(); if (s == null) return; float k = Math.min(getWidth() / 1280f, getHeight() / 720f);
        if (s.wheel(d, (px - (getWidth() - 1280 * k) / 2) / k, (py - (getHeight() - 720 * k) / 2) / k)) invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        Screen s = top();
        if (s == null) return false;
        if (e.getAction() == MotionEvent.ACTION_UP) { float k = Math.min(getWidth() / 1280f, getHeight() / 720f); boolean h = s.holdable() && e.getEventTime() - e.getDownTime() > 600; float x = (e.getX() - (getWidth() - 1280 * k) / 2) / k, y = (e.getY() - (getHeight() - 720 * k) / 2) / k; if (h) s.press(x, y, Screen.HOLD); else s.click(x, y); invalidate(); }
        return true;
    }
}
