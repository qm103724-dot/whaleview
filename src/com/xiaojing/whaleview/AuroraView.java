package com.xiaojing.whaleview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** 深色渐变背景 */
public class AuroraView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean init;
    public AuroraView(Context c) { super(c); }
    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (!init) {
            p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF0D1524, 0xFF0A0F18, 0xFF080B12}, null, Shader.TileMode.CLAMP));
            init = true;
        }
        c.drawRect(0, 0, w, h, p);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setShader(new RadialGradient(w * 0.5f, h * 0.18f, w * 0.7f,
            new int[]{0x334DA3FF, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, g);
    }
}
