package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.R;

/** Shared dialog conventions for admin forms and confirmations. */
final class AdminDialogs {
    interface ChoiceListener { void onChoice(int index); }
    interface ActionConfirmListener { void onConfirm(String input); }

    private AdminDialogs() { }

    static void showActionDialog(Activity activity,
                                 String eyebrow,
                                 String title,
                                 String message,
                                 String inputLabel,
                                 String inputHint,
                                 String emptyInputError,
                                 String negativeLabel,
                                 String positiveLabel,
                                 boolean destructive,
                                 ActionConfirmListener listener) {
        int accentColor = destructive ? Color.rgb(160, 54, 48) : OrderUi.COFFEE;
        int badgeBg = destructive ? Color.rgb(252, 226, 224) : Color.rgb(243, 232, 216);

        LinearLayout container = OrderUi.column(activity);
        container.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        if (eyebrow != null && !eyebrow.trim().isEmpty()) {
            TextView badge = OrderUi.text(activity, eyebrow.trim(), 10, accentColor, true);
            badge.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                    OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
            badge.setBackground(OrderUi.shape(badgeBg, OrderUi.dp(activity, 10)));
            container.addView(badge, OrderUi.params(-2, -2));
        }

        TextView titleView = OrderUi.text(activity, title, 19, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        container.addView(titleView, titleParams);

        if (message != null && !message.trim().isEmpty()) {
            TextView messageView = OrderUi.text(activity, message, 13, OrderUi.MUTED, false);
            messageView.setLineSpacing(OrderUi.dp(activity, 3), 1f);
            LinearLayout.LayoutParams msgParams = OrderUi.params(-1, -2);
            msgParams.topMargin = OrderUi.dp(activity, 6);
            container.addView(messageView, msgParams);
        }

        final EditText inputField;
        final TextView errorView;
        if (inputHint != null) {
            LinearLayout inputCard = OrderUi.column(activity);
            inputCard.setBackgroundResource(R.drawable.input_bg);
            inputCard.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 10),
                    OrderUi.dp(activity, 14), OrderUi.dp(activity, 10));
            LinearLayout.LayoutParams cardParams = OrderUi.params(-1, -2);
            cardParams.topMargin = OrderUi.dp(activity, 12);
            container.addView(inputCard, cardParams);

            if (inputLabel != null && !inputLabel.trim().isEmpty()) {
                inputCard.addView(OrderUi.text(activity, inputLabel.trim(), 12, OrderUi.MUTED, true));
            }

            inputField = new EditText(activity);
            inputField.setBackgroundColor(Color.TRANSPARENT);
            inputField.setHint(inputHint);
            inputField.setHintTextColor(Color.rgb(181, 166, 155));
            inputField.setTextColor(OrderUi.INK);
            inputField.setTextSize(14);
            inputField.setSingleLine(false);
            inputField.setMinLines(2);
            inputField.setMaxLines(4);
            inputField.setGravity(Gravity.TOP | Gravity.START);
            inputField.setPadding(0, OrderUi.dp(activity, 4), 0, 0);
            inputField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
            inputCard.addView(inputField, OrderUi.params(-1, -2));

            errorView = OrderUi.text(activity, "", 12, Color.rgb(160, 54, 48), false);
            errorView.setVisibility(View.GONE);
            LinearLayout.LayoutParams errParams = OrderUi.params(-1, -2);
            errParams.topMargin = OrderUi.dp(activity, 6);
            container.addView(errorView, errParams);
        } else {
            inputField = null;
            errorView = null;
        }

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams actionsParams = OrderUi.params(-1, -2);
        actionsParams.topMargin = OrderUi.dp(activity, 18);
        container.addView(actions, actionsParams);

        TextView negativeBtn = OrderUi.text(activity, negativeLabel, 14, OrderUi.INK, true);
        negativeBtn.setGravity(Gravity.CENTER);
        negativeBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        GradientDrawable negBg = new GradientDrawable();
        negBg.setColor(Color.rgb(248, 245, 240));
        negBg.setCornerRadius(OrderUi.dp(activity, 14));
        negBg.setStroke(OrderUi.dp(activity, 1), Color.rgb(230, 221, 212));
        negativeBtn.setBackground(negBg);
        negativeBtn.setClickable(true);
        negativeBtn.setFocusable(true);
        UiMotion.attachPressFeedback(negativeBtn, 0.96f);
        actions.addView(negativeBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView positiveBtn = OrderUi.text(activity, positiveLabel, 14, Color.WHITE, true);
        positiveBtn.setGravity(Gravity.CENTER);
        positiveBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        positiveBtn.setBackground(OrderUi.shape(accentColor, OrderUi.dp(activity, 14)));
        positiveBtn.setClickable(true);
        positiveBtn.setFocusable(true);
        UiMotion.attachPressFeedback(positiveBtn, 0.96f);
        LinearLayout.LayoutParams posParams = new LinearLayout.LayoutParams(0, -2, 1f);
        posParams.leftMargin = OrderUi.dp(activity, 10);
        actions.addView(positiveBtn, posParams);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(container)
                .create();
        dialog.setOnShowListener(ignored -> applyRoundedWindow(activity, dialog));
        negativeBtn.setOnClickListener(v -> dialog.dismiss());
        positiveBtn.setOnClickListener(v -> {
            String value = inputField == null ? null : inputField.getText().toString().trim();
            if (inputField != null && (value == null || value.isEmpty())) {
                if (errorView != null) {
                    errorView.setText(emptyInputError != null ? emptyInputError : "Vui lòng nhập thông tin.");
                    errorView.setVisibility(View.VISIBLE);
                }
                return;
            }
            dialog.dismiss();
            if (listener != null) listener.onConfirm(value);
        });
        dialog.show();
    }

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
