package com.nitsutech.sincewhen;

import android.app.Application;

import com.nitsutech.sincewhen.notification.NotificationHelper;
import com.nitsutech.sincewhen.notification.ReminderScheduler;

public class SinceWhenApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createChannel(this);
        ReminderScheduler.scheduleDailyReminderIfEnabled(this);
    }
}
