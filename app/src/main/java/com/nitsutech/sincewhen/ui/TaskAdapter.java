package com.nitsutech.sincewhen.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.TaskEntity;
import com.nitsutech.sincewhen.model.IntervalUnit;
import com.nitsutech.sincewhen.notification.NotificationPreferences;
import com.nitsutech.sincewhen.util.DateCalculator;
import com.nitsutech.sincewhen.util.IconCatalog;

import java.util.Objects;

public class TaskAdapter extends ListAdapter<TaskEntity, TaskAdapter.TaskViewHolder> {

    public interface Listener {
        void onTaskClicked(TaskEntity task);
        void onQuickDoneClicked(TaskEntity task);
        void onQuickRescheduleClicked(TaskEntity task);
    }

    private final Listener listener;

    public TaskAdapter(@NonNull Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<TaskEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<TaskEntity>() {
        @Override
        public boolean areItemsTheSame(@NonNull TaskEntity oldItem, @NonNull TaskEntity newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull TaskEntity oldItem, @NonNull TaskEntity newItem) {
            return oldItem.id == newItem.id
                    && Objects.equals(oldItem.title, newItem.title)
                    && Objects.equals(oldItem.notes, newItem.notes)
                    && Objects.equals(oldItem.category, newItem.category)
                    && Objects.equals(oldItem.iconKey, newItem.iconKey)
                    && Objects.equals(oldItem.colorHex, newItem.colorHex)
                    && oldItem.intervalValue == newItem.intervalValue
                    && Objects.equals(oldItem.intervalUnit, newItem.intervalUnit)
                    && Objects.equals(oldItem.lastDoneEpochDay, newItem.lastDoneEpochDay)
                    && oldItem.nextDueEpochDay == newItem.nextDueEpochDay
                    && oldItem.isRescheduled == newItem.isRescheduled
                    && oldItem.notificationsEnabled == newItem.notificationsEnabled
                    && oldItem.soundAndVibrate == newItem.soundAndVibrate
                    && oldItem.isAllDay == newItem.isAllDay
                    && oldItem.reminderHour == newItem.reminderHour
                    && oldItem.reminderMinute == newItem.reminderMinute
                    && oldItem.repeatIntervalMinutes == newItem.repeatIntervalMinutes;
        }
    };

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private final FrameLayout iconBadgeContainer;
        private final ImageView taskIconView;
        private final TextView taskTitleText;
        private final TextView statusBadgeText;
        private final TextView intervalText;
        private final TextView rescheduledBadgeText;
        private final TextView lastDoneText;
        private final TextView nextAndFollowingText;
        private final LinearProgressIndicator cycleProgressBar;
        private final MaterialButton btnCardReschedule;
        private final MaterialButton btnCardDone;

        TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            iconBadgeContainer = itemView.findViewById(R.id.iconBadgeContainer);
            taskIconView = itemView.findViewById(R.id.taskIconView);
            taskTitleText = itemView.findViewById(R.id.taskTitleText);
            statusBadgeText = itemView.findViewById(R.id.statusBadgeText);
            intervalText = itemView.findViewById(R.id.intervalText);
            rescheduledBadgeText = itemView.findViewById(R.id.rescheduledBadgeText);
            lastDoneText = itemView.findViewById(R.id.lastDoneText);
            nextAndFollowingText = itemView.findViewById(R.id.nextAndFollowingText);
            cycleProgressBar = itemView.findViewById(R.id.cycleProgressBar);
            btnCardReschedule = itemView.findViewById(R.id.btnCardReschedule);
            btnCardDone = itemView.findViewById(R.id.btnCardDone);
        }

        void bind(TaskEntity task, Listener listener) {
            Context ctx = itemView.getContext();
            long today = DateCalculator.todayEpochDay();

            taskTitleText.setText(task.title);

            int accentColor;
            try {
                accentColor = Color.parseColor(task.colorHex);
            } catch (IllegalArgumentException e) {
                accentColor = ContextCompat.getColor(ctx, R.color.md_theme_primary);
            }
            int softBg = ColorUtils.setAlphaComponent(accentColor, 36);
            iconBadgeContainer.setBackgroundTintList(ColorStateList.valueOf(softBg));
            taskIconView.setImageResource(IconCatalog.resolveDrawable(task.iconKey));
            taskIconView.setImageTintList(ColorStateList.valueOf(accentColor));

            IntervalUnit unit = IntervalUnit.fromKey(task.intervalUnit);
            String intervalLabel = unit.formatCount(ctx, task.intervalValue);
            String freqPart = ctx.getString(R.string.card_interval_label, intervalLabel);
            if (task.notificationsEnabled) {
                String schedulePart;
                if (task.isAllDay) {
                    String allDayTime = NotificationPreferences.formatTime(
                            NotificationPreferences.getAllDayReminderHour(ctx),
                            NotificationPreferences.getAllDayReminderMinute(ctx)
                    );
                    schedulePart = ctx.getString(R.string.card_schedule_all_day, allDayTime);
                } else {
                    String timeStr = NotificationPreferences.formatTime(task.reminderHour, task.reminderMinute);
                    schedulePart = ctx.getString(R.string.card_schedule_timed, timeStr, formatRepeatLabel(ctx, task.repeatIntervalMinutes));
                }
                String modePart = ctx.getString(task.soundAndVibrate ? R.string.alert_mode_sound : R.string.alert_mode_silent);
                intervalText.setText(freqPart + "  ·  " + schedulePart + "  ·  " + modePart);
            } else {
                intervalText.setText(freqPart);
            }
            rescheduledBadgeText.setVisibility(task.isRescheduled ? View.VISIBLE : View.GONE);

            // Last done
            if (task.lastDoneEpochDay == null) {
                lastDoneText.setText(R.string.last_done_never);
            } else {
                long daysAgo = DateCalculator.daysBetween(task.lastDoneEpochDay, today);
                String dateStr = DateCalculator.formatMediumDate(task.lastDoneEpochDay);
                if (daysAgo == 0) {
                    lastDoneText.setText(ctx.getString(R.string.last_done_today, dateStr));
                } else if (daysAgo == 1) {
                    lastDoneText.setText(ctx.getString(R.string.last_done_yesterday, dateStr));
                } else {
                    lastDoneText.setText(ctx.getString(R.string.last_done_days_ago, daysAgo, dateStr));
                }
            }

            // Next & following preview
            long followingEpochDay = DateCalculator.getFollowingDueEpochDay(task);
            nextAndFollowingText.setText(ctx.getString(
                    R.string.card_next_and_following,
                    DateCalculator.formatShortDate(task.nextDueEpochDay),
                    DateCalculator.formatShortDate(followingEpochDay)
            ));

            // Status pill & progress color
            long diff = task.nextDueEpochDay - today;
            int fgColor;
            int bgColor;
            if (diff < 0) {
                statusBadgeText.setText(ctx.getString(R.string.status_overdue_days, Math.abs(diff)));
                fgColor = ContextCompat.getColor(ctx, R.color.status_overdue_fg);
                bgColor = ContextCompat.getColor(ctx, R.color.status_overdue_bg);
            } else if (diff == 0) {
                statusBadgeText.setText(R.string.status_due_today);
                fgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_fg);
                bgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_bg);
            } else if (diff == 1) {
                statusBadgeText.setText(R.string.status_due_tomorrow);
                fgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_fg);
                bgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_bg);
            } else {
                statusBadgeText.setText(ctx.getString(R.string.status_in_days, diff));
                if (diff <= 3) {
                    fgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_fg);
                    bgColor = ContextCompat.getColor(ctx, R.color.status_due_soon_bg);
                } else {
                    fgColor = ContextCompat.getColor(ctx, R.color.status_ok_fg);
                    bgColor = ContextCompat.getColor(ctx, R.color.status_ok_bg);
                }
            }
            statusBadgeText.setTextColor(fgColor);
            statusBadgeText.setBackgroundTintList(ColorStateList.valueOf(bgColor));

            int progress = Math.round(DateCalculator.computeCycleProgress(task, today) * 100f);
            cycleProgressBar.setProgress(progress);
            cycleProgressBar.setIndicatorColor(fgColor);

            itemView.setOnClickListener(v -> listener.onTaskClicked(task));
            btnCardDone.setOnClickListener(v -> listener.onQuickDoneClicked(task));
            btnCardReschedule.setOnClickListener(v -> listener.onQuickRescheduleClicked(task));
        }

        private static String formatRepeatLabel(Context ctx, int minutes) {
            if (minutes <= 30) return ctx.getString(R.string.repeat_interval_30m);
            if (minutes >= 180) return ctx.getString(R.string.repeat_interval_3h);
            if (minutes >= 120) return ctx.getString(R.string.repeat_interval_2h);
            return ctx.getString(R.string.repeat_interval_1h);
        }
    }
}
