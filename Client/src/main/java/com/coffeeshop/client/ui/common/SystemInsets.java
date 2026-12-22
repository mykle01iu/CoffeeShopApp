package com.coffeeshop.client.ui.common;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public final class SystemInsets {
    private SystemInsets() { }

    /** Bật edge-to-edge với status bar trong suốt, icon tối và chừa inset hệ thống cho root. */
    public static void applyEdgeToEdge(Activity activity) {
        if (activity == null) return;
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        activity.getWindow().setStatusBarColor(Color.TRANSPARENT);
        new WindowInsetsControllerCompat(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);
        View root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            androidx.core.graphics.Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            androidx.core.graphics.Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = Math.max(bars.bottom, ime.bottom);
            view.setPadding(initialLeft + bars.left, initialTop + bars.top,
                    initialRight + bars.right, initialBottom + bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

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
                Insets ime = windowInsets.getInsets(WindowInsets.Type.ime());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = Math.max(bars.bottom, ime.bottom);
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

    /**
     * Đẩy nội dung ScrollView/NestedScrollView lên trên bàn phím ở màn edge-to-edge
     * và tự cuộn ô đang nhập (kèm nút phía dưới) vào vùng nhìn thấy.
     */
    public static void applyScrollImePadding(ViewGroup scrollView) {
        if (scrollView == null) return;
        scrollView.setClipToPadding(false);
        int baseLeft = scrollView.getPaddingLeft();
        int baseTop = scrollView.getPaddingTop();
        int baseRight = scrollView.getPaddingRight();
        int baseBottom = scrollView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(scrollView, (v, insets) -> {
            androidx.core.graphics.Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            androidx.core.graphics.Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = Math.max(nav.bottom, ime.bottom);
            v.setPadding(baseLeft, baseTop, baseRight, baseBottom + bottom);
            if (ime.bottom > 0) {
                v.post(() -> scrollFocusedIntoView(scrollView));
                v.postDelayed(() -> scrollFocusedIntoView(scrollView), 80);
            }
            return insets;
        });
        scrollView.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (newFocus != null) {
                WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(scrollView);
                if (rootInsets != null && rootInsets.isVisible(WindowInsetsCompat.Type.ime())) {
                    scrollView.post(() -> scrollFocusedIntoView(scrollView));
                }
            }
        });
        ViewCompat.requestApplyInsets(scrollView);
    }

    private static void scrollFocusedIntoView(ViewGroup scrollView) {
        View focused = scrollView.findFocus();
        if (focused == null) return;
        Rect rect = new Rect(0, 0, focused.getWidth(), focused.getHeight());
        int extraBottom = Math.round(96f * scrollView.getResources().getDisplayMetrics().density);
        rect.bottom += extraBottom;
        try {
            scrollView.offsetDescendantRectToMyCoords(focused, rect);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        int visibleHeight = scrollView.getHeight() - scrollView.getPaddingTop() - scrollView.getPaddingBottom();
        if (visibleHeight <= 0) return;
        int visibleTop = scrollView.getScrollY() + scrollView.getPaddingTop();
        int visibleBottom = visibleTop + visibleHeight;
        int dy = 0;
        if (rect.bottom > visibleBottom) {
            dy = rect.bottom - visibleBottom;
        } else if (rect.top < visibleTop) {
            dy = rect.top - visibleTop;
        }
        if (dy != 0) {
            if (scrollView instanceof android.widget.ScrollView) {
                ((android.widget.ScrollView) scrollView).smoothScrollBy(0, dy);
            } else if (scrollView instanceof androidx.core.widget.NestedScrollView) {
                ((androidx.core.widget.NestedScrollView) scrollView).smoothScrollBy(0, dy);
            } else {
                scrollView.scrollBy(0, dy);
            }
        }
    }

    /** Cấu hình BottomSheetDialog có ô nhập liệu: adjustResize + mở rộng toàn phần khi hiện. */
    public static void configureBottomSheetForKeyboard(BottomSheetDialog dialog) {
        if (dialog == null) return;
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundResource(android.R.color.transparent);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
    }
}
