package com.nitsutech.sincewhen.data;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class BackupManager {

    public static final class BackupPayload {
        public int version = 3;
        public long exportedAtMillis;
        public List<TaskEntity> tasks = new ArrayList<>();
        public List<CompletionLogEntity> logs = new ArrayList<>();
    }

    public static final class ImportResult {
        public final boolean success;
        public final int tasksCount;
        public final int logsCount;

        public ImportResult(boolean success, int tasksCount, int logsCount) {
            this.success = success;
            this.tasksCount = tasksCount;
            this.logsCount = logsCount;
        }
    }

    public interface ExportCallback {
        void onResult(boolean success, int tasksCount);
    }

    public interface ImportCallback {
        void onResult(ImportResult result);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private BackupManager() {
    }

    public static void exportToUri(@NonNull Context context, @NonNull Uri uri, @NonNull ExportCallback callback) {
        Context appCtx = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(appCtx);
                TaskDao dao = db.taskDao();
                BackupPayload payload = new BackupPayload();
                payload.exportedAtMillis = System.currentTimeMillis();
                payload.tasks = dao.getAllTasksSync();
                payload.logs = dao.getAllLogsSync();
                String json = GSON.toJson(payload);

                try (OutputStream out = appCtx.getContentResolver().openOutputStream(uri)) {
                    if (out == null) {
                        MAIN_HANDLER.post(() -> callback.onResult(false, 0));
                        return;
                    }
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }
                int count = payload.tasks.size();
                MAIN_HANDLER.post(() -> callback.onResult(true, count));
            } catch (Exception e) {
                MAIN_HANDLER.post(() -> callback.onResult(false, 0));
            }
        });
    }

    public static void importFromUri(
            @NonNull Context context,
            @NonNull Uri uri,
            boolean replaceExisting,
            @NonNull ImportCallback callback
    ) {
        Context appCtx = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                StringBuilder sb = new StringBuilder();
                try (InputStream in = appCtx.getContentResolver().openInputStream(uri)) {
                    if (in == null) {
                        MAIN_HANDLER.post(() -> callback.onResult(new ImportResult(false, 0, 0)));
                        return;
                    }
                    BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                }
                BackupPayload payload = GSON.fromJson(sb.toString(), BackupPayload.class);
                if (payload == null || payload.tasks == null) {
                    MAIN_HANDLER.post(() -> callback.onResult(new ImportResult(false, 0, 0)));
                    return;
                }

                AppDatabase db = AppDatabase.getInstance(appCtx);
                TaskDao dao = db.taskDao();
                int[] counts = db.runInTransaction(() -> {
                    if (replaceExisting) {
                        dao.deleteAllLogs();
                        dao.deleteAllTasks();
                    }
                    Map<Long, Long> oldToNewTaskId = new HashMap<>();
                    int taskCount = 0;
                    for (TaskEntity src : payload.tasks) {
                        long oldId = src.id;
                        src.id = 0;
                        if (src.title == null) src.title = "";
                        if (src.notes == null) src.notes = "";
                        if (src.category == null) src.category = "OTHER";
                        if (src.iconKey == null) src.iconKey = "star";
                        if (src.colorHex == null) src.colorHex = "#0F766E";
                        if (src.intervalUnit == null) src.intervalUnit = "DAYS";
                        if (src.intervalValue < 1) src.intervalValue = 1;
                        if (payload.version < 2) {
                            src.isAllDay = false;
                            src.reminderHour = 13;
                            src.reminderMinute = 0;
                            src.repeatIntervalMinutes = 60;
                        }
                        if (payload.version < 3) {
                            src.soundAndVibrate = false;
                        }
                        if (src.reminderHour < 0 || src.reminderHour > 23) src.reminderHour = 13;
                        if (src.reminderMinute < 0 || src.reminderMinute > 59) src.reminderMinute = 0;
                        if (src.repeatIntervalMinutes < 15) src.repeatIntervalMinutes = 60;
                        src.lastNotifiedEpochDay = -1L;
                        src.lastNotifiedAtMillis = 0L;
                        long newId = dao.insertTask(src);
                        oldToNewTaskId.put(oldId, newId);
                        taskCount++;
                    }
                    int logCount = 0;
                    if (payload.logs != null) {
                        for (CompletionLogEntity log : payload.logs) {
                            Long mappedTaskId = oldToNewTaskId.get(log.taskId);
                            if (mappedTaskId != null) {
                                log.id = 0;
                                log.taskId = mappedTaskId;
                                if (log.note == null) log.note = "";
                                dao.insertLog(log);
                                logCount++;
                            }
                        }
                    }
                    return new int[]{taskCount, logCount};
                });

                MAIN_HANDLER.post(() -> callback.onResult(new ImportResult(true, counts[0], counts[1])));
            } catch (Exception e) {
                MAIN_HANDLER.post(() -> callback.onResult(new ImportResult(false, 0, 0)));
            }
        });
    }
}
