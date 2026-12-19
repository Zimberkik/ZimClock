package com.zimberkik.zimclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Срабатывает по будильнику на границе минуты: обновляет виджет и ставит следующий. */
public class ClockAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        ClockWidgetProvider.updateAll(context);
        AlarmScheduler.schedule(context);
        if (!ClockService.isRunning()) {
            ClockService.start(context);
        }
    }
}
