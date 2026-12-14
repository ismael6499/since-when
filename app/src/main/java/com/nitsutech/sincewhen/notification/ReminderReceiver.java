package com.nitsutech.sincewhen.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.nitsutech.sincewhen.data.AppDatabase;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.util.DateCalculator;

import java.util.List;
import java.util.concurrent.Executors;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Context appCtx = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (NotificationPreferences.isDailyRemindersEnabled(appCtx)) {
                    long today = DateCalculator.todayEpochDay();
                    long maxEpoch = NotificationPreferences.isDayBeforeEnabled(appCtx) ? today + 1 : today;
                    List<TaskEntity> dueTasks = AppDatabase.getInstance(appCtx)
                            .taskDao()
                            .getDueTasksForNotificationSync(maxEpoch);
                    for (TaskEntity task : dueTasks) {
                        NotificationHelper.showTaskReminder(appCtx, task, today);
                    }
                }
                ReminderScheduler.scheduleDailyReminderIfEnabled(appCtx);
            } finally {
                pendingResult.finish();
            }
        });
    }
}
