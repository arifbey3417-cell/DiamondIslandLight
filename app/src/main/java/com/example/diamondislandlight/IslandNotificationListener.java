package com.example.diamondislandlight;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;

public class IslandNotificationListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        Intent i = new Intent(IslandService.ACTION_NOTIFICATION);
        i.setPackage(getPackageName());
        sendBroadcast(i);
    }
}
