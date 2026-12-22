package com.coffeeshop.client.ui.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.common.FontUtils;

/** Hộp thoại xác nhận đăng xuất (tone nâu be, kiểu L3). */
public class LogoutDialog extends DialogFragment {

    private boolean loggingOut = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_logout, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);
        setCancelable(true);

        ImageView cupIcon = view.findViewById(R.id.logoutCupIcon);
        TextView confirmBtn = view.findViewById(R.id.logoutConfirmBtn);
        TextView stayBtn = view.findViewById(R.id.logoutStayBtn);

        playWaveAnimation(cupIcon);

        stayBtn.setOnClickListener(v -> {
            if (!loggingOut) dismiss();
        });

        confirmBtn.setOnClickListener(v -> {
            if (loggingOut) return;
            loggingOut = true;
            setCancelable(false);
            confirmBtn.setEnabled(false);
            stayBtn.setEnabled(false);
            confirmBtn.setText(R.string.logout_dialog_loading);

            Context appCtx = requireContext().getApplicationContext();
            try {
                AuthRepository.logout(appCtx);
            } catch (Exception ignored) {
                // Luôn xoá phiên và về màn Đăng nhập ngay cả khi lỗi mạng/ngoại lệ.
            } finally {
                Activity host = getActivity();
                dismissAllowingStateLoss();
                Intent intent = new Intent(appCtx, EmailLoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                appCtx.startActivity(intent);
                if (host != null && !host.isFinishing()) {
                    host.finish();
                }
            }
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
                int margin = dp(48);
                int maxWidth = dp(340);
                int width = Math.min(maxWidth, Math.max(dp(260), screenWidth - margin));
                window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }
    }

    private void playWaveAnimation(ImageView cupIcon) {
        if (cupIcon == null || isReducedMotionEnabled()) return;
        cupIcon.post(() -> {
            cupIcon.setPivotX(cupIcon.getWidth() * 0.5f);
            cupIcon.setPivotY(cupIcon.getHeight() * 0.8f);
            ObjectAnimator anim = ObjectAnimator.ofFloat(
                    cupIcon, View.ROTATION, 0f, 12f, -12f, 12f, -12f, 0f);
            anim.setDuration(600);
            anim.start();
        });
    }

    private boolean isReducedMotionEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) {
            return true;
        }
        Context ctx = getContext();
        if (ctx == null) return false;
        float scale = Settings.Global.getFloat(
                ctx.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        return scale == 0f;
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
