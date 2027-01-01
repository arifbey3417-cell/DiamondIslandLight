
package com.example.diamondislandlight;

import android.app.Service;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import android.telephony.TelephonyManager;
import android.telephony.PhoneStateListener;
import android.provider.Settings;
import android.widget.Toast;

public class IslandService extends Service {

    public static final String ACTION_NOTIFICATION =
            "com.example.diamondislandlight.NOTIFICATION";

    private WindowManager wm;
    private IslandView island;

    private boolean pulse = true;
    private boolean callActive = false;
    private boolean notificationActive = false;
    private boolean musicPlaying = false;
    private boolean screenOn = true;

    private String songTitle = "";
    private String artistName = "";
    private String musicPackage = "";
    private String notificationApp = "";
    private String notificationTitle = "";
    private String notificationText = "";
    private String callNumber = "";
    private String callStatus = "";

    private int savedX = 0;
    private int savedY = 0;
    private int savedWidth = 125;
    private int savedHeight = 32;
    private int savedLight = 3;

    private TelephonyManager telephonyManager;

    private final PhoneStateListener phoneListener =
            new PhoneStateListener() {

        @Override
        public void onCallStateChanged(int state, String number) {

            callActive =
                    state != TelephonyManager.CALL_STATE_IDLE;

            if (state == TelephonyManager.CALL_STATE_RINGING) {
                callStatus = "Gelen arama";
                callNumber = number == null ? "" : number;

            } else if (state == TelephonyManager.CALL_STATE_OFFHOOK) {
                callStatus = "Görüşme devam ediyor";

            } else {
                callStatus = "";
                callNumber = "";
            }

            updateIsland();
        }
    };

    private final BroadcastReceiver receiver =
            new BroadcastReceiver() {

        @Override
        public void onReceive(Context c, Intent i) {

            String action = i.getAction();

            if (ACTION_NOTIFICATION.equals(action)) {

                notificationActive =
                        i.getBooleanExtra("red", false);

                musicPlaying =
                        i.getBooleanExtra("music_playing", false);

                songTitle = i.getStringExtra("song_title");
                artistName = i.getStringExtra("artist_name");
                musicPackage = i.getStringExtra("music_package");

                notificationApp =
                        i.getStringExtra("notification_app");

                notificationTitle =
                        i.getStringExtra("notification_title");

                notificationText =
                        i.getStringExtra("notification_text");

                if (songTitle == null) songTitle = "";
                if (artistName == null) artistName = "";
                if (musicPackage == null) musicPackage = "";
                if (notificationApp == null) notificationApp = "";
                if (notificationTitle == null) notificationTitle = "";
                if (notificationText == null) notificationText = "";

                updateIsland();

            } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {

                screenOn = false;
                hideIsland();

            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {

                screenOn = true;
                showIsland();
            }
        }
    };

    private void updateIsland() {

        if (island != null) {

            island.setRedMode(
                    callActive || notificationActive
            );

            island.setContent(
                    callActive,
                    musicPlaying,
                    notificationActive,
                    callStatus,
                    callNumber,
                    songTitle,
                    artistName,
                    notificationApp,
                    notificationTitle,
                    notificationText
            );

            updateIslandSize();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_NOTIFICATION);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);

        registerReceiver(
                receiver,
                filter,
                Context.RECEIVER_NOT_EXPORTED
        );

        telephonyManager =
                (TelephonyManager) getSystemService(TELEPHONY_SERVICE);

        if (checkSelfPermission(
                android.Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_GRANTED) {

            telephonyManager.listen(
                    phoneListener,
                    PhoneStateListener.LISTEN_CALL_STATE
            );
        }
    }

    @Override
    public int onStartCommand(
            Intent intent, int flags, int startId) {

        if (intent != null) {

            pulse = intent.getBooleanExtra("pulse", true);

            savedX = intent.getIntExtra("x", 0);
            savedY = intent.getIntExtra("y", 0);
            savedWidth = intent.getIntExtra("w", 125);
            savedHeight = intent.getIntExtra("h", 32);
            savedLight = intent.getIntExtra("light", 3);
        }

        if (screenOn) {
            showIsland();
        }

        return START_STICKY;
    }

    private boolean isExpanded() {
        return callActive || musicPlaying || notificationActive;
    }

    private void updateIslandSize() {

        if (island == null || wm == null) return;

        int width = isExpanded() ? 190 : savedWidth;
        int height = isExpanded() ? 48 : savedHeight;

        try {

            WindowManager.LayoutParams params =
                    (WindowManager.LayoutParams)
                            island.getLayoutParams();

            params.width = dp(width);
            params.height = dp(height);

            wm.updateViewLayout(island, params);

        } catch (Exception ignored) {
        }

        island.invalidate();
    }

    private void openActiveApp() {

        String packageName = "";

        if (musicPlaying && !musicPackage.isEmpty()) {

            packageName = musicPackage;

        } else if (!notificationApp.isEmpty()) {

            packageName = notificationApp;

        } else if (!musicPackage.isEmpty()) {

            packageName = musicPackage;
        }

        if (packageName.isEmpty()) {

            Toast.makeText(
                    this,
                    "Açılacak uygulama bulunamadı.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        try {

            Intent launchIntent =
                    getPackageManager()
                            .getLaunchIntentForPackage(packageName);

            if (launchIntent != null) {

                launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                );

                startActivity(launchIntent);

            } else {

                Toast.makeText(
                        this,
                        "Uygulama açma bağlantısı bulunamadı.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Uygulama açılamadı.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showIsland() {

        if (!screenOn || !Settings.canDrawOverlays(this)) {
            return;
        }

        hideIsland();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        island = new IslandView(this);
        island.setLightSize(savedLight);

        island.setContent(
                callActive,
                musicPlaying,
                notificationActive,
                callStatus,
                callNumber,
                songTitle,
                artistName,
                notificationApp,
                notificationTitle,
                notificationText
        );

        // Doğrudan dokunma olaylarını yakala.
        island.setClickable(true);

        island.setOnTouchListener((v, event) -> {

            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:

                    island.setAlpha(0.65f);
                    return true;

                case MotionEvent.ACTION_UP:

                    island.setAlpha(1f);

                    Toast.makeText(
                            IslandService.this,
                            "Diamond Island dokunmayı algıladı!",
                            Toast.LENGTH_SHORT
                    ).show();

                    island.performClick();
                    openActiveApp();

                    return true;

                case MotionEvent.ACTION_CANCEL:

                    island.setAlpha(1f);
                    return true;
            }

            return true;
        });

        WindowManager.LayoutParams p =
                new WindowManager.LayoutParams(
                        dp(isExpanded() ? 190 : savedWidth),
                        dp(isExpanded() ? 48 : savedHeight),
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                        PixelFormat.TRANSLUCENT
                );

        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.x = dp(savedX);
        p.y = dp(savedY);

        try {

            wm.addView(island, p);
            island.setContinuous(pulse);
            updateIsland();

        } catch (Exception e) {
            island = null;
        }
    }

    private void hideIsland() {

        if (island != null) {

            island.stop();

            try {
                wm.removeView(island);
            } catch (Exception ignored) {}

            island = null;
        }
    }

    private int dp(int value) {
        return (int) (
                value *
                getResources().getDisplayMetrics().density + 0.5f
        );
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

        hideIsland();

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    private class IslandView extends View {

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ValueAnimator animator;

        float phase = 0f;
        float lightSize = 3f;

        boolean continuous;
        boolean redMode = false;

        boolean call;
        boolean music;
        boolean notification;

        String callInfo = "";
        String phoneInfo = "";
        String titleInfo = "";
        String artistInfo = "";
        String appInfo = "";
        String notificationTitleInfo = "";
        String notificationTextInfo = "";

        IslandView(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        void setLightSize(int size) {
            lightSize = size;
        }

        void setRedMode(boolean enabled) {
            redMode = enabled;
            invalidate();
        }

        void setContent(
                boolean c,
                boolean m,
                boolean n,
                String callStatus,
                String number,
                String song,
                String artist,
                String app,
                String notificationTitle,
                String notificationMessage) {

            call = c;
            music = m;
            notification = n;

            callInfo = callStatus == null ? "" : callStatus;
            phoneInfo = number == null ? "" : number;
            titleInfo = song == null ? "" : song;
            artistInfo = artist == null ? "" : artist;
            appInfo = app == null ? "" : app;

            notificationTitleInfo =
                    notificationTitle == null ? "" : notificationTitle;

            notificationTextInfo =
                    notificationMessage == null ? "" : notificationMessage;

            invalidate();
        }

        void setContinuous(boolean enabled) {

            continuous = enabled;

            if (enabled) {
                startPulse();
            } else {
                stopAnimator();
            }

            invalidate();
        }

        void startPulse() {

            stopAnimator();

            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(650);
            animator.setRepeatMode(ValueAnimator.REVERSE);

            animator.setRepeatCount(
                    continuous
                            ? ValueAnimator.INFINITE
                            : 7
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

        private void drawText(
                Canvas c,
                String text,
                float x,
                float y,
                float size,
                int color) {

            if (text == null || text.isEmpty()) return;

            textPaint.setColor(color);
            textPaint.setTextSize(size);
            textPaint.setTypeface(Typeface.create(
                    "sans-serif-medium",
                    Typeface.NORMAL
            ));

            String display = text;

            float maxWidth = getWidth() - x - 38 * getResources()
                    .getDisplayMetrics().density;

            while (display.length() > 1 &&
                    textPaint.measureText(display) > maxWidth) {

                display = display.substring(
                        0, display.length() - 1
                );
            }

            if (!display.equals(text)) {
                display = display.trim() + "...";
            }

            c.drawText(display, x, y, textPaint);
        }

        @Override
        protected void onDraw(Canvas c) {

            super.onDraw(c);

            float d = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float h = getHeight();

            boolean expanded = isExpanded();

            p.clearShadowLayer();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF050609);

            c.drawRoundRect(
                    0, 0, w, h,
                    h / 2, h / 2, p
            );

            float lightX = w - 16 * d;
            float lightY = h / 2;

            float radius =
                    (lightSize * 0.7f + 0.8f * phase) * d;

            int alpha = (int) (115 + 140 * phase);

            int color = redMode
                    ? 0xFFFF2020
                    : 0xFF00C8FF;

            int glow = redMode
                    ? 0xFFFF2020
                    : 0xFF16BFFF;

            p.setColor(
                    (alpha << 24) |
                    (color & 0x00FFFFFF)
            );

            p.setShadowLayer(
                    (3 + 4 * phase) * d,
                    0, 0, glow
            );

            c.drawCircle(
                    lightX,
                    lightY,
                    radius,
                    p
            );

            p.clearShadowLayer();
            p.setColor(0xFFFFFFFF);

            c.drawCircle(
                    lightX,
                    lightY,
                    radius * 0.38f,
                    p
            );

            if (!expanded) return;

            float textX = 18 * d;

            if (call) {

                drawText(
                        c,
                        callInfo,
                        textX,
                        21 * d,
                        11 * d,
                        Color.WHITE
                );

                drawText(
                        c,
                        phoneInfo,
                        textX,
                        37 * d,
                        9 * d,
                        0xFFBFC7D5
                );

            } else if (music) {

                drawText(
                        c,
                        titleInfo.isEmpty()
                                ? "Müzik çalıyor"
                                : titleInfo,
                        textX,
                        21 * d,
                        11 * d,
                        Color.WHITE
                );

                drawText(
                        c,
                        artistInfo,
                        textX,
                        37 * d,
                        9 * d,
                        0xFFBFC7D5
                );

            } else if (notification) {

                drawText(
                        c,
                        notificationTitleInfo.isEmpty()
                                ? appInfo
                                : notificationTitleInfo,
                        textX,
                        21 * d,
                        11 * d,
                        Color.WHITE
                );

                drawText(
                        c,
                        notificationTextInfo,
                        textX,
                        37 * d,
                        9 * d,
                        0xFFBFC7D5
                );
            }
        }
    }
}
