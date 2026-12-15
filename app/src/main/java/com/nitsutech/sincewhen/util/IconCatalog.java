package com.nitsutech.sincewhen.util;

import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.model.TaskCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class IconCatalog {

    public static final class IconItem {
        public final String key;
        public final int drawableRes;
        public final int labelRes;
        public final TaskCategory category;

        public IconItem(String key, int drawableRes, int labelRes, TaskCategory category) {
            this.key = key;
            this.drawableRes = drawableRes;
            this.labelRes = labelRes;
            this.category = category;
        }
    }

    public static final String[] ACCENT_COLORS = new String[] {
            "#0F766E", // Teal
            "#3B5BDB", // Indigo
            "#0284C7", // Sky Blue
            "#059669", // Emerald
            "#D97706", // Amber
            "#DC2626", // Crimson
            "#7C3AED", // Violet
            "#DB2777"  // Rose
    };

    private static final List<IconItem> ITEMS = new ArrayList<>();
    private static final Map<String, IconItem> BY_KEY = new HashMap<>();

    static {
        // Tech & Batteries (10)
        add("flashlight", R.drawable.ic_task_flashlight, R.string.icon_flashlight, TaskCategory.TECH);
        add("battery", R.drawable.ic_task_battery, R.string.icon_battery, TaskCategory.TECH);
        add("bolt", R.drawable.ic_task_bolt, R.string.icon_bolt, TaskCategory.TECH);
        add("laptop", R.drawable.ic_task_laptop, R.string.icon_laptop, TaskCategory.TECH);
        add("phone", R.drawable.ic_task_phone, R.string.icon_phone, TaskCategory.TECH);
        add("watch", R.drawable.ic_task_watch, R.string.icon_watch, TaskCategory.TECH);
        add("headphones", R.drawable.ic_task_headphones, R.string.icon_headphones, TaskCategory.TECH);
        add("router", R.drawable.ic_task_router, R.string.icon_router, TaskCategory.TECH);
        add("camera", R.drawable.ic_task_camera, R.string.icon_camera, TaskCategory.TECH);
        add("gamepad", R.drawable.ic_task_gamepad, R.string.icon_gamepad, TaskCategory.TECH);

        // Hygiene & Personal Care (9)
        add("toothbrush", R.drawable.ic_task_toothbrush, R.string.icon_toothbrush, TaskCategory.HYGIENE);
        add("shower", R.drawable.ic_task_shower, R.string.icon_shower, TaskCategory.HYGIENE);
        add("razor", R.drawable.ic_task_razor, R.string.icon_razor, TaskCategory.HYGIENE);
        add("scissors", R.drawable.ic_task_scissors, R.string.icon_scissors, TaskCategory.HYGIENE);
        add("soap", R.drawable.ic_task_soap, R.string.icon_soap, TaskCategory.HYGIENE);
        add("towel", R.drawable.ic_task_towel, R.string.icon_towel, TaskCategory.HYGIENE);
        add("eye", R.drawable.ic_task_eye, R.string.icon_eye, TaskCategory.HYGIENE);
        add("sunscreen", R.drawable.ic_task_sunscreen, R.string.icon_sunscreen, TaskCategory.HYGIENE);
        add("perfume", R.drawable.ic_task_perfume, R.string.icon_perfume, TaskCategory.HYGIENE);
        add("ear", R.drawable.ic_task_ear, R.string.icon_ear, TaskCategory.HYGIENE);

        // Health & Medical (8)
        add("pill", R.drawable.ic_task_pill, R.string.icon_pill, TaskCategory.HEALTH);
        add("medical", R.drawable.ic_task_medical, R.string.icon_medical, TaskCategory.HEALTH);
        add("heart", R.drawable.ic_task_heart, R.string.icon_heart, TaskCategory.HEALTH);
        add("vaccine", R.drawable.ic_task_vaccine, R.string.icon_vaccine, TaskCategory.HEALTH);
        add("tooth", R.drawable.ic_task_tooth, R.string.icon_tooth, TaskCategory.HEALTH);
        add("thermometer", R.drawable.ic_task_thermometer, R.string.icon_thermometer, TaskCategory.HEALTH);
        add("scale", R.drawable.ic_task_scale, R.string.icon_scale, TaskCategory.HEALTH);
        add("dumbbell", R.drawable.ic_task_dumbbell, R.string.icon_dumbbell, TaskCategory.HEALTH);

        // Home & Maintenance (12)
        add("home", R.drawable.ic_task_home, R.string.icon_home, TaskCategory.HOME);
        add("filter", R.drawable.ic_task_filter, R.string.icon_filter, TaskCategory.HOME);
        add("ac", R.drawable.ic_task_ac, R.string.icon_ac, TaskCategory.HOME);
        add("lightbulb", R.drawable.ic_task_lightbulb, R.string.icon_lightbulb, TaskCategory.HOME);
        add("wrench", R.drawable.ic_task_wrench, R.string.icon_wrench, TaskCategory.HOME);
        add("key", R.drawable.ic_task_key, R.string.icon_key, TaskCategory.HOME);
        add("smoke", R.drawable.ic_task_smoke, R.string.icon_smoke, TaskCategory.HOME);
        add("bed", R.drawable.ic_task_bed, R.string.icon_bed, TaskCategory.HOME);
        add("paint", R.drawable.ic_task_paint, R.string.icon_paint, TaskCategory.HOME);
        add("window", R.drawable.ic_task_window, R.string.icon_window, TaskCategory.HOME);
        add("fridge", R.drawable.ic_task_fridge, R.string.icon_fridge, TaskCategory.HOME);
        add("water_drop", R.drawable.ic_task_water_drop, R.string.icon_water_drop, TaskCategory.HOME);
        add("dehumidifier", R.drawable.ic_task_dehumidifier, R.string.icon_dehumidifier, TaskCategory.HOME);

        // Cleaning & Laundry (8)
        add("broom", R.drawable.ic_task_broom, R.string.icon_broom, TaskCategory.CLEANING);
        add("vacuum", R.drawable.ic_task_vacuum, R.string.icon_vacuum, TaskCategory.CLEANING);
        add("laundry", R.drawable.ic_task_laundry, R.string.icon_laundry, TaskCategory.CLEANING);
        add("sponge", R.drawable.ic_task_sponge, R.string.icon_sponge, TaskCategory.CLEANING);
        add("trash", R.drawable.ic_task_trash, R.string.icon_trash, TaskCategory.CLEANING);
        add("spray", R.drawable.ic_task_spray, R.string.icon_spray, TaskCategory.CLEANING);
        add("iron", R.drawable.ic_task_iron, R.string.icon_iron, TaskCategory.CLEANING);
        add("dishes", R.drawable.ic_task_dishes, R.string.icon_dishes, TaskCategory.CLEANING);

        // Vehicle & Mobility (8)
        add("car", R.drawable.ic_task_car, R.string.icon_car, TaskCategory.VEHICLE);
        add("oil", R.drawable.ic_task_oil, R.string.icon_oil, TaskCategory.VEHICLE);
        add("tire", R.drawable.ic_task_tire, R.string.icon_tire, TaskCategory.VEHICLE);
        add("fuel", R.drawable.ic_task_fuel, R.string.icon_fuel, TaskCategory.VEHICLE);
        add("bike", R.drawable.ic_task_bike, R.string.icon_bike, TaskCategory.VEHICLE);
        add("motorcycle", R.drawable.ic_task_motorcycle, R.string.icon_motorcycle, TaskCategory.VEHICLE);
        add("car_wash", R.drawable.ic_task_car_wash, R.string.icon_car_wash, TaskCategory.VEHICLE);
        add("document", R.drawable.ic_task_document, R.string.icon_document, TaskCategory.VEHICLE);

        // Plants & Pets (8)
        add("plant", R.drawable.ic_task_plant, R.string.icon_plant, TaskCategory.PETS_PLANTS);
        add("fertilizer", R.drawable.ic_task_fertilizer, R.string.icon_fertilizer, TaskCategory.PETS_PLANTS);
        add("flower", R.drawable.ic_task_flower, R.string.icon_flower, TaskCategory.PETS_PLANTS);
        add("paw", R.drawable.ic_task_paw, R.string.icon_paw, TaskCategory.PETS_PLANTS);
        add("pet_food", R.drawable.ic_task_pet_food, R.string.icon_pet_food, TaskCategory.PETS_PLANTS);
        add("fish", R.drawable.ic_task_fish, R.string.icon_fish, TaskCategory.PETS_PLANTS);
        add("cat", R.drawable.ic_task_cat, R.string.icon_cat, TaskCategory.PETS_PLANTS);
        add("vet", R.drawable.ic_task_vet, R.string.icon_vet, TaskCategory.PETS_PLANTS);

        // Kitchen, Finance & Everyday (9)
        add("coffee", R.drawable.ic_task_coffee, R.string.icon_coffee, TaskCategory.OTHER);
        add("kitchen", R.drawable.ic_task_kitchen, R.string.icon_kitchen, TaskCategory.OTHER);
        add("grocery", R.drawable.ic_task_grocery, R.string.icon_grocery, TaskCategory.OTHER);
        add("wine", R.drawable.ic_task_wine, R.string.icon_wine, TaskCategory.OTHER);
        add("wallet", R.drawable.ic_task_wallet, R.string.icon_wallet, TaskCategory.OTHER);
        add("calendar", R.drawable.ic_task_calendar, R.string.icon_calendar, TaskCategory.OTHER);
        add("cloud_backup", R.drawable.ic_task_cloud_backup, R.string.icon_cloud_backup, TaskCategory.OTHER);
        add("book", R.drawable.ic_task_book, R.string.icon_book, TaskCategory.OTHER);
        add("star", R.drawable.ic_task_star, R.string.icon_star, TaskCategory.OTHER);
    }

    private IconCatalog() {
    }

    private static void add(String key, int drawableRes, int labelRes, TaskCategory category) {
        IconItem item = new IconItem(key, drawableRes, labelRes, category);
        ITEMS.add(item);
        BY_KEY.put(key, item);
    }

    public static List<IconItem> getAll() {
        return Collections.unmodifiableList(ITEMS);
    }

    public static IconItem getOrDefault(String key) {
        if (key != null && BY_KEY.containsKey(key)) {
            return BY_KEY.get(key);
        }
        return BY_KEY.get("star");
    }

    public static int resolveDrawable(String key) {
        return getOrDefault(key).drawableRes;
    }
}
