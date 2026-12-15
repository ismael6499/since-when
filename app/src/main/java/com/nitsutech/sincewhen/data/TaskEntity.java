package com.nitsutech.sincewhen.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class TaskEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String notes = "";

    @NonNull
    public String category = "OTHER";

    @NonNull
    public String iconKey = "star";

    @NonNull
    public String colorHex = "#0F766E";

    public int intervalValue = 30;

    @NonNull
    public String intervalUnit = "DAYS";

    @Nullable
    public Long lastDoneEpochDay;

    public long nextDueEpochDay;

    public boolean isRescheduled;

    public boolean notificationsEnabled = true;

    public boolean soundAndVibrate = false;

    public boolean isAllDay = false;

    public int reminderHour = 13;

    public int reminderMinute = 0;

    public int repeatIntervalMinutes = 60;

    public long lastNotifiedEpochDay = -1L;

    public long lastNotifiedAtMillis = 0L;

    public long createdAtMillis;

    public long updatedAtMillis;
}
