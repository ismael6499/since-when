package com.nitsutech.sincewhen.model;

import android.content.Context;

import com.nitsutech.sincewhen.R;

public enum TaskCategory {
    TECH("TECH", R.string.cat_tech),
    HYGIENE("HYGIENE", R.string.cat_hygiene),
    HEALTH("HEALTH", R.string.cat_health),
    HOME("HOME", R.string.cat_home),
    CLEANING("CLEANING", R.string.cat_cleaning),
    VEHICLE("VEHICLE", R.string.cat_vehicle),
    PETS_PLANTS("PETS_PLANTS", R.string.cat_pets_plants),
    OTHER("OTHER", R.string.cat_other);

    private final String key;
    private final int labelRes;

    TaskCategory(String key, int labelRes) {
        this.key = key;
        this.labelRes = labelRes;
    }

    public String getKey() {
        return key;
    }

    public int getLabelRes() {
        return labelRes;
    }

    public String getLabel(Context context) {
        return context.getString(labelRes);
    }

    public static TaskCategory fromKey(String key) {
        if (key == null) return OTHER;
        for (TaskCategory category : values()) {
            if (category.key.equalsIgnoreCase(key)) {
                return category;
            }
        }
        return OTHER;
    }
}
