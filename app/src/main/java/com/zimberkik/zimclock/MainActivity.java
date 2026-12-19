package com.zimberkik.zimclock;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class MainActivity extends AppCompatActivity {

    private static final int MINT = 0xFF7CFFB2;
    private static final int RED = 0xFFFF6B6B;
    private static final int TEXT = 0xFFD6D6DA;
    private static final int MUTED = 0xFF8A8F98;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Handler handler = new Handler(Looper.getMainLooper());

    private LinearLayout statusContainer;
    private LinearLayout actionsContainer;
    private TextView previewTop;
    private TextView previewBottom;

    private final Runnable previewTick = new Runnable() {
        @Override
        public void run() {
            updatePreview();
            handler.postDelayed(this, 60_000L - (System.currentTimeMillis() % 60_000L) + 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWindow().setStatusBarColor(0xFF0E0F11);
        getWindow().setNavigationBarColor(0xFF0E0F11);

        statusContainer = findViewById(R.id.statusContainer);
        actionsContainer = findViewById(R.id.actionsContainer);
        previewTop = findViewById(R.id.previewTimeTop);
        previewBottom = findViewById(R.id.previewTimeBottom);

        buildActions();
        refreshStatus();
        updatePreview();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        ClockService.start(this);
        AlarmScheduler.schedule(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        updatePreview();
        handler.removeCallbacks(previewTick);
        handler.postDelayed(previewTick, 60_000L - (System.currentTimeMillis() % 60_000L) + 200);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(previewTick);
    }

    private void updatePreview() {
        if (previewTop == null || previewBottom == null) return;
        ZonedDateTime now = ZonedDateTime.now();
        previewTop.setText(now.withZoneSameInstant(ClockWidgetProvider.TOP_ZONE).format(TIME));
        previewBottom.setText(now.withZoneSameInstant(ClockWidgetProvider.BOTTOM_ZONE).format(TIME));
    }

    private void buildActions() {
        addAction("Точные будильники",
                "Чтобы время менялось в ровную минуту, даже когда телефон спит",
                this::openExactAlarms);
        addAction("Без ограничения батареи",
                "XOS иначе душит службу часов в фоне",
                this::openBattery);
        addAction("Автозапуск Infinix",
                "Экран PowerBoot / AutoStart в оболочке",
                this::openAutostart);
        addAction("Обновить сейчас",
                "Перерисовать виджет и поднять службу заново",
                () -> {
                    ClockWidgetProvider.updateAll(this);
                    ClockService.start(this);
                    AlarmScheduler.schedule(this);
                    updatePreview();
                    refreshStatus();
                    toast("Виджет обновлён");
                });
    }

    private void refreshStatus() {
        if (statusContainer == null) return;
        statusContainer.removeAllViews();

        boolean service = ClockService.isRunning();
        boolean exact = AlarmScheduler.canExact(this);
        boolean battery = isIgnoringBattery();
        boolean notif = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;

        addStatusRow(service, "Служба часов", service ? "работает" : "стоит");
        addStatusRow(exact, "Точные будильники", exact ? "разрешены" : "выключены");
        addStatusRow(battery, "Батарея", battery ? "без ограничений" : "оптимизируется");
        addStatusRow(notif, "Уведомления", notif ? "разрешены" : "запрещены");
    }

    private void addStatusRow(boolean ok, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(13), 0, dp(13));

        TextView dot = new TextView(this);
        dot.setText("●");
        dot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        dot.setTextColor(ok ? MINT : RED);
        dot.setIncludeFontPadding(false);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dotLp.setMargins(0, 0, dp(10), 0);
        row.addView(dot, dotLp);

        row.addView(makeText(label, TEXT, 14, false));

        TextView v = makeText(value, ok ? MINT : RED, 13, true);
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(v, valueLp);

        statusContainer.addView(row);
    }

    private void addAction(String title, String subtitle, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_ripple);

        int p = dp(15);
        row.setPadding(p, p, p, p);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(10);
        row.setLayoutParams(rowLp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(makeText(title, TEXT, 15, true));

        TextView sub = makeText(subtitle, MUTED, 12, false);
        sub.setPadding(0, dp(3), dp(8), 0);
        texts.addView(sub);

        row.addView(texts, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = makeText("›", 0xFF555B63, 22, false);
        row.addView(chevron);

        row.setOnClickListener((View v) -> action.run());
        actionsContainer.addView(row);
    }

    private TextView makeText(String text, int color, float size, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        tv.setIncludeFontPadding(false);
        if (bold) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        return tv;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean isIgnoringBattery() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void openExactAlarms() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            toast("На этой версии Android точные будильники разрешены всегда");
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
            }
        }
    }

    private void openBattery() {
        if (isIgnoringBattery()) {
            toast("Уже без ограничений батареи");
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
            return;
        } catch (Throwable ignored) {
        }
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Throwable t) {
            toast("Не удалось открыть настройки батареи");
        }
    }

    private void openAutostart() {
        String[][] candidates = {
                {"com.transsion.phonemaster", "com.transsion.phonemaster.PowerBootMainActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.activity.PowerBootActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.PowerBootActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.ui.PowerBootActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.activity.AutoStartActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.AutoStartActivity"},
                {"com.transsion.phonemaster", "com.transsion.phonemaster.ui.AutoStartActivity"},
                {"com.transsion.security", "com.transsion.security.powerboot.PowerBootActivity"},
                {"com.transsion.security", "com.transsion.security.autostart.AutoStartActivity"},
                {"com.transsion.settings", "com.transsion.settings.powerboot.PowerBootActivity"},
        };

        for (String[] c : candidates) {
            try {
                Intent intent = new Intent();
                intent.setComponent(new ComponentName(c[0], c[1]));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                toast("Включи ZimClock в списке автозапуска");
                return;
            } catch (Throwable ignored) {
            }
        }

        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
            toast("Автозапуск включай вручную в настройках");
        } catch (Throwable t) {
            toast("Не удалось открыть настройки автозапуска");
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
