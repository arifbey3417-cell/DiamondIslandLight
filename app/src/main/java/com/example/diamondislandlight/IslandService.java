
package com.example.diamondislandlight;

import android.app.Service;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;

public class IslandService extends Service {
    public static final String ACTION_NOTIFICATION =
            "com.example.diamondislandlight.NOTIFICATION";

    private WindowManager wm;
    private IslandView island;
    private boolean pulse = true;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (island != null) island.notificationPulse();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        registerReceiver(receiver, new IntentFilter(ACTION_NOTIFICATION),
                Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null)
            pulse = intent.getBooleanExtra("pulse", true);

        if (island != null) {
            try { wm.removeView(island); } catch (Exception ignored) {}
        }

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        island = new IslandView(this);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(125), dp(32),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
| WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = -dp(44);

        wm.addView(island, p);
        island.setContinuous(pulse);

        return START_NOT_STICKY;
    }

    private int dp(int x) {
        return (int) (x * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        try { unregisterReceiver(receiver); } catch (Exception ignored) {}
        if (island != null) {
            island.stop();
            try { wm.removeView(island); } catch (Exception ignored) {}
            island = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    private class IslandView extends View {
        Paint p = new Paint(3);
        ValueAnimator animator;
        float phase = 0f;
        boolean continuous;

        IslandView(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void setContinuous(boolean enabled) {
            continuous = enabled;
            if (enabled) startPulse();
            else stopAnimator();
            invalidate();
        }

        void notificationPulse() {
            if (!continuous) startPulse();
        }

        void startPulse() {
            stopAnimator();
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(650);
            animator.setRepeatMode(ValueAnimator.REVERSE);
            animator.setRepeatCount(
                    continuous ? ValueAnimator.INFINITE : 7
            );
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        void stopAnimator() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
            phase = 0f;
        }

        void stop() {
            stopAnimator();
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float h = getHeight();

            p.clearShadowLayer();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF050609);
            c.drawRoundRect(0, 0, w, h, h / 2, h / 2, p);

            float x = w - 16 * d;
            float y = h / 2;
            float radius = (2.2f + 0.8f * phase) * d;
            int alpha = (int) (115 + 140 * phase);

            p.setColor((alpha << 24) | 0x00C8FF);
            p.setShadowLayer((3 + 4 * phase) * d,
                    0, 0, 0xFF16BFFF);

            c.drawCircle(x, y, radius, p);

            p.clearShadowLayer();
            p.setColor(0xFFE7FAFF);
            c.drawCircle(x, y, radius * 0.38f, p);
        }
    }
}
