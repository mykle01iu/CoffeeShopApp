package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.PointsRepository;
import com.coffeeshop.client.loyalty.DemoLoyaltyRepository;
import com.coffeeshop.client.loyalty.MemberTier;
import com.coffeeshop.client.model.PointTransaction;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PointsHistoryBottomSheet extends BottomSheetDialogFragment {

    private int currentFilter = 0; // 0: All, 1: Received, 2: Used
    private TextView chipAll, chipReceived, chipUsed;
    private RecyclerView recyclerView;
    private View emptyView;
    private TransactionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_points_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        TextView titleText = view.findViewById(R.id.pointsHistoryTitle);
        if (titleText != null && getContext() != null) {
            titleText.setTypeface(FontUtils.lora(getContext(), 600));
        }

        int totalBeans = DemoLoyaltyRepository.getInstance().getBeansBalance();
        MemberTier currentTier = MemberTier.tierOf(totalBeans);
        MemberTier nextTier = currentTier.nextTier();

        TextView pointsTotalText = view.findViewById(R.id.sheetPointsTotalText);
        TextView tierChip = view.findViewById(R.id.sheetTierChip);
        ProgressBar pointsProgressBar = view.findViewById(R.id.sheetPointsProgressBar);
        TextView tierHintText = view.findViewById(R.id.sheetTierHintText);

        pointsTotalText.setText(getString(R.string.points_beans_total_format, formatNumber(totalBeans)));
        tierChip.setText(currentTier.titleWithEmoji());
        tierChip.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), TierActivity.class));
            dismiss();
        });
        pointsProgressBar.setMax(100);
        pointsProgressBar.setProgress(Math.round(MemberTier.progress(totalBeans) * 100));
        if (nextTier == null) {
            tierHintText.setText(R.string.more_bloomed_max);
        } else {
            int remaining = MemberTier.pointsToNext(totalBeans);
            tierHintText.setText(getString(R.string.points_beans_to_next_format,
                    formatNumber(remaining), nextTier.displayName));
        }

        chipAll = view.findViewById(R.id.chipAll);
        chipReceived = view.findViewById(R.id.chipReceived);
        chipUsed = view.findViewById(R.id.chipUsed);

        recyclerView = view.findViewById(R.id.pointsRecyclerView);
        emptyView = view.findViewById(R.id.pointsEmptyView);

        adapter = new TransactionAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        chipAll.setOnClickListener(v -> selectFilter(0));
        chipReceived.setOnClickListener(v -> selectFilter(1));
        chipUsed.setOnClickListener(v -> selectFilter(2));

        View btnRedeem = view.findViewById(R.id.btnRedeemGift);
        View btnClose = view.findViewById(R.id.btnCloseSheet);

        btnRedeem.setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openDeals(true);
            }
            dismiss();
        });
        btnClose.setOnClickListener(v -> dismiss());

        selectFilter(0);
    }

    private static String formatNumber(int value) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(Math.max(0, value));
    }

    private void selectFilter(int filterType) {
        currentFilter = filterType;
        updateChipStyles();
        List<PointTransaction> list = PointsRepository.getFilteredTransactions(filterType);
        if (list.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.submit(list);
        }
    }

    private void updateChipStyles() {
        if (getContext() == null) return;
        updateChip(chipAll, currentFilter == 0);
        updateChip(chipReceived, currentFilter == 1);
        updateChip(chipUsed, currentFilter == 2);
    }

    private void updateChip(TextView chip, boolean isSelected) {
        if (chip == null || getContext() == null) return;
        chip.setBackgroundResource(isSelected ? R.drawable.bg_brown_grad_round : R.drawable.bg_brown_soft_round);
        chip.setTextColor(ContextCompat.getColor(requireContext(),
                isSelected ? R.color.mm_brown_card : R.color.mm_brown_sub));
    }

    private static class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.Holder> {
        private final List<PointTransaction> items = new ArrayList<>();

        void submit(List<PointTransaction> transactions) {
            items.clear();
            if (transactions != null) items.addAll(transactions);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_point_transaction, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            PointTransaction item = items.get(position);
            h.title.setText(item.title);
            h.date.setText(item.date);

            if (item.points > 0) {
                h.points.setText("+" + item.points);
                h.points.setTextColor(androidx.core.content.ContextCompat.getColor(h.points.getContext(), R.color.coffee_success));
                h.icon.setImageResource(R.drawable.ic_arrow_up_right);
                h.icon.setColorFilter(androidx.core.content.ContextCompat.getColor(h.icon.getContext(), R.color.coffee_success));
            } else {
                h.points.setText(String.valueOf(item.points));
                h.points.setTextColor(androidx.core.content.ContextCompat.getColor(h.points.getContext(), R.color.coffee_error));
                h.icon.setImageResource(R.drawable.ic_arrow_back);
                h.icon.setColorFilter(androidx.core.content.ContextCompat.getColor(h.icon.getContext(), R.color.coffee_error));
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView title, date, points;
            final ImageView icon;

            Holder(View v) {
                super(v);
                title = v.findViewById(R.id.transactionTitle);
                date = v.findViewById(R.id.transactionDate);
                points = v.findViewById(R.id.transactionPoints);
                icon = v.findViewById(R.id.transactionIcon);
            }
        }
    }
}
