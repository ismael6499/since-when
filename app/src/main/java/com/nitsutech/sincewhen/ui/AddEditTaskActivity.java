package com.nitsutech.sincewhen.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.data.TaskRepository;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.model.TaskCategory;
import com.nitsutech.sincewhen.notification.NotificationPreferences;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;

import java.util.HashMap;
import java.util.Map;

public class AddEditTaskActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private TaskRepository repository;
    private long editingTaskId = -1L;
    @Nullable
    private TaskEntity editingTask;

    private TextInputLayout nameInputLayout;
    private TextInputEditText nameEditText;
    private TextInputEditText notesEditText;
    private FrameLayout selectedIconBadge;
    private ImageView selectedIconView;
    private LinearLayout colorSwatchesRow;
    private ChipGroup categoryChipGroup;
    private TextInputLayout intervalValueLayout;
    private TextInputEditText intervalValueEditText;
    private ChipGroup unitChipGroup;
    private Chip chipModeAlreadyDone;
    private Chip chipModeFirstUpcoming;
    private View lastDoneSection;
    private TextView nextDueLabelText;
    private TextView lastDoneValueText;
    private TextView nextDueValueText;
    private MaterialButton btnNextDueToday;
    private MaterialButton btnNextDueTomorrow;
    private MaterialButton btnNextDueReset;
    private TextView previewNextText;
    private TextView previewFollowingText;
    private TextView previewRescheduledHint;
    private MaterialSwitch notificationsSwitch;
    private View reminderOptionsCard;
    private MaterialSwitch allDaySwitch;
    private MaterialSwitch soundVibrateSwitch;
    private View repeatOptionsContainer;
    private TextView txtTaskReminderTime;
    private ChipGroup repeatIntervalChipGroup;

    private final Map<TaskCategory, Chip> categoryChips = new HashMap<>();
    private final Map<IntervalUnit, Chip> unitChips = new HashMap<>();
    private final Map<Integer, Chip> repeatChips = new HashMap<>();
    private Chip customRepeatChip;

    private String selectedIconKey = "flashlight";
    private String selectedColorHex = IconCatalog.ACCENT_COLORS[0];
    private TaskCategory selectedCategory = TaskCategory.HOME;
    private IntervalUnit selectedUnit = IntervalUnit.DAYS;
    private int intervalValue = 14;
    @Nullable
    private Long lastDoneEpochDay;
    private long nextDueEpochDay;
    private boolean customNextDueOverride = false;
    private boolean isAllDay = false;
    private int reminderHour = 13;
    private int reminderMinute = 0;
    private boolean userEditedTime = false;
    private int repeatIntervalMinutes = 60;
    private boolean hasUserEdits = false;
    private boolean populatingUi = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_task);

        repository = TaskRepository.getInstance(this);
        editingTaskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1L);

        long today = DateCalculator.todayEpochDay();
        lastDoneEpochDay = today;
        nextDueEpochDay = DateCalculator.addInterval(today, intervalValue, selectedUnit);

        bindViews();
        setupToolbar();
        setupColorSwatches();
        setupCategoryChips();
        setupUnitChips();
        setupRepeatChips();
        setupListeners();
        setupBackNavigation();

        if (editingTaskId > 0) {
            loadTaskForEditing(editingTaskId);
        } else {
            refreshIconAppearance();
            refreshScheduleViews();
            refreshReminderViews();
        }
    }

    private void bindViews() {
        nameInputLayout = findViewById(R.id.nameInputLayout);
        nameEditText = findViewById(R.id.nameEditText);
        notesEditText = findViewById(R.id.notesEditText);
        selectedIconBadge = findViewById(R.id.selectedIconBadge);
        selectedIconView = findViewById(R.id.selectedIconView);
        colorSwatchesRow = findViewById(R.id.colorSwatchesRow);
        categoryChipGroup = findViewById(R.id.categoryChipGroup);
        intervalValueLayout = findViewById(R.id.intervalValueLayout);
        intervalValueEditText = findViewById(R.id.intervalValueEditText);
        unitChipGroup = findViewById(R.id.unitChipGroup);
        chipModeAlreadyDone = findViewById(R.id.chipModeAlreadyDone);
        chipModeFirstUpcoming = findViewById(R.id.chipModeFirstUpcoming);
        lastDoneSection = findViewById(R.id.lastDoneSection);
        nextDueLabelText = findViewById(R.id.nextDueLabelText);
        lastDoneValueText = findViewById(R.id.lastDoneValueText);
        nextDueValueText = findViewById(R.id.nextDueValueText);
        btnNextDueToday = findViewById(R.id.btnNextDueToday);
        btnNextDueTomorrow = findViewById(R.id.btnNextDueTomorrow);
        btnNextDueReset = findViewById(R.id.btnNextDueReset);
        previewNextText = findViewById(R.id.previewNextText);
        previewFollowingText = findViewById(R.id.previewFollowingText);
        previewRescheduledHint = findViewById(R.id.previewRescheduledHint);
        notificationsSwitch = findViewById(R.id.notificationsSwitch);
        reminderOptionsCard = findViewById(R.id.reminderOptionsCard);
        allDaySwitch = findViewById(R.id.allDaySwitch);
        soundVibrateSwitch = findViewById(R.id.soundVibrateSwitch);
        repeatOptionsContainer = findViewById(R.id.repeatOptionsContainer);
        txtTaskReminderTime = findViewById(R.id.txtTaskReminderTime);
        repeatIntervalChipGroup = findViewById(R.id.repeatIntervalChipGroup);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(editingTaskId > 0 ? R.string.title_edit_task : R.string.title_new_task);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupColorSwatches() {
        int sizePx = Math.round(getResources().getDisplayMetrics().density * 32);
        int marginPx = Math.round(getResources().getDisplayMetrics().density * 8);
        colorSwatchesRow.removeAllViews();
        for (String hex : IconCatalog.ACCENT_COLORS) {
            View swatch = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(sizePx, sizePx);
            params.setMarginEnd(marginPx);
            swatch.setLayoutParams(params);
            swatch.setBackgroundResource(R.drawable.bg_circle_badge);
            swatch.setTag(hex);
            swatch.setOnClickListener(v -> {
                selectedColorHex = hex;
                hasUserEdits = true;
                refreshColorSwatches();
                refreshIconAppearance();
            });
            colorSwatchesRow.addView(swatch);
        }
        refreshColorSwatches();
    }

    private void refreshColorSwatches() {
        for (int i = 0; i < colorSwatchesRow.getChildCount(); i++) {
            View swatch = colorSwatchesRow.getChildAt(i);
            String hex = (String) swatch.getTag();
            int color = Color.parseColor(hex);
            swatch.setBackgroundTintList(ColorStateList.valueOf(color));
            boolean isSelected = hex.equalsIgnoreCase(selectedColorHex);
            swatch.setScaleX(isSelected ? 1.2f : 1.0f);
            swatch.setScaleY(isSelected ? 1.2f : 1.0f);
            swatch.setAlpha(isSelected ? 1.0f : 0.65f);
        }
    }

    private void setupCategoryChips() {
        for (TaskCategory cat : TaskCategory.values()) {
            Chip chip = new Chip(this);
            chip.setText(cat.getLabel(this));
            chip.setCheckable(true);
            chip.setClickable(true);
            if (cat == selectedCategory) {
                chip.setChecked(true);
            }
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                hasUserEdits = true;
            });
            categoryChipGroup.addView(chip);
            categoryChips.put(cat, chip);
        }
    }

    private void setupUnitChips() {
        for (IntervalUnit unit : IntervalUnit.values()) {
            Chip chip = new Chip(this);
            chip.setText(unit.getLabel(this));
            chip.setCheckable(true);
            chip.setClickable(true);
            if (unit == selectedUnit) {
                chip.setChecked(true);
            }
            chip.setOnClickListener(v -> {
                selectedUnit = unit;
                hasUserEdits = true;
                recalculateNextDueIfNotOverridden();
                refreshScheduleViews();
            });
            unitChipGroup.addView(chip);
            unitChips.put(unit, chip);
        }
    }

    private void setupRepeatChips() {
        int[] minutesOptions = new int[]{30, 60, 120, 180};
        for (final int mins : minutesOptions) {
            Chip chip = new Chip(this);
            chip.setText(DateCalculator.formatDurationMinutes(this, mins));
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setOnClickListener(v -> {
                repeatIntervalMinutes = mins;
                hasUserEdits = true;
                refreshRepeatChipsSelection();
            });
            repeatIntervalChipGroup.addView(chip);
            repeatChips.put(mins, chip);
        }

        customRepeatChip = new Chip(this);
        customRepeatChip.setText(R.string.repeat_interval_custom);
        customRepeatChip.setCheckable(true);
        customRepeatChip.setClickable(true);
        customRepeatChip.setOnClickListener(v -> openCustomRepeatDialog());
        repeatIntervalChipGroup.addView(customRepeatChip);

        refreshRepeatChipsSelection();
    }

    private void refreshRepeatChipsSelection() {
        Chip preset = repeatChips.get(repeatIntervalMinutes);
        if (preset != null) {
            preset.setChecked(true);
            customRepeatChip.setText(R.string.repeat_interval_custom);
        } else {
            customRepeatChip.setChecked(true);
            String dur = DateCalculator.formatDurationMinutes(this, repeatIntervalMinutes);
            customRepeatChip.setText(getString(R.string.repeat_interval_custom_value, dur));
        }
    }

    private void setupListeners() {
        findViewById(R.id.btnChooseIcon).setOnClickListener(v -> openIconPicker());
        selectedIconBadge.setOnClickListener(v -> openIconPicker());

        TextWatcher editWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!populatingUi) {
                    hasUserEdits = true;
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        nameEditText.addTextChangedListener(editWatcher);
        notesEditText.addTextChangedListener(editWatcher);

        intervalValueEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!populatingUi) {
                    hasUserEdits = true;
                }
                int parsed = parseIntervalValue();
                if (parsed >= 1) {
                    intervalValue = parsed;
                    intervalValueLayout.setError(null);
                    recalculateNextDueIfNotOverridden();
                    refreshScheduleViews();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        chipModeAlreadyDone.setOnClickListener(v -> {
            if (lastDoneEpochDay == null) {
                lastDoneEpochDay = DateCalculator.todayEpochDay();
                customNextDueOverride = false;
                recalculateNextDueIfNotOverridden();
                hasUserEdits = true;
                refreshScheduleViews();
            }
        });

        chipModeFirstUpcoming.setOnClickListener(v -> {
            if (lastDoneEpochDay != null) {
                lastDoneEpochDay = null;
                if (!customNextDueOverride) {
                    nextDueEpochDay = DateCalculator.todayEpochDay();
                }
                hasUserEdits = true;
                refreshScheduleViews();
            }
        });

        findViewById(R.id.btnLastDoneToday).setOnClickListener(v -> {
            lastDoneEpochDay = DateCalculator.todayEpochDay();
            hasUserEdits = true;
            customNextDueOverride = false;
            recalculateNextDueIfNotOverridden();
            refreshScheduleViews();
        });

        findViewById(R.id.btnLastDoneNever).setOnClickListener(v -> {
            lastDoneEpochDay = null;
            hasUserEdits = true;
            if (!customNextDueOverride) {
                nextDueEpochDay = DateCalculator.todayEpochDay();
            }
            refreshScheduleViews();
        });

        btnNextDueToday.setOnClickListener(v -> {
            nextDueEpochDay = DateCalculator.todayEpochDay();
            hasUserEdits = true;
            refreshScheduleViews();
        });

        btnNextDueTomorrow.setOnClickListener(v -> {
            nextDueEpochDay = DateCalculator.todayEpochDay() + 1L;
            hasUserEdits = true;
            refreshScheduleViews();
        });

        findViewById(R.id.btnLastDonePick).setOnClickListener(v -> pickLastDoneDate());
        findViewById(R.id.btnNextDuePick).setOnClickListener(v -> pickNextDueDate());
        btnNextDueReset.setOnClickListener(v -> {
            customNextDueOverride = false;
            hasUserEdits = true;
            recalculateNextDueIfNotOverridden();
            refreshScheduleViews();
        });

        notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!populatingUi) {
                hasUserEdits = true;
            }
            refreshReminderViews();
        });

        allDaySwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isAllDay = isChecked;
            if (!populatingUi) {
                hasUserEdits = true;
                if (!userEditedTime) {
                    if (isChecked) {
                        reminderHour = NotificationPreferences.getAllDayReminderHour(this);
                        reminderMinute = NotificationPreferences.getAllDayReminderMinute(this);
                    } else {
                        reminderHour = 13;
                        reminderMinute = 0;
                    }
                }
            }
            refreshReminderViews();
        });

        soundVibrateSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!populatingUi) {
                hasUserEdits = true;
            }
        });

        findViewById(R.id.rowTaskReminderTime).setOnClickListener(v -> openReminderTimePicker());

        findViewById(R.id.btnSaveTask).setOnClickListener(v -> saveTask());
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!hasUserEdits) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    return;
                }
                new MaterialAlertDialogBuilder(AddEditTaskActivity.this)
                        .setTitle(R.string.discard_changes_title)
                        .setMessage(R.string.discard_changes_msg)
                        .setPositiveButton(R.string.btn_discard, (d, w) -> {
                            setEnabled(false);
                            finish();
                        })
                        .setNegativeButton(R.string.btn_keep_editing, null)
                        .show();
            }
        });
    }

    private void loadTaskForEditing(long taskId) {
        repository.getTaskById(taskId, task -> {
            if (task == null) {
                finish();
                return;
            }
            editingTask = task;
            populatingUi = true;
            nameEditText.setText(task.title);
            notesEditText.setText(task.notes);
            selectedIconKey = task.iconKey;
            selectedColorHex = task.colorHex;
            selectedCategory = TaskCategory.fromKey(task.category);
            selectedUnit = IntervalUnit.fromKey(task.intervalUnit);
            intervalValue = Math.max(1, task.intervalValue);
            intervalValueEditText.setText(String.valueOf(intervalValue));
            lastDoneEpochDay = task.lastDoneEpochDay;
            nextDueEpochDay = task.nextDueEpochDay;
            customNextDueOverride = task.isRescheduled;
            notificationsSwitch.setChecked(task.notificationsEnabled);
            soundVibrateSwitch.setChecked(task.soundAndVibrate);
            isAllDay = task.isAllDay;
            reminderHour = task.reminderHour;
            reminderMinute = task.reminderMinute;
            userEditedTime = true;
            repeatIntervalMinutes = task.repeatIntervalMinutes > 0 ? task.repeatIntervalMinutes : 60;
            allDaySwitch.setChecked(isAllDay);

            Chip catChip = categoryChips.get(selectedCategory);
            if (catChip != null) catChip.setChecked(true);

            Chip unitChip = unitChips.get(selectedUnit);
            if (unitChip != null) unitChip.setChecked(true);

            refreshRepeatChipsSelection();

            refreshColorSwatches();
            refreshIconAppearance();
            refreshScheduleViews();
            refreshReminderViews();
            populatingUi = false;
            hasUserEdits = false;
        });
    }

    private void openIconPicker() {
        IconPickerBottomSheet sheet = IconPickerBottomSheet.newInstance(selectedIconKey, selectedColorHex);
        sheet.setOnIconSelectedListener(item -> {
            selectedIconKey = item.key;
            selectedCategory = item.category;
            Chip catChip = categoryChips.get(item.category);
            if (catChip != null) catChip.setChecked(true);
            hasUserEdits = true;
            refreshIconAppearance();
        });
        sheet.show(getSupportFragmentManager(), "icon_picker");
    }

    private void refreshIconAppearance() {
        int accentColor;
        try {
            accentColor = Color.parseColor(selectedColorHex);
        } catch (IllegalArgumentException e) {
            accentColor = Color.parseColor("#0F766E");
        }
        selectedIconBadge.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accentColor, 36)));
        selectedIconView.setImageResource(IconCatalog.resolveDrawable(selectedIconKey));
        selectedIconView.setImageTintList(ColorStateList.valueOf(accentColor));
    }

    private int parseIntervalValue() {
        Editable text = intervalValueEditText.getText();
        if (text == null) return -1;
        try {
            return Integer.parseInt(text.toString().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void recalculateNextDueIfNotOverridden() {
        if (!customNextDueOverride) {
            long base = lastDoneEpochDay != null ? lastDoneEpochDay : DateCalculator.todayEpochDay();
            nextDueEpochDay = DateCalculator.addInterval(base, intervalValue, selectedUnit);
        }
    }

    private void pickLastDoneDate() {
        long today = DateCalculator.todayEpochDay();
        long initial = (lastDoneEpochDay != null && lastDoneEpochDay <= today) ? lastDoneEpochDay : today;
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointBackward.now())
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.picker_done_date_title)
                .setSelection(DateCalculator.epochDayToUtcPickerMillis(initial))
                .setCalendarConstraints(constraints)
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            long picked = DateCalculator.utcPickerMillisToEpochDay(selection);
            lastDoneEpochDay = Math.min(picked, DateCalculator.todayEpochDay());
            hasUserEdits = true;
            customNextDueOverride = false;
            recalculateNextDueIfNotOverridden();
            refreshScheduleViews();
        });
        picker.show(getSupportFragmentManager(), "last_done_picker");
    }

    private void pickNextDueDate() {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.picker_reschedule_title)
                .setSelection(DateCalculator.epochDayToUtcPickerMillis(nextDueEpochDay))
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            nextDueEpochDay = DateCalculator.utcPickerMillisToEpochDay(selection);
            hasUserEdits = true;
            if (lastDoneEpochDay != null) {
                long defaultNext = DateCalculator.addInterval(lastDoneEpochDay, intervalValue, selectedUnit);
                customNextDueOverride = (nextDueEpochDay != defaultNext);
            } else {
                customNextDueOverride = true;
            }
            refreshScheduleViews();
        });
        picker.show(getSupportFragmentManager(), "next_due_picker");
    }

    private void refreshScheduleViews() {
        boolean hasLastDone = (lastDoneEpochDay != null);
        chipModeAlreadyDone.setChecked(hasLastDone);
        chipModeFirstUpcoming.setChecked(!hasLastDone);
        lastDoneSection.setVisibility(hasLastDone ? View.VISIBLE : View.GONE);
        nextDueLabelText.setText(hasLastDone ? R.string.label_next_due_picker : R.string.label_first_due_picker);
        btnNextDueToday.setVisibility(hasLastDone ? View.GONE : View.VISIBLE);
        btnNextDueTomorrow.setVisibility(hasLastDone ? View.GONE : View.VISIBLE);

        if (lastDoneEpochDay == null) {
            lastDoneValueText.setText(R.string.btn_set_never);
        } else {
            lastDoneValueText.setText(DateCalculator.formatMediumDate(lastDoneEpochDay));
        }
        nextDueValueText.setText(DateCalculator.formatMediumDate(nextDueEpochDay));
        btnNextDueReset.setVisibility((hasLastDone && customNextDueOverride) ? View.VISIBLE : View.GONE);

        long followingEpochDay = DateCalculator.addInterval(nextDueEpochDay, intervalValue, selectedUnit);
        String intervalLabel = selectedUnit.formatCount(this, intervalValue);
        previewNextText.setText(getString(R.string.preview_next_line, DateCalculator.formatMediumDate(nextDueEpochDay)));
        previewFollowingText.setText(getString(
                R.string.preview_following_line,
                DateCalculator.formatMediumDate(followingEpochDay),
                intervalLabel
        ));
        previewRescheduledHint.setVisibility((hasLastDone && customNextDueOverride) ? View.VISIBLE : View.GONE);
    }

    private void refreshReminderViews() {
        boolean notifOn = notificationsSwitch.isChecked();
        reminderOptionsCard.setVisibility(notifOn ? View.VISIBLE : View.GONE);
        repeatOptionsContainer.setVisibility((notifOn && !isAllDay) ? View.VISIBLE : View.GONE);
        txtTaskReminderTime.setText(NotificationPreferences.formatTime(reminderHour, reminderMinute));
    }

    private void openReminderTimePicker() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(reminderHour)
                .setMinute(reminderMinute)
                .setTitleText(R.string.label_reminder_time_row)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            reminderHour = picker.getHour();
            reminderMinute = picker.getMinute();
            userEditedTime = true;
            hasUserEdits = true;
            refreshReminderViews();
        });
        picker.show(getSupportFragmentManager(), "task_reminder_time_picker");
    }

    private void openCustomRepeatDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_custom_repeat, null);
        TextInputLayout hoursLayout = dialogView.findViewById(R.id.customHoursLayout);
        TextInputLayout minutesLayout = dialogView.findViewById(R.id.customMinutesLayout);
        TextInputEditText hoursInput = dialogView.findViewById(R.id.customHoursInput);
        TextInputEditText minutesInput = dialogView.findViewById(R.id.customMinutesInput);
        TextView previewText = dialogView.findViewById(R.id.customRepeatPreviewText);

        hoursInput.setText(String.valueOf(repeatIntervalMinutes / 60));
        minutesInput.setText(String.valueOf(repeatIntervalMinutes % 60));

        Runnable updatePreview = () -> {
            int h = parseNonNegativeInt(hoursInput.getText());
            int m = parseNonNegativeInt(minutesInput.getText());
            int total = h * 60 + m;
            if (total >= 1 && total <= 1440) {
                hoursLayout.setError(null);
                minutesLayout.setError(null);
                previewText.setText(getString(
                        R.string.custom_repeat_preview_total,
                        DateCalculator.formatDurationMinutes(this, total)
                ));
            } else {
                previewText.setText(R.string.custom_repeat_helper);
            }
        };

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePreview.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
        hoursInput.addTextChangedListener(watcher);
        minutesInput.addTextChangedListener(watcher);
        updatePreview.run();

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.custom_repeat_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_confirm, null)
                .setNegativeButton(R.string.action_cancel, (d, w) -> refreshRepeatChipsSelection())
                .create();

        dialog.setOnCancelListener(d -> refreshRepeatChipsSelection());
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int h = parseNonNegativeInt(hoursInput.getText());
            int m = parseNonNegativeInt(minutesInput.getText());
            int total = h * 60 + m;
            if (total < 1 || total > 1440) {
                minutesLayout.setError(getString(R.string.error_custom_repeat_range));
                return;
            }
            repeatIntervalMinutes = total;
            hasUserEdits = true;
            refreshRepeatChipsSelection();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private int parseNonNegativeInt(@Nullable Editable text) {
        if (text == null) return 0;
        String raw = text.toString().trim();
        if (raw.isEmpty()) return 0;
        try {
            return Math.max(0, Integer.parseInt(raw));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void saveTask() {
        String title = nameEditText.getText() == null ? "" : nameEditText.getText().toString().trim();
        if (title.isEmpty()) {
            nameInputLayout.setError(getString(R.string.error_task_name_required));
            nameEditText.requestFocus();
            return;
        }
        nameInputLayout.setError(null);

        int parsedInterval = parseIntervalValue();
        if (parsedInterval < 1) {
            intervalValueLayout.setError(getString(R.string.error_interval_invalid));
            intervalValueEditText.requestFocus();
            return;
        }
        intervalValueLayout.setError(null);
        intervalValue = parsedInterval;

        String notes = notesEditText.getText() == null ? "" : notesEditText.getText().toString().trim();

        if (editingTask != null) {
            editingTask.title = title;
            editingTask.notes = notes;
            editingTask.category = selectedCategory.getKey();
            editingTask.iconKey = selectedIconKey;
            editingTask.colorHex = selectedColorHex;
            editingTask.intervalValue = intervalValue;
            editingTask.intervalUnit = selectedUnit.getKey();
            editingTask.lastDoneEpochDay = lastDoneEpochDay;
            editingTask.nextDueEpochDay = nextDueEpochDay;
            editingTask.isRescheduled = (lastDoneEpochDay != null) && customNextDueOverride;
            editingTask.notificationsEnabled = notificationsSwitch.isChecked();
            editingTask.soundAndVibrate = soundVibrateSwitch.isChecked();
            editingTask.isAllDay = isAllDay;
            editingTask.reminderHour = reminderHour;
            editingTask.reminderMinute = reminderMinute;
            editingTask.repeatIntervalMinutes = repeatIntervalMinutes;
            repository.updateTask(editingTask, this::finish);
        } else {
            TaskEntity entity = new TaskEntity();
            entity.title = title;
            entity.notes = notes;
            entity.category = selectedCategory.getKey();
            entity.iconKey = selectedIconKey;
            entity.colorHex = selectedColorHex;
            entity.intervalValue = intervalValue;
            entity.intervalUnit = selectedUnit.getKey();
            entity.lastDoneEpochDay = lastDoneEpochDay;
            entity.nextDueEpochDay = nextDueEpochDay;
            entity.isRescheduled = (lastDoneEpochDay != null) && customNextDueOverride;
            entity.notificationsEnabled = notificationsSwitch.isChecked();
            entity.soundAndVibrate = soundVibrateSwitch.isChecked();
            entity.isAllDay = isAllDay;
            entity.reminderHour = reminderHour;
            entity.reminderMinute = reminderMinute;
            entity.repeatIntervalMinutes = repeatIntervalMinutes;
            repository.createTask(entity, "", id -> finish());
        }
    }
}
