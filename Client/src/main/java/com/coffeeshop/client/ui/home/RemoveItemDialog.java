package com.coffeeshop.client.ui.home;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;

/** Hộp thoại xác nhận xoá món khỏi giỏ hàng (kiểu X1, tone nâu be). */
public class RemoveItemDialog extends DialogFragment {

    public interface OnConfirmListener {
        void onConfirm();
    }

    private static final String ARG_NAME = "item_name";
    private static final String ARG_OPTIONS = "item_options";
    private static final String ARG_IMAGE = "item_image";

    private OnConfirmListener listener;

    public static RemoveItemDialog newInstance(String itemName, String optionsSummary,
                                               int imageRes, OnConfirmListener listener) {
        RemoveItemDialog dialog = new RemoveItemDialog();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, itemName == null ? "" : itemName);
        args.putString(ARG_OPTIONS, optionsSummary == null ? "" : optionsSummary);
        args.putInt(ARG_IMAGE, imageRes);
        dialog.setArguments(args);
        dialog.listener = listener;
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_remove_item, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);
        setCancelable(true);

        Bundle args = getArguments();
        String name = args != null ? args.getString(ARG_NAME, "") : "";
        String options = args != null ? args.getString(ARG_OPTIONS, "") : "";
        int imageRes = args != null ? args.getInt(ARG_IMAGE, 0) : 0;

        View imgBox = view.findViewById(R.id.removeItemImgBox);
        imgBox.setClipToOutline(true);

        ImageView img = view.findViewById(R.id.removeItemImg);
        if (imageRes != 0) {
            img.setImageResource(imageRes);
            img.clearColorFilter();
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setPadding(0, 0, 0, 0);
        } else {
            int pad = dp(requireContext(), 16);
            img.setPadding(pad, pad, pad, pad);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setImageResource(R.drawable.ic_nav_cup_line);
            img.setColorFilter(ContextCompat.getColor(requireContext(), R.color.mm_brown_accent));
        }

        TextView titleView = view.findViewById(R.id.removeItemTitle);
        titleView.setText(getString(R.string.remove_item_title, name));

        TextView optionsView = view.findViewById(R.id.removeItemOptions);
        if (options.trim().isEmpty()) {
            optionsView.setVisibility(View.GONE);
        } else {
            optionsView.setVisibility(View.VISIBLE);
            optionsView.setText(options);
        }

        view.findViewById(R.id.removeItemKeepBtn).setOnClickListener(v -> dismiss());
        view.findViewById(R.id.removeItemConfirmBtn).setOnClickListener(v -> {
            dismissAllowingStateLoss();
            if (listener != null) listener.onConfirm();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null) {
            dialog.setCanceledOnTouchOutside(true);
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                window.setDimAmount(0.45f);
                int screenWidth = getResources().getDisplayMetrics().widthPixels;
                int margin = dp(requireContext(), 48);
                int maxWidth = dp(requireContext(), 340);
                int width = Math.min(maxWidth, Math.max(dp(requireContext(), 260), screenWidth - margin));
                window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }
    }

    private static int dp(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }
}
