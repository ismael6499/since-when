package com.nitsutech.sincewhen.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.nitsutech.sincewhen.data.AppDatabase;
import com.nitsutech.sincewhen.data.TaskEntity;

import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Executors;

public final class ReminderScheduler {

    private static final int ALARM_REQUEST_CODE = 4201;

    private ReminderScheduler() {
    }

    public static void scheduleNextCheckAsync(Context context) {
        Context appCtx = context.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> scheduleNextCheckSync(appCtx));
    }

    public static void scheduleNextCheckSync(Context context) {
        Context appCtx = context.getApplicationContext();
        AlarmManager alarmManager = (AlarmManager) appCtx.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pending = buildPendingIntent(appCtx);
        if (!NotificationPreferences.isDailyRemindersEnabled(appCtx)) {
            alarmManager.cancel(pending);
            return;
        }

        List<TaskEntity> tasks = AppDatabase.getInstance(appCtx).taskDao().getNotificationEnabledTasksSync();
        long now = System.currentTimeMillis();
        long nextTrigger = ReminderEngine.computeNextTriggerMillis(
                tasks,
                now,
                ZoneId.systemDefault(),
                NotificationPreferences.getAllDayReminderHour(appCtx),
                NotificationPreferences.getAllDayReminderMinute(appCtx),
                NotificationPreferences.isDayBeforeEnabled(appCtx)
        );

        if (nextTrigger <= 0L) {
            alarmManager.cancel(pending);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending);
        }
    }

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    private static PendingIntent buildPendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
