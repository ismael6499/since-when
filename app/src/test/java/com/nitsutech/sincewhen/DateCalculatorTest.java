package com.nitsutech.sincewhen;

import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DateCalculatorTest {

    @Test
    public void addInterval_handlesDaysWeeksMonthsYears() {
        long base = LocalDate.of(2026, 1, 31).toEpochDay();
        assertEquals(LocalDate.of(2026, 2, 14).toEpochDay(), DateCalculator.addInterval(base, 14, IntervalUnit.DAYS));
        assertEquals(LocalDate.of(2026, 2, 14).toEpochDay(), DateCalculator.addInterval(base, 2, IntervalUnit.WEEKS));
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), DateCalculator.addInterval(base, 1, IntervalUnit.MONTHS));
        assertEquals(LocalDate.of(2027, 1, 31).toEpochDay(), DateCalculator.addInterval(base, 1, IntervalUnit.YEARS));
    }

    @Test
    public void followingDueDate_recalculatesFromRescheduledNextDate() {
        TaskEntity task = new TaskEntity();
        task.intervalValue = 14;
        task.intervalUnit = IntervalUnit.DAYS.getKey();
        task.lastDoneEpochDay = LocalDate.of(2026, 12, 1).toEpochDay();
        task.nextDueEpochDay = LocalDate.of(2026, 12, 15).toEpochDay();
        task.isRescheduled = false;

        assertEquals(
                LocalDate.of(2026, 12, 29).toEpochDay(),
                DateCalculator.getFollowingDueEpochDay(task)
        );

        // User reschedules next date from Dec 15 -> Dec 20
        task.nextDueEpochDay = LocalDate.of(2026, 12, 20).toEpochDay();
        task.isRescheduled = true;

        // Following date automatically shifts to Dec 20 + 14 days = Jan 3, 2027
        assertEquals(
                LocalDate.of(2027, 1, 3).toEpochDay(),
                DateCalculator.getFollowingDueEpochDay(task)
        );
    }

    @Test
    public void cycleProgress_clampsBetweenZeroAndOne() {
        TaskEntity task = new TaskEntity();
        task.intervalValue = 10;
        task.intervalUnit = IntervalUnit.DAYS.getKey();
        task.lastDoneEpochDay = LocalDate.of(2026, 12, 1).toEpochDay();
        task.nextDueEpochDay = LocalDate.of(2026, 12, 11).toEpochDay();

        assertEquals(0.0f, DateCalculator.computeCycleProgress(task, LocalDate.of(2026, 11, 29).toEpochDay()), 0.001f);
        assertEquals(0.5f, DateCalculator.computeCycleProgress(task, LocalDate.of(2026, 12, 6).toEpochDay()), 0.001f);
        assertEquals(1.0f, DateCalculator.computeCycleProgress(task, LocalDate.of(2026, 12, 20).toEpochDay()), 0.001f);
    }

    @Test
    public void iconCatalog_hasAtLeast72UniqueIcons() {
        Set<String> keys = new HashSet<>();
        for (IconCatalog.IconItem item : IconCatalog.getAll()) {
            keys.add(item.key);
        }
        assertTrue(IconCatalog.getAll().size() >= 72);
        assertEquals(IconCatalog.getAll().size(), keys.size());
    }
}
