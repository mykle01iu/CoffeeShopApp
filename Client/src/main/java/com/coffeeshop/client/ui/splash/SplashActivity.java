package com.coffeeshop.client.ui.splash;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.home.HomeActivity;
import com.coffeeshop.client.ui.auth.AuthChoiceActivity;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;

public class SplashActivity extends Activity {
    private static final long MIN_SPLASH_MILLIS = 2100L;
    private static final long MAX_CATALOG_WAIT_MILLIS = 6000L;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private long splashStartTime;
    private boolean initializationComplete;
    private boolean catalogReady;
    private boolean navigated;
    private final Runnable openWelcome = () -> {
        if (isFinishing() || isDestroyed() || navigated) return;
        if (!catalogReady) return; // chờ tải menu xong (thành công hoặc lỗi) rồi mới chuyển màn
        navigated = true;
        // Đã có token từ lần đăng nhập trước -> vào thẳng Home.
        Class<?> next = SessionManager.isLoggedIn(this) ? HomeActivity.class : AuthChoiceActivity.class;
        startActivity(new Intent(this, next));
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        splashStartTime = SystemClock.uptimeMillis();
        setContentView(R.layout.activity_splash);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));

        TextView brandName = findViewById(R.id.splashBrandName);
        Typeface serif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? Typeface.create(Typeface.create("serif", Typeface.NORMAL), 600, false)
                : Typeface.create("serif", Typeface.BOLD);
        brandName.setTypeface(serif);

        // Tải danh mục + sản phẩm từ backend trong lúc hiển thị splash.
        CatalogStore.LoadCallback catalogCallback = new CatalogStore.LoadCallback() {
            @Override public void onLoaded() { if (UiGuard.isAlive(SplashActivity.this)) onCatalogFinished(); }
            @Override public void onError(String message) { if (UiGuard.isAlive(SplashActivity.this)) onCatalogFinished(); }
        };
        if (CatalogStore.isLoaded()) catalogReady = true;
        else CatalogStore.load(this, catalogCallback);
        // Không để người dùng chờ quá lâu nếu backend không phản hồi.
        mainHandler.postDelayed(this::onCatalogFinished, MAX_CATALOG_WAIT_MILLIS);

        View splashContent = findViewById(R.id.splashContent);
        ViewTreeObserver observer = splashContent.getViewTreeObserver();
        observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                ViewTreeObserver currentObserver = splashContent.getViewTreeObserver();
                if (currentObserver.isAlive()) {
                    currentObserver.removeOnPreDrawListener(this);
                }
                initializationComplete = true;
                scheduleWelcomeWhenReady();
                return true;
            }
        });
    }

    private void onCatalogFinished() {
        if (catalogReady) return;
        catalogReady = true;
        scheduleWelcomeWhenReady();
    }

    private void scheduleWelcomeWhenReady() {
        if (!initializationComplete || isFinishing() || isDestroyed()) return;
        long minimumDuration = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !ValueAnimator.areAnimatorsEnabled() ? 0L : MIN_SPLASH_MILLIS;
        long remaining = minimumDuration - (SystemClock.uptimeMillis() - splashStartTime);
        if (remaining <= 0) {
            openWelcome.run();
        } else {
            mainHandler.postDelayed(openWelcome, remaining);
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
