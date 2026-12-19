package com.zimberkik.zimclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

/**
 * «Сердце» виджета. Три уровня надёжности:
 * 1) Handler-тикер ровно на границу каждой минуты (пока служба жива);
 * 2) цепочка точных будильников (поднимает приложение, даже если службу прибили);
 * 3) реакция на включение экрана / разблокировку / смену времени (мгновенный рефреш).
 */
public class ClockService extends Service {

    private static final String CHANNEL_ID = "clock_widget";
    private static final int NOTIF_ID = 1001;
    private static final long MINUTE = 60_000L;

    private static volatile boolean running = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean receiversRegistered = false;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            // страховка №2: каждый тик продлеваем цепочку будильников
            AlarmScheduler.schedule(ClockService.this);
            handler.postDelayed(this, delayToNextMinute());
        }
    };

    /** Мгновенный рефреш на события экрана/времени. */
    private final BroadcastReceiver quickRefresh = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, delayToNextMinute());
        }
    };

    public static boolean isRunning() {
        return running;
    }

    public static void start(Context context) {
        try {
            Intent intent = new Intent(context, ClockService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Throwable ignored) {
            // приложение в фоне без права стартовать FGS — будильники всё равно работают
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, ClockService.class));
        } catch (Throwable ignored) {
        }
    }

    private static long delayToNextMinute() {
        long now = System.currentTimeMillis();
        return MINUTE - (now % MINUTE) + 150;
    }

    private void refresh() {
        try {
            ClockWidgetProvider.updateAll(this);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        createChannel();

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ZimClock")
                .setContentText("Время в виджете обновляется")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .setSilent(true)
                .build();

        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, notification);
            }
        } catch (Throwable t) {
            try {
                startForeground(NOTIF_ID, notification);
            } catch (Throwable ignored) {
            }
        }

        registerQuickReceivers();
    }

    private void registerQuickReceivers() {
        if (receiversRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_TIME_TICK);   // каждую минуту от системы
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(quickRefresh, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(quickRefresh, filter);
            }
            receiversRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        running = true;
        handler.removeCallbacks(tick);
        handler.post(tick);
        AlarmScheduler.schedule(this);
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // приложение смахнули из недавних — служба должна остаться
        AlarmScheduler.schedule(this);
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(tick);
        if (receiversRegistered) {
            try {
                unregisterReceiver(quickRefresh);
            } catch (Throwable ignored) {
            }
            receiversRegistered = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Clock widget", NotificationManager.IMPORTANCE_MIN);
        channel.setShowBadge(false);
        channel.setSound(null, null);
        channel.enableVibration(false);
        nm.createNotificationChannel(channel);
    }

}
