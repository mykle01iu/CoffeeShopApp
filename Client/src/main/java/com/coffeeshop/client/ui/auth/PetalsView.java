package com.coffeeshop.client.ui.auth;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import java.util.Random;

/** Hiệu ứng 14 cánh hoa đào hồng và hoa mai vàng rơi nhẹ toàn màn. */
public class PetalsView extends View {

    private static final int PETAL_COUNT = 14;

    private static final class Petal {
        boolean isApricot;
        float xNorm;
        float yPx;
        float scale;
        float speedPxPerSec;
        float swayPhase;
        float swaySpeed;
        float rotationDeg;
        float rotSpeedDegPerSec;
    }

    private final Petal[] petals = new Petal[PETAL_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path dropPath = new Path();
    private final Random random = new Random();
    private ValueAnimator animator;
    private long lastTickMs = 0L;

    public PetalsView(Context context) {
        super(context);
        init();
    }

    public PetalsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PetalsView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < PETAL_COUNT; i++) {
            Petal p = new Petal();
            p.isApricot = i >= 9; // ~2/3 đào hồng, ~1/3 mai vàng
            p.xNorm = random.nextFloat();
            p.yPx = -1f;
            p.scale = 0.6f + random.nextFloat() * 0.55f;
            p.swayPhase = random.nextFloat() * (float) (2.0 * Math.PI);
            p.swaySpeed = 1.2f + random.nextFloat() * 0.8f;
            p.rotationDeg = random.nextFloat() * 360f;
            float durationSec = 11f + random.nextFloat() * 8f;
            p.rotSpeedDegPerSec = 460f / durationSec;
            petals[i] = p;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h <= 0) return;
        for (Petal p : petals) {
            if (p.yPx < 0f) {
                p.yPx = random.nextFloat() * h;
            }
            float durationSec = 11f + random.nextFloat() * 8f;
            p.speedPxPerSec = h / durationSec;
        }
    }

    public void start() {
        if (isAnimationsDisabled()) {
            stop();
            return;
        }
        if (animator != null && animator.isRunning()) return;
        lastTickMs = SystemClock.uptimeMillis();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - lastTickMs) / 1000f);
            lastTickMs = now;
            advance(dt);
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

    private void advance(float dt) {
        int h = getHeight();
        if (h <= 0) return;
        for (Petal p : petals) {
            p.yPx += p.speedPxPerSec * dt;
            p.swayPhase += p.swaySpeed * dt;
            p.rotationDeg = (p.rotationDeg + p.rotSpeedDegPerSec * dt) % 360f;
            if (p.yPx > h + 40f) {
                p.yPx = -30f;
                p.xNorm = random.nextFloat();
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (animator == null || !animator.isRunning() || isAnimationsDisabled()) return;
        int w = getWidth();
        if (w <= 0) return;
        float density = getResources().getDisplayMetrics().density;
        float swayAmp = 28f * density;

        for (Petal p : petals) {
            float cx = p.xNorm * w + (float) Math.sin(p.swayPhase) * swayAmp;
            float cy = p.yPx;
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(p.rotationDeg);
            canvas.scale(p.scale, p.scale);
            if (p.isApricot) {
                drawApricotFlower(canvas, density);
            } else {
                drawPeachPetal(canvas, density);
            }
            canvas.restore();
        }
    }

    private void drawPeachPetal(Canvas canvas, float density) {
        float w = 12f * density;
        float h = 10f * density;
        dropPath.reset();
        dropPath.moveTo(0f, -h * 0.5f);
        dropPath.cubicTo(w * 0.55f, -h * 0.1f, w * 0.45f, h * 0.5f, 0f, h * 0.5f);
        dropPath.cubicTo(-w * 0.45f, h * 0.5f, -w * 0.55f, -h * 0.1f, 0f, -h * 0.5f);
        dropPath.close();
        paint.setColor(0xFFF4A6B8);
        paint.setAlpha(230);
        canvas.drawPath(dropPath, paint);
    }

    private void drawApricotFlower(Canvas canvas, float density) {
        float petalDist = 3.8f * density;
        float petalR = 3.0f * density;
        paint.setColor(0xFFF7C64A);
        paint.setAlpha(235);
        for (int i = 0; i < 5; i++) {
            double angle = (2.0 * Math.PI * i) / 5.0;
            canvas.drawCircle(
                    (float) (Math.cos(angle) * petalDist),
                    (float) (Math.sin(angle) * petalDist),
                    petalR,
                    paint);
        }
        paint.setColor(0xFFE08A1E);
        paint.setAlpha(255);
        canvas.drawCircle(0f, 0f, 2.0f * density, paint);
    }

    private boolean isAnimationsDisabled() {
        return Settings.Global.getFloat(
                getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f) == 0f;
    }
}
