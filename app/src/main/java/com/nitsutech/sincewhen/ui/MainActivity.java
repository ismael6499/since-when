package com.nitsutech.sincewhen.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.data.TaskRepository;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.model.TaskCategory;
import com.nitsutech.sincewhen.notification.NotificationHelper;
import com.nitsutech.sincewhen.notification.NotificationPreferences;
import com.nitsutech.sincewhen.notification.ReminderScheduler;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;
import com.nitsutech.sincewhen.util.TemplateCatalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements TaskAdapter.Listener {

    private enum FilterMode {
        ALL,
        DUE_OVERDUE,
        CATEGORY
    }

    private enum SortMode {
        NEXT_DUE,
        LAST_DONE,
        NAME,
        INTERVAL
    }

    private TaskRepository repository;
    private TaskAdapter adapter;

    private View mainRoot;
    private TextInputLayout searchInputLayout;
    private TextInputEditText searchEditText;
    private TextView summaryOverdue;
    private TextView summaryDueSoon;
    private TextView summaryOnTrack;
    private LinearLayout summaryRow;
    private ChipGroup filterChipGroup;
    private Chip chipAll;
    private RecyclerView recyclerView;
    private LinearLayout emptyStateLayout;
    private TextView emptyTitleText;
    private TextView emptySubtitleText;
    private MaterialButton btnAddExamples;
    private MaterialButton btnCreateFirst;

    private final List<TaskEntity> allTasks = new ArrayList<>();
    private FilterMode currentFilter = FilterMode.ALL;
    private TaskCategory selectedCategory = null;
    private SortMode currentSort = SortMode.NEXT_DUE;
    private String searchQuery = "";

    private final ActivityResultLauncher<String> notificationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    ReminderScheduler.scheduleNextCheckAsync(this);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = TaskRepository.getInstance(this);

        bindViews();
        setupToolbar();
        setupFilterChips();
        setupSearch();
        setupRecyclerView();
        setupBackNavigation();
        observeTasks();
        requestNotificationPermissionIfNeeded();
    }

    private void bindViews() {
        mainRoot = findViewById(R.id.mainRoot);
        searchInputLayout = findViewById(R.id.searchInputLayout);
        searchEditText = findViewById(R.id.searchEditText);
        summaryRow = findViewById(R.id.summaryRow);
        summaryOverdue = findViewById(R.id.summaryOverdue);
        summaryDueSoon = findViewById(R.id.summaryDueSoon);
        summaryOnTrack = findViewById(R.id.summaryOnTrack);
        filterChipGroup = findViewById(R.id.filterChipGroup);
        recyclerView = findViewById(R.id.tasksRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        emptyTitleText = findViewById(R.id.emptyTitleText);
        emptySubtitleText = findViewById(R.id.emptySubtitleText);
        btnAddExamples = findViewById(R.id.btnAddExamples);
        btnCreateFirst = findViewById(R.id.btnCreateFirst);

        ExtendedFloatingActionButton fab = findViewById(R.id.fabAddTask);
        fab.setOnClickListener(v -> openAddTask());
        btnCreateFirst.setOnClickListener(v -> openAddTask());
        btnAddExamples.setOnClickListener(v -> addStarterExamples());

        summaryOverdue.setOnClickListener(v -> selectDueOverdueFilter());
        summaryDueSoon.setOnClickListener(v -> selectDueOverdueFilter());
        summaryOnTrack.setOnClickListener(v -> resetFilterToAll());
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(this::onToolbarItemSelected);
    }

    private boolean onToolbarItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) {
            toggleSearchBar();
            return true;
        } else if (id == R.id.action_sort) {
            showSortDialog();
            return true;
        } else if (id == R.id.action_templates) {
            showTemplatesDialog();
            return true;
        } else if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return false;
    }

    private void setupFilterChips() {
        chipAll = createFilterChip(getString(R.string.filter_all));
        chipAll.setChecked(true);
        chipAll.setOnClickListener(v -> {
            currentFilter = FilterMode.ALL;
            selectedCategory = null;
            applyFilterAndSort();
        });
        filterChipGroup.addView(chipAll);

        Chip dueChip = createFilterChip(getString(R.string.filter_due_overdue));
        dueChip.setTag("DUE_OVERDUE");
        dueChip.setOnClickListener(v -> {
            currentFilter = FilterMode.DUE_OVERDUE;
            selectedCategory = null;
            applyFilterAndSort();
        });
        filterChipGroup.addView(dueChip);

        for (TaskCategory cat : TaskCategory.values()) {
            Chip chip = createFilterChip(cat.getLabel(this));
            chip.setOnClickListener(v -> {
                currentFilter = FilterMode.CATEGORY;
                selectedCategory = cat;
                applyFilterAndSort();
            });
            filterChipGroup.addView(chip);
        }
    }

    private Chip createFilterChip(String label) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(true);
        chip.setClickable(true);
        return chip;
    }

    private void selectDueOverdueFilter() {
        View dueChip = filterChipGroup.findViewWithTag("DUE_OVERDUE");
        if (dueChip instanceof Chip) {
            ((Chip) dueChip).setChecked(true);
            currentFilter = FilterMode.DUE_OVERDUE;
            selectedCategory = null;
            applyFilterAndSort();
        }
    }

    private void resetFilterToAll() {
        if (chipAll != null) {
            chipAll.setChecked(true);
        }
        currentFilter = FilterMode.ALL;
        selectedCategory = null;
        applyFilterAndSort();
    }

    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilterAndSort();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void toggleSearchBar() {
        if (searchInputLayout.getVisibility() == View.VISIBLE) {
            closeSearchBar();
        } else {
            searchInputLayout.setVisibility(View.VISIBLE);
            searchEditText.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(searchEditText, InputMethodManager.SHOW_IMPLICIT);
            }
        }
    }

    private void closeSearchBar() {
        searchEditText.setText("");
        searchQuery = "";
        searchInputLayout.setVisibility(View.GONE);
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchEditText.getWindowToken(), 0);
        }
        applyFilterAndSort();
    }

    private void setupRecyclerView() {
        adapter = new TaskAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (searchInputLayout.getVisibility() == View.VISIBLE) {
                    closeSearchBar();
                    return;
                }
                if (currentFilter != FilterMode.ALL) {
                    resetFilterToAll();
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }

    private void observeTasks() {
        repository.observeAllTasks().observe(this, tasks -> {
            allTasks.clear();
            if (tasks != null) {
                allTasks.addAll(tasks);
            }
            updateSummaryCounters();
            applyFilterAndSort();
        });
    }

    private void updateSummaryCounters() {
        if (allTasks.isEmpty()) {
            summaryRow.setVisibility(View.GONE);
            return;
        }
        summaryRow.setVisibility(View.VISIBLE);
        long today = DateCalculator.todayEpochDay();
        int overdue = 0;
        int dueSoon = 0;
        int onTrack = 0;
        for (TaskEntity task : allTasks) {
            long diff = task.nextDueEpochDay - today;
            if (diff < 0) {
                overdue++;
            } else if (diff <= 3) {
                dueSoon++;
            } else {
                onTrack++;
            }
        }
        summaryOverdue.setText(getString(R.string.summary_overdue_count, overdue));
        summaryDueSoon.setText(getString(R.string.summary_due_soon_count, dueSoon));
        summaryOnTrack.setText(getString(R.string.summary_on_track_count, onTrack));
    }

    private void applyFilterAndSort() {
        long today = DateCalculator.todayEpochDay();
        List<TaskEntity> filtered = new ArrayList<>();
        for (TaskEntity task : allTasks) {
            if (currentFilter == FilterMode.DUE_OVERDUE && task.nextDueEpochDay > today + 3) {
                continue;
            }
            if (currentFilter == FilterMode.CATEGORY && selectedCategory != null) {
                if (!selectedCategory.getKey().equalsIgnoreCase(task.category)) {
                    continue;
                }
            }
            if (!searchQuery.isEmpty()) {
                String title = task.title.toLowerCase(Locale.getDefault());
                String notes = task.notes.toLowerCase(Locale.getDefault());
                String iconLabel = getString(IconCatalog.getOrDefault(task.iconKey).labelRes)
                        .toLowerCase(Locale.getDefault());
                if (!title.contains(searchQuery) && !notes.contains(searchQuery) && !iconLabel.contains(searchQuery)) {
                    continue;
                }
            }
            filtered.add(task);
        }

        filtered.sort(buildComparator());
        adapter.submitList(filtered);

        if (filtered.isEmpty()) {
            emptyStateLayout.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            if (allTasks.isEmpty()) {
                emptyTitleText.setText(R.string.empty_title);
                emptySubtitleText.setText(R.string.empty_subtitle);
                btnAddExamples.setVisibility(View.VISIBLE);
                btnCreateFirst.setVisibility(View.VISIBLE);
            } else {
                emptyTitleText.setText(R.string.empty_filtered_title);
                emptySubtitleText.setText(R.string.empty_filtered_subtitle);
                btnAddExamples.setVisibility(View.GONE);
                btnCreateFirst.setVisibility(View.GONE);
            }
        } else {
            emptyStateLayout.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    private Comparator<TaskEntity> buildComparator() {
        switch (currentSort) {
            case LAST_DONE:
                return (a, b) -> {
                    long la = a.lastDoneEpochDay == null ? Long.MIN_VALUE : a.lastDoneEpochDay;
                    long lb = b.lastDoneEpochDay == null ? Long.MIN_VALUE : b.lastDoneEpochDay;
                    int cmp = Long.compare(la, lb);
                    return cmp != 0 ? cmp : a.title.compareToIgnoreCase(b.title);
                };
            case NAME:
                return (a, b) -> a.title.compareToIgnoreCase(b.title);
            case INTERVAL:
                return (a, b) -> {
                    long today = DateCalculator.todayEpochDay();
                    long ia = DateCalculator.addInterval(today, a.intervalValue, IntervalUnit.fromKey(a.intervalUnit));
                    long ib = DateCalculator.addInterval(today, b.intervalValue, IntervalUnit.fromKey(b.intervalUnit));
                    int cmp = Long.compare(ia, ib);
                    return cmp != 0 ? cmp : a.title.compareToIgnoreCase(b.title);
                };
            case NEXT_DUE:
            default:
                return (a, b) -> {
                    int cmp = Long.compare(a.nextDueEpochDay, b.nextDueEpochDay);
                    return cmp != 0 ? cmp : a.title.compareToIgnoreCase(b.title);
                };
        }
    }

    private void showSortDialog() {
        String[] options = new String[] {
                getString(R.string.sort_next_due),
                getString(R.string.sort_last_done),
                getString(R.string.sort_name),
                getString(R.string.sort_interval)
        };
        int checked = currentSort.ordinal();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sort_dialog_title)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    currentSort = SortMode.values()[which];
                    applyFilterAndSort();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showTemplatesDialog() {
        List<TemplateCatalog.TemplateItem> templates = TemplateCatalog.getTemplates();
        String[] labels = new String[templates.size()];
        for (int i = 0; i < templates.size(); i++) {
            TemplateCatalog.TemplateItem t = templates.get(i);
            String title = getString(t.titleRes);
            String freq = t.intervalUnit.formatCount(this, t.intervalValue);
            labels[i] = title + " (" + getString(R.string.card_interval_label, freq) + ")";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.templates_title)
                .setItems(labels, (dialog, which) -> {
                    TemplateCatalog.TemplateItem chosen = templates.get(which);
                    TaskEntity entity = chosen.toTaskEntity(this, true);
                    repository.createTask(entity, "", id ->
                            Toast.makeText(this, getString(R.string.template_added_msg, entity.title), Toast.LENGTH_SHORT).show()
                    );
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void addStarterExamples() {
        List<TaskEntity> starter = TemplateCatalog.buildStarterPack(this);
        repository.insertTasksBatch(starter, count ->
                Toast.makeText(this, getString(R.string.examples_added_msg, count), Toast.LENGTH_SHORT).show()
        );
    }

    private void openAddTask() {
        startActivity(new Intent(this, AddEditTaskActivity.class));
    }

    @Override
    public void onTaskClicked(TaskEntity task) {
        Intent intent = new Intent(this, TaskDetailActivity.class);
        intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.id);
        startActivity(intent);
    }

    @Override
    public void onQuickDoneClicked(TaskEntity task) {
        long today = DateCalculator.todayEpochDay();
        repository.markDone(task.id, today, "", snapshot -> {
            NotificationHelper.cancelTaskNotification(this, task.id);
            if (snapshot == null) return;
            Snackbar.make(mainRoot, getString(R.string.task_marked_done, task.title), Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_undo, v -> repository.undoMarkDone(snapshot, null))
                    .show();
        });
    }

    @Override
    public void onQuickRescheduleClicked(TaskEntity task) {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.picker_reschedule_title)
                .setSelection(DateCalculator.epochDayToUtcPickerMillis(task.nextDueEpochDay))
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            long newNextEpochDay = DateCalculator.utcPickerMillisToEpochDay(selection);
            IntervalUnit unit = IntervalUnit.fromKey(task.intervalUnit);
            long newFollowingEpochDay = DateCalculator.addInterval(newNextEpochDay, task.intervalValue, unit);

            String previewMsg = getString(
                    R.string.reschedule_preview_dialog,
                    DateCalculator.formatMediumDate(newNextEpochDay),
                    DateCalculator.formatMediumDate(newFollowingEpochDay),
                    unit.formatCount(this, task.intervalValue)
            );

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.action_reschedule)
                    .setMessage(previewMsg)
                    .setPositiveButton(R.string.btn_confirm, (d, w) -> {
                        NotificationHelper.cancelTaskNotification(this, task.id);
                        repository.rescheduleNextDate(task.id, newNextEpochDay, () ->
                                Snackbar.make(
                                        mainRoot,
                                        getString(R.string.task_rescheduled_msg, DateCalculator.formatMediumDate(newNextEpochDay)),
                                        Snackbar.LENGTH_SHORT
                                ).show()
                        );
                    })
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });
        picker.show(getSupportFragmentManager(), "quick_reschedule_picker");
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && NotificationPreferences.isDailyRemindersEnabled(this)) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
