package com.coffeeshop.client.ui.common;

import android.view.View;
import android.widget.TextView;

import com.coffeeshop.client.R;
import com.google.android.material.snackbar.Snackbar;

/** Shared snackbar colors. */
public final class Snack {
    private Snack() { }
    public static Snackbar show(View anchor, int messageRes, int duration) {
        return show(anchor, anchor.getResources().getText(messageRes), duration);
    }

    public static Snackbar show(View anchor, CharSequence message, int duration) {
        Snackbar snackbar = Snackbar.make(anchor, message, duration);
        View bar = snackbar.getView();
        bar.setBackgroundColor(anchor.getResources().getColor(R.color.coffee_brown_dark));
        TextView text = bar.findViewById(com.google.android.material.R.id.snackbar_text);
        text.setTextColor(anchor.getResources().getColor(R.color.coffee_cream));
        TextView action = bar.findViewById(com.google.android.material.R.id.snackbar_action);
        action.setTextColor(anchor.getResources().getColor(R.color.coffee_chip));
        return snackbar;
    }
}
