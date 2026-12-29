
package com.example.diamondislandlight;

import android.app.Service;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.telephony.TelephonyManager;
import android.telephony.PhoneStateListener;

public class IslandService extends Service {

    public static final String ACTION_NOTIFICATION =
            "com.example.diamondislandlight.NOTIFICATION";

    private WindowManager wm;
    private IslandView island;
    private boolean pulse = true;
    private boolean callActive = false;
    private boolean notificationActive = false;

    private TelephonyManager telephonyManager;

    private final PhoneStateListener phoneListener =
            new PhoneStateListener() {
        @Override
        public void onCallStateChanged(int state, String number) {
            callActive = state != TelephonyManager.CALL_STATE_IDLE;
            updateRedMode();
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            notificationActive = i.getBooleanExtra("red", false);
            updateRedMode();
        }
    };

    private void updateRedMode() {
        if (island != null) {
            island.setRedMode(callActive || notificationActive);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        registerReceiver(
                receiver,
                new IntentFilter(ACTION_NOTIFICATION),
                Context.RECEIVER_NOT_EXPORTED
        );

        telephonyManager =
                (TelephonyManager) getSystemService(TELEPHONY_SERVICE);

        if (checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            telephonyManager.listen(
                    phoneListener,
                    PhoneStateListener.LISTEN_CALL_STATE
            );
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent != null) {
            pulse = intent.getBooleanExtra("pulse", true);
        }

        int x = intent != null ? intent.getIntExtra("x", 0) : 0;
        int y = intent != null ? intent.getIntExtra("y", 0) : 0;
        int width = intent != null ? intent.getIntExtra("w", 125) : 125;
        int height = intent != null ? intent.getIntExtra("h", 32) : 32;
        int light = intent != null ? intent.getIntExtra("light", 3) : 3;

        if (island != null) {
            try {
                wm.removeView(island);
            } catch (Exception ignored) {}
        }

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        island = new IslandView(this);
        island.setLightSize(light);

        WindowManager.LayoutParams p =
                new WindowManager.LayoutParams(
                        dp(width),
                        dp(height),
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                        PixelFormat.TRANSLUCENT
                );

        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.x = dp(x);
        p.y = dp(y);

        wm.addView(island, p);
        island.setContinuous(pulse);
        updateRedMode();

        return START_NOT_STICKY;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        try {
            unregisterReceiver(receiver);
        } catch (Exception ignored) {}

        if (telephonyManager != null) {
            telephonyManager.listen(
                    phoneListener,
                    PhoneStateListener.LISTEN_NONE
            );
        }

        if (island != null) {
            island.stop();
            try {
                wm.removeView(island);
            } catch (Exception ignored) {}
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
        float lightSize = 3f;
        boolean continuous;
        boolean redMode = false;

        IslandView(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void setLightSize(int size) {
            lightSize = size;
        }

        void setRedMode(boolean enabled) {
            redMode = enabled;
            invalidate();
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
            float radius = (lightSize * 0.7f + 0.8f * phase) * d;
            int alpha = (int) (115 + 140 * phase);

            int color = redMode ? 0xFFFF2020 : 0xFF00C8FF;
            int glow = redMode ? 0xFFFF2020 : 0xFF16BFFF;

            p.setColor((alpha << 24) | (color & 0x00FFFFFF));
            p.setShadowLayer((3 + 4 * phase) * d, 0, 0, glow);
            c.drawCircle(x, y, radius, p);

            p.clearShadowLayer();
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x, y, radius * 0.38f, p);
        }
    }
}
