package com.example.myapplication.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.annotation.SuppressLint;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/** Centralized motion, transition, and tactile feedback helpers for the admin UI. */
public final class UiMotion {
    public enum TransitionType {
        NONE,
        FADE,
        TAB_NEXT,
        TAB_PREV,
        PUSH,
        POP
    }

    private static final Interpolator FAST_OUT_SLOW_IN = new FastOutSlowInInterpolator();
    private static final Interpolator DECELERATE = new DecelerateInterpolator(1.5f);

    private UiMotion() { }

    /**
     * Animates a newly added page view entering a container according to the navigation direction.
     */
    public static void animatePageEnter(View page, TransitionType type) {
        if (page == null || type == null || type == TransitionType.NONE) return;
        page.animate().cancel();
        float density = page.getResources().getDisplayMetrics().density;
        switch (type) {
            case FADE:
                page.setAlpha(0f);
                page.setTranslationX(0f);
                page.setTranslationY(8f * density);
                page.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(220)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start();
                break;
            case TAB_NEXT:
                page.setAlpha(0f);
                page.setTranslationX(22f * density);
                page.setTranslationY(0f);
                page.animate()
                        .alpha(1f)
                        .translationX(0f)
                        .setDuration(220)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start();
                break;
            case TAB_PREV:
                page.setAlpha(0f);
                page.setTranslationX(-22f * density);
                page.setTranslationY(0f);
                page.animate()
                        .alpha(1f)
                        .translationX(0f)
                        .setDuration(220)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start();
                break;
            case PUSH:
                page.setAlpha(0f);
                page.setTranslationX(36f * density);
                page.setTranslationY(0f);
                page.animate()
                        .alpha(1f)
                        .translationX(0f)
                        .setDuration(240)
                        .setInterpolator(DECELERATE)
                        .start();
                break;
            case POP:
                page.setAlpha(0f);
                page.setTranslationX(-26f * density);
                page.setTranslationY(0f);
                page.animate()
                        .alpha(1f)
                        .translationX(0f)
                        .setDuration(220)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start();
                break;
        }
    }

    /**
     * Animates a smooth layout change (expand/collapse, show/hide, resize) inside a container.
     */
    public static void beginDelayedTransition(ViewGroup container) {
        beginDelayedTransition(container, 220);
    }

    public static void beginDelayedTransition(ViewGroup container, long durationMs) {
        if (container == null || !container.isLaidOut()) return;
        AutoTransition transition = new AutoTransition();
        transition.setDuration(durationMs);
        transition.setInterpolator(FAST_OUT_SLOW_IN);
        TransitionManager.beginDelayedTransition(container, transition);
    }

    /**
     * Smoothly reveals or hides a view with fade + subtle scale instead of snapping abruptly.
     */
    public static void setVisibleAnimated(View view, boolean visible) {
        if (view == null) return;
        boolean currentlyVisible = view.getVisibility() == View.VISIBLE;
        if (visible && currentlyVisible && view.getAlpha() >= 0.99f) return;
        if (!visible && !currentlyVisible) return;

        view.animate().cancel();
        if (visible) {
            view.setVisibility(View.VISIBLE);
            view.setAlpha(0f);
            view.setScaleX(0.92f);
            view.setScaleY(0.92f);
            view.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180)
                    .setInterpolator(DECELERATE)
                    .setListener(null)
                    .start();
        } else {
            view.animate()
                    .alpha(0f)
                    .scaleX(0.92f)
                    .scaleY(0.92f)
                    .setDuration(150)
                    .setInterpolator(FAST_OUT_SLOW_IN)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            view.setVisibility(View.GONE);
                            view.setAlpha(1f);
                            view.setScaleX(1f);
                            view.setScaleY(1f);
                        }
                    })
                    .start();
        }
    }

    /**
     * Applies a subtle staggered fade + slide-up entrance to items inside a LinearLayout container.
     */
    public static void animateChildrenStaggered(ViewGroup container, int maxAnimated) {
        if (container == null) return;
        float offset = 6f * container.getResources().getDisplayMetrics().density;
        int count = Math.min(container.getChildCount(), maxAnimated);
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            child.animate().cancel();
            child.setAlpha(0f);
            child.setTranslationY(offset);
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(i * 18L)
                    .setDuration(190)
                    .setInterpolator(DECELERATE)
                    .start();
        }
    }

    /**
     * Subtle pop animation for newly selected tabs or chips.
     */
    public static void pulseSelection(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.setScaleX(0.97f);
        view.setScaleY(0.97f);
        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160)
                .setInterpolator(FAST_OUT_SLOW_IN)
                .start();
    }

    /**
     * Attaches tactile scale-down press feedback without overriding the view's OnClickListener.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressFeedback(View view) {
        attachPressFeedback(view, 0.97f);
    }

    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressFeedback(View view, float pressedScale) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            if (!v.isEnabled() || !v.isClickable()) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate()
                        .scaleX(pressedScale)
                        .scaleY(pressedScale)
                        .setDuration(90)
                        .setInterpolator(DECELERATE)
                        .start();
            } else if (action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                v.animate().cancel();
                v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start();
            }
            return false;
        });
    }
}
