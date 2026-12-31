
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

                songTitle = intent.getStringExtra("song_title") != null
                        ? intent.getStringExtra("song_title") : songTitle;

                artistName = intent.getStringExtra("artist_name") != null
                        ? intent.getStringExtra("artist_name") : artistName;

                notificationTitle =
                        intent.getStringExtra("notification_title") != null
                        ? intent.getStringExtra("notification_title")
                        : notificationTitle;

                notificationText =
                        intent.getStringExtra("notification_text") != null
                        ? intent.getStringExtra("notification_text")
                        : notificationText;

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
            unregisterReceiver(receiver);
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

        private void drawText(
                Canvas canvas,
                String value,
                float x,
                float y,
                float size,
                int color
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

            paint.setTextAlign(Paint.Align.LEFT);

            canvas.drawText(
                    value,
                    x,
                    y,
                    paint
            );
        }

        private String shortText(String value, int max) {
            if (value == null) return "";

            value = value.trim();

            if (value.length() > max) {
                return value.substring(0, max - 3) + "...";
            }

            return value;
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

            float width = expanded ? 280 * d : 125 * d;
            float height = expanded ? 72 * d : 32 * d;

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

            float ledX = left + width - 16 * d;
            float ledY = top + height / 2;

            paint.setColor(ledColor);
            paint.setShadowLayer(
                    (4f + phase * 4f) * d,
                    0,
                    0,
                    ledColor
            );

            canvas.drawCircle(
                    ledX,
                    ledY,
                    (3f + phase) * d,
                    paint
            );

            paint.clearShadowLayer();

            if (expanded) {

                float textX = left + 18 * d;

                if (hasMusic) {

                    drawText(
                            canvas,
                            "ŞİMDİ ÇALIYOR",
                            textX,
                            top + 25 * d,
                            9 * d,
                            Color.rgb(0, 200, 255)
                    );

                    drawText(
                            canvas,
                            shortText(songTitle, 28),
                            textX,
                            top + 43 * d,
                            12 * d,
                            Color.WHITE
                    );

                    drawText(
                            canvas,
                            shortText(artistName, 30),
                            textX,
                            top + 59 * d,
                            10 * d,
                            Color.LTGRAY
                    );

                } else if (hasNotification) {

                    drawText(
                            canvas,
                            "BİLDİRİM",
                            textX,
                            top + 25 * d,
                            9 * d,
                            Color.rgb(255, 70, 70)
                    );

                    drawText(
                            canvas,
                            shortText(notificationTitle, 30),
                            textX,
                            top + 43 * d,
                            12 * d,
                            Color.WHITE
                    );

                    drawText(
                            canvas,
                            shortText(notificationText, 34),
                            textX,
                            top + 59 * d,
                            10 * d,
                            Color.LTGRAY
                    );
                }
            }
        }
    }
}
