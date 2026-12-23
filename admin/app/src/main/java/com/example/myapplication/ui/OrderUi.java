package com.example.myapplication.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.myapplication.model.Order;

import java.text.NumberFormat;
import java.util.Locale;

final class OrderUi {
    static final int BG = Color.rgb(248, 246, 241);
    static final int INK = Color.rgb(46, 36, 31);
    static final int MUTED = Color.rgb(136, 125, 117);
    static final int COFFEE = Color.rgb(112, 69, 47);
    private OrderUi() {}

    static int dp(Context c, int value) { return UiUtils.dp(c, value); }

    static LinearLayout column(Context c) {
        LinearLayout view = new LinearLayout(c);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    static LinearLayout row(Context c) {
        LinearLayout view = new LinearLayout(c);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    static TextView text(Context c, String value, int size, int color, boolean bold) {
        TextView view = new TextView(c);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    static GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dpColorRadius(radius));
        return d;
    }

    private static int dpColorRadius(int radius) { return radius; }

    static TextView badge(Context c, String status) {
        int bg, fg;
        switch (status) {
            case "Chờ xác nhận": bg = Color.rgb(255, 243, 205); fg = Color.rgb(143, 94, 0); break;
            case "Đã xác nhận": bg = Color.rgb(235, 232, 250); fg = Color.rgb(91, 76, 153); break;
            case "Đang chuẩn bị": bg = Color.rgb(224, 238, 252); fg = Color.rgb(40, 104, 170); break;
            case "Đang giao": bg = Color.rgb(224, 239, 245); fg = Color.rgb(37, 105, 127); break;
            case "Sẵn sàng nhận": bg = Color.rgb(232, 240, 222); fg = Color.rgb(78, 112, 43); break;
            case "Hoàn thành": bg = Color.rgb(220, 244, 228); fg = Color.rgb(39, 112, 65); break;
            case "Đã hủy": bg = Color.rgb(252, 226, 224); fg = Color.rgb(160, 54, 48); break;
            default: bg = Color.rgb(239, 236, 232); fg = MUTED; break;
        }
        TextView badge = text(c, status, 11, fg, true);
        badge.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        GradientDrawable bgShape = new GradientDrawable();
        bgShape.setColor(bg);
        bgShape.setCornerRadius(dp(c, 20));
        badge.setBackground(bgShape);
        return badge;
    }

    static LinearLayout card(Context c) {
        LinearLayout card = column(c);
        card.setPadding(dp(c, 16), dp(c, 15), dp(c, 16), dp(c, 15));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(c, 18));
        bg.setStroke(dp(c, 1), Color.rgb(240, 232, 225));
        card.setBackground(bg);
        return card;
    }

    static String money(int amount) {
        return NumberFormat.getNumberInstance(new Locale("vi", "VN")).format(amount) + " đ";
    }

    static String formatDateTime(String value) {
        if (value == null || value.isEmpty()) return "";
        String normalized = value.replace('T', ' ');
        int fraction = normalized.indexOf('.');
        if (fraction >= 0) normalized = normalized.substring(0, fraction);
        if (normalized.length() >= 16) {
            return normalized.substring(8, 10) + "/" + normalized.substring(5, 7) + "/"
                    + normalized.substring(0, 4) + "  ·  " + normalized.substring(11, 16);
        }
        return normalized;
    }
    static LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    static void addSpace(LinearLayout parent, Context c, int height) {
        View spacer = new View(c);
        parent.addView(spacer, params(1, dp(c, height)));
    }

    static void applyBackground(View view) {
        if (view == null) return;
        android.graphics.drawable.Drawable inner = androidx.core.content.ContextCompat.getDrawable(
                view.getContext(), com.example.myapplication.R.drawable.background);
        if (inner == null) return;
        view.setBackground(new CenterCropDrawable(inner));
    }

    private static final class CenterCropDrawable extends android.graphics.drawable.Drawable {
        private final android.graphics.drawable.Drawable inner;

        CenterCropDrawable(android.graphics.drawable.Drawable inner) {
            this.inner = inner.mutate();
        }

        @Override public void draw(android.graphics.Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            int vw = bounds.width();
            int vh = bounds.height();
            if (vw <= 0 || vh <= 0) return;
            int dw = inner.getIntrinsicWidth();
            int dh = inner.getIntrinsicHeight();
            if (dw <= 0 || dh <= 0) {
                inner.setBounds(bounds);
                inner.draw(canvas);
                return;
            }
            float scale = Math.max((float) vw / dw, (float) vh / dh);
            int scaledW = Math.round(dw * scale);
            int scaledH = Math.round(dh * scale);
            int left = bounds.left + (vw - scaledW) / 2;
            int top = bounds.top + (vh - scaledH) / 2;
            canvas.save();
            canvas.clipRect(bounds);
            inner.setBounds(left, top, left + scaledW, top + scaledH);
            inner.draw(canvas);
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) { inner.setAlpha(alpha); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { inner.setColorFilter(cf); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }
}
