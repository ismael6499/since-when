package com.nitsutech.sincewhen.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.data.CompletionLogEntity;
import com.nitsutech.sincewhen.util.DateCalculator;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.LogVH> {

    public interface Listener {
        void onDeleteLog(CompletionLogEntity log);
    }

    private final List<CompletionLogEntity> logs = new ArrayList<>();
    private final Listener listener;

    public HistoryAdapter(@NonNull Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<CompletionLogEntity> items) {
        logs.clear();
        if (items != null) {
            logs.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_completion_log, parent, false);
        return new LogVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogVH holder, int position) {
        CompletionLogEntity item = logs.get(position);
        Context ctx = holder.itemView.getContext();
        holder.logDateText.setText(DateCalculator.formatMediumDate(item.completedEpochDay));

        // Logs are ordered newest first; previous chronological entry is position + 1
        if (position + 1 < logs.size()) {
            CompletionLogEntity prev = logs.get(position + 1);
            long gap = DateCalculator.daysBetween(prev.completedEpochDay, item.completedEpochDay);
            holder.logGapText.setText(ctx.getString(R.string.history_gap_days, Math.max(0L, gap)));
        } else {
            holder.logGapText.setText(R.string.history_gap_first);
        }

        if (item.note != null && !item.note.trim().isEmpty()) {
            holder.logNoteText.setText(item.note);
            holder.logNoteText.setVisibility(View.VISIBLE);
        } else {
            holder.logNoteText.setVisibility(View.GONE);
        }

        holder.btnDeleteLog.setOnClickListener(v -> listener.onDeleteLog(item));
    }

    @Override
    public int getItemCount() {
        return logs.size();
    }

    static class LogVH extends RecyclerView.ViewHolder {
        final TextView logDateText;
        final TextView logGapText;
        final TextView logNoteText;
        final ImageButton btnDeleteLog;

        LogVH(@NonNull View itemView) {
            super(itemView);
            logDateText = itemView.findViewById(R.id.logDateText);
            logGapText = itemView.findViewById(R.id.logGapText);
            logNoteText = itemView.findViewById(R.id.logNoteText);
            btnDeleteLog = itemView.findViewById(R.id.btnDeleteLog);
        }
    }
}
