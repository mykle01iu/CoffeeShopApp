package com.coffeeshop.client.ui.auth;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;

public class OnboardingActivity extends AppCompatActivity {

    private static final int[] MERRY_COLORS = {
            0xFFE8C3A0,
            0xFFFFEBD6,
            0xFFF2CDB0,
            0xFFFFF4E8
    };
    private static final float[] MERRY_POSITIONS = {0f, 0.40f, 0.65f, 1f};

    private final int[] images = {
            R.drawable.img_onboarding_1,
            R.drawable.img_onboarding_2,
            R.drawable.img_onboarding_3,
            R.drawable.img_onboarding_4
    };
    private final String[] titles = {
            "Đặt món nhanh chóng.",
            "Tuỳ chỉnh theo ý bạn.",
            "Theo dõi đơn hàng.",
            "Ưu đãi mỗi ngày."
    };
    private final String[] descriptions = {
            "Ly ấm cho mùa Giáng sinh, chỉ cách bạn vài chạm.",
            "Chọn size, mức đường, đá và topping cho từng ly.",
            "Biết đơn đang chờ xác nhận, đang chuẩn bị hay đã hoàn thành.",
            "Nhận mã giảm giá và tích điểm sau mỗi đơn."
    };

    private TextView title;
    private TextView description;
    private SnowView snowView;
    private View loginButton;
    private View loginShimmer;
    private ObjectAnimator shimmerAnim;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        SystemInsets.applyTopMargin(findViewById(R.id.onboardingTopBar));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.onboardingBottomBlock));
        FontUtils.applyInter(findViewById(android.R.id.content));

        snowView = findViewById(R.id.onboardingSnowView);
        title = findViewById(R.id.onboardingTitle);
        description = findViewById(R.id.onboardingDescription);
        loginButton = findViewById(R.id.onboardingLoginButton);
        loginShimmer = findViewById(R.id.onboardingLoginShimmer);

        ((TextView) findViewById(R.id.onboardingLanguage)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.onboardingSkipLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.onboardingTag)).setTypeface(FontUtils.beVietnamPro(this, 600));
        title.setTypeface(FontUtils.beVietnamPro(this, 600));
        description.setTypeface(FontUtils.beVietnamPro(this, 400));
        ((TextView) findViewById(R.id.onboardingRegisterButton)).setTypeface(FontUtils.beVietnamPro(this, 500));
        ((TextView) findViewById(R.id.onboardingLoginLabel)).setTypeface(FontUtils.beVietnamPro(this, 700));

        TextView merryView = findViewById(R.id.onboardingMerry);
        merryView.setTypeface(FontUtils.italianno(this));
        merryView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int w = r - l;
            if (w > 0) {
                merryView.getPaint().setShader(new LinearGradient(
                        0f, 0f, w, 0f, MERRY_COLORS, MERRY_POSITIONS, Shader.TileMode.CLAMP));
                merryView.invalidate();
            }
        });

        loginButton.setClipToOutline(true);
        loginButton.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int btnWidth = r - l;
            if (btnWidth > 0 && btnWidth != (or - ol)) {
                ViewGroup.LayoutParams lp = loginShimmer.getLayoutParams();
                lp.width = Math.round(btnWidth * 0.30f);
                loginShimmer.setLayoutParams(lp);
                startShimmerIfAllowed();
            }
        });

        RecyclerView pager = findViewById(R.id.onboardingPager);
        LinearLayoutManager manager = new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false);
        pager.setLayoutManager(manager);
        pager.setAdapter(new ImageAdapter());
        new PagerSnapHelper().attachToRecyclerView(pager);
        pager.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(RecyclerView r, int s) {
                if (s == RecyclerView.SCROLL_STATE_IDLE) {
                    int p = manager.findFirstVisibleItemPosition();
                    if (p >= 0 && p < titles.length) {
                        showPage(p);
                    }
                }
            }
        });

        findViewById(R.id.onboardingLanguage).setOnClickListener(
                v -> Toast.makeText(this, "Sắp có tiếng Anh", Toast.LENGTH_SHORT).show());
        findViewById(R.id.onboardingSkip).setOnClickListener(v -> showMenuPreview());
        findViewById(R.id.onboardingRegisterButton).setOnClickListener(v -> openRegister());
        loginButton.setOnClickListener(v -> finishOnboarding());
        showPage(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (snowView != null) snowView.startSnow();
        startShimmerIfAllowed();
    }

    @Override
    protected void onPause() {
        if (snowView != null) snowView.stopSnow();
        stopShimmer();
        super.onPause();
    }

    private void startShimmerIfAllowed() {
        float scale = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (scale == 0f || loginButton == null || loginShimmer == null) {
            stopShimmer();
            return;
        }
        int btnWidth = loginButton.getWidth();
        int shimmerWidth = loginShimmer.getWidth();
        if (btnWidth <= 0 || shimmerWidth <= 0) return;

        stopShimmer();
        loginShimmer.setVisibility(View.VISIBLE);
        shimmerAnim = ObjectAnimator.ofFloat(
                loginShimmer, "translationX", -shimmerWidth, btnWidth + shimmerWidth);
        shimmerAnim.setDuration(3400L);
        shimmerAnim.setRepeatCount(ValueAnimator.INFINITE);
        shimmerAnim.setInterpolator(new LinearInterpolator());
        shimmerAnim.start();
    }

    private void stopShimmer() {
        if (shimmerAnim != null) {
            shimmerAnim.cancel();
            shimmerAnim = null;
        }
        if (loginShimmer != null) {
            loginShimmer.setVisibility(View.INVISIBLE);
        }
    }

    private void showPage(int p) {
        title.setText(titles[p]);
        description.setText(descriptions[p]);
    }

    private void showMenuPreview() {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_menu_preview);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }
        ((TextView) dialog.findViewById(R.id.menuPreviewHint)).setTypeface(FontUtils.beVietnamPro(this, 500));
        SystemInsets.applyTopMargin(dialog.findViewById(R.id.menuPreviewClose));
        SystemInsets.applyBottomImeMargin(dialog.findViewById(R.id.menuPreviewHint));
        dialog.findViewById(R.id.menuPreviewClose).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void markOnboardingSeen() {
        getSharedPreferences("moc_mien_onboarding", MODE_PRIVATE).edit().putBoolean("seen", true).apply();
    }

    private void finishOnboarding() {
        markOnboardingSeen();
        startActivity(new Intent(this, EmailLoginActivity.class));
    }

    private void openRegister() {
        markOnboardingSeen();
        startActivity(new Intent(this, RegisterActivity.class));
    }

    private final class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.Holder> {
        @Override
        public Holder onCreateViewHolder(ViewGroup p, int t) {
            return new Holder(LayoutInflater.from(p.getContext()).inflate(R.layout.item_onboarding_image, p, false));
        }

        @Override
        public void onBindViewHolder(Holder h, int p) {
            h.image.setImageResource(images[p]);
        }

        @Override
        public int getItemCount() {
            return images.length;
        }

        final class Holder extends RecyclerView.ViewHolder {
            final ImageView image;

            Holder(View v) {
                super(v);
                image = v.findViewById(R.id.onboardingImage);
            }
        }
    }
}
