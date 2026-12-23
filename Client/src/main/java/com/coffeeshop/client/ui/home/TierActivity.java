package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.UnderlineSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.coffeeshop.client.R;
import com.coffeeshop.client.loyalty.LoyaltyStore;
import com.coffeeshop.client.loyalty.LoyaltyRepository;
import com.coffeeshop.client.loyalty.MemberTier;
import com.coffeeshop.client.loyalty.TierContent;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.tabs.TabLayout;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/** Màn "Các hạng thành viên" (tone nâu be). */
public class TierActivity extends AppCompatActivity {
    private final LoyaltyRepository repo = LoyaltyStore.getInstance();

    private TabLayout tabLayout;
    private View bannerCard;
    private ImageView bannerIll;
    private TextView bannerTitle, bannerRange, bannerStatusBtn;
    private TextView benefitsTitle, benefitsCount;
    private LinearLayout benefitsContainer, rulesContainer;
    private TableLayout compareTable;
    private View plantTreeCard;

    private MemberTier currentTier;
    private MemberTier viewedTier;
    private int currentBeans;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_tier);
        FontUtils.applyInter(findViewById(android.R.id.content));

        View topBar = findViewById(R.id.tierTopBar);
        View scrollView = findViewById(R.id.tierScrollView);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.tierRoot), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(0, sys.top, 0, 0);
            scrollView.setPadding(0, 0, 0, sys.bottom);
            return insets;
        });

        findViewById(R.id.tierBackBtn).setOnClickListener(v -> finish());
        tabLayout = findViewById(R.id.tierTabLayout);
        bannerCard = findViewById(R.id.tierBannerCard);
        bannerIll = findViewById(R.id.tierBannerIll);
        bannerTitle = findViewById(R.id.tierBannerTitle);
        bannerRange = findViewById(R.id.tierBannerRange);
        bannerStatusBtn = findViewById(R.id.tierBannerStatusBtn);
        benefitsTitle = findViewById(R.id.tierBenefitsTitle);
        benefitsCount = findViewById(R.id.tierBenefitsCount);
        benefitsContainer = findViewById(R.id.tierBenefitsContainer);
        compareTable = findViewById(R.id.tierCompareTable);
        rulesContainer = findViewById(R.id.tierRulesContainer);
        plantTreeCard = findViewById(R.id.tierPlantTreeCard);

        setupCollapsible(
                findViewById(R.id.tierBenefitsHeader),
                benefitsContainer,
                findViewById(R.id.tierBenefitsChevron));
        setupCollapsible(
                findViewById(R.id.tierCompareHeader),
                compareTable,
                findViewById(R.id.tierCompareChevron));
        setupCollapsible(
                findViewById(R.id.tierRulesHeader),
                rulesContainer,
                findViewById(R.id.tierRulesChevron));

        TextView termsLink = findViewById(R.id.tierTermsLink);
        SpannableString underlined = new SpannableString(getString(R.string.tier_footer_terms));
        underlined.setSpan(new UnderlineSpan(), 0, underlined.length(), 0);
        termsLink.setText(underlined);
        termsLink.setOnClickListener(v -> startActivity(new Intent(this, LegalActivity.class)));

        LoyaltyStore store = LoyaltyStore.getInstance();
        currentBeans = store.getTierQualifyingBeans();
        currentTier = store.getCurrentTier();
        viewedTier = currentTier;

        setupTabs();
        renderTier(viewedTier);
    }

    @Override
    protected void onResume() {
        super.onResume();
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(this, () -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            LoyaltyStore store = LoyaltyStore.getInstance();
            currentBeans = store.getTierQualifyingBeans();
            currentTier = store.getCurrentTier();
            viewedTier = currentTier;
            setupTabs();
            renderTier(viewedTier);
        }));
    }

    private void setupTabs() {
        tabLayout.removeAllTabs();
        MemberTier[] tiers = MemberTier.values();
        for (MemberTier t : tiers) {
            String label = t == currentTier ? t.displayName + " •" : t.displayName;
            TabLayout.Tab tab = tabLayout.newTab().setText(label);
            tabLayout.addTab(tab, t == viewedTier);
        }
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int idx = tab.getPosition();
                if (idx >= 0 && idx < MemberTier.values().length) {
                    viewedTier = MemberTier.values()[idx];
                    renderTier(viewedTier);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void renderTier(@NonNull MemberTier tier) {
        bannerCard.setBackgroundResource(bannerBgFor(tier));
        bannerIll.setImageResource(illustrationFor(tier));
        bannerTitle.setText(tier.titleWithEmoji());
        bannerRange.setText(TierContent.rangeText(tier));

        if (tier == currentTier) {
            bannerStatusBtn.setText(R.string.tier_status_current);
            bannerStatusBtn.setBackgroundResource(R.drawable.bg_brown_grad_round);
            bannerStatusBtn.setTextColor(ContextCompat.getColor(this, R.color.mm_brown_card));
        } else if (tier.ordinal() > currentTier.ordinal()) {
            int remaining = Math.max(1, tier.minPoints - currentBeans);
            bannerStatusBtn.setText(getString(R.string.tier_status_remaining, formatNumber(remaining)));
            bannerStatusBtn.setBackgroundResource(R.drawable.bg_tier_status_locked);
            bannerStatusBtn.setTextColor(ContextCompat.getColor(this, R.color.mm_brown_sub));
        } else {
            bannerStatusBtn.setText(R.string.tier_status_achieved);
            bannerStatusBtn.setBackgroundResource(R.drawable.bg_tier_status_achieved);
            bannerStatusBtn.setTextColor(ContextCompat.getColor(this, R.color.mm_brown_accent));
        }

        // b. Quyền lợi
        List<TierContent.BenefitItem> benefits = TierContent.benefitsFor(tier);
        benefitsTitle.setText(getString(R.string.tier_benefits_heading, tier.displayName));
        benefitsCount.setText(String.valueOf(benefits.size()));
        renderRows(benefitsContainer, benefits, true);

        // c. Bảng so sánh
        renderCompareTable(tier);

        // d. Cách xét hạng
        renderRows(rulesContainer, TierContent.rulesFor(tier), false);

        // e. Thẻ Trồng một cây xanh (chỉ ở Hoa Gạo)
        plantTreeCard.setVisibility(tier == MemberTier.HOA_GAO ? View.VISIBLE : View.GONE);
    }

    private void renderRows(LinearLayout container, List<TierContent.BenefitItem> items, boolean beigeItemBg) {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < items.size(); i++) {
            TierContent.BenefitItem item = items.get(i);
            View row = inflater.inflate(R.layout.item_tier_benefit_row, container, false);
            FontUtils.applyInter(row);
            if (beigeItemBg) {
                row.setBackgroundResource(R.drawable.bg_tier_benefit_item);
            } else {
                row.setPadding(dp(2), dp(8), dp(2), dp(8));
            }
            ((ImageView) row.findViewById(R.id.tierRowIcon)).setImageResource(item.iconRes);
            ((TextView) row.findViewById(R.id.tierRowTitle)).setText(item.title);
            ((TextView) row.findViewById(R.id.tierRowDesc)).setText(item.description);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                lp.topMargin = beigeItemBg ? dp(8) : dp(2);
            }
            container.addView(row, lp);
        }
    }

    private void renderCompareTable(@NonNull MemberTier activeTier) {
        compareTable.removeAllViews();
        int highlightBg = ContextCompat.getColor(this, R.color.mm_brown_soft_1);
        int textPrimary = ContextCompat.getColor(this, R.color.mm_brown_text);
        int textSub = ContextCompat.getColor(this, R.color.mm_brown_sub);
        int textAccent = ContextCompat.getColor(this, R.color.mm_brown_accent);
        int dividerColor = ContextCompat.getColor(this, R.color.mm_brown_border);

        // Header row
        TableRow header = new TableRow(this);
        header.addView(makeCell(getString(R.string.tier_compare_col_benefit), 1.7f, Gravity.START | Gravity.CENTER_VERTICAL,
                textSub, 11f, true, Color.TRANSPARENT));
        String[] shortHeaders = new String[]{"Hạt\nMầm", "Chồi\nNon", "Lá\nXanh", "Hoa\nGạo"};
        for (int c = 0; c < 4; c++) {
            boolean isColActive = c == activeTier.ordinal();
            header.addView(makeCell(shortHeaders[c], 1f, Gravity.CENTER,
                    isColActive ? textAccent : textPrimary, 11f, true,
                    isColActive ? highlightBg : Color.TRANSPARENT));
        }
        compareTable.addView(header);
        addTableDivider(dividerColor);

        List<TierContent.CompareRow> rows = TierContent.comparisonRows();
        for (int r = 0; r < rows.size(); r++) {
            TierContent.CompareRow data = rows.get(r);
            TableRow tr = new TableRow(this);
            tr.addView(makeCell(data.label, 1.7f, Gravity.START | Gravity.CENTER_VERTICAL,
                    textPrimary, 11f, false, Color.TRANSPARENT));
            for (int c = 0; c < 4; c++) {
                boolean isColActive = c == activeTier.ordinal();
                String val = data.values[c];
                boolean isCheck = "✓".equals(val);
                int color = isColActive ? textAccent : (isCheck ? textAccent : ("—".equals(val) ? textSub : textPrimary));
                tr.addView(makeCell(val, 1f, Gravity.CENTER,
                        color, 11f, isColActive || !isDash(val),
                        isColActive ? highlightBg : Color.TRANSPARENT));
            }
            compareTable.addView(tr);
            if (r < rows.size() - 1) {
                addTableDivider(dividerColor);
            }
        }
    }

    private static boolean isDash(String val) {
        return "—".equals(val);
    }

    private TextView makeCell(String text, float weight, int gravity, int color,
                              float textSizeSp, boolean bold, int bgColor) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setGravity(gravity);
        tv.setTextColor(color);
        tv.setTextSize(textSizeSp);
        tv.setTypeface(FontUtils.beVietnamPro(this, bold ? 700 : 400));
        tv.setBackgroundColor(bgColor);
        tv.setPadding(dp(4), dp(8), dp(4), dp(8));
        TableRow.LayoutParams lp = new TableRow.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void addTableDivider(int color) {
        View line = new View(this);
        line.setBackgroundColor(color);
        line.setLayoutParams(new TableLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        compareTable.addView(line);
    }

    private void setupCollapsible(View header, View content, View chevron) {
        header.setOnClickListener(v -> {
            boolean show = content.getVisibility() != View.VISIBLE;
            content.setVisibility(show ? View.VISIBLE : View.GONE);
            chevron.animate().rotation(show ? 0f : 180f).setDuration(180L).start();
        });
    }

    @DrawableRes
    private static int bannerBgFor(MemberTier tier) {
        switch (tier) {
            case CHOI_NON:
                return R.drawable.bg_tier_banner_choi_non;
            case LA_XANH:
                return R.drawable.bg_tier_banner_la_xanh;
            case HOA_GAO:
                return R.drawable.bg_tier_banner_hoa_gao;
            case HAT_MAM:
            default:
                return R.drawable.bg_tier_banner_hat_mam;
        }
    }

    @DrawableRes
    private static int illustrationFor(MemberTier tier) {
        switch (tier) {
            case CHOI_NON:
                return R.drawable.ill_tier_choi_non;
            case LA_XANH:
                return R.drawable.ill_tier_la_xanh;
            case HOA_GAO:
                return R.drawable.ill_tier_hoa_gao;
            case HAT_MAM:
            default:
                return R.drawable.ill_tier_hat_mam;
        }
    }

    private static String formatNumber(int value) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(Math.max(0, value));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
