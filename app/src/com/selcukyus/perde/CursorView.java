package com.selcukyus.perde;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public final class CursorView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path a = new Path(); private final float s;
    public CursorView(Context c, float scale) {
        super(c); s = scale;
        a.moveTo(3, 3); a.lineTo(3, 37); a.lineTo(12, 29); a.lineTo(18, 42); a.lineTo(25, 39); a.lineTo(19, 26); a.lineTo(31, 26); a.close();
        p.setStrokeJoin(Paint.Join.ROUND);
    }
    @Override protected void onMeasure(int w, int h) { setMeasuredDimension((int) (36 * s), (int) (46 * s)); }
    @Override protected void onDraw(Canvas c) {
        c.scale(s, s);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5); p.setColor(0xFF141416); c.drawPath(a, p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); c.drawPath(a, p);
    }
}
