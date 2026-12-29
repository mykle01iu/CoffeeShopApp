package com.example.myapplication.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;

import java.util.WeakHashMap;

/**
 * Persistent four-section navigation shell and smooth page-transition host
 * for authenticated admin screens.
 */
public final class AdminTabBar {
    public static final int OVERVIEW = 0;
    public static final int ORDERS = 1;
    public static final int MENU = 2;
    public static final int MORE = 3;

    private static final String[] LABELS = {"Tổng quan", "Đơn hàng", "Menu", "Khác"};
    private static final int[] ICON_RES = {
            R.drawable.ic_tab_overview,
            R.drawable.ic_tab_orders,
            R.drawable.ic_tab_menu,
            R.drawable.ic_tab_more
    };
    private static final Object SHELL_TAG = new Object();
    private static final WeakHashMap<Activity, UiMotion.TransitionType> NEXT_TRANSITION = new WeakHashMap<>();

    private AdminTabBar() { }

    public static void setNextTransition(Activity activity, UiMotion.TransitionType type) {
        if (activity == null) return;
        NEXT_TRANSITION.put(activity, type == null ? UiMotion.TransitionType.FADE : type);
    }

    private static UiMotion.TransitionType consumeTransition(Activity activity, UiMotion.TransitionType fallback) {
        UiMotion.TransitionType queued = NEXT_TRANSITION.remove(activity);
        return queued != null ? queued : fallback;
    }

    public static void setContent(Activity activity, int layoutResId) {
        setContent(activity, layoutResId, null);
    }

    public static void setContent(Activity activity, int layoutResId, UiMotion.TransitionType explicitTransition) {
        FrameLayout content = activity.findViewById(android.R.id.content);
        ViewGroup parent = getPageContainer(content);
        View view = LayoutInflater.from(activity).inflate(layoutResId, parent != null ? parent : content, false);
        setContent(activity, view, explicitTransition);
    }

    public static void setContent(Activity activity, View page) {
        setContent(activity, page, null);
    }

    public static void setContent(Activity activity, View page, UiMotion.TransitionType explicitTransition) {
        if (activity == null || page == null) return;
        FrameLayout content = activity.findViewById(android.R.id.content);
        if (content == null) {
            activity.setContentView(page);
            return;
        }
        UiMotion.TransitionType transition = explicitTransition != null
                ? explicitTransition
                : consumeTransition(activity, UiMotion.TransitionType.FADE);

        FrameLayout pageContainer = getPageContainer(content);
        if (pageContainer != null) {
            swapPage(pageContainer, page, transition);
            return;
        }
        swapPage(content, page, transition);
    }

    /** Clears the authenticated shell (used when returning to Login/Splash). */
    public static void setUnauthenticatedContent(Activity activity, int layoutResId,
                                                 UiMotion.TransitionType transition) {
        FrameLayout content = activity.findViewById(android.R.id.content);
        View view = LayoutInflater.from(activity).inflate(layoutResId, content, false);
        setUnauthenticatedContent(activity, view, transition);
    }

    public static void setUnauthenticatedContent(Activity activity, View page,
                                                 UiMotion.TransitionType transition) {
        if (activity == null || page == null) return;
        NEXT_TRANSITION.remove(activity);
        FrameLayout content = activity.findViewById(android.R.id.content);
        if (content == null) {
            activity.setContentView(page);
            return;
        }
        swapPage(content, page, transition == null ? UiMotion.TransitionType.FADE : transition);
    }

    private static void swapPage(FrameLayout container, View newPage, UiMotion.TransitionType transition) {
        if (newPage.getParent() instanceof ViewGroup) {
            ((ViewGroup) newPage.getParent()).removeView(newPage);
        }
        View previous = container.getChildCount() > 0 ? container.getChildAt(container.getChildCount() - 1) : null;
        if (previous == newPage) return;

        container.addView(newPage, new FrameLayout.LayoutParams(-1, -1));
        UiMotion.animatePageEnter(newPage, transition);

        if (previous != null) {
            if (transition == null || transition == UiMotion.TransitionType.NONE) {
                container.removeView(previous);
            } else {
                previous.animate().cancel();
                float density = container.getResources().getDisplayMetrics().density;
                float exitDx = 0f;
                if (transition == UiMotion.TransitionType.TAB_NEXT) exitDx = -14f * density;
                else if (transition == UiMotion.TransitionType.TAB_PREV) exitDx = 14f * density;
                else if (transition == UiMotion.TransitionType.PUSH) exitDx = -18f * density;
                else if (transition == UiMotion.TransitionType.POP) exitDx = 24f * density;
                previous.animate()
                        .alpha(0f)
                        .translationX(exitDx)
                        .setDuration(180)
                        .setListener(new AnimatorListenerAdapter() {
                            @Override public void onAnimationEnd(Animator animation) {
                                container.removeView(previous);
                            }
                        })
                        .start();
            }
        }
    }

    private static FrameLayout getPageContainer(FrameLayout content) {
        if (content == null || content.getChildCount() == 0) return null;
        View root = content.getChildAt(0);
        if (root instanceof ShellLayout && root.getTag() == SHELL_TAG) {
            return ((ShellLayout) root).pageContainer;
        }
        return null;
    }

    public static void install(Activity activity, Navigator navigator, int selected) {
        FrameLayout content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;
        View first = content.getChildAt(0);

        ShellLayout shell;
        if (first instanceof ShellLayout && first.getTag() == SHELL_TAG) {
            shell = (ShellLayout) first;
        } else {
            View page = first;
            content.removeView(page);

            shell = new ShellLayout(activity);
            shell.setTag(SHELL_TAG);
            shell.setOrientation(LinearLayout.VERTICAL);
            OrderUi.applyBackground(shell);
            content.addView(shell, new FrameLayout.LayoutParams(-1, -1));
            shell.pageContainer.addView(page, new FrameLayout.LayoutParams(-1, -1));
            shell.addView(shell.pageContainer, new LinearLayout.LayoutParams(-1, 0, 1));
            shell.addView(shell.tabs, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 68)));
        }

        shell.bindTabs(activity, navigator, selected);
    }

    private static void scrollPageToTop(View root) {
        if (root instanceof ScrollView) {
            ((ScrollView) root).smoothScrollTo(0, 0);
            return;
        }
        if (root instanceof RecyclerView) {
            ((RecyclerView) root).smoothScrollToPosition(0);
            return;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                scrollPageToTop(group.getChildAt(i));
            }
        }
    }

    private static final class ShellLayout extends LinearLayout {
        final FrameLayout pageContainer;
        final LinearLayout tabs;
        final LinearLayout[] items = new LinearLayout[LABELS.length];
        final ImageView[] icons = new ImageView[LABELS.length];
        final TextView[] labels = new TextView[LABELS.length];
        int currentSelected = -1;

        ShellLayout(Activity activity) {
            super(activity);
            pageContainer = new FrameLayout(activity);

            tabs = new LinearLayout(activity);
            tabs.setGravity(Gravity.CENTER_VERTICAL);
            tabs.setPadding(OrderUi.dp(activity, 8), OrderUi.dp(activity, 7),
                    OrderUi.dp(activity, 8), OrderUi.dp(activity, 7));
            GradientDrawable barBackground = new GradientDrawable();
            barBackground.setColor(Color.WHITE);
            float topRadius = OrderUi.dp(activity, 12);
            barBackground.setCornerRadii(new float[]{topRadius, topRadius, topRadius, topRadius,
                    0, 0, 0, 0});
            barBackground.setStroke(OrderUi.dp(activity, 1), Color.rgb(236, 226, 216));
            tabs.setBackground(barBackground);
            tabs.setElevation(OrderUi.dp(activity, 6));

            for (int i = 0; i < LABELS.length; i++) {
                LinearLayout item = new LinearLayout(activity);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER);
                item.setPadding(0, OrderUi.dp(activity, 4), 0, OrderUi.dp(activity, 4));
                item.setClickable(true);
                item.setFocusable(true);
                UiMotion.attachPressFeedback(item, 0.93f);

                ImageView icon = new ImageView(activity);
                icon.setImageResource(ICON_RES[i]);
                icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                item.addView(icon, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 23)));

                TextView label = new TextView(activity);
                label.setText(LABELS[i]);
                label.setTextSize(11);
                label.setGravity(Gravity.CENTER);
                item.addView(label, new LinearLayout.LayoutParams(-1, -2));

                LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0, -1, 1);
                itemParams.setMargins(OrderUi.dp(activity, 2), 0, OrderUi.dp(activity, 2), 0);
                tabs.addView(item, itemParams);

                items[i] = item;
                icons[i] = icon;
                labels[i] = label;
            }
        }

        void bindTabs(Activity activity, Navigator navigator, int selected) {
            boolean changed = currentSelected != selected;
            currentSelected = selected;
            for (int i = 0; i < LABELS.length; i++) {
                final int index = i;
                boolean isSelected = i == selected;
                items[i].setBackground(isSelected
                        ? OrderUi.shape(Color.rgb(248, 241, 234), OrderUi.dp(activity, 14))
                        : null);
                icons[i].setColorFilter(isSelected ? OrderUi.COFFEE : OrderUi.MUTED);
                labels[i].setTypeface(Typeface.DEFAULT, isSelected ? Typeface.BOLD : Typeface.NORMAL);
                labels[i].setTextColor(isSelected ? OrderUi.COFFEE : OrderUi.MUTED);

                if (isSelected && changed) {
                    UiMotion.pulseSelection(items[i]);
                }

                items[i].setOnClickListener(v -> {
                    if (index == currentSelected && isAtTabRoot(activity, index)) {
                        if (pageContainer.getChildCount() > 0) {
                            scrollPageToTop(pageContainer.getChildAt(pageContainer.getChildCount() - 1));
                        }
                        UiMotion.pulseSelection(items[index]);
                        return;
                    }
                    if (index == OVERVIEW) navigator.showDashboard();
                    else if (index == ORDERS) navigator.showOrders();
                    else if (index == MENU) navigator.showCategories();
                    else navigator.showMore();
                });
            }
        }

        private boolean isAtTabRoot(Activity activity, int tabIndex) {
            if (tabIndex == OVERVIEW) return activity.findViewById(R.id.dashboard_screen) != null;
            if (tabIndex == MENU) return activity.findViewById(R.id.products_list) != null
                    && activity.findViewById(R.id.back_products) != null
                    && activity.findViewById(R.id.back_products).getVisibility() == View.GONE;
            if (tabIndex == MORE) return activity.findViewById(R.id.more_screen_root) != null;
            if (tabIndex == ORDERS) return activity.findViewById(R.id.orders_screen_root) != null;
            return false;
        }
    }
}
