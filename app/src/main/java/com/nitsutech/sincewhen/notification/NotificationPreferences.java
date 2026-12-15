package com.nitsutech.sincewhen.notification;

import android.content.Context;
import android.content.SharedPreferences;

public final class NotificationPreferences {

    private static final String PREFS_NAME = "sincewhen_prefs";
    private static final String KEY_ENABLED = "daily_reminders_enabled";
    private static final String KEY_ALL_DAY_HOUR = "all_day_reminder_hour";
    private static final String KEY_ALL_DAY_MINUTE = "all_day_reminder_minute";
    private static final String KEY_DAY_BEFORE = "day_before_enabled";

    private NotificationPreferences() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isDailyRemindersEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, true);
    }

    public static void setDailyRemindersEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static int getAllDayReminderHour(Context context) {
        return prefs(context).getInt(KEY_ALL_DAY_HOUR, 10);
    }

    public static int getAllDayReminderMinute(Context context) {
        return prefs(context).getInt(KEY_ALL_DAY_MINUTE, 0);
    }

    public static void setAllDayReminderTime(Context context, int hour, int minute) {
        prefs(context).edit()
                .putInt(KEY_ALL_DAY_HOUR, hour)
                .putInt(KEY_ALL_DAY_MINUTE, minute)
                .apply();
    }

    public static boolean isDayBeforeEnabled(Context context) {
        return prefs(context).getBoolean(KEY_DAY_BEFORE, false);
    }

    public static void setDayBeforeEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_DAY_BEFORE, enabled).apply();
    }

    public static String formatTime(int hour, int minute) {
        return String.format(java.util.Locale.getDefault(), "%02d:%02d", hour, minute);
    }
}
