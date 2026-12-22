package com.coffeeshop.client.ui.home;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.VoucherRepository;
import com.coffeeshop.client.loyalty.VoucherVisual;
import com.coffeeshop.client.model.Voucher;
import com.coffeeshop.client.model.VoucherStatus;
import com.coffeeshop.client.model.VoucherType;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

/** Tấm trượt chọn hoặc nhập mã voucher (tone nâu be). */
public class VoucherPickerBottomSheet extends BottomSheetDialogFragment {

    public interface OnVoucherSelectedListener {
        void onVoucherSelected(Voucher voucher);
    }

    private final int subtotal;
    private final OnVoucherSelectedListener listener;

    private EditText voucherInput;
    private TextView voucherError;
    private RecyclerView recyclerView;
    private View emptyView;

    public VoucherPickerBottomSheet(int subtotal, OnVoucherSelectedListener listener) {
        this.subtotal = subtotal;
        this.listener = listener;
    }

    @NonNull
    @Override
    public android.app.Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                (com.google.android.material.bottomsheet.BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        com.coffeeshop.client.ui.common.SystemInsets.configureBottomSheetForKeyboard(dialog);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_voucher_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        voucherInput = view.findViewById(R.id.pickerVoucherInput);
        voucherError = view.findViewById(R.id.pickerVoucherError);
        recyclerView = view.findViewById(R.id.pickerRecyclerView);
        emptyView = view.findViewById(R.id.pickerEmptyView);

        View btnApply = view.findViewById(R.id.btnPickerApply);
        btnApply.setOnClickListener(v -> applyTypedCode());

        List<Voucher> activeVouchers = VoucherRepository.getVouchersByStatus(VoucherStatus.ACTIVE);
        PickerAdapter adapter = new PickerAdapter(activeVouchers, subtotal, requireContext(), voucher -> {
            if (listener != null) listener.onVoucherSelected(voucher);
            dismiss();
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        if (activeVouchers.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        }

        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(requireContext(), () -> {
            if (!isAdded()) return;
            List<Voucher> refreshed = VoucherRepository.getVouchersByStatus(VoucherStatus.ACTIVE);
            adapter.submitList(refreshed);
            if (refreshed.isEmpty()) {
                recyclerView.setVisibility(View.GONE);
                emptyView.setVisibility(View.VISIBLE);
            } else {
                recyclerView.setVisibility(View.VISIBLE);
                emptyView.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        View view = getView();
        if (view != null && view.getParent() instanceof View) {
            ((View) view.getParent()).setBackgroundColor(Color.TRANSPARENT);
        }
    }

    private void applyTypedCode() {
        String code = voucherInput.getText().toString().trim();
        if (code.isEmpty()) {
            voucherError.setText(R.string.voucher_enter_code_error);
            voucherError.setVisibility(View.VISIBLE);
            return;
        }

        Voucher existing = VoucherRepository.getVoucherByCode(code);
        if (existing != null && existing.status == VoucherStatus.ACTIVE) {
            String validationError = VoucherRepository.validate(getContext(), code, subtotal);
            if (validationError != null) {
                voucherError.setText(validationError);
                voucherError.setVisibility(View.VISIBLE);
            } else {
                voucherError.setVisibility(View.GONE);
                if (listener != null) listener.onVoucherSelected(existing);
                dismiss();
            }
            return;
        }

        voucherError.setVisibility(View.GONE);
        View btnApply = getView() != null ? getView().findViewById(R.id.btnPickerApply) : null;
        if (btnApply != null) btnApply.setEnabled(false);
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.claimVoucher(
                requireContext(),
                code,
                new com.coffeeshop.client.loyalty.RemoteLoyaltySync.VoucherActionCallback() {
                    @Override
                    public void onSuccess(com.coffeeshop.client.loyalty.DealItem item) {
                        if (!isAdded()) return;
                        if (btnApply != null) btnApply.setEnabled(true);
                        Voucher claimed = VoucherRepository.getVoucherByCode(code);
                        if (claimed == null) {
                            voucherError.setText(R.string.deals_code_invalid);
                            voucherError.setVisibility(View.VISIBLE);
                            return;
                        }
                        String validationError = VoucherRepository.validate(getContext(), claimed.code, subtotal);
                        if (validationError != null) {
                            voucherError.setText(validationError);
                            voucherError.setVisibility(View.VISIBLE);
                            return;
                        }
                        voucherError.setVisibility(View.GONE);
                        if (listener != null) listener.onVoucherSelected(claimed);
                        dismiss();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        if (btnApply != null) btnApply.setEnabled(true);
                        voucherError.setText(message != null && !message.isEmpty()
                                ? message : getString(R.string.deals_code_invalid));
                        voucherError.setVisibility(View.VISIBLE);
                    }
                });
    }

    private static class PickerAdapter extends RecyclerView.Adapter<PickerAdapter.Holder> {
        interface OnSelect { void onSelect(Voucher v); }

        private final List<Voucher> items = new ArrayList<>();
        private final int subtotal;
        private final Context context;
        private final OnSelect listener;

        PickerAdapter(List<Voucher> vouchers, int subtotal, Context context, OnSelect listener) {
            if (vouchers != null) this.items.addAll(vouchers);
            this.subtotal = subtotal;
            this.context = context;
            this.listener = listener;
        }

        void submitList(List<Voucher> vouchers) {
            items.clear();
            if (vouchers != null) items.addAll(vouchers);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_deal_voucher, parent, false);
            FontUtils.applyInter(view);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Voucher v = items.get(position);
            VoucherVisual.Kind kind = kindFor(v.type);
            VoucherVisual.Shade shade = VoucherVisual.shadeFor(kind, position);
            h.leftPanel.setBackgroundResource(shade.bgDrawableRes);

            if (kind == VoucherVisual.Kind.FREESHIP) {
                h.leftIcon.setVisibility(View.VISIBLE);
                h.leftValue.setVisibility(View.GONE);
                h.leftUnit.setText("FREESHIP");
            } else if (kind == VoucherVisual.Kind.PERCENT) {
                h.leftIcon.setVisibility(View.GONE);
                h.leftValue.setVisibility(View.VISIBLE);
                h.leftValue.setText(v.value + "%");
                h.leftUnit.setText("GIẢM");
            } else {
                h.leftIcon.setVisibility(View.GONE);
                h.leftValue.setVisibility(View.VISIBLE);
                h.leftValue.setText(v.value >= 1000 ? (v.value / 1000) + "K" : String.valueOf(v.value));
                h.leftUnit.setText("VNĐ");
            }

            h.title.setText(v.title);
            if (v.code != null && !v.code.isEmpty()) {
                h.badge.setVisibility(View.VISIBLE);
                h.badge.setText(v.code);
            } else {
                h.badge.setVisibility(View.GONE);
            }

            String errorMsg = VoucherRepository.validate(context, v.code, subtotal);
            boolean isEligible = (errorMsg == null);

            h.condition.setText(isEligible ? v.condition : errorMsg);
            h.condition.setTextColor(ContextCompat.getColor(
                    context, isEligible ? R.color.mm_brown_sub : R.color.mm_review_error));

            h.beanIcon.setVisibility(View.GONE);
            h.metaText.setText(v.note);
            h.metaText.setTextColor(ContextCompat.getColor(context, R.color.mm_brown_hint));

            int accent = ContextCompat.getColor(context, shade.textColorRes);
            h.actionBtn.setVisibility(View.VISIBLE);
            h.actionBtn.setText(R.string.deals_use_now);
            h.actionBtn.setTextColor(isEligible
                    ? accent
                    : ContextCompat.getColor(context, R.color.mm_brown_hint));
            h.actionBtn.setEnabled(isEligible);
            h.itemView.setAlpha(isEligible ? 1.0f : 0.55f);

            if (isEligible) {
                View.OnClickListener pick = view -> {
                    if (listener != null) listener.onSelect(v);
                };
                h.itemView.setOnClickListener(pick);
                h.actionBtn.setOnClickListener(pick);
            } else {
                h.itemView.setOnClickListener(null);
                h.actionBtn.setOnClickListener(null);
            }
        }

        private static VoucherVisual.Kind kindFor(VoucherType type) {
            if (type == VoucherType.FREESHIP) return VoucherVisual.Kind.FREESHIP;
            if (type == VoucherType.PERCENT) return VoucherVisual.Kind.PERCENT;
            return VoucherVisual.Kind.FIXED;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final View leftPanel;
            final ImageView leftIcon, beanIcon;
            final TextView leftValue, leftUnit, title, badge, condition, metaText, actionBtn;

            Holder(View v) {
                super(v);
                leftPanel = v.findViewById(R.id.dealLeftPanel);
                leftIcon = v.findViewById(R.id.dealLeftIcon);
                leftValue = v.findViewById(R.id.dealLeftValue);
                leftUnit = v.findViewById(R.id.dealLeftUnit);
                title = v.findViewById(R.id.dealTitle);
                badge = v.findViewById(R.id.dealBadge);
                condition = v.findViewById(R.id.dealCondition);
                beanIcon = v.findViewById(R.id.dealBeanIcon);
                metaText = v.findViewById(R.id.dealMetaText);
                actionBtn = v.findViewById(R.id.dealActionBtn);
            }
        }
    }
}
