package com.example.clipboardsync;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;

/**
 * Keeps the app process alive and reachable while it isn't on screen, so things copied on the desktop keep
 * arriving. It does no work itself: receiving (MainActivity) and presence (LanPresence) run on their own threads.
 *
 * Android requires a visible notification for this. Its "Turn off" button stops the service until the app is
 * opened again.
 */
public class KeepAliveService extends Service {
    private static final String CHANNEL_ID = "connection";
    private static final int NOTIFICATION_ID = 1;
    private static final String ACTION_STOP = "com.example.clipboardsync.STOP";

    /** Call while the app is on screen: Android doesn't allow starting this from the background. */
    static void start(Context context) {
        try {
            context.startService(new Intent(context, KeepAliveService.class));
        } catch (IllegalStateException | SecurityException e) {
            e.printStackTrace(); // Not fatal: the app still works while it is on screen
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        } catch (IllegalStateException | SecurityException e) {
            e.printStackTrace();
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private Notification buildNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        // Low importance: no sound, no pop-up
        manager.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Connection", NotificationManager.IMPORTANCE_LOW));

        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, KeepAliveService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("Clipboard Sync is connected")
                .setContentText("Ready to receive from your other devices")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Turn off", stop).build())
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
