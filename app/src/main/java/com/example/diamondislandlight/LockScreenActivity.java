
package com.example.diamondislandlight;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.WindowManager;
import android.content.SharedPreferences;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

public class LockScreenActivity extends Activity {

    private IslandView islandView;
    private SharedPreferences prefs;
    private BroadcastReceiver receiver;

    private boolean redMode = false;
    private boolean musicPlaying = false;

    private String songTitle = "";
    private String artistName = "";
    private String notificationTitle = "";
    private String notificationText = "";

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

        prefs = getSharedPreferences(
                "island_settings",
                MODE_PRIVATE
        );

        loadSavedData();

        islandView = new IslandView();
        setContentView(islandView);

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {

                redMode = intent.getBooleanExtra(
                        "red",
                        redMode
                );

                musicPlaying = intent.getBooleanExtra(
                        "music_playing",
                        musicPlaying
                );

                String value;

                value = intent.getStringExtra("song_title");
                if (value != null) songTitle = value;

                value = intent.getStringExtra("artist_name");
                if (value != null) artistName = value;

                value = intent.getStringExtra("notification_title");
                if (value != null) notificationTitle = value;

                value = intent.getStringExtra("notification_text");
                if (value != null) notificationText = value;

                islandView.invalidate();
            }
        };

        IntentFilter filter = new IntentFilter(
                IslandService.ACTION_NOTIFICATION
        );

        registerReceiver(
                receiver,
                filter,
                RECEIVER_NOT_EXPORTED
        );

        islandView.invalidate();
    }

    private void loadSavedData() {

        redMode = prefs.getBoolean("red_mode", false);
        musicPlaying = prefs.getBoolean("music_playing", false);

        songTitle = prefs.getString("song_title", "");
        artistName = prefs.getString("artist_name", "");

        notificationTitle = prefs.getString(
                "notification_title", ""
        );

        notificationText = prefs.getString(
                "notification_text", ""
        );
    }

    @Override
    protected void onDestroy() {

        if (receiver != null) {
            try {
                unregisterReceiver(receiver);
            } catch (Exception ignored) {}
        }

        if (islandView != null) {
            islandView.stopPulse();
        }

        super.onDestroy();
    }

    private class IslandView extends View {

        private final Paint paint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        private ValueAnimator animator;
        private float phase = 0f;

        IslandView() {
            super(LockScreenActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            startPulse();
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

        void stopPulse() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        private String shortText(String value, int max) {

            if (value == null) return "";

            value = value.trim();

            if (value.length() > max) {
                return value.substring(0, max - 3) + "...";
            }

            return value;
        }

        private void drawText(
                Canvas canvas,
                String value,
                float x,
                float y,
                float size,
                int color,
                float maxWidth
        ) {

            if (value == null || value.trim().isEmpty()) {
                return;
            }

            paint.clearShadowLayer();
            paint.setColor(color);
            paint.setTextSize(size);
            paint.setTypeface(Typeface.create(
                    "sans-serif-medium",
                    Typeface.NORMAL
            ));

            String display = value.trim();

            while (display.length() > 1 &&
                    paint.measureText(display) > maxWidth) {

                display = display.substring(
                        0,
                        display.length() - 1
                );
            }

            if (!display.equals(value.trim())) {
                display = display.trim() + "...";
            }

            canvas.drawText(display, x, y, paint);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float d = getResources()
                    .getDisplayMetrics().density;

            boolean hasMusic = musicPlaying;

            boolean hasNotification =
                    !notificationTitle.isEmpty()
                    || !notificationText.isEmpty();

            boolean expanded = hasMusic || hasNotification;

            float width = expanded ? 190 * d : 125 * d;
            float height = expanded ? 48 * d : 32 * d;

            float left = (getWidth() - width) / 2;
            float top = 8 * d;

            paint.clearShadowLayer();
            paint.setColor(Color.rgb(5, 6, 9));

            canvas.drawRoundRect(
                    left,
                    top,
                    left + width,
                    top + height,
                    height / 2,
                    height / 2,
                    paint
            );

            int ledColor = redMode
                    ? Color.rgb(255, 32, 32)
                    : Color.rgb(0, 200, 255);

            float ledX = left + width - 13 * d;
            float ledY = top + height / 2;

            paint.setColor(ledColor);
            paint.setShadowLayer(
                    (3f + phase * 3f) * d,
                    0,
                    0,
                    ledColor
            );

            canvas.drawCircle(
                    ledX,
                    ledY,
                    (2.5f + phase * 0.8f) * d,
                    paint
            );

            paint.clearShadowLayer();

            if (expanded) {

                float textX = left + 12 * d;
                float maxWidth = width - 38 * d;

                if (hasMusic) {

                    drawText(
                            canvas,
                            "ŞİMDİ ÇALIYOR",
                            textX,
                            top + 18 * d,
                            8 * d,
                            Color.rgb(0, 200, 255),
                            maxWidth
                    );

                    drawText(
                            canvas,
                            songTitle.isEmpty()
                                    ? "Müzik çalıyor"
                                    : songTitle,
                            textX,
                            top + 31 * d,
                            10 * d,
                            Color.WHITE,
                            maxWidth
                    );

                    drawText(
                            canvas,
                            artistName,
                            textX,
                            top + 42 * d,
                            8 * d,
                            Color.LTGRAY,
                            maxWidth
                    );

                } else if (hasNotification) {

                    drawText(
                            canvas,
                            "BİLDİRİM",
                            textX,
                            top + 18 * d,
                            8 * d,
                            Color.rgb(255, 70, 70),
                            maxWidth
                    );

                    drawText(
                            canvas,
                            notificationTitle,
                            textX,
                            top + 31 * d,
                            10 * d,
                            Color.WHITE,
                            maxWidth
                    );

                    drawText(
                            canvas,
                            notificationText,
                            textX,
                            top + 42 * d,
                            8 * d,
                            Color.LTGRAY,
                            maxWidth
                    );
                }
            }
        }
    }
}
