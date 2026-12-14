package com.nitsutech.sincewhen.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.ui.TaskDetailActivity;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;

public final class NotificationHelper {

    public static final String CHANNEL_ID = "sincewhen_reminders";
    private static final int TEST_NOTIF_ID = 900001;

    private NotificationHelper() {
    }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(context.getString(R.string.notif_channel_desc));
            manager.createNotificationChannel(channel);
        }
    }

    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static int notificationIdForTask(long taskId) {
        return 1000 + (int) (taskId % 100000);
    }

    public static void cancelTaskNotification(Context context, long taskId) {
        NotificationManagerCompat.from(context).cancel(notificationIdForTask(taskId));
    }

    public static void showTaskReminder(Context context, TaskEntity task, long todayEpochDay) {
        if (!hasNotificationPermission(context)) return;
        createChannel(context);

        long diff = task.nextDueEpochDay - todayEpochDay;
        String body;
        if (diff < 0) {
            body = context.getString(R.string.notif_body_overdue, Math.abs(diff));
        } else if (diff == 0) {
            long followingIfToday = DateCalculator.addInterval(
                    todayEpochDay,
                    task.intervalValue,
                    com.nitsutech.sincewhen.model.IntervalUnit.fromKey(task.intervalUnit)
            );
            body = context.getString(R.string.notif_body_today, DateCalculator.formatShortDate(followingIfToday));
        } else {
            body = context.getString(R.string.notif_body_tomorrow, DateCalculator.formatShortDate(task.nextDueEpochDay));
        }

        Intent detailIntent = new Intent(context, TaskDetailActivity.class);
        detailIntent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.id);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPending = PendingIntent.getActivity(
                context,
                notificationIdForTask(task.id),
                detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent doneIntent = new Intent(context, NotificationActionReceiver.class);
        doneIntent.setAction(NotificationActionReceiver.ACTION_MARK_DONE);
        doneIntent.putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id);
        PendingIntent donePending = PendingIntent.getBroadcast(
                context,
                notificationIdForTask(task.id) * 10 + 1,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent snoozeIntent = new Intent(context, NotificationActionReceiver.class);
        snoozeIntent.setAction(NotificationActionReceiver.ACTION_SNOOZE_ONE_DAY);
        snoozeIntent.putExtra(NotificationActionReceiver.EXTRA_TASK_ID, task.id);
        PendingIntent snoozePending = PendingIntent.getBroadcast(
                context,
                notificationIdForTask(task.id) * 10 + 2,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        int iconRes = IconCatalog.resolveDrawable(task.iconKey);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(iconRes)
                .setContentTitle(context.getString(R.string.notif_title_single, task.title))
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentPending)
                .addAction(R.drawable.ic_check, context.getString(R.string.notif_action_done), donePending)
                .addAction(R.drawable.ic_reschedule, context.getString(R.string.notif_action_snooze), snoozePending);

        try {
            NotificationManagerCompat.from(context).notify(notificationIdForTask(task.id), builder.build());
        } catch (SecurityException ignored) {
        }
    }

    public static void showTestNotification(Context context) {
        if (!hasNotificationPermission(context)) return;
        createChannel(context);

        String time = NotificationPreferences.formatTime(
                NotificationPreferences.getReminderHour(context),
                NotificationPreferences.getReminderMinute(context)
        );
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(context.getString(R.string.notif_test_title))
                .setContentText(context.getString(R.string.notif_test_body, time))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIF_ID, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
