package com.nitsutech.sincewhen.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.util.DateCalculator;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TaskRepository {

    public static final class UndoSnapshot {
        public final long taskId;
        public final long insertedLogId;
        @Nullable
        public final Long prevLastDoneEpochDay;
        public final long prevNextDueEpochDay;
        public final boolean prevIsRescheduled;

        public UndoSnapshot(
                long taskId,
                long insertedLogId,
                @Nullable Long prevLastDoneEpochDay,
                long prevNextDueEpochDay,
                boolean prevIsRescheduled
        ) {
            this.taskId = taskId;
            this.insertedLogId = insertedLogId;
            this.prevLastDoneEpochDay = prevLastDoneEpochDay;
            this.prevNextDueEpochDay = prevNextDueEpochDay;
            this.prevIsRescheduled = prevIsRescheduled;
        }
    }

    public interface Callback<T> {
        void onResult(T result);
    }

    private static volatile TaskRepository INSTANCE;

    private final AppDatabase db;
    private final TaskDao dao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TaskRepository(Context context) {
        this.db = AppDatabase.getInstance(context.getApplicationContext());
        this.dao = db.taskDao();
    }

    public static TaskRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TaskRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TaskRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    public LiveData<List<TaskEntity>> observeAllTasks() {
        return dao.observeAllTasks();
    }

    public LiveData<TaskEntity> observeTask(long taskId) {
        return dao.observeTask(taskId);
    }

    public LiveData<List<CompletionLogEntity>> observeLogsForTask(long taskId) {
        return dao.observeLogsForTask(taskId);
    }

    public void getTaskById(long taskId, @NonNull Callback<TaskEntity> callback) {
        executor.execute(() -> {
            TaskEntity task = dao.getTaskByIdSync(taskId);
            mainHandler.post(() -> callback.onResult(task));
        });
    }

    public void createTask(@NonNull TaskEntity task, @Nullable String initialLogNote, @Nullable Callback<Long> callback) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            task.createdAtMillis = now;
            task.updatedAtMillis = now;
            long id = db.runInTransaction(() -> {
                long newId = dao.insertTask(task);
                if (task.lastDoneEpochDay != null) {
                    String note = initialLogNote == null ? "" : initialLogNote.trim();
                    dao.insertLog(new CompletionLogEntity(newId, task.lastDoneEpochDay, note, now));
                }
                return newId;
            });
            if (callback != null) {
                mainHandler.post(() -> callback.onResult(id));
            }
        });
    }

    public void updateTask(@NonNull TaskEntity task, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            task.updatedAtMillis = System.currentTimeMillis();
            dao.updateTask(task);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void deleteTask(long taskId, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            dao.deleteTaskById(taskId);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void markDone(long taskId, long completedEpochDay, @Nullable String note, @Nullable Callback<UndoSnapshot> callback) {
        executor.execute(() -> {
            UndoSnapshot snapshot = db.runInTransaction(() -> markDoneSyncInternal(taskId, completedEpochDay, note));
            if (callback != null) {
                mainHandler.post(() -> callback.onResult(snapshot));
            }
        });
    }

    @Nullable
    public UndoSnapshot markDoneSyncInternal(long taskId, long completedEpochDay, @Nullable String note) {
        TaskEntity task = dao.getTaskByIdSync(taskId);
        if (task == null) {
            return null;
        }
        Long prevLast = task.lastDoneEpochDay;
        long prevNext = task.nextDueEpochDay;
        boolean prevRescheduled = task.isRescheduled;

        long now = System.currentTimeMillis();
        String safeNote = note == null ? "" : note.trim();
        long logId = dao.insertLog(new CompletionLogEntity(taskId, completedEpochDay, safeNote, now));

        Long maxEpoch = dao.getLatestCompletionEpochDaySync(taskId);
        if (maxEpoch == null || completedEpochDay >= maxEpoch) {
            task.lastDoneEpochDay = completedEpochDay;
            task.nextDueEpochDay = DateCalculator.addInterval(
                    completedEpochDay,
                    task.intervalValue,
                    IntervalUnit.fromKey(task.intervalUnit)
            );
            task.isRescheduled = false;
        } else {
            task.lastDoneEpochDay = maxEpoch;
        }
        task.updatedAtMillis = now;
        dao.updateTask(task);

        return new UndoSnapshot(taskId, logId, prevLast, prevNext, prevRescheduled);
    }

    public void undoMarkDone(@NonNull UndoSnapshot snapshot, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            db.runInTransaction(() -> {
                dao.deleteLogById(snapshot.insertedLogId);
                TaskEntity task = dao.getTaskByIdSync(snapshot.taskId);
                if (task != null) {
                    task.lastDoneEpochDay = snapshot.prevLastDoneEpochDay;
                    task.nextDueEpochDay = snapshot.prevNextDueEpochDay;
                    task.isRescheduled = snapshot.prevIsRescheduled;
                    task.updatedAtMillis = System.currentTimeMillis();
                    dao.updateTask(task);
                }
            });
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void rescheduleNextDate(long taskId, long newNextEpochDay, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            rescheduleNextDateSyncInternal(taskId, newNextEpochDay);
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void rescheduleNextDateSyncInternal(long taskId, long newNextEpochDay) {
        TaskEntity task = dao.getTaskByIdSync(taskId);
        if (task == null) return;
        task.nextDueEpochDay = newNextEpochDay;
        if (task.lastDoneEpochDay != null) {
            long defaultNext = DateCalculator.addInterval(
                    task.lastDoneEpochDay,
                    task.intervalValue,
                    IntervalUnit.fromKey(task.intervalUnit)
            );
            task.isRescheduled = (newNextEpochDay != defaultNext);
        } else {
            task.isRescheduled = true;
        }
        task.updatedAtMillis = System.currentTimeMillis();
        dao.updateTask(task);
    }

    public void resetToDefaultSchedule(long taskId, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            TaskEntity task = dao.getTaskByIdSync(taskId);
            if (task != null) {
                long base = task.lastDoneEpochDay != null
                        ? task.lastDoneEpochDay
                        : DateCalculator.todayEpochDay();
                task.nextDueEpochDay = DateCalculator.addInterval(
                        base,
                        task.intervalValue,
                        IntervalUnit.fromKey(task.intervalUnit)
                );
                task.isRescheduled = false;
                task.updatedAtMillis = System.currentTimeMillis();
                dao.updateTask(task);
            }
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void deleteCompletionLog(@NonNull CompletionLogEntity log, @Nullable Runnable onComplete) {
        executor.execute(() -> {
            db.runInTransaction(() -> {
                dao.deleteLogById(log.id);
                TaskEntity task = dao.getTaskByIdSync(log.taskId);
                if (task != null) {
                    Long maxEpoch = dao.getLatestCompletionEpochDaySync(log.taskId);
                    task.lastDoneEpochDay = maxEpoch;
                    if (!task.isRescheduled && maxEpoch != null) {
                        task.nextDueEpochDay = DateCalculator.addInterval(
                                maxEpoch,
                                task.intervalValue,
                                IntervalUnit.fromKey(task.intervalUnit)
                        );
                    }
                    task.updatedAtMillis = System.currentTimeMillis();
                    dao.updateTask(task);
                }
            });
            if (onComplete != null) {
                mainHandler.post(onComplete);
            }
        });
    }

    public void insertTasksBatch(@NonNull List<TaskEntity> tasks, @Nullable Callback<Integer> callback) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            int count = db.runInTransaction(() -> {
                int inserted = 0;
                for (TaskEntity task : tasks) {
                    task.createdAtMillis = now;
                    task.updatedAtMillis = now;
                    long id = dao.insertTask(task);
                    if (task.lastDoneEpochDay != null) {
                        dao.insertLog(new CompletionLogEntity(id, task.lastDoneEpochDay, "", now));
                    }
                    inserted++;
                }
                return inserted;
            });
            if (callback != null) {
                mainHandler.post(() -> callback.onResult(count));
            }
        });
    }
}
