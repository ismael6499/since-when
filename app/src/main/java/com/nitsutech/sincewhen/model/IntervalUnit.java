package com.nitsutech.sincewhen.model;

import android.content.Context;

import com.nitsutech.sincewhen.R;

public enum IntervalUnit {
    DAYS("DAYS"),
    WEEKS("WEEKS"),
    MONTHS("MONTHS"),
    YEARS("YEARS");

    private final String key;

    IntervalUnit(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public static IntervalUnit fromKey(String key) {
        if (key == null) return DAYS;
        for (IntervalUnit unit : values()) {
            if (unit.key.equalsIgnoreCase(key)) {
                return unit;
            }
        }
        return DAYS;
    }

    public String formatCount(Context context, int count) {
        int resId;
        switch (this) {
            case WEEKS:
                resId = (count == 1) ? R.string.unit_week_one : R.string.unit_week_many;
                break;
            case MONTHS:
                resId = (count == 1) ? R.string.unit_month_one : R.string.unit_month_many;
                break;
            case YEARS:
                resId = (count == 1) ? R.string.unit_year_one : R.string.unit_year_many;
                break;
            case DAYS:
            default:
                resId = (count == 1) ? R.string.unit_day_one : R.string.unit_day_many;
                break;
        }
        return count + " " + context.getString(resId);
    }

    public String getLabel(Context context) {
        switch (this) {
            case WEEKS:
                return context.getString(R.string.unit_label_weeks);
            case MONTHS:
                return context.getString(R.string.unit_label_months);
            case YEARS:
                return context.getString(R.string.unit_label_years);
            case DAYS:
            default:
                return context.getString(R.string.unit_label_days);
        }
    }
}
