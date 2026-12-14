package com.nitsutech.sincewhen.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "completion_logs",
        foreignKeys = @ForeignKey(
                entity = TaskEntity.class,
                parentColumns = "id",
                childColumns = "taskId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index("taskId"), @Index("completedEpochDay")}
)
public class CompletionLogEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long taskId;

    public long completedEpochDay;

    @NonNull
    public String note = "";

    public long createdAtMillis;

    public CompletionLogEntity() {
    }

    public CompletionLogEntity(long taskId, long completedEpochDay, @NonNull String note, long createdAtMillis) {
        this.taskId = taskId;
        this.completedEpochDay = completedEpochDay;
        this.note = note;
        this.createdAtMillis = createdAtMillis;
    }
}
