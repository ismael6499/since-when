package com.nitsutech.sincewhen.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY nextDueEpochDay ASC, title ASC")
    LiveData<List<TaskEntity>> observeAllTasks();

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    LiveData<TaskEntity> observeTask(long taskId);

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    TaskEntity getTaskByIdSync(long taskId);

    @Query("SELECT * FROM tasks ORDER BY nextDueEpochDay ASC, title ASC")
    List<TaskEntity> getAllTasksSync();

    @Query("SELECT * FROM tasks WHERE notificationsEnabled = 1 AND nextDueEpochDay <= :maxEpochDay ORDER BY nextDueEpochDay ASC")
    List<TaskEntity> getDueTasksForNotificationSync(long maxEpochDay);

    @Query("SELECT * FROM tasks WHERE notificationsEnabled = 1 ORDER BY nextDueEpochDay ASC")
    List<TaskEntity> getNotificationEnabledTasksSync();

    @Insert
    long insertTask(TaskEntity task);

    @Update
    void updateTask(TaskEntity task);

    @Delete
    void deleteTask(TaskEntity task);

    @Query("DELETE FROM tasks WHERE id = :taskId")
    void deleteTaskById(long taskId);

    @Query("DELETE FROM tasks")
    void deleteAllTasks();

    @Query("UPDATE tasks SET soundAndVibrate = :soundAndVibrate")
    void setAllSoundAndVibrateSync(boolean soundAndVibrate);

    // Completion logs
    @Query("SELECT * FROM completion_logs WHERE taskId = :taskId ORDER BY completedEpochDay DESC, id DESC")
    LiveData<List<CompletionLogEntity>> observeLogsForTask(long taskId);

    @Query("SELECT * FROM completion_logs WHERE taskId = :taskId ORDER BY completedEpochDay DESC, id DESC")
    List<CompletionLogEntity> getLogsForTaskSync(long taskId);

    @Query("SELECT * FROM completion_logs ORDER BY completedEpochDay DESC, id DESC")
    List<CompletionLogEntity> getAllLogsSync();

    @Query("SELECT MAX(completedEpochDay) FROM completion_logs WHERE taskId = :taskId")
    Long getLatestCompletionEpochDaySync(long taskId);

    @Insert
    long insertLog(CompletionLogEntity log);

    @Query("DELETE FROM completion_logs WHERE id = :logId")
    void deleteLogById(long logId);

    @Query("DELETE FROM completion_logs")
    void deleteAllLogs();
}
