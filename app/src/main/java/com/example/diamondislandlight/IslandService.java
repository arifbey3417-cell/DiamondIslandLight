package com.example.diamondislandlight;

import android.app.Service;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.animation.*;
import android.widget.FrameLayout;

public class IslandService extends Service {
    private WindowManager wm;
    private View island;
    private boolean pulse = true;
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) pulse = intent.getBooleanExtra("pulse", true);
        if (island != null) { try { wm.removeView(island); } catch(Exception ignored) {} }
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        island = new IslandView(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            dp(150), dp(38), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = dp(8);
        wm.addView(island, p);
        if (pulse) {
            AlphaAnimation a = new AlphaAnimation(0.35f, 1f);
            a.setDuration(900); a.setRepeatMode(Animation.REVERSE); a.setRepeatCount(Animation.INFINITE);
            island.startAnimation(a);
        }
        return START_NOT_STICKY;
    }
    private int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }
    @Override public void onDestroy() {
        if (island != null) { island.clearAnimation(); try { wm.removeView(island); } catch(Exception ignored) {} island = null; }
        super.onDestroy();
    }
    @Override public android.os.IBinder onBind(Intent i) { return null; }

    private class IslandView extends View {
        Paint p = new Paint(3);
        IslandView(android.content.Context c) { super(c); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth(), h = getHeight();
            p.setColor(0xFF050609); p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(0, 0, w, h, h/2, h/2, p);
            float r = 5*d, x = w - 19*d, y = h/2;
            p.setColor(0xFF24C8FF); p.setShadowLayer(9*d, 0, 0, 0xFF16BFFF);
            c.drawCircle(x, y, r, p); p.clearShadowLayer();
            p.setColor(0xFFB8F1FF); c.drawCircle(x, y, r*0.48f, p);
        }
    }
}
