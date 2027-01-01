
package com.example.diamondislandlight;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.Intent;
import android.content.ComponentName;
import android.media.session.MediaSessionManager;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.media.MediaMetadata;
import android.os.Bundle;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class IslandNotificationListener extends NotificationListenerService {

    private final Map<String, String[]> activeNotifications =
            new LinkedHashMap<>();

    private MediaSessionManager mediaManager;
    private boolean musicPlaying = false;

    private String songTitle = "";
    private String artistName = "";
    private String musicPackage = "";
    private String lastMusicPackage = "";
    private String lastNotificationPackage = "";

    private final MediaController.Callback mediaCallback =
            new MediaController.Callback() {

        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            updateMusicState();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            updateMusicState();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener
            sessionsListener = controllers -> {

        registerMediaCallbacks(controllers);
        updateMusicState();
    };

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();

        activeNotifications.clear();

        StatusBarNotification[] notifications =
                getActiveNotifications();

        if (notifications != null) {
            for (StatusBarNotification sbn : notifications) {
                readNotification(sbn);
            }
        }

        mediaManager = (MediaSessionManager)
                getSystemService(MEDIA_SESSION_SERVICE);

        android.content.SharedPreferences prefs =
                getSharedPreferences("island_settings", MODE_PRIVATE);

        lastMusicPackage =
                prefs.getString("last_music_package", "");

        lastNotificationPackage =
                prefs.getString("last_notification_app", "");

        try {
            mediaManager.addOnActiveSessionsChangedListener(
                    sessionsListener,
                    new ComponentName(
                            this,
                            IslandNotificationListener.class
                    )
            );

            registerMediaCallbacks(
                    mediaManager.getActiveSessions(
                            new ComponentName(
                                    this,
                                    IslandNotificationListener.class
                            )
                    )
            );

            updateMusicState();

        } catch (SecurityException ignored) {
        }

        sendIslandState();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        readNotification(sbn);
        sendIslandState();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        activeNotifications.remove(getNotificationKey(sbn));
        sendIslandState();
    }

    private void readNotification(StatusBarNotification sbn) {

        Bundle extras = sbn.getNotification().extras;

        CharSequence titleValue = extras.getCharSequence(
                android.app.Notification.EXTRA_TITLE,
                ""
        );

        CharSequence messageValue = extras.getCharSequence(
                android.app.Notification.EXTRA_TEXT,
                ""
        );

        String title = titleValue == null
                ? ""
                : titleValue.toString();

        String message = messageValue == null
                ? ""
                : messageValue.toString();

        String appName = sbn.getPackageName();

        lastNotificationPackage = appName;

        activeNotifications.put(
                getNotificationKey(sbn),
                new String[]{
                        appName,
                        title,
                        message,
                        String.valueOf(sbn.getPostTime())
                }
        );

        getSharedPreferences("island_settings", MODE_PRIVATE)
                .edit()
                .putString("last_notification_app", appName)
                .apply();
    }

    private String getNotificationKey(StatusBarNotification sbn) {
        return sbn.getPackageName()
                + ":" + sbn.getId()
                + ":" + sbn.getTag();
    }

    private void registerMediaCallbacks(
            List<MediaController> controllers) {

        for (MediaController controller : controllers) {
            try {
                controller.unregisterCallback(mediaCallback);
                controller.registerCallback(mediaCallback);
            } catch (Exception ignored) {
            }
        }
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
            String newTitle = "";
            String newArtist = "";
            String newPackage = "";

            for (MediaController controller : controllers) {

                PlaybackState state = controller.getPlaybackState();

                if (state != null &&
                        state.getState() ==
                                PlaybackState.STATE_PLAYING) {

                    playing = true;
                    newPackage = controller.getPackageName();

                    MediaMetadata metadata =
                            controller.getMetadata();

                    if (metadata != null) {

                        newTitle = metadata.getString(
                                MediaMetadata.METADATA_KEY_TITLE
                        );

                        newArtist = metadata.getString(
                                MediaMetadata.METADATA_KEY_ARTIST
                        );

                        if (newArtist == null ||
                                newArtist.isEmpty()) {

                            newArtist = metadata.getString(
                                    MediaMetadata.METADATA_KEY_ALBUM_ARTIST
                            );
                        }
                    }

                    break;
                }
            }

            musicPlaying = playing;

            if (playing && !newPackage.isEmpty()) {
                musicPackage = newPackage;
                lastMusicPackage = newPackage;

                getSharedPreferences(
                        "island_settings",
                        MODE_PRIVATE
                ).edit()
                        .putString("last_music_package", newPackage)
                        .apply();
            }

            songTitle = newTitle == null ? "" : newTitle;
            artistName = newArtist == null ? "" : newArtist;

            sendIslandState();

        } catch (SecurityException ignored) {

            musicPlaying = false;
            songTitle = "";
            artistName = "";

            sendIslandState();
        }
    }

    private void sendIslandState() {

        boolean red =
                !activeNotifications.isEmpty() || musicPlaying;

        String appName = lastNotificationPackage;
        String notificationTitle = "";
        String notificationText = "";

        long latestTime = -1;

        for (String[] data : activeNotifications.values()) {

            long postTime = -1;

            try {
                postTime = Long.parseLong(data[3]);
            } catch (Exception ignored) {
            }

            if (postTime >= latestTime) {
                latestTime = postTime;
                appName = data[0];
                notificationTitle = data[1];
                notificationText = data[2];
            }
        }

        if (appName == null || appName.isEmpty()) {
            appName = lastNotificationPackage;
        }

        String savedMusicPackage = musicPackage;

        if (savedMusicPackage == null ||
                savedMusicPackage.isEmpty()) {
            savedMusicPackage = lastMusicPackage;
        }

        if (savedMusicPackage == null) {
            savedMusicPackage = "";
        }

        if (appName == null) {
            appName = "";
        }

        getSharedPreferences("island_settings", MODE_PRIVATE)
                .edit()
                .putBoolean("red_mode", red)
                .putBoolean("music_playing", musicPlaying)
                .putString("song_title", songTitle)
                .putString("artist_name", artistName)
                .putString("music_package", savedMusicPackage)
                .putString("notification_app", appName)
                .putString("notification_title", notificationTitle)
                .putString("notification_text", notificationText)
                .apply();

        Intent i = new Intent(IslandService.ACTION_NOTIFICATION);
        i.setPackage(getPackageName());

        i.putExtra("red", red);
        i.putExtra("music_playing", musicPlaying);
        i.putExtra("song_title", songTitle);
        i.putExtra("artist_name", artistName);
        i.putExtra("music_package", savedMusicPackage);
        i.putExtra("notification_app", appName);
        i.putExtra("notification_title", notificationTitle);
        i.putExtra("notification_text", notificationText);

        sendBroadcast(i);
    }

    @Override
    public void onDestroy() {

        if (mediaManager != null) {
            try {
                mediaManager.removeOnActiveSessionsChangedListener(
                        sessionsListener
                );

                List<MediaController> controllers =
                        mediaManager.getActiveSessions(
                                new ComponentName(
                                        this,
                                        IslandNotificationListener.class
                                )
                        );

                for (MediaController controller : controllers) {
                    controller.unregisterCallback(mediaCallback);
                }

            } catch (Exception ignored) {
            }
        }

        super.onDestroy();
    }
}
