package com.example.myapplication.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class ProductImageLoader {
    interface PreviewListener { void onResult(boolean loaded, String message); }
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private ProductImageLoader() { }

    static void load(ImageView view, String value) {
        load(view, value, null);
    }

    static void load(ImageView view, String value, PreviewListener listener) {
        view.setImageDrawable(null);
        if (value == null || value.trim().isEmpty()) {
            view.setTag(null);
            if (listener != null) listener.onResult(false, "Chưa có URL ảnh.");
            return;
        }

        String imageUrl = value.trim();
        view.setTag(imageUrl);
        Uri uri = Uri.parse(imageUrl);
        String scheme = uri.getScheme();
        if (scheme != null && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            if (listener != null) listener.onResult(false, "Đang tải ảnh xem trước…");
            EXECUTOR.execute(() -> loadRemote(view, imageUrl, listener));
            return;
        }
        try {
            view.setImageURI(uri);
            if (listener != null) listener.onResult(view.getDrawable() != null,
                    view.getDrawable() != null ? "Ảnh đã tải." : "Không tải được ảnh từ URL này.");
        } catch (RuntimeException ignored) {
            view.setImageDrawable(null);
            if (listener != null) listener.onResult(false, "Không tải được ảnh từ URL này.");
        }
    }

    private static void loadRemote(ImageView view, String imageUrl, PreviewListener listener) {
        HttpURLConnection connection = null;
        Bitmap bitmap = null;
        try {
            connection = (HttpURLConnection) new URL(imageUrl).openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept", "image/*");
            if (connection.getResponseCode() < 200 || connection.getResponseCode() >= 300) {
                postPreviewResult(view, imageUrl, listener, false, "Không tải được ảnh từ URL này.");
                return;
            }
            try (InputStream input = connection.getInputStream()) {
                bitmap = BitmapFactory.decodeStream(input);
            }
            Bitmap loadedBitmap = bitmap;
            boolean loaded = loadedBitmap != null;
            MAIN_HANDLER.post(() -> {
                if (!imageUrl.equals(view.getTag())) return;
                if (loaded) view.setImageBitmap(loadedBitmap);
                if (listener != null) listener.onResult(loaded, loaded
                        ? "Ảnh đã tải." : "Không tải được ảnh từ URL này.");
            });
        } catch (Exception ignored) {
            postPreviewResult(view, imageUrl, listener, false, "Không tải được ảnh từ URL này.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static void postPreviewResult(ImageView view, String imageUrl, PreviewListener listener,
                                          boolean loaded, String message) {
        MAIN_HANDLER.post(() -> {
            if (imageUrl.equals(view.getTag()) && listener != null) listener.onResult(loaded, message);
        });
    }
}
