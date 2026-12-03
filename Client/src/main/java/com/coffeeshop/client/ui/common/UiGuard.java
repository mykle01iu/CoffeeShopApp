package com.coffeeshop.client.ui.common;

import android.app.Activity;

public final class UiGuard {
    private UiGuard() { }
    public static boolean isAlive(Activity activity) { return activity != null && !activity.isFinishing() && !activity.isDestroyed(); }
}
