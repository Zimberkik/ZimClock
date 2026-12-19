package com.zimberkik.zimclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Разные «полезные» события: перезагрузка, обновление приложения, смена времени/пояса,
 * разблокировка экрана. Всё это повод немедленно перерисовать виджет.
 */
public class WidgetRefreshReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();

        ClockWidgetProvider.updateAll(context);
        AlarmScheduler.schedule(context);

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)) {
            if (!ClockService.isRunning()) {
                ClockService.start(context);
            }
        }
    }
}
