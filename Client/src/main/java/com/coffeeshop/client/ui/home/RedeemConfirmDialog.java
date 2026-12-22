package com.coffeeshop.client.ui.home;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.coffeeshop.client.R;
import com.coffeeshop.client.loyalty.DealItem;
import com.coffeeshop.client.loyalty.VoucherVisual;
import com.coffeeshop.client.ui.common.FontUtils;

import java.text.NumberFormat;
import java.util.Locale;

/** Hộp thoại xác nhận đổi Hạt Mộc lấy ưu đãi (tone nâu be). */
public class RedeemConfirmDialog extends DialogFragment {
    private static final String ARG_TITLE = "title";
    private static final String ARG_BIG = "big";
    private static final String ARG_SMALL = "small";
    private static final String ARG_KIND = "kind";
    private static final String ARG_INDEX = "index";
    private static final String ARG_COST = "cost";
    private static final String ARG_BALANCE = "balance";

    public interface OnRedeemConfirmListener {
        /** Thực hiện đổi voucher; trả về true nếu thành công. */
        boolean onConfirmRedeem();
    }

    public interface ResultCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface OnAsyncRedeemListener {
        void onConfirmRedeem(ResultCallback callback);
    }

    private OnRedeemConfirmListener listener;
    private OnAsyncRedeemListener asyncListener;
    private boolean inFlight = false;
    private View cancelBtn;
    private View confirmBtn;
    private View confirmProgress;
    private TextView confirmLabel;
    private TextView errorText;

    public static RedeemConfirmDialog newInstance(@NonNull DealItem item, int positionIndex, int currentBalance) {
        RedeemConfirmDialog dialog = new RedeemConfirmDialog();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, item.title);
        args.putString(ARG_BIG, item.leftValue);
        args.putString(ARG_SMALL, item.leftUnit);
        args.putString(ARG_KIND, item.kind != null ? item.kind.name() : VoucherVisual.Kind.UNKNOWN.name());
        args.putInt(ARG_INDEX, positionIndex);
        args.putInt(ARG_COST, item.beanCost);
        args.putInt(ARG_BALANCE, currentBalance);
        dialog.setArguments(args);
        return dialog;
    }

    public void setOnRedeemConfirmListener(@Nullable OnRedeemConfirmListener listener) {
        this.listener = listener;
    }

    public void setOnAsyncRedeemListener(@Nullable OnAsyncRedeemListener listener) {
        this.asyncListener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCancelable(true);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_redeem_confirm, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        Bundle args = getArguments() != null ? getArguments() : Bundle.EMPTY;
        String title = args.getString(ARG_TITLE, "");
        String big = args.getString(ARG_BIG, "");
        String small = args.getString(ARG_SMALL, "");
        VoucherVisual.Kind kind = VoucherVisual.Kind.UNKNOWN;
        try {
            kind = VoucherVisual.Kind.valueOf(args.getString(ARG_KIND, VoucherVisual.Kind.UNKNOWN.name()));
        } catch (IllegalArgumentException ignored) {
        }
        int idx = args.getInt(ARG_INDEX, 0);
        int cost = args.getInt(ARG_COST, 0);
        int balance = args.getInt(ARG_BALANCE, 0);
        int remaining = Math.max(0, balance - cost);

        VoucherVisual.Shade shade = VoucherVisual.shadeFor(kind, idx);
        int voucherAccent = ContextCompat.getColor(requireContext(), shade.textColorRes);

        View voucherBox = view.findViewById(R.id.redeemVoucherBox);
        voucherBox.setClipToOutline(true);
        view.findViewById(R.id.redeemVoucherLeft).setBackgroundResource(shade.bgDrawableRes);
        ((TextView) view.findViewById(R.id.redeemVoucherBig)).setText(big);
        ((TextView) view.findViewById(R.id.redeemVoucherSmall)).setText(small);
        ((TextView) view.findViewById(R.id.redeemVoucherTitle)).setText(title);

        ((TextView) view.findViewById(R.id.redeemCurrentBeans)).setText(formatNumber(balance));
        TextView costTv = view.findViewById(R.id.redeemCostBeans);
        costTv.setText(getString(R.string.redeem_cost_format, formatNumber(cost)));
        costTv.setTextColor(voucherAccent);
        ((TextView) view.findViewById(R.id.redeemRemainingBeans)).setText(formatNumber(remaining));

        errorText = view.findViewById(R.id.redeemErrorText);
        cancelBtn = view.findViewById(R.id.redeemCancelBtn);
        confirmBtn = view.findViewById(R.id.redeemConfirmBtn);
        confirmProgress = view.findViewById(R.id.redeemConfirmProgress);
        confirmLabel = view.findViewById(R.id.redeemConfirmLabel);

        cancelBtn.setOnClickListener(v -> {
            if (!inFlight) {
                dismissAllowingStateLoss();
            }
        });
        confirmBtn.setOnClickListener(v -> onConfirmClicked());
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog == null || dialog.getWindow() == null) return;
        Window window = dialog.getWindow();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int width = Math.min(dp(340), dm.widthPixels - dp(48));
        window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.dimAmount = 0.45f;
        lp.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
        window.setAttributes(lp);
    }

    private void onConfirmClicked() {
        if (inFlight) return;
        inFlight = true;
        errorText.setVisibility(View.GONE);
        confirmBtn.setEnabled(false);
        confirmBtn.setAlpha(0.75f);
        cancelBtn.setEnabled(false);
        confirmProgress.setVisibility(View.VISIBLE);
        confirmLabel.setText(R.string.redeem_btn_loading);

        if (asyncListener != null) {
            asyncListener.onConfirmRedeem(new ResultCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    dismissAllowingStateLoss();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    resetConfirmError(message);
                }
            });
            return;
        }

        boolean ok = listener != null && listener.onConfirmRedeem();
        if (ok) {
            dismissAllowingStateLoss();
        } else {
            resetConfirmError(getString(R.string.redeem_error_failed));
        }
    }

    private void resetConfirmError(String message) {
        inFlight = false;
        confirmBtn.setEnabled(true);
        confirmBtn.setAlpha(1f);
        cancelBtn.setEnabled(true);
        confirmProgress.setVisibility(View.GONE);
        confirmLabel.setText(R.string.redeem_btn_confirm);
        errorText.setText(message != null && !message.isEmpty() ? message : getString(R.string.redeem_error_failed));
        errorText.setVisibility(View.VISIBLE);
    }

    private static String formatNumber(int value) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(Math.max(0, value));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
