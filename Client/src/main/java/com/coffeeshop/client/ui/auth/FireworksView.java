package com.coffeeshop.client.ui.auth;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Hiệu ứng 3 chùm pháo hoa Tết trên vùng ảnh đầu màn đăng ký. */
public class FireworksView extends View {

    private static final long CYCLE_MS = 4500L;
    private static final int RAY_COUNT = 14;

    private static final class Burst {
        final float xRatio;
        final float yRatio;
        final int color;
        final float radiusDp;
        final float offsetPhase;

        Burst(float xRatio, float yRatio, int color, float radiusDp, float offsetPhase) {
            this.xRatio = xRatio;
            this.yRatio = yRatio;
            this.color = color;
            this.radiusDp = radiusDp;
            this.offsetPhase = offsetPhase;
        }
    }

    private static final Burst[] BURSTS = {
            new Burst(0.77f, 0.31f, 0xFFFFD66B, 34f, 0f),
            new Burst(0.54f, 0.53f, 0xFFFF8FA3, 26f, 1.5f / 4.5f),
            new Burst(0.88f, 0.72f, 0xFFFFE9B0, 22f, 3.0f / 4.5f)
    };

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float globalPhase = 0f;

    public FireworksView(Context context) {
        super(context);
        init();
    }

    public FireworksView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FireworksView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeWidth(1.6f * density);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void start() {
        if (isAnimationsDisabled()) {
            stop();
            return;
        }
        if (animator != null && animator.isRunning()) return;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(CYCLE_MS);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            globalPhase = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    public void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (animator == null || !animator.isRunning() || isAnimationsDisabled()) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float dotRadius = 2.2f * density;

        for (Burst burst : BURSTS) {
            float localPhase = (globalPhase + burst.offsetPhase) % 1f;
            if (localPhase < 0.65f) continue;

            float t = (localPhase - 0.65f) / 0.35f; // 0..1 trong 35% cuối chu kỳ
            float scale = t < 0.7f
                    ? 0.1f + (t / 0.7f) * 0.9f
                    : 1.0f + ((t - 0.7f) / 0.3f) * 0.15f;
            float alphaFactor = t < 0.25f
                    ? t / 0.25f
                    : Math.max(0f, 1f - (t - 0.25f) / 0.75f);
            int alpha = Math.round(alphaFactor * 255f);
            if (alpha <= 0) continue;

            float cx = w * burst.xRatio;
            float cy = h * burst.yRatio;
            float outerR = burst.radiusDp * density * scale;
            float innerR = outerR * 0.45f;

            linePaint.setColor(burst.color);
            linePaint.setAlpha(alpha);
            dotPaint.setColor(burst.color);
            dotPaint.setAlpha(alpha);

            for (int i = 0; i < RAY_COUNT; i++) {
                double angle = (2.0 * Math.PI * i) / RAY_COUNT;
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                float x1 = cx + innerR * cos;
                float y1 = cy + innerR * sin;
                float x2 = cx + outerR * cos;
                float y2 = cy + outerR * sin;
                canvas.drawLine(x1, y1, x2, y2, linePaint);
                canvas.drawCircle(x2, y2, dotRadius, dotPaint);
            }
        }
    }

    private boolean isAnimationsDisabled() {
        return Settings.Global.getFloat(
                getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f) == 0f;
    }
}
