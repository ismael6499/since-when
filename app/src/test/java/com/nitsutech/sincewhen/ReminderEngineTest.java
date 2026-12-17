package com.nitsutech.sincewhen;

import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.notification.ReminderEngine;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ReminderEngineTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Test
    public void allDayTask_usesCustomTaskTimeOrDefault10amOncePerDay() {
        LocalDate dueDate = LocalDate.of(2026, 12, 15);
        TaskEntity task = new TaskEntity();
        task.id = 1L;
        task.title = "Water plants";
        task.notificationsEnabled = true;
        task.isAllDay = true;
        task.reminderHour = 8;
        task.reminderMinute = 30;
        task.nextDueEpochDay = dueDate.toEpochDay();
        task.lastNotifiedEpochDay = -1L;

        // 08:15 -> should NOT notify yet
        long eightFifteen = LocalDateTime.of(2026, 12, 15, 8, 15).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), eightFifteen, ZONE, 10, 0, false
        ).isEmpty());

        // 08:30 -> notifies once at custom all-day time (08:30)
        long eightThirty = LocalDateTime.of(2026, 12, 15, 8, 30).atZone(ZONE).toInstant().toEpochMilli();
        List<TaskEntity> atEightThirty = ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), eightThirty, ZONE, 10, 0, false
        );
        assertEquals(1, atEightThirty.size());

        // Mark notified today -> 10:00 and 14:00 should NOT notify again today
        task.lastNotifiedEpochDay = dueDate.toEpochDay();
        task.lastNotifiedAtMillis = eightThirty;
        long tenAm = LocalDateTime.of(2026, 12, 15, 10, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), tenAm, ZONE, 10, 0, false
        ).isEmpty());

        // Next trigger should be tomorrow at custom 08:30
        long expectedTomorrowEightThirty = LocalDateTime.of(2026, 12, 16, 8, 30).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(expectedTomorrowEightThirty, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), tenAm, ZONE, 10, 0, false
        ));
    }

    @Test
    public void timedTask_supportsCustomHoursAndMinutesRepeatUntilDoneOrSnoozed() {
        LocalDate dueDate = LocalDate.of(2026, 12, 15);
        TaskEntity task = new TaskEntity();
        task.id = 2L;
        task.title = "Clean dehumidifier";
        task.notificationsEnabled = true;
        task.isAllDay = false;
        task.reminderHour = 13;
        task.reminderMinute = 0;
        task.repeatIntervalMinutes = 95; // Custom 1h 35m
        task.nextDueEpochDay = dueDate.toEpochDay();
        task.lastNotifiedEpochDay = -1L;

        long thirteen = LocalDateTime.of(2026, 12, 15, 13, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(1, ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), thirteen, ZONE, 10, 0, false
        ).size());
        task.lastNotifiedEpochDay = dueDate.toEpochDay();
        task.lastNotifiedAtMillis = thirteen;

        // 14:00 (60m elapsed) -> NOT yet, because custom interval is 95m
        long fourteen = LocalDateTime.of(2026, 12, 15, 14, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), fourteen, ZONE, 10, 0, false
        ).isEmpty());

        // 14:35 (95m elapsed) -> repeats!
        long fourteenThirtyFive = LocalDateTime.of(2026, 12, 15, 14, 35).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(1, ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), fourteenThirtyFive, ZONE, 10, 0, false
        ).size());
        assertEquals(fourteenThirtyFive, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), fourteen, ZONE, 10, 0, false
        ));

        // Snoozed -> nextDueEpochDay moves to Dec 16 -> stops repeating today, waits for Dec 16 13:00
        task.nextDueEpochDay = dueDate.plusDays(1).toEpochDay();
        task.lastNotifiedEpochDay = -1L;
        task.lastNotifiedAtMillis = 0L;
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), fourteenThirtyFive, ZONE, 10, 0, false
        ).isEmpty());
        long tomorrowThirteen = LocalDateTime.of(2026, 12, 16, 13, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(tomorrowThirteen, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), fourteenThirtyFive, ZONE, 10, 0, false
        ));
    }
}
