package com.example.stopwatchoffline;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.Locale;

/**
 * Foreground service that keeps the stopwatch alive when the screen is off or
 * the Activity is closed. The notification exposes total/current-lap time.
 */
public class StopwatchService extends Service {
    public static final String ACTION_START = "com.example.stopwatchoffline.action.START";
    public static final String ACTION_STOP = "com.example.stopwatchoffline.action.STOP";
    public static final String ACTION_RESET = "com.example.stopwatchoffline.action.RESET";
    public static final String ACTION_LAP = "com.example.stopwatchoffline.action.LAP";
    public static final String ACTION_RESTORE = "com.example.stopwatchoffline.action.RESTORE";

    private static final String CHANNEL_ID = "running_stopwatch";
    private static final int NOTIFICATION_ID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private NotificationManager notificationManager;

    private final Runnable notificationUpdater = new Runnable() {
        @Override
        public void run() {
            if (!StopwatchStore.isRunning(StopwatchService.this)) {
                return;
            }
            notificationManager.notify(NOTIFICATION_ID, buildNotification());
            handler.postDelayed(this, 1000L);
        }
    };

    public static void sendAction(Context context, String action) {
        Intent intent = new Intent(context, StopwatchService.class).setAction(action);

        // Only actions that are guaranteed to promote the service immediately
        // may use startForegroundService(). RESET while already stopped must use
        // a normal service start; otherwise Android terminates the app because
        // the newly started service never calls startForeground().
        boolean requiresForegroundStart = ACTION_START.equals(action)
                || (ACTION_RESTORE.equals(action) && StopwatchStore.isRunning(context));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && requiresForegroundStart) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void ensureRunning(Context context) {
        if (StopwatchStore.isRunning(context)) {
            sendAction(context, ACTION_RESTORE);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_RESTORE : intent.getAction();
        if (action == null) {
            action = ACTION_RESTORE;
        }

        switch (action) {
            case ACTION_START:
                StopwatchStore.start(this);
                beginForegroundUpdates();
                break;

            case ACTION_LAP:
                if (StopwatchStore.isRunning(this)) {
                    // Promote immediately in case Android had recreated the service.
                    beginForegroundUpdates();
                    StopwatchStore.addLap(this);
                    notificationManager.notify(NOTIFICATION_ID, buildNotification());
                } else {
                    stopSelf();
                }
                break;

            case ACTION_STOP:
                if (StopwatchStore.isRunning(this)) {
                    beginForegroundUpdates();
                }

                StopwatchStore.stop(this);
                keepPausedNotificationAndStopService();
                break;

            case ACTION_RESET:
                if (StopwatchStore.isRunning(this)) {
                    beginForegroundUpdates();
                }

                StopwatchStore.reset(this);
                removeNotificationAndStopService();
                break;

            case ACTION_RESTORE:
            default:
                if (StopwatchStore.isRunning(this)) {
                    beginForegroundUpdates();
                } else {
                    stopSelf();
                }
                break;
        }

        return StopwatchStore.isRunning(this) ? START_STICKY : START_NOT_STICKY;
    }

    private void beginForegroundUpdates() {
        Notification notification = buildNotification();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        handler.removeCallbacks(notificationUpdater);
        handler.postDelayed(notificationUpdater, 1000L);
    }

    private void keepPausedNotificationAndStopService() {
        handler.removeCallbacks(notificationUpdater);

        // Budujemy powiadomienie już po zapisaniu stanu STOPPED,
        // dzięki czemu dostanie przyciski Start i Reset.
        Notification pausedNotification = buildNotification();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Odłącz powiadomienie od usługi, ale go nie usuwaj.
            stopForeground(STOP_FOREGROUND_DETACH);
        } else {
            // Na starszych Androidach usuwamy powiadomienie FGS
            // i za chwilę publikujemy je ponownie jako zwykłe.
            //noinspection deprecation
            stopForeground(true);
        }

        notificationManager.notify(NOTIFICATION_ID, pausedNotification);
        stopSelf();
    }

    private void removeNotificationAndStopService() {
        handler.removeCallbacks(notificationUpdater);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            //noinspection deprecation
            stopForeground(true);
        }

        notificationManager.cancel(NOTIFICATION_ID);
        stopSelf();
    }

    private Notification buildNotification() {
        boolean running = StopwatchStore.isRunning(this);

        long totalMs = StopwatchStore.getElapsedMs(this);
        long lapMs = StopwatchStore.getCurrentLapMs(this);

        Intent openIntent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                10,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent lapIntent = servicePendingIntent(11, ACTION_LAP);
        PendingIntent stopIntent = servicePendingIntent(12, ACTION_STOP);
        PendingIntent startIntent = foregroundServicePendingIntent(13, ACTION_START);
        PendingIntent resetIntent = servicePendingIntent(14, ACTION_RESET);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        String total = formatTimeWithoutFractions(totalMs);
        String lap = formatTimeWithoutFractions(lapMs);

        builder.setSmallIcon(
                        com.example.stopwatchoffline.R.drawable.ic_stopwatch_notification
                )
                .setContentTitle("Stopwatch – " + total)
                .setContentText("Current lap: " + lap)
                .setContentIntent(contentIntent)

                // Powiadomienie pozostaje widoczne również po pauzie.
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                ? Notification.CATEGORY_STOPWATCH
                                : Notification.CATEGORY_STATUS
                )
                .setShowWhen(false);

        if (running) {
            builder.addAction(new Notification.Action.Builder(
                    com.example.stopwatchoffline.R.drawable.ic_flag_notification,
                    "Lap",
                    lapIntent
            ).build());

            builder.addAction(new Notification.Action.Builder(
                    com.example.stopwatchoffline.R.drawable.ic_stop_notification,
                    "Stop",
                    stopIntent
            ).build());
        } else {
            builder.addAction(new Notification.Action.Builder(
                    com.example.stopwatchoffline.R.drawable.ic_stopwatch_notification,
                    "Start",
                    startIntent
            ).build());

            builder.addAction(new Notification.Action.Builder(
                    com.example.stopwatchoffline.R.drawable.ic_stop_notification,
                    "Reset",
                    resetIntent
            ).build());
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setPriority(Notification.PRIORITY_LOW);
        }

        return builder.build();
    }

    private PendingIntent servicePendingIntent(int requestCode, String action) {
        Intent intent = new Intent(this, StopwatchService.class).setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, requestCode, intent, flags);
    }

    private PendingIntent foregroundServicePendingIntent(
            int requestCode,
            String action
    ) {
        Intent intent = new Intent(this, StopwatchService.class)
                .setAction(action);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | PendingIntent.FLAG_IMMUTABLE;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return PendingIntent.getForegroundService(
                    this,
                    requestCode,
                    intent,
                    flags
            );
        }

        return PendingIntent.getService(
                this,
                requestCode,
                intent,
                flags
        );
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Running stopwatch",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("Shows the stopwatch total and current lap while it is running.");
        channel.setShowBadge(false);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableVibration(false);
        channel.setSound(null, null);
        notificationManager.createNotificationChannel(channel);
    }

    private static String formatTimeWithoutFractions(long milliseconds) {
        long totalSeconds = Math.max(0L, milliseconds) / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        if (hours > 0L) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(notificationUpdater);
        super.onDestroy();
    }
}
