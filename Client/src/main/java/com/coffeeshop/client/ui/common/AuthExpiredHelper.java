package com.coffeeshop.client.ui.common;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.auth.LoginActivity;

public final class AuthExpiredHelper {
    private static boolean loginLaunchPending;
    private AuthExpiredHelper() { }
    public static synchronized void handle(Activity activity, String message, int requestCode) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed() || loginLaunchPending) return;
        loginLaunchPending = true;
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
        SessionManager.markExpired(activity, false);
        Intent login = new Intent(activity, EmailLoginActivity.class);
        login.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
        activity.startActivityForResult(login, requestCode);
    }

    public static synchronized void onLoginFinished() { loginLaunchPending = false; }
}
