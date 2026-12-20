package com.coffeeshop.client.ui.common;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

public final class SystemInsets {
    private SystemInsets() { }

    public static void apply(Activity activity) {
        if (Build.VERSION.SDK_INT < 35) return;
        View root = activity.findViewById(android.R.id.content);
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = windowInsets.getInsets(WindowInsets.Type.systemBars());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = windowInsets.getSystemWindowInsetLeft();
                top = windowInsets.getSystemWindowInsetTop();
                right = windowInsets.getSystemWindowInsetRight();
                bottom = windowInsets.getSystemWindowInsetBottom();
            }
            view.setPadding(initialLeft + left, initialTop + top,
                    initialRight + right, initialBottom + bottom);
            return windowInsets;
        });
        root.requestApplyInsets();
    }

    public static void applyTopMargin(View view) {
        if (view == null || !(view.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams)) return;
        int initialTop = ((android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams()).topMargin;
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? insets.getInsets(WindowInsets.Type.statusBars()).top
                    : insets.getSystemWindowInsetTop();
            android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.topMargin = initialTop + top;
            v.setLayoutParams(lp);
            return insets;
        });
        view.requestApplyInsets();
    }

    public static void applyBottomImeMargin(View view) {
        if (view == null || !(view.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams)) return;
        int initialBottom = ((android.view.ViewGroup.MarginLayoutParams) view.getLayoutParams()).bottomMargin;
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets ime = insets.getInsets(WindowInsets.Type.ime() | WindowInsets.Type.navigationBars());
                bottom = ime.bottom;
            } else {
                bottom = insets.getSystemWindowInsetBottom();
            }
            android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = initialBottom + bottom;
            v.setLayoutParams(lp);
            return insets;
        });
        view.requestApplyInsets();
    }
}
