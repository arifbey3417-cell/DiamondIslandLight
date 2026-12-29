
package com.example.diamondislandlight;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;
import android.content.ComponentName;
import android.media.session.MediaSessionManager;
import android.media.session.MediaController;
import android.media.session.PlaybackState;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class IslandNotificationListener extends NotificationListenerService {

    private final Set<String> activeNotifications = new HashSet<>();

    private MediaSessionManager mediaManager;
    private boolean musicPlaying = false;

    private final MediaController.Callback mediaCallback =
            new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            updateMusicState();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener
            sessionsListener = controllers -> {
        updateMusicState();
    };

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();

        activeNotifications.clear();

        StatusBarNotification[] notifications = getActiveNotifications();

        if (notifications != null) {
            for (StatusBarNotification sbn : notifications) {
                activeNotifications.add(getNotificationKey(sbn));
            }
        }

        mediaManager = (MediaSessionManager)
                getSystemService(MEDIA_SESSION_SERVICE);

        try {
            mediaManager.addOnActiveSessionsChangedListener(
                    sessionsListener,
                    new ComponentName(this, IslandNotificationListener.class)
            );

            updateMusicState();

        } catch (SecurityException ignored) {
        }

        sendRedState();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        activeNotifications.add(getNotificationKey(sbn));
        sendRedState();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        activeNotifications.remove(getNotificationKey(sbn));
        sendRedState();
    }

    private String getNotificationKey(StatusBarNotification sbn) {
        return sbn.getPackageName() + ":" + sbn.getId() + ":" + sbn.getTag();
    }

    private void updateMusicState() {
        if (mediaManager == null) return;

        try {
            List<MediaController> controllers =
                    mediaManager.getActiveSessions(
                            new ComponentName(
                                    this,
                                    IslandNotificationListener.class
                            )
                    );

            boolean playing = false;

            for (MediaController controller : controllers) {
                PlaybackState state = controller.getPlaybackState();

                if (state != null &&
                        state.getState() == PlaybackState.STATE_PLAYING) {
                    playing = true;
                    break;
                }
            }

            musicPlaying = playing;
            sendRedState();

        } catch (SecurityException ignored) {
            musicPlaying = false;
            sendRedState();
        }
    }

    private void sendRedState() {
        boolean red = !activeNotifications.isEmpty() || musicPlaying;

        Intent i = new Intent(IslandService.ACTION_NOTIFICATION);
        i.setPackage(getPackageName());
        i.putExtra("red", red);
        sendBroadcast(i);
    }

    @Override
    public void onDestroy() {
        if (mediaManager != null) {
            try {
                mediaManager.removeOnActiveSessionsChangedListener(
                        sessionsListener
                );
            } catch (Exception ignored) {
            }
        }

        super.onDestroy();
    }
}
