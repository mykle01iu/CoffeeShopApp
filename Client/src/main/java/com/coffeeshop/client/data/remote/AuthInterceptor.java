package com.coffeeshop.client.data.remote;

import android.content.Context;

import com.coffeeshop.client.data.session.SessionManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Tự gắn header Authorization: Bearer <token> khi người dùng đã đăng nhập. */
final class AuthInterceptor implements Interceptor {
    private final Context appContext;

    AuthInterceptor(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String path = original.url().encodedPath();
        boolean publicAuth = path.contains("/auth/login")
                || path.contains("/auth/register")
                || path.contains("/auth/forgot-password")
                || path.contains("/auth/reset-password");
        String token = SessionManager.getToken(appContext);
        Request authorized = original;
        if (!publicAuth && token != null && !token.isEmpty() && original.header("Authorization") == null) {
            authorized = original.newBuilder().header("Authorization", "Bearer " + token).build();
        }
        return expireIfNeeded(chain.proceed(authorized), authorized);
    }

    private Response expireIfNeeded(Response response, Request request) {
        String path = request.url().encodedPath();
        boolean authEndpoint = path.contains("/auth/");
        if (response.code() == 401 && request.header("Authorization") != null && !authEndpoint) {
            SessionManager.clear(appContext);
            com.coffeeshop.client.data.OrderRepository.clearCache();
            com.coffeeshop.client.ui.auth.LocalAuthRepository.logout(appContext);
            SessionManager.markExpired(appContext, true);
        }
        return response;
    }
}
