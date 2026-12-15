package com.nitsutech.sincewhen.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.nitsutech.sincewhen.data.TaskRepository;
import com.nitsutech.sincewhen.util.DateCalculator;

import java.util.concurrent.Executors;

public class NotificationActionReceiver extends BroadcastReceiver {

    public static final String ACTION_MARK_DONE = "com.nitsutech.sincewhen.ACTION_MARK_DONE";
    public static final String ACTION_SNOOZE_ONE_DAY = "com.nitsutech.sincewhen.ACTION_SNOOZE_ONE_DAY";
    public static final String EXTRA_TASK_ID = "extra_task_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        long taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId <= 0) return;

        String action = intent.getAction();
        Context appCtx = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                TaskRepository repo = TaskRepository.getInstance(appCtx);
                long today = DateCalculator.todayEpochDay();
                if (ACTION_MARK_DONE.equals(action)) {
                    repo.markDoneSyncInternal(taskId, today, "");
                    NotificationHelper.cancelTaskNotification(appCtx, taskId);
                    ReminderScheduler.scheduleNextCheckSync(appCtx);
                } else if (ACTION_SNOOZE_ONE_DAY.equals(action)) {
                    repo.rescheduleNextDateSyncInternal(taskId, today + 1);
                    NotificationHelper.cancelTaskNotification(appCtx, taskId);
                    ReminderScheduler.scheduleNextCheckSync(appCtx);
                }
            } finally {
                pendingResult.finish();
            }
        });
    }
}
