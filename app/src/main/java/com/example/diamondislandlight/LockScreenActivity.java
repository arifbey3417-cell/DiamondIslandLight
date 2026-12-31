
package com.example.diamondislandlight;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.WindowManager;
import android.content.SharedPreferences;

public class LockScreenActivity extends Activity {

    private IslandView islandView;
    private SharedPreferences prefs;
    private android.content.BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        );

        getWindow().setBackgroundDrawableResource(
                android.R.color.transparent
        );

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        prefs = getSharedPreferences("island_settings", MODE_PRIVATE);

        islandView = new IslandView();
        setContentView(islandView);

        receiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(
                    android.content.Context context,
                    android.content.Intent intent) {

                boolean red = intent.getBooleanExtra("red", false);
                islandView.setRedMode(red);
            }
        };

        android.content.IntentFilter filter =
                new android.content.IntentFilter(
                        IslandService.ACTION_NOTIFICATION
                );

        registerReceiver(
                receiver,
                filter,
                RECEIVER_NOT_EXPORTED
        );

        islandView.setRedMode(
                prefs.getBoolean("red_mode", false)
        );
    }

    @Override
    protected void onDestroy() {
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
        super.onDestroy();
    }

    private class IslandView extends View {

        private final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        private ValueAnimator animator;
        private float phase = 0f;
        private boolean redMode = false;

        IslandView() {
            super(LockScreenActivity.this);
            startPulse();
        }

        void setRedMode(boolean red) {
            redMode = red;
            invalidate();
        }

        private void startPulse() {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(650);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.REVERSE);

            animator.addUpdateListener(animation -> {
                phase = (float) animation.getAnimatedValue();
                invalidate();
            });

            animator.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float d = getResources()
                    .getDisplayMetrics().density;

            float width = 125 * d;
            float height = 32 * d;

            float left = (getWidth() - width) / 2;
            float top = 8 * d;

            paint.setColor(Color.rgb(5, 6, 9));

            canvas.drawRoundRect(
                    left, top,
                    left + width, top + height,
                    height / 2, height / 2,
                    paint
            );

            int color = redMode
                    ? Color.rgb(255, 32, 32)
                    : Color.rgb(0, 200, 255);

            float radius = (3f + phase) * d;

            paint.setColor(color);
            paint.setShadowLayer(
                    (4f + phase * 4f) * d,
                    0, 0, color
            );

            canvas.drawCircle(
                    left + width - 16 * d,
                    top + height / 2,
                    radius,
                    paint
            );

            paint.clearShadowLayer();
        }
    }
}
