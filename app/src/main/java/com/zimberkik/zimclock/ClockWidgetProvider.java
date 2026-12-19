package com.zimberkik.zimclock;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class ClockWidgetProvider extends AppWidgetProvider {

    /** Верхняя строка виджета — Красноярск (Frutt). */
    public static final ZoneId TOP_ZONE = ZoneId.of("Asia/Krasnoyarsk");
    public static final String TOP_LABEL = "Frutt";

    /** Нижняя строка виджета — Иркутск (Эля). */
    public static final ZoneId BOTTOM_ZONE = ZoneId.of("Asia/Irkutsk");
    public static final String BOTTOM_LABEL = "Эля";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = buildViews(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
        ClockService.start(context);
        AlarmScheduler.schedule(context);
    }

    @Override
    public void onEnabled(Context context) {
        ClockWidgetProvider.updateAll(context);
        ClockService.start(context);
        AlarmScheduler.schedule(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmScheduler.cancel(context);
        ClockService.stop(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                          int appWidgetId, Bundle newOptions) {
        manager.updateAppWidget(appWidgetId, buildViews(context));
    }

    public static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_clock);

        ZonedDateTime now = ZonedDateTime.now();

        views.setTextViewText(R.id.nameTop, TOP_LABEL);
        views.setTextViewText(R.id.timeTop, now.withZoneSameInstant(TOP_ZONE).format(TIME));

        views.setTextViewText(R.id.nameBottom, BOTTOM_LABEL);
        views.setTextViewText(R.id.timeBottom, now.withZoneSameInstant(BOTTOM_ZONE).format(TIME));

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.root, pi);

        return views;
    }

    public static void updateAll(Context context) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            ComponentName name = new ComponentName(context, ClockWidgetProvider.class);
            int[] ids = manager.getAppWidgetIds(name);
            if (ids == null || ids.length == 0) return;
            RemoteViews views = buildViews(context);
            for (int id : ids) {
                manager.updateAppWidget(id, views);
            }
        } catch (Throwable ignored) {
        }
    }
}
