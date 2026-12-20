package com.coffeeshop.client.ui.auth;

import android.app.Dialog;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BirthdayWheelSheet extends BottomSheetDialogFragment {
    public static final String REQUEST_KEY = "birthday";
    public static final String EXTRA_DAY = "day";
    public static final String EXTRA_MONTH = "month";
    public static final String EXTRA_YEAR = "year";

    private static final String ARG_DAY = "arg_day";
    private static final String ARG_MONTH = "arg_month";
    private static final String ARG_YEAR = "arg_year";

    private int selectedDay;
    private int selectedMonth;
    private int selectedYear;
    private int minYear;
    private int maxYear;

    private RecyclerView dayRecycler;
    private RecyclerView monthRecycler;
    private RecyclerView yearRecycler;
    private LinearLayoutManager dayLayout;
    private LinearLayoutManager monthLayout;
    private LinearLayoutManager yearLayout;
    private WheelAdapter dayAdapter;

    public static BirthdayWheelSheet newInstance(int day, int month, int year) {
        BirthdayWheelSheet sheet = new BirthdayWheelSheet();
        Bundle args = new Bundle();
        args.putInt(ARG_DAY, day);
        args.putInt(ARG_MONTH, month);
        args.putInt(ARG_YEAR, year);
        sheet.setArguments(args);
        return sheet;
    }

    public static int daysInMonth(int year, int month1Based) {
        switch (month1Based) {
            case 2:
                boolean leap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0);
                return leap ? 29 : 28;
            case 4:
            case 6:
            case 9:
            case 11:
                return 30;
            default:
                return 31;
        }
    }

    @Override
    public int getTheme() {
        return R.style.Theme_Mm_BottomSheetDialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setDimAmount(0.45f);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_birthday_wheel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View root = view.findViewById(R.id.birthdaySheetRoot);
        int baseBottom = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int navBottom = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                    : insets.getSystemWindowInsetBottom();
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + navBottom);
            return insets;
        });
        root.requestApplyInsets();

        ((TextView) view.findViewById(R.id.birthSheetTitle)).setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        ((TextView) view.findViewById(R.id.birthSheetSubtitle)).setTypeface(FontUtils.beVietnamPro(requireContext(), 400));
        Button doneButton = view.findViewById(R.id.birthSheetDoneButton);
        doneButton.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

        Calendar today = Calendar.getInstance();
        maxYear = today.get(Calendar.YEAR);
        minYear = maxYear - 100;

        Bundle source = savedInstanceState != null ? savedInstanceState : getArguments();
        selectedYear = source != null && source.getInt(ARG_YEAR, 0) >= minYear
                ? Math.min(maxYear, source.getInt(ARG_YEAR)) : (maxYear - 18);
        selectedMonth = source != null && source.getInt(ARG_MONTH, 0) >= 1
                ? Math.min(12, source.getInt(ARG_MONTH)) : (today.get(Calendar.MONTH) + 1);
        selectedDay = source != null && source.getInt(ARG_DAY, 0) >= 1
                ? source.getInt(ARG_DAY) : today.get(Calendar.DAY_OF_MONTH);
        clampToTodayAndMonth();

        dayRecycler = view.findViewById(R.id.wheelDayRecycler);
        monthRecycler = view.findViewById(R.id.wheelMonthRecycler);
        yearRecycler = view.findViewById(R.id.wheelYearRecycler);

        dayAdapter = new WheelAdapter(buildDayItems(selectedYear, selectedMonth), pos ->
                dayRecycler.smoothScrollToPosition(pos));
        WheelAdapter monthAdapter = new WheelAdapter(buildMonthItems(), pos ->
                monthRecycler.smoothScrollToPosition(pos));
        WheelAdapter yearAdapter = new WheelAdapter(buildYearItems(), pos ->
                yearRecycler.smoothScrollToPosition(pos));

        dayLayout = setupWheel(dayRecycler, dayAdapter, idx -> {
            selectedDay = idx + 1;
            clampToTodayAndMonth();
        });
        monthLayout = setupWheel(monthRecycler, monthAdapter, idx -> {
            selectedMonth = idx + 1;
            updateDaysAndClamp();
        });
        yearLayout = setupWheel(yearRecycler, yearAdapter, idx -> {
            selectedYear = minYear + idx;
            updateDaysAndClamp();
        });

        scrollToPositions();

        doneButton.setOnClickListener(v -> {
            clampToTodayAndMonth();
            Bundle result = new Bundle();
            result.putInt(EXTRA_DAY, selectedDay);
            result.putInt(EXTRA_MONTH, selectedMonth);
            result.putInt(EXTRA_YEAR, selectedYear);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
            dismiss();
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ARG_DAY, selectedDay);
        outState.putInt(ARG_MONTH, selectedMonth);
        outState.putInt(ARG_YEAR, selectedYear);
    }

    private LinearLayoutManager setupWheel(RecyclerView rv, WheelAdapter adapter, IndexListener listener) {
        LinearLayoutManager lm = new LinearLayoutManager(requireContext(), RecyclerView.VERTICAL, false);
        rv.setLayoutManager(lm);
        rv.setAdapter(adapter);
        LinearSnapHelper snap = new LinearSnapHelper();
        snap.attachToRecyclerView(rv);

        rv.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView recyclerView, @NonNull MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    recyclerView.getParent().requestDisallowInterceptTouchEvent(true);
                }
                return false;
            }
        });

        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            private int lastCenter = -1;

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                int center = applyWheelTransform(recyclerView);
                if (center >= 0 && center != lastCenter) {
                    if (lastCenter >= 0) {
                        recyclerView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }
                    lastCenter = center;
                    if (recyclerView.getContentDescription() != null) {
                        recyclerView.announceForAccessibility(adapter.getItemText(center));
                    }
                }
            }

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View snapped = snap.findSnapView(lm);
                    if (snapped != null) {
                        int pos = lm.getPosition(snapped);
                        if (pos >= 0) {
                            listener.onSelected(pos);
                        }
                    }
                }
            }
        });
        rv.post(() -> applyWheelTransform(rv));
        return lm;
    }

    private int applyWheelTransform(RecyclerView rv) {
        float rvCenterY = rv.getHeight() / 2f;
        if (rvCenterY <= 0f) return -1;
        float rowHeight = 44f * getResources().getDisplayMetrics().density;
        int centerPos = -1;
        float minDist = Float.MAX_VALUE;
        int headingColor = ContextCompat.getColor(requireContext(), R.color.mm_tet_heading);
        int normalColor = ContextCompat.getColor(requireContext(), R.color.mm_text);

        for (int i = 0; i < rv.getChildCount(); i++) {
            View child = rv.getChildAt(i);
            float childCenter = (child.getTop() + child.getBottom()) / 2f;
            float dist = Math.abs(childCenter - rvCenterY);
            float steps = dist / rowHeight;

            if (dist < minDist) {
                minDist = dist;
                centerPos = rv.getChildAdapterPosition(child);
            }

            float scale;
            float alpha;
            TextView tv = (TextView) child;
            if (steps < 0.5f) {
                scale = 1.25f;
                alpha = 1.0f;
                tv.setTextColor(headingColor);
                tv.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
            } else if (steps < 1.5f) {
                scale = 1.0f;
                alpha = 0.55f;
                tv.setTextColor(normalColor);
                tv.setTypeface(FontUtils.beVietnamPro(requireContext(), 500));
            } else {
                scale = 0.875f;
                alpha = 0.30f;
                tv.setTextColor(normalColor);
                tv.setTypeface(FontUtils.beVietnamPro(requireContext(), 400));
            }
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setAlpha(alpha);
        }
        return centerPos;
    }

    private void updateDaysAndClamp() {
        boolean adjustedFuture = clampToTodayAndMonth();
        dayAdapter.setItems(buildDayItems(selectedYear, selectedMonth));
        if (adjustedFuture) {
            scrollToPositions();
        } else {
            dayLayout.scrollToPositionWithOffset(selectedDay - 1, 0);
            dayRecycler.post(() -> applyWheelTransform(dayRecycler));
        }
    }

    private boolean clampToTodayAndMonth() {
        boolean changed = false;
        Calendar today = Calendar.getInstance();
        int curYear = today.get(Calendar.YEAR);
        int curMonth = today.get(Calendar.MONTH) + 1;
        int curDay = today.get(Calendar.DAY_OF_MONTH);
        if (selectedYear > curYear) {
            selectedYear = curYear;
            changed = true;
        }
        if (selectedYear == curYear && selectedMonth > curMonth) {
            selectedMonth = curMonth;
            changed = true;
        }
        int maxD = daysInMonth(selectedYear, selectedMonth);
        if (selectedYear == curYear && selectedMonth == curMonth && maxD > curDay) {
            maxD = curDay;
        }
        if (selectedDay > maxD) {
            selectedDay = maxD;
            changed = true;
        }
        if (selectedDay < 1) {
            selectedDay = 1;
            changed = true;
        }
        return changed;
    }

    private void scrollToPositions() {
        dayLayout.scrollToPositionWithOffset(selectedDay - 1, 0);
        monthLayout.scrollToPositionWithOffset(selectedMonth - 1, 0);
        yearLayout.scrollToPositionWithOffset(selectedYear - minYear, 0);
        dayRecycler.post(() -> applyWheelTransform(dayRecycler));
        monthRecycler.post(() -> applyWheelTransform(monthRecycler));
        yearRecycler.post(() -> applyWheelTransform(yearRecycler));
    }

    private static List<String> buildDayItems(int year, int month) {
        int max = daysInMonth(year, month);
        List<String> list = new ArrayList<>(max);
        for (int d = 1; d <= max; d++) list.add(String.valueOf(d));
        return list;
    }

    private static List<String> buildMonthItems() {
        List<String> list = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++) list.add("Tháng " + m);
        return list;
    }

    private List<String> buildYearItems() {
        int count = maxYear - minYear + 1;
        List<String> list = new ArrayList<>(count);
        for (int y = minYear; y <= maxYear; y++) list.add(String.valueOf(y));
        return list;
    }

    private interface IndexListener {
        void onSelected(int index);
    }

    private static final class WheelAdapter extends RecyclerView.Adapter<WheelAdapter.Holder> {
        private List<String> items;
        private final IndexListener onClick;

        WheelAdapter(List<String> items, IndexListener onClick) {
            this.items = items;
            this.onClick = onClick;
        }

        void setItems(List<String> newItems) {
            this.items = newItems;
            notifyDataSetChanged();
        }

        String getItemText(int pos) {
            return pos >= 0 && pos < items.size() ? items.get(pos) : "";
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_wheel, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            holder.text.setText(items.get(position));
            holder.itemView.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos >= 0 && onClick != null) {
                    onClick.onSelected(pos);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final TextView text;

            Holder(View itemView) {
                super(itemView);
                text = itemView.findViewById(R.id.wheelItemText);
            }
        }
    }
}
