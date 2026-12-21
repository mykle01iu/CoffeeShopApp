package com.coffeeshop.client.ui.common;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.coffeeshop.client.R;

import java.lang.ref.WeakReference;

/** Thông báo nổi kiểu S1 (nâu chuyển màu) thay thế Snackbar/Toast mặc định. */
public final class MmToast {
    public static final long DEFAULT_DURATION_MS = 3500L;

    private static WeakReference<View> currentToastRef = new WeakReference<>(null);
    private static WeakReference<ObjectAnimator> currentProgressAnimRef = new WeakReference<>(null);

    private MmToast() {
    }

    public static void show(@Nullable Activity activity, @NonNull String title) {
        show(activity, title, null, R.drawable.ic_nav_voucher_line, null, null, DEFAULT_DURATION_MS);
    }

    public static void show(@Nullable Activity activity,
                            @NonNull String title,
                            @Nullable String subtitle) {
        show(activity, title, subtitle, R.drawable.ic_nav_voucher_line, null, null, DEFAULT_DURATION_MS);
    }

    public static void show(@Nullable Activity activity,
                            @NonNull String title,
                            @Nullable String subtitle,
                            @DrawableRes int iconRes,
                            @Nullable String actionText,
                            @Nullable Runnable onAction) {
        show(activity, title, subtitle, iconRes, actionText, onAction, DEFAULT_DURATION_MS);
    }

    public static void show(@Nullable Activity activity,
                            @NonNull String title,
                            @Nullable String subtitle,
                            @DrawableRes int iconRes,
                            @Nullable String actionText,
                            @Nullable Runnable onAction,
                            long durationMs) {
        showInternal(activity, title, subtitle, iconRes, actionText, onAction, durationMs, false);
    }

    public static void showError(@Nullable Activity activity,
                                 @NonNull String title,
                                 @Nullable String subtitle) {
        showInternal(activity, title, subtitle, R.drawable.ic_toast_error, null, null, DEFAULT_DURATION_MS, true);
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void showInternal(@Nullable Activity activity,
                                     @NonNull String title,
                                     @Nullable String subtitle,
                                     @DrawableRes int iconRes,
                                     @Nullable String actionText,
                                     @Nullable Runnable onAction,
                                     long durationMs,
                                     boolean isError) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        ViewGroup root = activity.findViewById(android.R.id.content);
        if (root == null) return;

        dismissCurrentImmediate();

        View card = LayoutInflater.from(activity).inflate(R.layout.layout_mm_toast, root, false);
        FontUtils.applyInter(card);
        card.setClipToOutline(true);
        card.setBackgroundResource(isError ? R.drawable.bg_mm_toast_error : R.drawable.bg_mm_toast);

        ImageView iconView = card.findViewById(R.id.mmToastIcon);
        iconView.setImageResource(iconRes != 0 ? iconRes
                : (isError ? R.drawable.ic_toast_error : R.drawable.ic_nav_voucher_line));

        TextView titleView = card.findViewById(R.id.mmToastTitle);
        titleView.setText(title);

        TextView subtitleView = card.findViewById(R.id.mmToastSubtitle);
        if (subtitle != null && !subtitle.trim().isEmpty()) {
            subtitleView.setText(subtitle);
            subtitleView.setVisibility(View.VISIBLE);
        } else {
            subtitleView.setVisibility(View.GONE);
        }

        TextView actionBtn = card.findViewById(R.id.mmToastAction);
        if (actionText != null && !actionText.trim().isEmpty()) {
            actionBtn.setText(actionText);
            actionBtn.setVisibility(View.VISIBLE);
        } else {
            actionBtn.setVisibility(View.GONE);
        }

        int marginH = dp(activity, 14);
        int marginBottom = computeBottomMargin(activity, root);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        lp.leftMargin = marginH;
        lp.rightMargin = marginH;
        lp.bottomMargin = marginBottom;
        root.addView(card, lp);

        currentToastRef = new WeakReference<>(card);

        // Hiệu ứng hiện: trượt lên 24dp + mờ dần vào + nảy nhẹ (280ms)
        card.setTranslationY(dp(activity, 24));
        card.setAlpha(0f);
        card.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(280L)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();

        String announcement = (subtitle != null && !subtitle.trim().isEmpty())
                ? title + ". " + subtitle
                : title;
        card.announceForAccessibility(announcement);

        View progressView = card.findViewById(R.id.mmToastProgress);
        progressView.setPivotX(0f);
        long safeDuration = Math.max(1200L, durationMs);
        ObjectAnimator progressAnim = ObjectAnimator.ofFloat(progressView, View.SCALE_X, 1f, 0f);
        progressAnim.setDuration(safeDuration);
        progressAnim.setInterpolator(new LinearInterpolator());
        final boolean[] dismissed = {false};
        progressAnim.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled && !dismissed[0]) {
                    dismissed[0] = true;
                    dismissAnimated(card, 0f);
                }
            }
        });
        currentProgressAnimRef = new WeakReference<>(progressAnim);
        progressAnim.start();

        actionBtn.setOnClickListener(v -> {
            if (dismissed[0]) return;
            dismissed[0] = true;
            progressAnim.cancel();
            if (onAction != null) {
                onAction.run();
            }
            dismissAnimated(card, 0f);
        });

        final int touchSlop = ViewConfiguration.get(activity).getScaledTouchSlop();
        final float[] downX = {0f};
        final boolean[] dragging = {false};
        card.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX[0] = event.getRawX();
                    dragging[0] = false;
                    if (progressAnim.isRunning()) {
                        progressAnim.pause();
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downX[0];
                    if (Math.abs(dx) > touchSlop) {
                        dragging[0] = true;
                    }
                    if (dragging[0]) {
                        card.setTranslationX(dx);
                        int w = Math.max(1, card.getWidth());
                        card.setAlpha(Math.max(0.2f, 1f - Math.abs(dx) / (w * 0.65f)));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float totalDx = event.getRawX() - downX[0];
                    int w = Math.max(1, card.getWidth());
                    if (dragging[0] && Math.abs(totalDx) > w * 0.28f) {
                        dismissed[0] = true;
                        progressAnim.cancel();
                        dismissAnimated(card, totalDx > 0 ? w : -w);
                    } else {
                        card.animate().translationX(0f).alpha(1f).setDuration(150L).start();
                        if (progressAnim.isPaused()) {
                            progressAnim.resume();
                        }
                    }
                    return true;
                default:
                    return false;
            }
        });
    }

    private static int computeBottomMargin(@NonNull Activity activity, @NonNull ViewGroup root) {
        int rootH = root.getHeight();
        int maxBarOffset = 0;
        if (rootH > 0) {
            int[] barIds = new int[]{
                    R.id.homeBottomNavBar,
                    R.id.homeQrButton,
                    R.id.orderCartBar
            };
            for (int id : barIds) {
                View bar = activity.findViewById(id);
                if (bar != null && bar.getVisibility() == View.VISIBLE && bar.getHeight() > 0) {
                    int[] loc = new int[2];
                    int[] rootLoc = new int[2];
                    bar.getLocationOnScreen(loc);
                    root.getLocationOnScreen(rootLoc);
                    int barTopInRoot = loc[1] - rootLoc[1];
                    int offsetFromBottom = rootH - barTopInRoot;
                    if (offsetFromBottom > maxBarOffset) {
                        maxBarOffset = offsetFromBottom;
                    }
                }
            }
        }
        if (maxBarOffset > 0) {
            return maxBarOffset + dp(activity, 14);
        }
        int sysBottom = 0;
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(root);
        if (insets != null) {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            sysBottom = nav.bottom;
        }
        return dp(activity, 16) + sysBottom;
    }

    private static void dismissAnimated(@NonNull View card, float targetX) {
        card.animate()
                .translationX(targetX)
                .translationY(targetX == 0f ? dp(card.getContext(), 12) : 0f)
                .alpha(0f)
                .setDuration(180L)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        removeFromParent(card);
                    }
                })
                .start();
    }

    private static void dismissCurrentImmediate() {
        ObjectAnimator oldAnim = currentProgressAnimRef.get();
        if (oldAnim != null) {
            oldAnim.cancel();
        }
        View old = currentToastRef.get();
        if (old != null) {
            old.animate().cancel();
            removeFromParent(old);
        }
        currentToastRef = new WeakReference<>(null);
        currentProgressAnimRef = new WeakReference<>(null);
    }

    private static void removeFromParent(@NonNull View view) {
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
    }

    private static int dp(android.content.Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }
}
