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
    public void allDayTask_notifiesOnceAt10amOnly() {
        LocalDate dueDate = LocalDate.of(2026, 12, 15);
        TaskEntity task = new TaskEntity();
        task.id = 1L;
        task.title = "Water plants";
        task.notificationsEnabled = true;
        task.isAllDay = true;
        task.nextDueEpochDay = dueDate.toEpochDay();
        task.lastNotifiedEpochDay = -1L;

        // 09:30 -> should NOT notify yet
        long nineThirty = LocalDateTime.of(2026, 12, 15, 9, 30).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), nineThirty, ZONE, 10, 0, false
        ).isEmpty());

        // 10:00 -> notifies once
        long tenAm = LocalDateTime.of(2026, 12, 15, 10, 0).atZone(ZONE).toInstant().toEpochMilli();
        List<TaskEntity> atTen = ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), tenAm, ZONE, 10, 0, false
        );
        assertEquals(1, atTen.size());

        // Mark notified today -> 11:00 and 14:00 should NOT notify again today
        task.lastNotifiedEpochDay = dueDate.toEpochDay();
        task.lastNotifiedAtMillis = tenAm;
        long elevenAm = LocalDateTime.of(2026, 12, 15, 11, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), elevenAm, ZONE, 10, 0, false
        ).isEmpty());

        // Next trigger should be tomorrow 10:00
        long expectedTomorrowTen = LocalDateTime.of(2026, 12, 16, 10, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(expectedTomorrowTen, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), elevenAm, ZONE, 10, 0, false
        ));
    }

    @Test
    public void timedTask_startsAt13AndRepeatsHourlyUntilDoneOrSnoozed() {
        LocalDate dueDate = LocalDate.of(2026, 12, 15);
        TaskEntity task = new TaskEntity();
        task.id = 2L;
        task.title = "Clean dehumidifier";
        task.notificationsEnabled = true;
        task.isAllDay = false;
        task.reminderHour = 13;
        task.reminderMinute = 0;
        task.repeatIntervalMinutes = 60;
        task.nextDueEpochDay = dueDate.toEpochDay();
        task.lastNotifiedEpochDay = -1L;

        // 12:30 -> before 13:00, should NOT notify; next trigger is 13:00
        long twelveThirty = LocalDateTime.of(2026, 12, 15, 12, 30).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), twelveThirty, ZONE, 10, 0, false
        ).isEmpty());
        long thirteen = LocalDateTime.of(2026, 12, 15, 13, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(thirteen, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), twelveThirty, ZONE, 10, 0, false
        ));

        // 13:00 -> notifies first time
        assertEquals(1, ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), thirteen, ZONE, 10, 0, false
        ).size());
        task.lastNotifiedEpochDay = dueDate.toEpochDay();
        task.lastNotifiedAtMillis = thirteen;

        // 13:30 -> only 30 min elapsed, should NOT notify yet
        long thirteenThirty = LocalDateTime.of(2026, 12, 15, 13, 30).atZone(ZONE).toInstant().toEpochMilli();
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), thirteenThirty, ZONE, 10, 0, false
        ).isEmpty());

        // 14:00 -> 60 min elapsed, repeats!
        long fourteen = LocalDateTime.of(2026, 12, 15, 14, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(1, ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), fourteen, ZONE, 10, 0, false
        ).size());
        assertEquals(fourteen, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), thirteenThirty, ZONE, 10, 0, false
        ));

        // Snoozed / done -> nextDueEpochDay moves to Dec 16 -> stops repeating today, waits for Dec 16 13:00
        task.nextDueEpochDay = dueDate.plusDays(1).toEpochDay();
        task.lastNotifiedEpochDay = -1L;
        task.lastNotifiedAtMillis = 0L;
        assertTrue(ReminderEngine.findTasksToNotify(
                Collections.singletonList(task), fourteen, ZONE, 10, 0, false
        ).isEmpty());
        long tomorrowThirteen = LocalDateTime.of(2026, 12, 16, 13, 0).atZone(ZONE).toInstant().toEpochMilli();
        assertEquals(tomorrowThirteen, ReminderEngine.computeNextTriggerMillis(
                Collections.singletonList(task), fourteen, ZONE, 10, 0, false
        ));
    }
}
