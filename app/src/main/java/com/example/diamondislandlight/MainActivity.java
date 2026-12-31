
package com.example.diamondislandlight;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.content.pm.PackageManager;
import android.Manifest;
import android.widget.*;

public class MainActivity extends Activity {

    private android.content.SharedPreferences prefs;
    private Switch pulse;

    private static final int DEF_X = 0;
    private static final int DEF_Y = 0;
    private static final int DEF_W = 125;
    private static final int DEF_H = 32;
    private static final int DEF_LIGHT = 3;
    private static final int PHONE_PERMISSION_REQUEST = 101;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        prefs = getSharedPreferences("island_settings", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 30, 28, 25);
        root.setBackgroundColor(0xFF10131B);

        TextView title = new TextView(this);
        title.setText("💎 Diamond Island Light");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(24);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Işıklı adanın konumunu ve boyutunu kendin ayarla.");
        info.setTextColor(0xFFCDD5E5);
        info.setTextSize(15);

        LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = 15;
        root.addView(info, ip);

        Button permission = new Button(this);
        permission.setText("EKRAN ÜZERİNDE GÖSTERİM İZNİ");
        root.addView(permission);

        permission.setOnClickListener(v ->
                startActivity(new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                ))
        );

        Button notif = new Button(this);
        notif.setText("BİLDİRİM ERİŞİMİNİ AÇ");
        root.addView(notif);

        notif.setOnClickListener(v ->
                startActivity(new Intent(
                        "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"
                ))
        );

        TextView settingsTitle = new TextView(this);
        settingsTitle.setText("\nKONUM VE BOYUT AYARLARI");
        settingsTitle.setTextColor(0xFF45CFFF);
        settingsTitle.setTextSize(18);
        root.addView(settingsTitle);

        addControl(root, "Sağa - Sola", "x", -100, 100, DEF_X);
        addControl(root, "Yukarı - Aşağı", "y", -250, 150, DEF_Y);
        addControl(root, "Kapsül genişliği", "w", 90, 180, DEF_W);
        addControl(root, "Kapsül yüksekliği", "h", 20, 60, DEF_H);
        addControl(root, "Mavi ışık boyutu", "light", 1, 8, DEF_LIGHT);

        pulse = new Switch(this);
        pulse.setText("Sürekli yanıp sönme");
        pulse.setTextColor(0xFFFFFFFF);
        pulse.setChecked(prefs.getBoolean("pulse", true));
        root.addView(pulse);

        pulse.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("pulse", checked).apply();
            sendSettings();
        });

        Button show = new Button(this);
        show.setText("IŞIKLI ADAYI GÖSTER");
        root.addView(show);

        show.setOnClickListener(v -> {

            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(
                        this,
                        "Önce ekran gösterim iznini verin.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                Manifest.permission.READ_PHONE_STATE
                        },
                        PHONE_PERMISSION_REQUEST
                );
                return;
            }

            prefs.edit().putBoolean("active", true).apply();
            sendSettings();
        });

        // Kilit ekranı test butonu
        Button lockTest = new Button(this);
        lockTest.setText("KİLİT EKRANI TEST ET");
        root.addView(lockTest);

        lockTest.setOnClickListener(v -> {
            Intent test = new Intent(
                    MainActivity.this,
                    LockScreenActivity.class
            );
            startActivity(test);
        });

        Button hide = new Button(this);
        hide.setText("IŞIKLI ADAYI KAPAT");
        root.addView(hide);

        hide.setOnClickListener(v -> {
            prefs.edit().putBoolean("active", false).apply();
            stopService(new Intent(this, IslandService.class));
        });

        Button reset = new Button(this);
        reset.setText("VARSAYILAN AYARLARA DÖN");
        root.addView(reset);

        reset.setOnClickListener(v -> {
            prefs.edit()
                    .putInt("x", DEF_X)
                    .putInt("y", DEF_Y)
                    .putInt("w", DEF_W)
                    .putInt("h", DEF_H)
                    .putInt("light", DEF_LIGHT)
                    .apply();
            recreate();
        });

        setContentView(root);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults
        );

        if (requestCode == PHONE_PERMISSION_REQUEST
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            prefs.edit().putBoolean("active", true).apply();
            sendSettings();

        } else if (requestCode == PHONE_PERMISSION_REQUEST) {

            Toast.makeText(
                    this,
                    "Arama durumunu algılamak için telefon izni gerekli.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void addControl(
            LinearLayout root,
            String title,
            String key,
            int min,
            int max,
            int def) {

        int value = prefs.getInt(key, def);

        TextView label = new TextView(this);
        label.setText(title + ": " + value);
        label.setTextColor(0xFFFFFFFF);
        label.setTextSize(15);
        root.addView(label);

        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        root.addView(bar);

        bar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

            @Override
            public void onProgressChanged(
                    SeekBar seekBar,
                    int progress,
                    boolean fromUser) {

                int newValue = min + progress;
                label.setText(title + ": " + newValue);

                if (fromUser) {
                    prefs.edit().putInt(key, newValue).apply();

                    if (prefs.getBoolean("active", false)) {
                        sendSettings();
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void sendSettings() {

        if (!Settings.canDrawOverlays(this)) return;
        if (!prefs.getBoolean("active", false)) return;

        Intent s = new Intent(this, IslandService.class);

        s.putExtra("pulse", pulse.isChecked());
        s.putExtra("x", prefs.getInt("x", DEF_X));
        s.putExtra("y", prefs.getInt("y", DEF_Y));
        s.putExtra("w", prefs.getInt("w", DEF_W));
        s.putExtra("h", prefs.getInt("h", DEF_H));
        s.putExtra("light", prefs.getInt("light", DEF_LIGHT));

        startService(s);
    }
}
