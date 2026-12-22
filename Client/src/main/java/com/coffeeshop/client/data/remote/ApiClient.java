package com.coffeeshop.client.data.remote;

import android.content.Context;

import com.coffeeshop.client.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Retrofit dùng chung cho cả app. Đổi địa chỉ backend ở BASE_URL trong Client/build.gradle. */
public final class ApiClient {
    private static volatile ApiService service;

    private ApiClient() { }

    public static ApiService get(Context context) {
        if (service == null) {
            synchronized (ApiClient.class) {
                if (service == null) {
                    OkHttpClient http = new OkHttpClient.Builder()
                            .connectTimeout(25, TimeUnit.SECONDS)
                            .readTimeout(35, TimeUnit.SECONDS)
                            .writeTimeout(35, TimeUnit.SECONDS)
                            .addInterceptor(new AuthInterceptor(context))
                            .build();
                    service = new Retrofit.Builder()
                            .baseUrl(BuildConfig.BASE_URL)
                            .client(http)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build()
                            .create(ApiService.class);
                }
            }
        }
        return service;
    }
}
