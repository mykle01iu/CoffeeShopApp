package com.coffeeshop.client.ui.auth;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Lớp phủ chuyển màu dọc nhiều điểm dừng cho màn Noel T4. */
public class GradientOverlayView extends View {

    private static final int[] COLORS = {
            0x33140A0A,
            0x00140A0A,
            0x00140A0A,
            0x8C5C2C2E,
            0xDB54262A,
            0xFF4A2226
    };
    private static final float[] POSITIONS = {0f, 0.22f, 0.42f, 0.58f, 0.72f, 1f};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GradientOverlayView(Context context) {
        super(context);
    }

    public GradientOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public GradientOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h > 0) {
            paint.setShader(new LinearGradient(0f, 0f, 0f, h, COLORS, POSITIONS, Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() > 0 && getHeight() > 0) {
            canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
        }
    }
}
