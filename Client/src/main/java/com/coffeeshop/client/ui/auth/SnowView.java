package com.coffeeshop.client.ui.auth;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.Choreographer;
import android.view.View;
import java.util.Random;

/** Hiệu ứng 22 hạt tuyết trắng rơi thẳng nhẹ nhàng. */
public class SnowView extends View {

    private static final int FLAKE_COUNT = 22;

    private static final class Flake {
        float xNorm;
        float yPx;
        float radiusPx;
        int alpha;
        float speedPxPerSec;
    }

    private final Flake[] flakes = new Flake[FLAKE_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private boolean running = false;
    private long lastFrameMs = 0L;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!running) return;
            long now = SystemClock.uptimeMillis();
            float dtSec = lastFrameMs > 0L ? Math.min(0.05f, (now - lastFrameMs) / 1000f) : 0.016f;
            lastFrameMs = now;
            advanceFlakes(dtSec);
            invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    public SnowView(Context context) {
        super(context);
        init();
    }

    public SnowView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SnowView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < FLAKE_COUNT; i++) {
            Flake f = new Flake();
            f.xNorm = random.nextFloat();
            f.yPx = -1f;
            f.radiusPx = (1.0f + random.nextFloat() * 1.5f) * density;
            f.alpha = Math.round((0.5f + random.nextFloat() * 0.45f) * 255f);
            f.speedPxPerSec = 0f;
            flakes[i] = f;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h <= 0) return;
        for (Flake f : flakes) {
            if (f.yPx < 0f) {
                f.yPx = random.nextFloat() * h;
            }
            float durationSec = 7f + random.nextFloat() * 7f;
            f.speedPxPerSec = h / durationSec;
        }
    }

    private void advanceFlakes(float dtSec) {
        int h = getHeight();
        if (h <= 0) return;
        for (Flake f : flakes) {
            f.yPx += f.speedPxPerSec * dtSec;
            if (f.yPx > h + f.radiusPx) {
                f.yPx = -f.radiusPx;
                f.xNorm = random.nextFloat();
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!running || isAnimationsDisabled()) return;
        int w = getWidth();
        if (w <= 0) return;
        for (Flake f : flakes) {
            paint.setAlpha(f.alpha);
            canvas.drawCircle(f.xNorm * w, f.yPx, f.radiusPx, paint);
        }
    }

    public void startSnow() {
        if (isAnimationsDisabled()) {
            stopSnow();
            return;
        }
        if (running) return;
        running = true;
        lastFrameMs = SystemClock.uptimeMillis();
        Choreographer.getInstance().postFrameCallback(frameCallback);
    }

    public void stopSnow() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        invalidate();
    }

    private boolean isAnimationsDisabled() {
        float scale = Settings.Global.getFloat(
                getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f);
        return scale == 0f;
    }
}
