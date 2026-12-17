package com.nitsutech.sincewhen.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.time.LocalDate;

@Database(entities = {TaskEntity.class, CompletionLogEntity.class}, version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN isAllDay INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE tasks ADD COLUMN reminderHour INTEGER NOT NULL DEFAULT 13");
            db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMinute INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE tasks ADD COLUMN repeatIntervalMinutes INTEGER NOT NULL DEFAULT 60");
            db.execSQL("ALTER TABLE tasks ADD COLUMN lastNotifiedEpochDay INTEGER NOT NULL DEFAULT -1");
            db.execSQL("ALTER TABLE tasks ADD COLUMN lastNotifiedAtMillis INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN soundAndVibrate INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("UPDATE tasks SET reminderHour = 10, reminderMinute = 0 WHERE isAllDay = 1 AND reminderHour = 13 AND reminderMinute = 0");
        }
    };

    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            long today = LocalDate.now().toEpochDay();
            db.execSQL(
                    "UPDATE tasks SET nextDueEpochDay = lastDoneEpochDay, lastDoneEpochDay = NULL, isRescheduled = 0 " +
                    "WHERE lastDoneEpochDay IS NOT NULL AND lastDoneEpochDay > " + today
            );
            db.execSQL("DELETE FROM completion_logs WHERE completedEpochDay > " + today);
        }
    };

    public abstract TaskDao taskDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "since_when.db"
                            )
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
