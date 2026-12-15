package com.nitsutech.sincewhen.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.nitsutech.sincewhen.data.AppDatabase;
import com.nitsutech.sincewhen.data.TaskDao;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.util.DateCalculator;

import java.time.ZoneId;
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
                    TaskDao dao = AppDatabase.getInstance(appCtx).taskDao();
                    List<TaskEntity> enabledTasks = dao.getNotificationEnabledTasksSync();
                    long now = System.currentTimeMillis();
                    long today = DateCalculator.todayEpochDay();
                    List<TaskEntity> toNotify = ReminderEngine.findTasksToNotify(
                            enabledTasks,
                            now,
                            ZoneId.systemDefault(),
                            NotificationPreferences.getAllDayReminderHour(appCtx),
                            NotificationPreferences.getAllDayReminderMinute(appCtx),
                            NotificationPreferences.isDayBeforeEnabled(appCtx)
                    );
                    for (TaskEntity task : toNotify) {
                        NotificationHelper.showTaskReminder(appCtx, task, today);
                        task.lastNotifiedEpochDay = today;
                        task.lastNotifiedAtMillis = now;
                        dao.updateTask(task);
                    }
                }
                ReminderScheduler.scheduleNextCheckSync(appCtx);
            } finally {
                pendingResult.finish();
            }
        });
    }
}
