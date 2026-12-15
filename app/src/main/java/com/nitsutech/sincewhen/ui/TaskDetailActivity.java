package com.nitsutech.sincewhen.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.CompletionLogEntity;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.data.TaskRepository;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.model.TaskCategory;
import com.nitsutech.sincewhen.notification.NotificationHelper;
import com.nitsutech.sincewhen.notification.NotificationPreferences;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;

import java.util.List;
import java.util.Locale;

public class TaskDetailActivity extends AppCompatActivity implements HistoryAdapter.Listener {

    public static final String EXTRA_TASK_ID = "extra_task_id";

    private long taskId = -1L;
    @Nullable
    private TaskEntity currentTask;

    private TaskRepository repository;
    private HistoryAdapter historyAdapter;

    private FrameLayout detailIconBadge;
    private ImageView detailIconView;
    private TextView detailTitleText;
    private TextView detailCategoryFrequencyText;
    private TextView detailNotesText;
    private TextView detailLastDoneText;
    private TextView detailRescheduledBadge;
    private TextView detailNextDueText;
    private TextView detailFollowingText;
    private TextView detailFollowingExplainer;
    private TextView detailReminderScheduleText;
    private MaterialButton btnDetailResetDefault;
    private TextView detailStatCompletions;
    private TextView detailStatAvgGap;
    private TextView historyEmptyText;
    private RecyclerView historyRecyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1L);
        if (taskId <= 0) {
            finish();
            return;
        }

        repository = TaskRepository.getInstance(this);
        bindViews();
        setupToolbar();
        setupBackNavigation();
        observeData();
    }

    private void bindViews() {
        detailIconBadge = findViewById(R.id.detailIconBadge);
        detailIconView = findViewById(R.id.detailIconView);
        detailTitleText = findViewById(R.id.detailTitleText);
        detailCategoryFrequencyText = findViewById(R.id.detailCategoryFrequencyText);
        detailNotesText = findViewById(R.id.detailNotesText);
        detailLastDoneText = findViewById(R.id.detailLastDoneText);
        detailRescheduledBadge = findViewById(R.id.detailRescheduledBadge);
        detailNextDueText = findViewById(R.id.detailNextDueText);
        detailFollowingText = findViewById(R.id.detailFollowingText);
        detailFollowingExplainer = findViewById(R.id.detailFollowingExplainer);
        detailReminderScheduleText = findViewById(R.id.detailReminderScheduleText);
        btnDetailResetDefault = findViewById(R.id.btnDetailResetDefault);
        detailStatCompletions = findViewById(R.id.detailStatCompletions);
        detailStatAvgGap = findViewById(R.id.detailStatAvgGap);
        historyEmptyText = findViewById(R.id.historyEmptyText);
        historyRecyclerView = findViewById(R.id.historyRecyclerView);

        historyAdapter = new HistoryAdapter(this);
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyRecyclerView.setAdapter(historyAdapter);

        findViewById(R.id.btnDetailDoneToday).setOnClickListener(v -> markDoneOnDate(DateCalculator.todayEpochDay(), ""));
        findViewById(R.id.btnDetailDoneOtherDate).setOnClickListener(v -> openDoneOnOtherDatePicker());
        findViewById(R.id.btnDetailReschedule).setOnClickListener(v -> openReschedulePicker());
        btnDetailResetDefault.setOnClickListener(v -> resetToDefaultSchedule());
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setOnMenuItemClickListener(this::onMenuItemClick);
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                setEnabled(false);
                finish();
            }
        });
    }

    private boolean onMenuItemClick(@NonNull MenuItem item) {
        if (currentTask == null) return false;
        int id = item.getItemId();
        if (id == R.id.action_edit) {
            Intent intent = new Intent(this, AddEditTaskActivity.class);
            intent.putExtra(AddEditTaskActivity.EXTRA_TASK_ID, currentTask.id);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_delete) {
            confirmDeleteTask();
            return true;
        }
        return false;
    }

    private void observeData() {
        repository.observeTask(taskId).observe(this, task -> {
            if (task == null) {
                finish();
                return;
            }
            currentTask = task;
            renderTask(task);
        });

        repository.observeLogsForTask(taskId).observe(this, logs -> {
            renderHistory(logs);
        });
    }

    private void renderTask(TaskEntity task) {
        long today = DateCalculator.todayEpochDay();
        detailTitleText.setText(task.title);

        int accentColor;
        try {
            accentColor = Color.parseColor(task.colorHex);
        } catch (IllegalArgumentException e) {
            accentColor = ContextCompat.getColor(this, R.color.md_theme_primary);
        }
        detailIconBadge.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accentColor, 36)));
        detailIconView.setImageResource(IconCatalog.resolveDrawable(task.iconKey));
        detailIconView.setImageTintList(ColorStateList.valueOf(accentColor));

        IntervalUnit unit = IntervalUnit.fromKey(task.intervalUnit);
        String freqStr = unit.formatCount(this, task.intervalValue);
        String catStr = TaskCategory.fromKey(task.category).getLabel(this);
        detailCategoryFrequencyText.setText(catStr + "  ·  " + getString(R.string.card_interval_label, freqStr));

        if (task.notes != null && !task.notes.trim().isEmpty()) {
            detailNotesText.setText(task.notes);
            detailNotesText.setVisibility(View.VISIBLE);
        } else {
            detailNotesText.setVisibility(View.GONE);
        }

        if (task.lastDoneEpochDay == null) {
            detailLastDoneText.setText(R.string.last_done_never);
        } else {
            long daysAgo = DateCalculator.daysBetween(task.lastDoneEpochDay, today);
            String dateStr = DateCalculator.formatMediumDate(task.lastDoneEpochDay);
            if (daysAgo == 0) {
                detailLastDoneText.setText(getString(R.string.last_done_today, dateStr));
            } else if (daysAgo == 1) {
                detailLastDoneText.setText(getString(R.string.last_done_yesterday, dateStr));
            } else {
                detailLastDoneText.setText(getString(R.string.last_done_days_ago, daysAgo, dateStr));
            }
        }

        detailRescheduledBadge.setVisibility(task.isRescheduled ? View.VISIBLE : View.GONE);
        btnDetailResetDefault.setVisibility(task.isRescheduled ? View.VISIBLE : View.GONE);

        long diff = task.nextDueEpochDay - today;
        String nextStatus;
        if (diff < 0) {
            nextStatus = getString(R.string.status_overdue_days, Math.abs(diff));
        } else if (diff == 0) {
            nextStatus = getString(R.string.status_due_today);
        } else if (diff == 1) {
            nextStatus = getString(R.string.status_due_tomorrow);
        } else {
            nextStatus = getString(R.string.status_in_days, diff);
        }
        detailNextDueText.setText(DateCalculator.formatMediumDate(task.nextDueEpochDay) + "  (" + nextStatus + ")");

        long followingEpochDay = DateCalculator.getFollowingDueEpochDay(task);
        detailFollowingText.setText(DateCalculator.formatMediumDate(followingEpochDay));
        detailFollowingExplainer.setText(getString(R.string.detail_following_explainer, freqStr));

        if (!task.notificationsEnabled) {
            detailReminderScheduleText.setText(R.string.detail_reminder_off);
        } else {
            String alertMode = getString(task.soundAndVibrate ? R.string.alert_mode_sound : R.string.alert_mode_silent);
            if (task.isAllDay) {
                String allDayTime = NotificationPreferences.formatTime(
                        NotificationPreferences.getAllDayReminderHour(this),
                        NotificationPreferences.getAllDayReminderMinute(this)
                );
                detailReminderScheduleText.setText(
                        getString(R.string.detail_reminder_all_day, allDayTime) + " (" + alertMode + ")"
                );
            } else {
                String timeStr = NotificationPreferences.formatTime(task.reminderHour, task.reminderMinute);
                detailReminderScheduleText.setText(
                        getString(
                                R.string.detail_reminder_timed,
                                timeStr,
                                formatRepeatLabel(task.repeatIntervalMinutes)
                        ) + " (" + alertMode + ")"
                );
            }
        }
    }

    private String formatRepeatLabel(int minutes) {
        if (minutes <= 30) return getString(R.string.repeat_interval_30m);
        if (minutes >= 180) return getString(R.string.repeat_interval_3h);
        if (minutes >= 120) return getString(R.string.repeat_interval_2h);
        return getString(R.string.repeat_interval_1h);
    }

    private void renderHistory(@Nullable List<CompletionLogEntity> logs) {
        int count = logs == null ? 0 : logs.size();
        detailStatCompletions.setText(getString(R.string.stat_completions, count));

        if (logs != null && logs.size() >= 2) {
            long newest = logs.get(0).completedEpochDay;
            long oldest = logs.get(logs.size() - 1).completedEpochDay;
            double avg = (double) Math.max(0L, newest - oldest) / (double) (logs.size() - 1);
            detailStatAvgGap.setText(getString(R.string.stat_avg_gap, String.format(Locale.getDefault(), "%.1f", avg)));
        } else {
            detailStatAvgGap.setText(R.string.stat_avg_gap_na);
        }

        historyAdapter.submitList(logs);
        if (count == 0) {
            historyEmptyText.setVisibility(View.VISIBLE);
            historyRecyclerView.setVisibility(View.GONE);
        } else {
            historyEmptyText.setVisibility(View.GONE);
            historyRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    private void markDoneOnDate(long epochDay, String note) {
        if (currentTask == null) return;
        repository.markDone(currentTask.id, epochDay, note, snapshot -> {
            NotificationHelper.cancelTaskNotification(this, currentTask.id);
            Toast.makeText(this, getString(R.string.task_marked_done, currentTask.title), Toast.LENGTH_SHORT).show();
        });
    }

    private void openDoneOnOtherDatePicker() {
        long today = DateCalculator.todayEpochDay();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.picker_done_date_title)
                .setSelection(DateCalculator.epochDayToUtcPickerMillis(today))
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            long chosenEpochDay = DateCalculator.utcPickerMillisToEpochDay(selection);
            EditText noteInput = new EditText(this);
            noteInput.setHint(R.string.add_note_prompt_hint);
            int pad = Math.round(getResources().getDisplayMetrics().density * 20);
            noteInput.setPadding(pad, pad / 2, pad, pad / 2);

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.add_note_prompt_title)
                    .setView(noteInput)
                    .setPositiveButton(R.string.btn_confirm, (d, w) ->
                            markDoneOnDate(chosenEpochDay, noteInput.getText().toString())
                    )
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });
        picker.show(getSupportFragmentManager(), "detail_done_date_picker");
    }

    private void openReschedulePicker() {
        if (currentTask == null) return;
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.picker_reschedule_title)
                .setSelection(DateCalculator.epochDayToUtcPickerMillis(currentTask.nextDueEpochDay))
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            long newNextEpochDay = DateCalculator.utcPickerMillisToEpochDay(selection);
            IntervalUnit unit = IntervalUnit.fromKey(currentTask.intervalUnit);
            long newFollowingEpochDay = DateCalculator.addInterval(newNextEpochDay, currentTask.intervalValue, unit);

            String msg = getString(
                    R.string.reschedule_preview_dialog,
                    DateCalculator.formatMediumDate(newNextEpochDay),
                    DateCalculator.formatMediumDate(newFollowingEpochDay),
                    unit.formatCount(this, currentTask.intervalValue)
            );
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.btn_reschedule_next)
                    .setMessage(msg)
                    .setPositiveButton(R.string.btn_confirm, (d, w) -> {
                        NotificationHelper.cancelTaskNotification(this, currentTask.id);
                        repository.rescheduleNextDate(currentTask.id, newNextEpochDay, () ->
                                Toast.makeText(
                                        this,
                                        getString(R.string.task_rescheduled_msg, DateCalculator.formatMediumDate(newNextEpochDay)),
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                    })
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });
        picker.show(getSupportFragmentManager(), "detail_reschedule_picker");
    }

    private void resetToDefaultSchedule() {
        if (currentTask == null) return;
        repository.resetToDefaultSchedule(currentTask.id, null);
    }

    private void confirmDeleteTask() {
        if (currentTask == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_task_title)
                .setMessage(getString(R.string.delete_task_msg, currentTask.title))
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    NotificationHelper.cancelTaskNotification(this, currentTask.id);
                    repository.deleteTask(currentTask.id, this::finish);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onDeleteLog(CompletionLogEntity log) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.history_delete_title)
                .setMessage(getString(R.string.history_delete_msg, DateCalculator.formatMediumDate(log.completedEpochDay)))
                .setPositiveButton(R.string.action_delete, (d, w) ->
                        repository.deleteCompletionLog(log, null)
                )
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
