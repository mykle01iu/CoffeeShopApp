package com.coffeeshop.client.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.util.SparseArray;

import androidx.core.content.res.ResourcesCompat;
import com.coffeeshop.client.R;

public final class FontUtils {
    private static final SparseArray<Typeface> BE_VIETNAM_CACHE = new SparseArray<>();

    private FontUtils() { }

    public static Typeface inter(Context context, int weight) {
        return beVietnamPro(context, weight);
    }

    public static Typeface lora(Context context, int weight) {
        return beVietnamPro(context, weight);
    }

    public static Typeface beVietnamPro(Context context, int weight) {
        int key = weight >= 700 ? 700 : weight >= 600 ? 600 : weight >= 500 ? 500 : 400;
        Typeface cached = BE_VIETNAM_CACHE.get(key);
        if (cached != null) return cached;
        int resource = key == 700 ? R.font.be_vietnam_pro_bold
                : key == 600 ? R.font.be_vietnam_pro_semibold
                : key == 500 ? R.font.be_vietnam_pro_medium : R.font.be_vietnam_pro_regular;
        Typeface result = ResourcesCompat.getFont(context, resource);
        BE_VIETNAM_CACHE.put(key, result);
        return result;
    }

    public static Typeface italianno(Context context) {
        return ResourcesCompat.getFont(context, R.font.italianno_regular);
    }

    public static void applyInter(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            int currentStyle = textView.getTypeface() == null ? Typeface.NORMAL : textView.getTypeface().getStyle();
            int weight = (currentStyle & Typeface.BOLD) != 0 ? 600 : 400;
            textView.setTypeface(inter(textView.getContext(), weight));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                applyInter(group.getChildAt(index));
            }
        }
    }

    private static Typeface typeface(Context context, String asset, int weight) {
        return beVietnamPro(context, weight);
    }
}
