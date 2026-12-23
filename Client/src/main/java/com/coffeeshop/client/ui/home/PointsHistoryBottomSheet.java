package com.coffeeshop.client.ui.home;

import android.content.Context;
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
import com.coffeeshop.client.loyalty.LoyaltyStore;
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

        renderMembershipHeader(view);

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
        syncBeansHistoryFromServer();
    }

    private void renderMembershipHeader(View view) {
        if (view == null || !isAdded()) return;
        LoyaltyStore store = LoyaltyStore.getInstance();
        int totalBeans = store.getBeansBalance();
        MemberTier currentTier = store.getCurrentTier();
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
        pointsProgressBar.setProgress(Math.round(store.getTierProgress() * 100));
        if (nextTier == null) {
            tierHintText.setText(R.string.more_bloomed_max);
        } else {
            int remaining = store.getBeansToNext();
            tierHintText.setText(getString(R.string.points_beans_to_next_format,
                    formatNumber(remaining), nextTier.displayName));
        }
    }

    private void syncBeansHistoryFromServer() {
        if (getContext() == null) return;
        if (!com.coffeeshop.client.data.session.SessionManager.isLoggedIn(requireContext())
                || !com.coffeeshop.client.ui.common.NetworkUtils.isOnline(requireContext())) {
            return;
        }
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(requireContext(), () -> {
            if (isAdded() && getActivity() != null && getView() != null) {
                getActivity().runOnUiThread(() -> {
                    renderMembershipHeader(getView());
                    if (getActivity() instanceof HomeActivity) {
                        ((HomeActivity) getActivity()).refreshLoyaltyViews();
                    }
                });
            }
        });
        refreshHistoryInBackground(requireContext(), () -> {
            if (isAdded()) {
                selectFilter(currentFilter);
            }
        });
    }

    public static void refreshHistoryInBackground(Context context) {
        refreshHistoryInBackground(context, null);
    }

    public static void refreshHistoryInBackground(Context context, Runnable onDone) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        if (!com.coffeeshop.client.data.session.SessionManager.isLoggedIn(app)
                || !com.coffeeshop.client.ui.common.NetworkUtils.isOnline(app)) {
            return;
        }
        com.coffeeshop.client.data.remote.ApiClient.get(app)
                .getBeansHistory(0, 30)
                .enqueue(new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto>>() {
                    @Override
                    public void onResponse(
                            retrofit2.Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto>> call,
                            retrofit2.Response<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto>> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().content == null) {
                            return;
                        }
                        List<PointTransaction> mapped = new ArrayList<>();
                        int idx = 1;
                        for (com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto dto : response.body().content) {
                            if (dto == null) continue;
                            String title = localizeBeanNote(dto);
                            int amt = dto.amount != null ? dto.amount : 0;
                            String date = formatIsoDate(dto.createdAt);
                            mapped.add(new PointTransaction(dto.id != null ? dto.id.intValue() : idx++, title, amt, date));
                        }
                        PointsRepository.replaceTransactions(mapped);
                        if (onDone != null) onDone.run();
                    }

                    @Override
                    public void onFailure(
                            retrofit2.Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto>> call,
                            Throwable t) { }
                });
    }

    private static String localizeBeanNote(com.coffeeshop.client.data.remote.dto.MembershipDtos.BeanHistoryItemDto dto) {
        String note = dto.note == null ? "" : dto.note.trim();
        String lower = note.toLowerCase(Locale.ROOT);
        String orderSuffix = (dto.orderId != null && dto.orderId > 0)
                ? " (" + com.coffeeshop.client.model.OrderMapper.formatOrderId(dto.orderId) + ")"
                : "";
        if (lower.contains("full refund") || lower.contains("refund")) {
            return "Thu hồi Hạt Mộc do hoàn tiền đơn hàng" + orderSuffix;
        }
        if (lower.contains("order review") || lower.contains("valid order review") || lower.contains("first valid review")) {
            return "Thưởng Hạt Mộc khi đánh giá đơn hàng" + orderSuffix;
        }
        if (lower.startsWith("earned on completed")) {
            return "Tích Hạt Mộc từ đơn hàng thành công" + orderSuffix;
        }
        if (lower.startsWith("redeemed") || lower.contains("redeem voucher")) {
            return "Đổi Hạt Mộc lấy voucher";
        }
        if (lower.startsWith("reversed") || lower.startsWith("revoked")) {
            return "Thu hồi Hạt Mộc" + orderSuffix;
        }
        if (lower.contains("expired") || lower.contains("expire")) {
            return "Hạt Mộc hết hạn";
        }
        if (lower.startsWith("admin") || lower.startsWith("manual") || lower.contains("adjust")) {
            return "Điều chỉnh Hạt Mộc từ quản trị" + orderSuffix;
        }
        if (!note.isEmpty()) {
            return orderSuffix.isEmpty() || note.contains("#") ? note : (note + orderSuffix);
        }
        String type = dto.type == null ? "" : dto.type.trim().toUpperCase(Locale.ROOT);
        switch (type) {
            case "EARN": return "Tích Hạt Mộc từ đơn hàng thành công" + orderSuffix;
            case "REDEEM": return "Đổi Hạt Mộc lấy voucher";
            case "EXPIRE": return "Hạt Mộc hết hạn";
            case "ADJUST": return "Điều chỉnh Hạt Mộc từ quản trị" + orderSuffix;
            case "REVOKE": return "Thu hồi Hạt Mộc do hoàn tiền đơn hàng" + orderSuffix;
            default: return "Giao dịch Hạt Mộc" + orderSuffix;
        }
    }

    private static String formatIsoDate(String iso) {
        if (iso != null && iso.length() >= 10) {
            String[] p = iso.substring(0, 10).split("-");
            if (p.length == 3) return p[2] + "/" + p[1] + "/" + p[0];
        }
        return "";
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
