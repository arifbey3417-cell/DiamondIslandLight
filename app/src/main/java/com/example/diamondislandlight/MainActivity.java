package com.example.diamondislandlight;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    private Switch pulse;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setBackgroundColor(0xFF10131B);

        TextView title = new TextView(this);
        title.setText("💎 Diamond Island Light");
        title.setTextColor(0xFFFFFFFF); title.setTextSize(24);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Ortadaki kapsülün sağındaki mavi ışık; sürekli veya bildirim geldiğinde yanıp söner.");
        info.setTextColor(0xFFCDD5E5); info.setTextSize(15);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = 18; root.addView(info, ip);

        Button permission = new Button(this);
        permission.setText("Ekran üzerinde gösterim iznini ver");
        root.addView(permission);
        permission.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        });

        Button notif = new Button(this);
        notif.setText("Bildirim erişimini aç");
        root.addView(notif);
        notif.setOnClickListener(v -> startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));

        pulse = new Switch(this);
        pulse.setText("Sürekli yanıp sönme");
        pulse.setTextColor(0xFFFFFFFF); pulse.setChecked(true);
        root.addView(pulse);

        Button show = new Button(this);
        show.setText("Işıklı adayı göster");
        root.addView(show);
        show.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Önce ekran üzerinde gösterim izni verin.", Toast.LENGTH_LONG).show();
                return;
            }
            Intent s = new Intent(this, IslandService.class);
            s.putExtra("pulse", pulse.isChecked());
            startService(s);
            Toast.makeText(this, "Işıklı ada etkinleştirildi.", Toast.LENGTH_SHORT).show();
        });

        Button hide = new Button(this);
        hide.setText("Işıklı adayı kapat");
        root.addView(hide);
        hide.setOnClickListener(v -> stopService(new Intent(this, IslandService.class)));
        setContentView(root);
    }
}
