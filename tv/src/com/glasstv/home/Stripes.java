package com.glasstv.home;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Bundle;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** A sharpness test: asks the TV for a 4K drawing surface and fills a box with lines one 4K pixel wide. */
public final class Stripes extends Activity implements SurfaceHolder.Callback {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SurfaceView v = new SurfaceView(this);
        v.getHolder().setFormat(PixelFormat.RGBX_8888);
        v.getHolder().setFixedSize(3840, 2160);
        v.getHolder().addCallback(this);
        setContentView(v);
    }

    @Override
    public void surfaceCreated(SurfaceHolder h) { }

    @Override
    public void surfaceChanged(SurfaceHolder h, int format, int w, int ht) {
        Log.w("GlassTv", "stripes surface " + w + "x" + ht);
        if (w < 3840) return;
        Canvas c = h.lockCanvas();
        if (c == null) return;
        try {
            Paint p = new Paint();
            c.drawColor(0xff101418);
            box(c, p, 520, 1);
            box(c, p, 2120, 2);
            p.setAntiAlias(true);
            p.setColor(0xffffffff);
            p.setTextSize(110);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText("Stand close to the TV. What's in box A?", 1920, 340, p);
            c.drawText("A", 1120, 1720, p);
            c.drawText("B", 2720, 1720, p);
            p.setTextSize(76);
            p.setColor(0xffb9c4c8);
            c.drawText("Fine stripes, finer than in B: this TV can show the home screen in 4K. Plain grey: it can't.", 1920, 1900, p);
            c.drawText("Press Back to leave.", 1920, 2010, p);
        } finally {
            h.unlockCanvasAndPost(c);
        }
    }

    private static void box(Canvas c, Paint p, int x, int line) {
        p.setColor(0xff000000);
        c.drawRect(x, 480, x + 1200, 1580, p);
        p.setColor(0xffffffff);
        for (int i = 0; i < 1200; i += 2 * line) c.drawRect(x + i, 480, x + i + line, 1580, p);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder h) { }
}
