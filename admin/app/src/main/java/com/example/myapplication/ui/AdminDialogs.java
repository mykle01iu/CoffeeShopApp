package com.example.myapplication.ui;

import android.app.Activity;
import android.view.View;
import androidx.appcompat.app.AlertDialog;

/** Shared dialog conventions for admin forms and confirmations. */
final class AdminDialogs {
    interface ChoiceListener { void onChoice(int index); }

    private AdminDialogs() { }

    static AlertDialog form(Activity activity, String title, View content, String submitLabel) {
        return new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(content)
                .setNegativeButton("Hủy", null)
                .setPositiveButton(submitLabel, null)
                .create();
    }

    static void setSaving(AlertDialog dialog, String submitLabel, boolean saving) {
        android.widget.Button submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        submit.setEnabled(!saving);
        if (saving) submit.setText("Đang lưu…");
        else submit.setText(submitLabel);
    }

    static void confirmDelete(Activity activity, String title, String message, Runnable onDelete) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> onDelete.run())
                .show();
    }

    static void choose(Activity activity, String title, String[] choices, ChoiceListener listener) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setItems(choices, (dialog, which) -> listener.onChoice(which))
                .setNegativeButton("Đóng", null)
                .show();
    }
}
