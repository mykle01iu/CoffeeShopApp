package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.VoucherRepository;
import com.coffeeshop.client.loyalty.DealItem;
import com.coffeeshop.client.loyalty.LoyaltyStore;
import com.coffeeshop.client.loyalty.LoyaltyRepository;
import com.coffeeshop.client.loyalty.VoucherVisual;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/** Màn Ưu đãi: 2 tab (Khả dụng / Đã dùng-hết hạn) + 2 segment (Ưu đãi / Đổi Hạt Mộc). */
public class DealsFragment extends Fragment {
    private final LoyaltyRepository repo = LoyaltyStore.getInstance();

    private boolean showingAvailableTab = true;
    private boolean showingBeansSegment = false;
    private int bottomNavInsetPx = 0;

    private View dealsHeader;
    private View dealsScrollView;
    private TextView tabAvailableText, tabUsedText;
    private View tabAvailableIndicator, tabUsedIndicator;
    private View segmentRow;
    private TextView segVouchersBtn, segBeansBtn;
    private View vouchersPanel, beansPanel, usedPanel;

    private EditText codeInput;
    private TextView codeError;
    private TextView shippingTitle, drinksTitle;
    private LinearLayout shippingList, drinksList, redeemList, usedList;
    private TextView beansBalanceText, emptyUsedText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_deals, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        dealsHeader = view.findViewById(R.id.dealsHeader);
        dealsScrollView = view.findViewById(R.id.dealsScrollView);
        tabAvailableText = view.findViewById(R.id.dealsTabAvailableText);
        tabUsedText = view.findViewById(R.id.dealsTabUsedText);
        tabAvailableIndicator = view.findViewById(R.id.dealsTabAvailableIndicator);
        tabUsedIndicator = view.findViewById(R.id.dealsTabUsedIndicator);
        segmentRow = view.findViewById(R.id.dealsSegmentRow);
        segVouchersBtn = view.findViewById(R.id.dealsSegVouchers);
        segBeansBtn = view.findViewById(R.id.dealsSegBeans);
        vouchersPanel = view.findViewById(R.id.dealsVouchersPanel);
        beansPanel = view.findViewById(R.id.dealsBeansPanel);
        usedPanel = view.findViewById(R.id.dealsUsedPanel);

        codeInput = view.findViewById(R.id.dealsCodeInput);
        codeError = view.findViewById(R.id.dealsCodeError);
        shippingTitle = view.findViewById(R.id.dealsShippingTitle);
        drinksTitle = view.findViewById(R.id.dealsDrinksTitle);
        shippingList = view.findViewById(R.id.dealsShippingList);
        drinksList = view.findViewById(R.id.dealsDrinksList);
        redeemList = view.findViewById(R.id.dealsRedeemList);
        usedList = view.findViewById(R.id.dealsUsedList);
        beansBalanceText = view.findViewById(R.id.dealsBeansBalanceText);
        emptyUsedText = view.findViewById(R.id.dealsEmptyText);

        applyInsets(view);

        view.findViewById(R.id.dealsTabAvailable).setOnClickListener(v -> {
            showingAvailableTab = true;
            render();
        });
        view.findViewById(R.id.dealsTabUsed).setOnClickListener(v -> {
            showingAvailableTab = false;
            render();
        });
        segVouchersBtn.setOnClickListener(v -> {
            showingBeansSegment = false;
            render();
        });
        segBeansBtn.setOnClickListener(v -> {
            showingBeansSegment = true;
            render();
        });
        view.findViewById(R.id.dealsApplyBtn).setOnClickListener(v -> handleApplyPromoCode());
        view.findViewById(R.id.dealsBeansHistoryBtn).setOnClickListener(v ->
                new PointsHistoryBottomSheet().show(getParentFragmentManager(), "PointsHistoryBottomSheet"));

        render();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            render();
            com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(
                    requireContext(), () -> {
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(this::render);
                        }
                    });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(
                requireContext(), () -> {
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(this::render);
                    }
                });
    }

    public void openBeansSegment() {
        showingAvailableTab = true;
        showingBeansSegment = true;
        if (getView() != null) render();
    }

    public void openVouchersAndScrollTo(@Nullable String code) {
        showingAvailableTab = true;
        showingBeansSegment = false;
        if (getView() != null) {
            render();
            if (code != null && dealsScrollView != null) {
                dealsScrollView.post(() -> {
                    View target = findCardByTag(shippingList, code);
                    if (target == null) target = findCardByTag(drinksList, code);
                    if (target != null && dealsScrollView instanceof androidx.core.widget.NestedScrollView) {
                        int[] targetLoc = new int[2];
                        int[] scrollLoc = new int[2];
                        target.getLocationInWindow(targetLoc);
                        dealsScrollView.getLocationInWindow(scrollLoc);
                        int y = dealsScrollView.getScrollY() + (targetLoc[1] - scrollLoc[1]) - dp(12);
                        ((androidx.core.widget.NestedScrollView) dealsScrollView).smoothScrollTo(0, Math.max(0, y));
                    }
                });
            }
        }
    }

    @Nullable
    private static View findCardByTag(@Nullable ViewGroup group, @NonNull String code) {
        if (group == null) return null;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (code.equals(child.getTag())) return child;
        }
        return null;
    }

    public void setBottomNavInsetHeight(int heightPx) {
        bottomNavInsetPx = heightPx;
        if (dealsScrollView != null) {
            int extra = Math.round(20 * getResources().getDisplayMetrics().density);
            dealsScrollView.setPadding(0, 0, 0, Math.max(dp(110), heightPx + extra));
        }
    }

    private void applyInsets(View root) {
        final int pad12 = dp(12);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            dealsHeader.setPadding(0, sys.top + pad12, 0, 0);
            int baseBottom = bottomNavInsetPx > 0 ? bottomNavInsetPx + dp(20) : (dp(110) + sys.bottom);
            dealsScrollView.setPadding(0, 0, 0, baseBottom);
            return insets;
        });
    }

    private void handleApplyPromoCode() {
        String code = codeInput.getText() == null ? "" : codeInput.getText().toString().trim();
        if (code.isEmpty()) {
            codeError.setText(R.string.deals_code_empty);
            codeError.setVisibility(View.VISIBLE);
            return;
        }
        codeError.setVisibility(View.GONE);
        View applyBtn = getView() != null ? getView().findViewById(R.id.dealsApplyBtn) : null;
        if (applyBtn != null) applyBtn.setEnabled(false);
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.claimVoucher(
                requireContext(),
                code,
                new com.coffeeshop.client.loyalty.RemoteLoyaltySync.VoucherActionCallback() {
                    @Override
                    public void onSuccess(DealItem item) {
                        if (!isAdded()) return;
                        if (applyBtn != null) applyBtn.setEnabled(true);
                        codeError.setVisibility(View.GONE);
                        codeInput.setText("");
                        render();
                        String title = item != null ? item.title : code;
                        MmToast.show(getActivity(),
                                getString(R.string.deals_code_added),
                                title,
                                R.drawable.ic_nav_voucher_line,
                                null,
                                null);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        if (applyBtn != null) applyBtn.setEnabled(true);
                        codeError.setText(message != null && !message.isEmpty()
                                ? message : getString(R.string.deals_code_invalid));
                        codeError.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void render() {
        if (getView() == null || !isAdded()) return;

        int accentColor = ContextCompat.getColor(requireContext(), R.color.mm_brown_accent);
        int textColor = ContextCompat.getColor(requireContext(), R.color.mm_brown_text);
        int whiteColor = ContextCompat.getColor(requireContext(), R.color.mm_brown_card);

        tabAvailableText.setTextColor(showingAvailableTab ? accentColor : textColor);
        tabAvailableText.setTypeface(FontUtils.beVietnamPro(requireContext(), showingAvailableTab ? 700 : 600));
        tabAvailableIndicator.setVisibility(showingAvailableTab ? View.VISIBLE : View.INVISIBLE);

        tabUsedText.setTextColor(!showingAvailableTab ? accentColor : textColor);
        tabUsedText.setTypeface(FontUtils.beVietnamPro(requireContext(), !showingAvailableTab ? 700 : 600));
        tabUsedIndicator.setVisibility(!showingAvailableTab ? View.VISIBLE : View.INVISIBLE);

        if (!showingAvailableTab) {
            segmentRow.setVisibility(View.GONE);
            vouchersPanel.setVisibility(View.GONE);
            beansPanel.setVisibility(View.GONE);
            usedPanel.setVisibility(View.VISIBLE);
            renderUsedVouchers();
            return;
        }

        segmentRow.setVisibility(View.VISIBLE);
        usedPanel.setVisibility(View.GONE);

        segVouchersBtn.setBackgroundResource(showingBeansSegment
                ? R.drawable.bg_brown_outline_round : R.drawable.bg_brown_grad_round);
        segVouchersBtn.setTextColor(showingBeansSegment ? accentColor : whiteColor);
        segVouchersBtn.setElevation(showingBeansSegment ? 0f : dp(3));

        segBeansBtn.setBackgroundResource(showingBeansSegment
                ? R.drawable.bg_brown_grad_round : R.drawable.bg_brown_outline_round);
        segBeansBtn.setTextColor(showingBeansSegment ? whiteColor : accentColor);
        segBeansBtn.setElevation(showingBeansSegment ? dp(3) : 0f);

        vouchersPanel.setVisibility(showingBeansSegment ? View.GONE : View.VISIBLE);
        beansPanel.setVisibility(showingBeansSegment ? View.VISIBLE : View.GONE);

        if (showingBeansSegment) {
            renderBeansSegment();
        } else {
            renderAvailableVouchers();
        }
    }

    private void renderAvailableVouchers() {
        shippingList.removeAllViews();
        drinksList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<DealItem> items = repo.getAvailableVouchers();
        int shippingCount = 0;
        int drinksCount = 0;

        for (int i = 0; i < items.size(); i++) {
            DealItem item = items.get(i);
            View card = buildVoucherCard(inflater, item, i, false, 0);
            if (item.shippingGroup) {
                shippingList.addView(card);
                shippingCount++;
            } else {
                drinksList.addView(card);
                drinksCount++;
            }
        }
        shippingTitle.setVisibility(shippingCount > 0 ? View.VISIBLE : View.GONE);
        shippingList.setVisibility(shippingCount > 0 ? View.VISIBLE : View.GONE);
        drinksTitle.setVisibility(drinksCount > 0 ? View.VISIBLE : View.GONE);
        drinksList.setVisibility(drinksCount > 0 ? View.VISIBLE : View.GONE);
        if (items.isEmpty()) {
            drinksList.setVisibility(View.VISIBLE);
            drinksList.addView(buildEmptyMessage("Bạn chưa có voucher nào. Nhập mã hoặc đổi Hạt Mộc để nhận ưu đãi."));
        }
    }

    private void renderBeansSegment() {
        int balance = repo.getBeansBalance();
        beansBalanceText.setText(String.valueOf(balance));
        redeemList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<DealItem> items = repo.getRedeemableVouchers();
        if (items.isEmpty()) {
            redeemList.addView(buildEmptyMessage("Hiện chưa có voucher đổi Hạt Mộc nào."));
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            redeemList.addView(buildVoucherCard(inflater, items.get(i), i, true, balance));
        }
    }

    private TextView buildEmptyMessage(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_hint));
        tv.setTextSize(13f);
        tv.setGravity(android.view.Gravity.CENTER);
        tv.setPadding(dp(16), dp(24), dp(16), dp(24));
        tv.setTypeface(FontUtils.beVietnamPro(requireContext(), 400));
        return tv;
    }

    private void renderUsedVouchers() {
        usedList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<DealItem> items = repo.getUsedOrExpiredVouchers();
        for (int i = 0; i < items.size(); i++) {
            usedList.addView(buildVoucherCard(inflater, items.get(i), i, false, 0));
        }
        emptyUsedText.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private View buildVoucherCard(
            LayoutInflater inflater,
            DealItem item,
            int index,
            boolean redeemMode,
            int currentBalance) {
        View card = inflater.inflate(R.layout.item_deal_voucher, shippingList, false);
        card.setTag(item.code);
        FontUtils.applyInter(card);

        View leftPanel = card.findViewById(R.id.dealLeftPanel);
        ImageView leftIcon = card.findViewById(R.id.dealLeftIcon);
        TextView leftValue = card.findViewById(R.id.dealLeftValue);
        TextView leftUnit = card.findViewById(R.id.dealLeftUnit);
        TextView titleView = card.findViewById(R.id.dealTitle);
        TextView badgeView = card.findViewById(R.id.dealBadge);
        TextView conditionView = card.findViewById(R.id.dealCondition);
        ImageView beanIcon = card.findViewById(R.id.dealBeanIcon);
        TextView metaText = card.findViewById(R.id.dealMetaText);
        TextView actionBtn = card.findViewById(R.id.dealActionBtn);

        VoucherVisual.Shade shade = VoucherVisual.shadeFor(item.kind, index);
        leftPanel.setBackgroundResource(item.usedOrExpired ? R.drawable.bg_voucher_used : shade.bgDrawableRes);

        if (item.kind == VoucherVisual.Kind.FREESHIP) {
            leftIcon.setVisibility(View.VISIBLE);
            leftValue.setVisibility(View.GONE);
        } else {
            leftIcon.setVisibility(View.GONE);
            leftValue.setVisibility(View.VISIBLE);
            leftValue.setText(item.leftValue);
        }
        leftUnit.setText(item.leftUnit);

        titleView.setText(item.title);
        String cond = item.condition == null ? "" : item.condition.trim();
        if (redeemMode && item.expiryDate != null && !item.expiryDate.trim().isEmpty()) {
            cond = cond.isEmpty() ? ("HSD " + item.expiryDate.trim()) : (cond + " · HSD " + item.expiryDate.trim());
        }
        conditionView.setText(cond);
        conditionView.setVisibility(cond.isEmpty() ? View.GONE : View.VISIBLE);

        if (item.badge != null && !item.badge.isEmpty()) {
            badgeView.setVisibility(View.VISIBLE);
            badgeView.setText(item.badge);
        } else {
            badgeView.setVisibility(View.GONE);
        }

        int voucherAccent = ContextCompat.getColor(requireContext(), shade.textColorRes);
        if (item.usedOrExpired) {
            beanIcon.setVisibility(View.GONE);
            metaText.setText(getString(R.string.deals_hsd_format, item.expiryDate));
            metaText.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_hint));
            actionBtn.setVisibility(View.GONE);
            return card;
        }

        if (redeemMode) {
            beanIcon.setVisibility(View.VISIBLE);
            metaText.setText(getString(R.string.deals_bean_cost_format, item.beanCost));
            metaText.setTextColor(voucherAccent);
            metaText.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

            boolean enough = currentBalance >= item.beanCost;
            if (item.eligible && enough) {
                actionBtn.setText(R.string.deals_redeem_now);
                actionBtn.setTextColor(voucherAccent);
                actionBtn.setEnabled(true);
                actionBtn.setClickable(true);
                actionBtn.setOnClickListener(v -> confirmRedeem(item, index));
            } else if (!item.eligible && item.ineligibleReason != null && !item.ineligibleReason.trim().isEmpty()) {
                actionBtn.setText(com.coffeeshop.client.data.remote.ApiErrors.translate(
                        item.ineligibleReason.trim(), "Không đủ điều kiện"));
                actionBtn.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_hint));
                actionBtn.setEnabled(false);
                actionBtn.setClickable(false);
            } else {
                actionBtn.setText(R.string.deals_not_enough_beans);
                actionBtn.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_hint));
                actionBtn.setEnabled(false);
                actionBtn.setClickable(false);
            }
        } else {
            beanIcon.setVisibility(View.GONE);
            String hsd = (item.expiryDate == null || item.expiryDate.trim().isEmpty())
                    ? "Không giới hạn"
                    : getString(R.string.deals_hsd_format, item.expiryDate);
            metaText.setText(hsd);
            metaText.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_hint));
            actionBtn.setVisibility(View.VISIBLE);
            actionBtn.setText(R.string.deals_use_now);
            actionBtn.setTextColor(voucherAccent);
            actionBtn.setOnClickListener(v -> useVoucher(item));
        }
        return card;
    }

    private void confirmRedeem(DealItem item, int positionIndex) {
        int balance = repo.getBeansBalance();
        RedeemConfirmDialog dialog = RedeemConfirmDialog.newInstance(item, positionIndex, balance);
        dialog.setOnAsyncRedeemListener(callback -> {
            if (item.voucherId == null || item.voucherId <= 0) {
                callback.onError(getString(R.string.redeem_error_failed));
                return;
            }
            com.coffeeshop.client.loyalty.RemoteLoyaltySync.redeemVoucher(
                    requireContext(),
                    item.voucherId,
                    new com.coffeeshop.client.loyalty.RemoteLoyaltySync.VoucherActionCallback() {
                        @Override
                        public void onSuccess(DealItem redeemed) {
                            if (!isAdded()) return;
                            callback.onSuccess();
                            render();
                            new com.coffeeshop.client.data.RemoteNotificationRepository(requireContext()).addLocalNotification(
                                    com.coffeeshop.client.model.NotificationType.PROMO,
                                    "Đã đổi " + item.title,
                                    "Voucher đã sẵn sàng trong ví ưu đãi của bạn.",
                                    "deals");
                            int remaining = repo.getBeansBalance();
                            String sub = getString(R.string.mm_toast_redeem_sub_format,
                                    item.beanCost, formatNumber(remaining));
                            MmToast.show(getActivity(),
                                    getString(R.string.deals_redeem_success, item.title),
                                    sub,
                                    R.drawable.ic_nav_voucher_line,
                                    getString(R.string.mm_toast_action_view),
                                    () -> {
                                        if (getActivity() instanceof HomeActivity) {
                                            ((HomeActivity) getActivity()).openDeals(false);
                                        }
                                        openVouchersAndScrollTo(redeemed != null ? redeemed.code : item.code);
                                    });
                        }

                        @Override
                        public void onError(String message) {
                            callback.onError(message);
                        }
                    });
        });
        dialog.show(getParentFragmentManager(), "RedeemConfirmDialog");
    }

    private void useVoucher(DealItem item) {
        VoucherRepository.setSelectedVoucherCode(requireContext(), item.code);
        if (CartRepository.getSelectedItems(requireContext()).isEmpty()) {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openOrder(null);
            }
        } else {
            startActivity(new Intent(requireContext(), CheckoutActivity.class));
        }
    }

    private static String formatNumber(int value) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(Math.max(0, value));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
