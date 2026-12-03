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
        String token = SessionManager.getToken(appContext);
        if (token == null || token.isEmpty() || original.header("Authorization") != null) {
            return chain.proceed(original);
        }
        Request authorized = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        return chain.proceed(authorized);
    }
}
