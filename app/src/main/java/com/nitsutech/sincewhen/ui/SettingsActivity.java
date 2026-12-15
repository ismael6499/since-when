package com.nitsutech.sincewhen.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.BackupManager;
import com.nitsutech.sincewhen.data.TaskRepository;
import com.nitsutech.sincewhen.notification.NotificationHelper;
import com.nitsutech.sincewhen.notification.NotificationPreferences;
import com.nitsutech.sincewhen.notification.ReminderScheduler;

import java.time.LocalDate;

public class SettingsActivity extends AppCompatActivity {

    private MaterialCardView permissionWarningCard;
    private MaterialCardView exactAlarmWarningCard;
    private MaterialSwitch switchDailyReminders;
    private MaterialSwitch switchDayBefore;
    private TextView txtDailyRemindersDesc;
    private TextView txtReminderTime;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> updatePermissionBanner());

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri == null) return;
                BackupManager.exportToUri(this, uri, (success, count) -> {
                    if (success) {
                        Toast.makeText(this, getString(R.string.export_success, count), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, R.string.backup_error, Toast.LENGTH_LONG).show();
                    }
                });
            });

    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                promptImportMode(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        bindViews();
        setupToolbar();
        setupBackNavigation();
        loadState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionBanner();
    }

    private void bindViews() {
        permissionWarningCard = findViewById(R.id.permissionWarningCard);
        exactAlarmWarningCard = findViewById(R.id.exactAlarmWarningCard);
        switchDailyReminders = findViewById(R.id.switchDailyReminders);
        switchDayBefore = findViewById(R.id.switchDayBefore);
        txtDailyRemindersDesc = findViewById(R.id.txtDailyRemindersDesc);
        txtReminderTime = findViewById(R.id.txtReminderTime);

        permissionWarningCard.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        exactAlarmWarningCard.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        });

        switchDailyReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            NotificationPreferences.setDailyRemindersEnabled(this, isChecked);
            ReminderScheduler.scheduleNextCheckAsync(this);
            if (isChecked && !NotificationHelper.hasNotificationPermission(this)
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });

        switchDayBefore.setOnCheckedChangeListener((buttonView, isChecked) -> {
            NotificationPreferences.setDayBeforeEnabled(this, isChecked);
            ReminderScheduler.scheduleNextCheckAsync(this);
        });

        findViewById(R.id.rowReminderTime).setOnClickListener(v -> openTimePicker());
        findViewById(R.id.btnTestNotification).setOnClickListener(v -> {
            if (!NotificationHelper.hasNotificationPermission(this)
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
            NotificationHelper.showTestNotification(this, false);
        });

        TaskRepository repo = TaskRepository.getInstance(this);
        findViewById(R.id.btnMuteAllTasks).setOnClickListener(v ->
                repo.setAllSoundAndVibrate(false, () ->
                        Toast.makeText(this, R.string.settings_all_muted_msg, Toast.LENGTH_SHORT).show()
                )
        );
        findViewById(R.id.btnAlertAllTasks).setOnClickListener(v ->
                repo.setAllSoundAndVibrate(true, () ->
                        Toast.makeText(this, R.string.settings_all_alert_msg, Toast.LENGTH_SHORT).show()
                )
        );

        findViewById(R.id.btnExportJson).setOnClickListener(v -> {
            String filename = "sincewhen-backup-" + LocalDate.now() + ".json";
            exportLauncher.launch(filename);
        });

        findViewById(R.id.btnImportJson).setOnClickListener(v ->
                importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"})
        );

        TextView txtVersion = findViewById(R.id.txtAppVersion);
        txtVersion.setText(getString(R.string.settings_version, resolveVersionName()));
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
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

    private void loadState() {
        switchDailyReminders.setChecked(NotificationPreferences.isDailyRemindersEnabled(this));
        switchDayBefore.setChecked(NotificationPreferences.isDayBeforeEnabled(this));
        refreshTimeDisplay();
        updatePermissionBanner();
    }

    private void refreshTimeDisplay() {
        int hour = NotificationPreferences.getAllDayReminderHour(this);
        int minute = NotificationPreferences.getAllDayReminderMinute(this);
        String formatted = NotificationPreferences.formatTime(hour, minute);
        txtReminderTime.setText(formatted);
        txtDailyRemindersDesc.setText(getString(R.string.settings_daily_reminders_desc, formatted));
    }

    private void updatePermissionBanner() {
        boolean granted = NotificationHelper.hasNotificationPermission(this);
        permissionWarningCard.setVisibility(granted ? View.GONE : View.VISIBLE);

        boolean exactGranted = ReminderScheduler.canScheduleExactAlarms(this);
        exactAlarmWarningCard.setVisibility(exactGranted ? View.GONE : View.VISIBLE);
    }

    private void openTimePicker() {
        int hour = NotificationPreferences.getAllDayReminderHour(this);
        int minute = NotificationPreferences.getAllDayReminderMinute(this);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText(R.string.settings_reminder_time)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            NotificationPreferences.setAllDayReminderTime(this, picker.getHour(), picker.getMinute());
            ReminderScheduler.scheduleNextCheckAsync(this);
            refreshTimeDisplay();
        });
        picker.show(getSupportFragmentManager(), "reminder_time_picker");
    }

    private void promptImportMode(Uri uri) {
        String[] options = new String[]{
                getString(R.string.import_mode_merge),
                getString(R.string.import_mode_replace)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.import_mode_title)
                .setItems(options, (dialog, which) -> {
                    boolean replace = (which == 1);
                    BackupManager.importFromUri(this, uri, replace, result -> {
                        if (result.success) {
                            ReminderScheduler.scheduleNextCheckAsync(this);
                            Toast.makeText(
                                    this,
                                    getString(R.string.import_success, result.tasksCount, result.logsCount),
                                    Toast.LENGTH_LONG
                            ).show();
                        } else {
                            Toast.makeText(this, R.string.backup_error, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private String resolveVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName != null ? info.versionName : "1.0.0";
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0.0";
        }
    }
}
