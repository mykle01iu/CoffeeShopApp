package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

/** Shared dialog conventions for admin forms and confirmations. */
final class AdminDialogs {
    interface ChoiceListener { void onChoice(int index); }

    private AdminDialogs() { }

    static AlertDialog form(Activity activity, String title, View content, String submitLabel) {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(content)
                .setNegativeButton("Hủy", null)
                .setPositiveButton(submitLabel, null)
                .create();
        styleDialog(activity, dialog, OrderUi.COFFEE, OrderUi.MUTED);
        return dialog;
    }

    static void setSaving(AlertDialog dialog, String submitLabel, boolean saving) {
        android.widget.Button submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        submit.setEnabled(!saving);
        if (saving) submit.setText("Đang lưu…");
        else submit.setText(submitLabel);
    }

    static void confirmDelete(Activity activity, String title, String message, Runnable onDelete) {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, which) -> onDelete.run())
                .create();
        styleDialog(activity, dialog, Color.rgb(160, 54, 48), OrderUi.MUTED);
        dialog.show();
    }

    static void choose(Activity activity, String title, String[] choices, ChoiceListener listener) {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setItems(choices, (d, which) -> listener.onChoice(which))
                .setNegativeButton("Đóng", null)
                .create();
        styleDialog(activity, dialog, OrderUi.COFFEE, OrderUi.COFFEE);
        dialog.show();
    }

    static void applyRoundedWindow(Activity activity, AlertDialog dialog) {
        if (dialog.getWindow() == null) return;
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(OrderUi.dp(activity, 24));
        background.setStroke(OrderUi.dp(activity, 1), Color.rgb(236, 226, 216));
        dialog.getWindow().setBackgroundDrawable(background);

        View decor = dialog.getWindow().getDecorView();
        decor.setAlpha(0f);
        decor.setScaleX(0.94f);
        decor.setScaleY(0.94f);
        decor.setTranslationY(OrderUi.dp(activity, 14));
        decor.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(240)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    private static void styleDialog(Activity activity, AlertDialog dialog,
                                    int positiveColor, int negativeColor) {
        dialog.setOnShowListener(ignored -> {
            applyRoundedWindow(activity, dialog);
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positive != null) positive.setTextColor(positiveColor);
            android.widget.Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (negative != null) negative.setTextColor(negativeColor);
            android.widget.Button neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (neutral != null) neutral.setTextColor(OrderUi.COFFEE);
        });
    }
}
