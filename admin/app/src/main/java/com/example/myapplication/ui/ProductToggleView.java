package com.example.myapplication.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.accessibility.AccessibilityNodeInfo;

/** Compact pill switch used by product rows. */
public final class ProductToggleView extends View {
    interface OnCheckedChangeListener {
        void onCheckedChanged(ProductToggleView view, boolean checked);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private boolean checked;
    private float thumbPosition;
    private OnCheckedChangeListener listener;

    public ProductToggleView(Context context) { this(context, null); }

    public ProductToggleView(Context context, AttributeSet attrs) { this(context, attrs, 0); }

    public ProductToggleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setClickable(true);
        setFocusable(true);
        thumbPosition = 0f;
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
        thumbPosition = checked ? 1f : 0f;
        invalidate();
        refreshDrawableState();
    }

    public boolean isChecked() { return checked; }

    @Override public boolean performClick() {
        super.performClick();
        boolean next = !checked;
        checked = next;
        animateThumb(next ? 1f : 0f);
        refreshDrawableState();
        if (listener != null) listener.onCheckedChanged(this, next);
        return true;
    }

    private void animateThumb(float target) {
        ValueAnimator animator = ValueAnimator.ofFloat(thumbPosition, target);
        animator.setDuration(190);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(value -> {
            thumbPosition = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = dp(48);
        int desiredHeight = dp(28);
        setMeasuredDimension(resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = dp(2);
        float radius = (getHeight() - inset * 2f) / 2f;
        track.set(inset, inset, getWidth() - inset, getHeight() - inset);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(checked ? OrderUi.COFFEE : android.graphics.Color.WHITE);
        canvas.drawRoundRect(track, radius, radius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.3f));
        paint.setColor(OrderUi.COFFEE);
        canvas.drawRoundRect(track, radius, radius, paint);

        float thumbRadius = Math.max(dp(3), radius - dp(3));
        float left = inset + radius;
        float right = getWidth() - inset - radius;
        float centerX = left + (right - left) * thumbPosition;
        float centerY = getHeight() / 2f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(checked ? android.graphics.Color.WHITE : OrderUi.COFFEE);
        canvas.drawCircle(centerX, centerY, thumbRadius, paint);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
