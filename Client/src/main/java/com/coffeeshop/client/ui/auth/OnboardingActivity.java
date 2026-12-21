package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;

public class OnboardingActivity extends Activity {
    private final int[] images = {
            R.drawable.img_onboarding_1,
            R.drawable.img_onboarding_2,
            R.drawable.img_onboarding_3,
            R.drawable.img_onboarding_4
    };
    private final String[] titles = {
            "Đặt món nhanh chóng",
            "Tuỳ chỉnh theo ý bạn",
            "Theo dõi đơn hàng",
            "Ưu đãi mỗi ngày"
    };
    private final String[] descriptions = {
            "Đặt Mộc Miên mọi lúc, thưởng thức mọi nơi. Giao diện thân thiện, thao tác đơn giản, dễ dùng với mọi khách hàng.",
            "Chọn size, mức đường, đá và topping cho từng ly.",
            "Biết đơn đang chờ xác nhận, đang chuẩn bị hay đã hoàn thành.",
            "Nhận mã giảm giá và tích điểm sau mỗi đơn."
    };
    private TextView title;
    private TextView description;
    private LinearLayout dots;
    private RecyclerView pager;
    private int page;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        SystemInsets.applyTopMargin(findViewById(R.id.onboardingTopBar));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.onboardingBottomBlock));
        FontUtils.applyInter(findViewById(android.R.id.content));

        title = findViewById(R.id.onboardingTitle);
        description = findViewById(R.id.onboardingDescription);
        dots = findViewById(R.id.onboardingDots);
        pager = findViewById(R.id.onboardingPager);

        title.setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.onboardingTag)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.onboardingSkip)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.onboardingLoginButton)).setTypeface(FontUtils.beVietnamPro(this, 600));

        TextView registerLink = findViewById(R.id.tvRegisterLink);
        registerLink.setTypeface(FontUtils.beVietnamPro(this, 400));
        registerLink.setText(buildRegisterSpan());
        registerLink.setOnClickListener(v -> openRegister());

        LinearLayoutManager manager = new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false);
        pager.setLayoutManager(manager);
        pager.setAdapter(new ImageAdapter());
        new PagerSnapHelper().attachToRecyclerView(pager);
        pager.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(RecyclerView r, int s) {
                if (s == RecyclerView.SCROLL_STATE_IDLE) {
                    int p = manager.findFirstVisibleItemPosition();
                    if (p >= 0) {
                        showPage(p);
                    }
                }
            }
        });

        findViewById(R.id.onboardingLanguage).setOnClickListener(
                v -> Toast.makeText(this, "Sắp có tiếng Anh", Toast.LENGTH_SHORT).show());
        findViewById(R.id.onboardingSkip).setOnClickListener(v -> showMenuPreview());
        findViewById(R.id.onboardingLoginButton).setOnClickListener(v -> finishOnboarding());
        showPage(0);
    }

    private SpannableString buildRegisterSpan() {
        String prefix = getString(R.string.onboarding_no_account) + " ";
        String action = getString(R.string.onboarding_register);
        SpannableString span = new SpannableString(prefix + action);
        int bodyColor = ContextCompat.getColor(this, R.color.mm_noel_body);
        int linkColor = ContextCompat.getColor(this, R.color.mm_noel_link);
        span.setSpan(new ForegroundColorSpan(bodyColor), 0, prefix.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new ForegroundColorSpan(linkColor), prefix.length(), span.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new StyleSpan(Typeface.BOLD), prefix.length(), span.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }

    private void showPage(int p) {
        page = p;
        title.setText(titles[p]);
        description.setText(descriptions[p]);
        dots.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int activeWidth = Math.round(24 * density);
        int inactiveWidth = Math.round(10 * density);
        int height = Math.round(5 * density);
        int gap = Math.round(6 * density);
        for (int i = 0; i < 4; i++) {
            View d = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == p ? activeWidth : inactiveWidth, height);
            if (i > 0) {
                lp.leftMargin = gap;
            }
            d.setLayoutParams(lp);
            d.setBackgroundResource(i == p ? R.drawable.bg_onboarding_dot_active : R.drawable.bg_onboarding_dot);
            dots.addView(d);
        }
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
        ((TextView) dialog.findViewById(R.id.menuPreviewTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) dialog.findViewById(R.id.menuPreviewHint)).setTypeface(FontUtils.beVietnamPro(this, 400));
        ((TextView) dialog.findViewById(R.id.menuPreviewLoginButton)).setTypeface(FontUtils.beVietnamPro(this, 700));
        dialog.findViewById(R.id.menuPreviewClose).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.menuPreviewLoginButton).setOnClickListener(v -> {
            dialog.dismiss();
            finishOnboarding();
        });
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
