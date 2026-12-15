package com.nitsutech.sincewhen.util;

import android.content.Context;

import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.model.TaskCategory;

import java.util.ArrayList;
import java.util.List;

public final class TemplateCatalog {

    public static final class TemplateItem {
        public final int titleRes;
        public final TaskCategory category;
        public final String iconKey;
        public final String colorHex;
        public final int intervalValue;
        public final IntervalUnit intervalUnit;

        public TemplateItem(
                int titleRes,
                TaskCategory category,
                String iconKey,
                String colorHex,
                int intervalValue,
                IntervalUnit intervalUnit
        ) {
            this.titleRes = titleRes;
            this.category = category;
            this.iconKey = iconKey;
            this.colorHex = colorHex;
            this.intervalValue = intervalValue;
            this.intervalUnit = intervalUnit;
        }

        public TaskEntity toTaskEntity(Context context, boolean startFromToday) {
            long today = DateCalculator.todayEpochDay();
            TaskEntity task = new TaskEntity();
            task.title = context.getString(titleRes);
            task.notes = "";
            task.category = category.getKey();
            task.iconKey = iconKey;
            task.colorHex = colorHex;
            task.intervalValue = intervalValue;
            task.intervalUnit = intervalUnit.getKey();
            if (startFromToday) {
                task.lastDoneEpochDay = today;
                task.nextDueEpochDay = DateCalculator.addInterval(today, intervalValue, intervalUnit);
            } else {
                task.lastDoneEpochDay = null;
                task.nextDueEpochDay = today;
            }
            task.isRescheduled = false;
            task.notificationsEnabled = true;
            task.soundAndVibrate = false;
            task.isAllDay = false;
            task.reminderHour = 13;
            task.reminderMinute = 0;
            task.repeatIntervalMinutes = 60;
            return task;
        }
    }

    private static final List<TemplateItem> TEMPLATES = new ArrayList<>();

    static {
        TEMPLATES.add(new TemplateItem(R.string.template_flashlight, TaskCategory.TECH, "flashlight", "#D97706", 14, IntervalUnit.DAYS));
        TEMPLATES.add(new TemplateItem(R.string.template_toothbrush, TaskCategory.HYGIENE, "toothbrush", "#0284C7", 3, IntervalUnit.MONTHS));
        TEMPLATES.add(new TemplateItem(R.string.template_water_filter, TaskCategory.HOME, "water_drop", "#0F766E", 2, IntervalUnit.MONTHS));
        TEMPLATES.add(new TemplateItem(R.string.template_tires, TaskCategory.VEHICLE, "tire", "#3B5BDB", 30, IntervalUnit.DAYS));
        TEMPLATES.add(new TemplateItem(R.string.template_ac_filter, TaskCategory.HOME, "ac", "#0284C7", 1, IntervalUnit.MONTHS));
        TEMPLATES.add(new TemplateItem(R.string.template_dehumidifier, TaskCategory.HOME, "dehumidifier", "#0284C7", 14, IntervalUnit.DAYS));
        TEMPLATES.add(new TemplateItem(R.string.template_ear_cleaning, TaskCategory.HYGIENE, "ear", "#0F766E", 7, IntervalUnit.DAYS));
        TEMPLATES.add(new TemplateItem(R.string.template_sheets, TaskCategory.HOME, "bed", "#7C3AED", 1, IntervalUnit.WEEKS));
        TEMPLATES.add(new TemplateItem(R.string.template_pet_flea, TaskCategory.PETS_PLANTS, "paw", "#059669", 1, IntervalUnit.MONTHS));
        TEMPLATES.add(new TemplateItem(R.string.template_plants, TaskCategory.PETS_PLANTS, "plant", "#059669", 14, IntervalUnit.DAYS));
        TEMPLATES.add(new TemplateItem(R.string.template_coffee, TaskCategory.OTHER, "coffee", "#D97706", 2, IntervalUnit.MONTHS));
        TEMPLATES.add(new TemplateItem(R.string.template_backup, TaskCategory.TECH, "cloud_backup", "#3B5BDB", 1, IntervalUnit.MONTHS));
    }

    private TemplateCatalog() {
    }

    public static List<TemplateItem> getTemplates() {
        return TEMPLATES;
    }

    public static List<TaskEntity> buildStarterPack(Context context) {
        long today = DateCalculator.todayEpochDay();
        List<TaskEntity> list = new ArrayList<>();

        TaskEntity t1 = TEMPLATES.get(0).toTaskEntity(context, true);
        t1.lastDoneEpochDay = today - 10;
        t1.nextDueEpochDay = DateCalculator.addInterval(t1.lastDoneEpochDay, 14, IntervalUnit.DAYS);
        list.add(t1);

        TaskEntity t2 = TEMPLATES.get(1).toTaskEntity(context, true);
        t2.lastDoneEpochDay = today - 75;
        t2.nextDueEpochDay = DateCalculator.addInterval(t2.lastDoneEpochDay, 3, IntervalUnit.MONTHS);
        list.add(t2);

        TaskEntity t3 = TEMPLATES.get(2).toTaskEntity(context, true);
        t3.lastDoneEpochDay = today - 62;
        t3.nextDueEpochDay = DateCalculator.addInterval(t3.lastDoneEpochDay, 2, IntervalUnit.MONTHS);
        list.add(t3);

        TaskEntity t4 = TEMPLATES.get(3).toTaskEntity(context, true);
        t4.lastDoneEpochDay = today - 28;
        t4.nextDueEpochDay = DateCalculator.addInterval(t4.lastDoneEpochDay, 30, IntervalUnit.DAYS);
        list.add(t4);

        TaskEntity t5 = TEMPLATES.get(6).toTaskEntity(context, true);
        t5.lastDoneEpochDay = today - 20;
        t5.nextDueEpochDay = DateCalculator.addInterval(t5.lastDoneEpochDay, 1, IntervalUnit.MONTHS);
        list.add(t5);

        return list;
    }
}
