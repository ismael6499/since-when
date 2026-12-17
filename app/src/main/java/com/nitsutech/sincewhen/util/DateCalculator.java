package com.nitsutech.sincewhen.util;

import android.content.Context;

import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.model.IntervalUnit;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class DateCalculator {

    private DateCalculator() {
    }

    public static long todayEpochDay() {
        return LocalDate.now().toEpochDay();
    }

    public static long addInterval(long baseEpochDay, int intervalValue, IntervalUnit unit) {
        int safeValue = Math.max(1, intervalValue);
        LocalDate base = LocalDate.ofEpochDay(baseEpochDay);
        IntervalUnit safeUnit = (unit == null) ? IntervalUnit.DAYS : unit;
        switch (safeUnit) {
            case WEEKS:
                return base.plusWeeks(safeValue).toEpochDay();
            case MONTHS:
                return base.plusMonths(safeValue).toEpochDay();
            case YEARS:
                return base.plusYears(safeValue).toEpochDay();
            case DAYS:
            default:
                return base.plusDays(safeValue).toEpochDay();
        }
    }

    /**
     * Always recalculates the "following" date (next after next) from the current
     * {@code nextDueEpochDay} using the task's default interval.
     * If {@code nextDueEpochDay} was manually rescheduled, the following date automatically
     * shifts to {@code rescheduledNext + defaultInterval}.
     */
    public static long getFollowingDueEpochDay(TaskEntity task) {
        return addInterval(
                task.nextDueEpochDay,
                task.intervalValue,
                IntervalUnit.fromKey(task.intervalUnit)
        );
    }

    public static long daysBetween(long startEpochDay, long endEpochDay) {
        return ChronoUnit.DAYS.between(
                LocalDate.ofEpochDay(startEpochDay),
                LocalDate.ofEpochDay(endEpochDay)
        );
    }

    public static float computeCycleProgress(TaskEntity task, long todayEpochDay) {
        long startEpochDay;
        if (task.lastDoneEpochDay != null && task.lastDoneEpochDay < task.nextDueEpochDay) {
            startEpochDay = task.lastDoneEpochDay;
        } else {
            IntervalUnit unit = IntervalUnit.fromKey(task.intervalUnit);
            LocalDate next = LocalDate.ofEpochDay(task.nextDueEpochDay);
            int val = Math.max(1, task.intervalValue);
            switch (unit) {
                case WEEKS:
                    startEpochDay = next.minusWeeks(val).toEpochDay();
                    break;
                case MONTHS:
                    startEpochDay = next.minusMonths(val).toEpochDay();
                    break;
                case YEARS:
                    startEpochDay = next.minusYears(val).toEpochDay();
                    break;
                case DAYS:
                default:
                    startEpochDay = next.minusDays(val).toEpochDay();
                    break;
            }
        }
        long totalSpan = Math.max(1L, task.nextDueEpochDay - startEpochDay);
        long elapsed = todayEpochDay - startEpochDay;
        float ratio = (float) elapsed / (float) totalSpan;
        return Math.max(0f, Math.min(1f, ratio));
    }

    public static String formatMediumDate(long epochDay) {
        DateTimeFormatter formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(Locale.getDefault());
        return LocalDate.ofEpochDay(epochDay).format(formatter);
    }

    public static String formatShortDate(long epochDay) {
        DateTimeFormatter formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
                .withLocale(Locale.getDefault());
        return LocalDate.ofEpochDay(epochDay).format(formatter);
    }

    public static long utcPickerMillisToEpochDay(long utcMillis) {
        return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay();
    }

    public static long epochDayToUtcPickerMillis(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    public static String formatDurationMinutes(Context ctx, int totalMinutes) {
        int safe = Math.max(1, totalMinutes);
        int hours = safe / 60;
        int mins = safe % 60;
        if (hours == 0) {
            return ctx.getString(R.string.duration_minutes_short, mins);
        }
        if (mins == 0) {
            return ctx.getString(hours == 1 ? R.string.duration_hour_one : R.string.duration_hours_many, hours);
        }
        return ctx.getString(R.string.duration_hours_minutes, hours, mins);
    }
}
