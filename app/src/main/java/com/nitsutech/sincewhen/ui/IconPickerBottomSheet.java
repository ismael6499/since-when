package com.nitsutech.sincewhen.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.nitsutech.sincewhen.R;
import com.nitsutech.sincewhen.model.TaskCategory;
import com.nitsutech.sincewhen.util.IconCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IconPickerBottomSheet extends BottomSheetDialogFragment {

    public interface OnIconSelectedListener {
        void onIconSelected(IconCatalog.IconItem iconItem);
    }

    private static final String ARG_SELECTED_KEY = "arg_selected_key";
    private static final String ARG_ACCENT_COLOR = "arg_accent_color";

    private String selectedKey = "star";
    private String accentColorHex = "#0F766E";
    private String searchQuery = "";
    @Nullable
    private TaskCategory selectedCategory = null;

    private OnIconSelectedListener listener;
    private IconGridAdapter adapter;

    public static IconPickerBottomSheet newInstance(String selectedKey, String accentColorHex) {
        IconPickerBottomSheet sheet = new IconPickerBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_SELECTED_KEY, selectedKey);
        args.putString(ARG_ACCENT_COLOR, accentColorHex);
        sheet.setArguments(args);
        return sheet;
    }

    public void setOnIconSelectedListener(OnIconSelectedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            selectedKey = args.getString(ARG_SELECTED_KEY, "star");
            accentColorHex = args.getString(ARG_ACCENT_COLOR, "#0F766E");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_icon_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextInputEditText searchInput = view.findViewById(R.id.iconSearchInput);
        ChipGroup chipGroup = view.findViewById(R.id.iconCategoryChipGroup);
        RecyclerView recyclerView = view.findViewById(R.id.iconGridRecyclerView);

        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        adapter = new IconGridAdapter(selectedKey, accentColorHex, item -> {
            if (listener != null) {
                listener.onIconSelected(item);
            }
            dismiss();
        });
        recyclerView.setAdapter(adapter);

        setupCategoryChips(chipGroup);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        applyFilter();
    }

    private void setupCategoryChips(ChipGroup chipGroup) {
        Context ctx = requireContext();
        Chip allChip = createChip(ctx, getString(R.string.cat_all));
        allChip.setChecked(true);
        allChip.setOnClickListener(v -> {
            selectedCategory = null;
            applyFilter();
        });
        chipGroup.addView(allChip);

        for (TaskCategory cat : TaskCategory.values()) {
            Chip chip = createChip(ctx, cat.getLabel(ctx));
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                applyFilter();
            });
            chipGroup.addView(chip);
        }
    }

    private Chip createChip(Context ctx, String text) {
        Chip chip = new Chip(ctx);
        chip.setText(text);
        chip.setCheckable(true);
        chip.setClickable(true);
        return chip;
    }

    private void applyFilter() {
        Context ctx = getContext();
        if (ctx == null) return;
        List<IconCatalog.IconItem> filtered = new ArrayList<>();
        for (IconCatalog.IconItem item : IconCatalog.getAll()) {
            if (selectedCategory != null && item.category != selectedCategory) {
                continue;
            }
            if (!searchQuery.isEmpty()) {
                String label = ctx.getString(item.labelRes).toLowerCase(Locale.getDefault());
                String catLabel = item.category.getLabel(ctx).toLowerCase(Locale.getDefault());
                if (!label.contains(searchQuery)
                        && !item.key.toLowerCase(Locale.US).contains(searchQuery)
                        && !catLabel.contains(searchQuery)) {
                    continue;
                }
            }
            filtered.add(item);
        }
        adapter.submitList(filtered);
    }

    private static class IconGridAdapter extends RecyclerView.Adapter<IconGridAdapter.IconVH> {
        interface ClickListener {
            void onClick(IconCatalog.IconItem item);
        }

        private final List<IconCatalog.IconItem> items = new ArrayList<>();
        private final String selectedKey;
        private final String accentColorHex;
        private final ClickListener clickListener;

        IconGridAdapter(String selectedKey, String accentColorHex, ClickListener clickListener) {
            this.selectedKey = selectedKey;
            this.accentColorHex = accentColorHex;
            this.clickListener = clickListener;
        }

        void submitList(List<IconCatalog.IconItem> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public IconVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon_choice, parent, false);
            return new IconVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull IconVH holder, int position) {
            IconCatalog.IconItem item = items.get(position);
            Context ctx = holder.itemView.getContext();
            holder.image.setImageResource(item.drawableRes);
            holder.label.setText(item.labelRes);

            int accentColor;
            try {
                accentColor = Color.parseColor(accentColorHex);
            } catch (IllegalArgumentException e) {
                accentColor = ContextCompat.getColor(ctx, R.color.md_theme_primary);
            }

            boolean selected = item.key.equals(selectedKey);
            if (selected) {
                holder.root.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accentColor, 48)));
                holder.image.setImageTintList(ColorStateList.valueOf(accentColor));
                holder.label.setTextColor(accentColor);
            } else {
                int surfaceVar = ContextCompat.getColor(ctx, R.color.md_theme_surfaceVariant);
                int onSurface = ContextCompat.getColor(ctx, R.color.md_theme_onSurface);
                holder.root.setBackgroundTintList(ColorStateList.valueOf(surfaceVar));
                holder.image.setImageTintList(ColorStateList.valueOf(onSurface));
                holder.label.setTextColor(ContextCompat.getColor(ctx, R.color.md_theme_onSurfaceVariant));
            }
            holder.root.setOnClickListener(v -> clickListener.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class IconVH extends RecyclerView.ViewHolder {
            final LinearLayout root;
            final ImageView image;
            final TextView label;

            IconVH(@NonNull View itemView) {
                super(itemView);
                root = itemView.findViewById(R.id.iconChoiceRoot);
                image = itemView.findViewById(R.id.iconChoiceImage);
                label = itemView.findViewById(R.id.iconChoiceLabel);
            }
        }
    }
}
