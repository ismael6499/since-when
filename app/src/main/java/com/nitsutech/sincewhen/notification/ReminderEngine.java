package com.nitsutech.sincewhen.notification;

import com.nitsutech.sincewhen.data.TaskEntity;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class ReminderEngine {

    private static final long EARLY_TOLERANCE_MILLIS = 60_000L;

    private ReminderEngine() {
    }

    public static List<TaskEntity> findTasksToNotify(
            List<TaskEntity> tasks,
            long nowMillis,
            ZoneId zone,
            int defaultAllDayHour,
            int defaultAllDayMinute,
            boolean dayBeforeEnabled
    ) {
        List<TaskEntity> result = new ArrayList<>();
        if (tasks == null || tasks.isEmpty()) {
            return result;
        }
        LocalDateTime nowDt = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDateTime();
        LocalDate todayDate = nowDt.toLocalDate();
        long today = todayDate.toEpochDay();
        long maxDueEpoch = dayBeforeEnabled ? today + 1 : today;

        for (TaskEntity task : tasks) {
            if (!task.notificationsEnabled || task.nextDueEpochDay > maxDueEpoch) {
                continue;
            }
            if (task.isAllDay) {
                int targetH = (task.reminderHour >= 0 && task.reminderHour <= 23) ? task.reminderHour : defaultAllDayHour;
                int targetM = (task.reminderMinute >= 0 && task.reminderMinute <= 59) ? task.reminderMinute : defaultAllDayMinute;
                long targetMillis = toMillis(todayDate, targetH, targetM, zone);
                if (task.lastNotifiedEpochDay != today && nowMillis + EARLY_TOLERANCE_MILLIS >= targetMillis) {
                    result.add(task);
                }
            } else {
                long startMillis = toMillis(todayDate, task.reminderHour, task.reminderMinute, zone);
                if (nowMillis + EARLY_TOLERANCE_MILLIS < startMillis) {
                    continue;
                }
                if (task.nextDueEpochDay <= today) {
                    long repeatMillis = Math.max(1, task.repeatIntervalMinutes) * 60_000L;
                    long tolerance = Math.min(EARLY_TOLERANCE_MILLIS, repeatMillis / 4L);
                    if (task.lastNotifiedEpochDay != today
                            || (nowMillis + tolerance - task.lastNotifiedAtMillis) >= repeatMillis) {
                        result.add(task);
                    }
                } else if (dayBeforeEnabled && task.nextDueEpochDay == today + 1) {
                    if (task.lastNotifiedEpochDay != today) {
                        result.add(task);
                    }
                }
            }
        }
        return result;
    }

    public static long computeNextTriggerMillis(
            List<TaskEntity> tasks,
            long nowMillis,
            ZoneId zone,
            int defaultAllDayHour,
            int defaultAllDayMinute,
            boolean dayBeforeEnabled
    ) {
        if (tasks == null || tasks.isEmpty()) {
            return -1L;
        }
        LocalDateTime nowDt = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDateTime();
        LocalDate todayDate = nowDt.toLocalDate();
        long today = todayDate.toEpochDay();

        long earliest = Long.MAX_VALUE;
        for (TaskEntity task : tasks) {
            if (!task.notificationsEnabled) {
                continue;
            }
            long firstDay = dayBeforeEnabled
                    ? Math.max(today, task.nextDueEpochDay - 1)
                    : Math.max(today, task.nextDueEpochDay);

            long candidate;
            if (task.isAllDay) {
                int targetH = (task.reminderHour >= 0 && task.reminderHour <= 23) ? task.reminderHour : defaultAllDayHour;
                int targetM = (task.reminderMinute >= 0 && task.reminderMinute <= 59) ? task.reminderMinute : defaultAllDayMinute;
                if (firstDay > today) {
                    candidate = toMillis(LocalDate.ofEpochDay(firstDay), targetH, targetM, zone);
                } else if (task.lastNotifiedEpochDay == today) {
                    candidate = toMillis(todayDate.plusDays(1), targetH, targetM, zone);
                } else {
                    long todayTarget = toMillis(todayDate, targetH, targetM, zone);
                    candidate = (todayTarget > nowMillis)
                            ? todayTarget
                            : toMillis(todayDate.plusDays(1), targetH, targetM, zone);
                }
            } else {
                if (firstDay > today) {
                    candidate = toMillis(LocalDate.ofEpochDay(firstDay), task.reminderHour, task.reminderMinute, zone);
                } else {
                    long startToday = toMillis(todayDate, task.reminderHour, task.reminderMinute, zone);
                    if (nowMillis < startToday) {
                        candidate = startToday;
                    } else if (task.nextDueEpochDay <= today) {
                        long repeatMillis = Math.max(1, task.repeatIntervalMinutes) * 60_000L;
                        if (task.lastNotifiedEpochDay == today && task.lastNotifiedAtMillis > 0L) {
                            candidate = Math.max(nowMillis + 15_000L, task.lastNotifiedAtMillis + repeatMillis);
                        } else {
                            candidate = nowMillis + 5_000L;
                        }
                    } else {
                        if (task.lastNotifiedEpochDay == today) {
                            candidate = toMillis(todayDate.plusDays(1), task.reminderHour, task.reminderMinute, zone);
                        } else {
                            candidate = nowMillis + 5_000L;
                        }
                    }
                }
            }

            if (candidate < earliest) {
                earliest = candidate;
            }
        }
        return earliest == Long.MAX_VALUE ? -1L : earliest;
    }

    private static long toMillis(LocalDate date, int hour, int minute, ZoneId zone) {
        int safeH = Math.max(0, Math.min(23, hour));
        int safeM = Math.max(0, Math.min(59, minute));
        return LocalDateTime.of(date, LocalTime.of(safeH, safeM)).atZone(zone).toInstant().toEpochMilli();
    }
}
