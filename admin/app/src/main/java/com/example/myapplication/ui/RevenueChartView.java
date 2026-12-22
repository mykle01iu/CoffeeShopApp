package com.example.myapplication.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Compact seven-day bar chart for revenue values returned by the backend. */
public final class RevenueChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final float[] values = new float[7];
    private final String[] labels = new String[7];
    private boolean hasData;
    private float maxValue;
    private int highlightIndex = 6;
    private final SimpleDateFormat labelFormat = new SimpleDateFormat("dd/MM", new Locale("vi", "VN"));

    public RevenueChartView(Context context) {
        this(context, null);
    }

    public RevenueChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setContentDescription("Biểu đồ cột doanh thu 7 ngày gần nhất");
        setDailyValues(null, Calendar.getInstance());
    }

    public void setDailyValues(float[] dailyValues, Calendar endDate) {
        hasData = false;
        maxValue = 0;
        highlightIndex = values.length - 1;
        Calendar day = (Calendar) endDate.clone();
        day.set(Calendar.HOUR_OF_DAY, 12);
        for (int i = values.length - 1; i >= 0; i--) {
            values[i] = dailyValues != null && i < dailyValues.length ? Math.max(0, dailyValues[i]) : 0;
            labels[i] = labelFormat.format(day.getTime());
            maxValue = Math.max(maxValue, values[i]);
            if (values[i] > 0) hasData = true;
            day.add(Calendar.DAY_OF_MONTH, -1);
        }
        invalidate();
    }

    /** Displays Monday (T2) through Sunday (CN) of the current week. */
    public void setWeeklyValues(float[] mondayToSunday, int activeDayIndex) {
        String[] dayNames = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        hasData = false;
        maxValue = 0;
        highlightIndex = Math.max(0, Math.min(6, activeDayIndex));
        for (int i = 0; i < values.length; i++) {
            values[i] = mondayToSunday != null && i < mondayToSunday.length
                    ? Math.max(0, mondayToSunday[i]) : 0;
            labels[i] = dayNames[i];
            maxValue = Math.max(maxValue, values[i]);
            if (values[i] > 0) hasData = true;
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = 48 * density;
        float right = getWidth() - 8 * density;
        float top = 8 * density;
        float bottom = getHeight() - 27 * density;
        float chartHeight = bottom - top;
        float chartWidth = right - left;
        if (chartHeight <= 0 || chartWidth <= 0) return;
        float ceiling = roundedCeiling(maxValue * 1.15f);

        paint.setStrokeWidth(1 * density);
        paint.setColor(0xFFEFE8E1);
        for (int i = 0; i < 3; i++) {
            float y = top + chartHeight * i / 2f;
            canvas.drawLine(left, y, right, y, paint);
            paint.setColor(0xFF887D75);
            paint.setTextSize(9 * density);
            paint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(axisAmount(ceiling * (1f - i / 2f)), 0, y + 3 * density, paint);
            paint.setColor(0xFFEFE8E1);
        }
        if (!hasData) {
            paint.setColor(0xFF8E8178);
            paint.setTextSize(12 * density);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Chưa có dữ liệu doanh thu", getWidth() / 2f, top + chartHeight / 2f, paint);
            drawLabels(canvas, left, chartWidth, bottom);
            return;
        }

        float slot = chartWidth / values.length;
        float barWidth = Math.min(22 * density, slot * .48f);
        for (int i = 0; i < values.length; i++) {
            float barHeight = values[i] / ceiling * chartHeight;
            float centerX = left + slot * (i + .5f);
            if (values[i] <= 0) {
                paint.setColor(0xFF70452F);
                canvas.drawCircle(centerX, bottom, 3.5f * density, paint);
                continue;
            }
            RectF bar = new RectF(centerX - barWidth / 2, bottom - barHeight,
                    centerX + barWidth / 2, bottom);
            paint.setColor(i == highlightIndex ? 0xFF70452F : 0xFFB99075);
            canvas.drawRoundRect(bar, 5 * density, 5 * density, paint);
        }
        paint.setColor(0xFFD9CEC4);
        paint.setStrokeWidth(1 * density);
        canvas.drawLine(left, bottom, right, bottom, paint);
        drawLabels(canvas, left, chartWidth, bottom);
    }

    private void drawLabels(Canvas canvas, float left, float width, float bottom) {
        float slot = width / labels.length;
        paint.setColor(0xFF8E8178);
        paint.setTextSize(9 * density);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < labels.length; i++) {
            canvas.drawText(labels[i], left + slot * (i + .5f), bottom + 17 * density, paint);
        }
    }

    private String axisAmount(float amount) {
        if (amount <= 0) return "0 đ";
        if (amount >= 1_000_000) {
            float millions = amount / 1_000_000f;
            if (Math.abs(millions - Math.round(millions)) < 0.05f) {
                return Math.round(millions) + "tr";
            }
            return String.format(Locale.US, "%.1ftr", millions);
        }
        if (amount >= 1_000) return Math.round(amount / 1_000f) + "k";
        return Math.round(amount) + " đ";
    }

    private float roundedCeiling(float value) {
        if (value <= 0) return 100_000;
        if (value < 1_000) return 1_000;
        double magnitude = Math.pow(10, Math.floor(Math.log10(value)));
        double normalized = value / magnitude;
        double step = normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10;
        return (float) (step * magnitude);
    }
}
