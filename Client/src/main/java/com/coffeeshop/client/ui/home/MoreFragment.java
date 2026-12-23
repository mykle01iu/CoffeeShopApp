package com.coffeeshop.client.ui.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.coffeeshop.client.BuildConfig;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.loyalty.LoyaltyStore;
import com.coffeeshop.client.loyalty.LoyaltyRepository;
import com.coffeeshop.client.loyalty.MemberTier;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.LocaleHelper;
import com.coffeeshop.client.ui.common.MmToast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.Locale;

/** Màn Khác: Thẻ thành viên, Hành trình nở hoa, Tiện ích, Tài khoản, Khác và Đăng xuất. */
public class MoreFragment extends Fragment {
    private static final String PREFS_LOYALTY = "mm_loyalty_prefs";
    private static final String KEY_LAST_TIER = "last_tier";

    private final LoyaltyRepository repo = LoyaltyStore.getInstance();

    private View moreScrollView;
    private View moreMemberContent;
    private int bottomNavInsetPx = 0;

    private TextView userNameText, beansPillText, tierTitleText;
    private ImageView tierIllustration;
    private View m2ProgressTrack, m2ProgressFill;
    private TextView m2ProgressLeft, m2ProgressRight;
    private ProgressBar tierProgressBar;
    private TextView pointsToNextText, levelUpGiftBtn, languageValueText;
    private View[] tierCircles;
    private ImageView[] tierIcons;
    private TextView[] tierLabels;
    private ValueAnimator progressAnimator;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_more, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        moreScrollView = view.findViewById(R.id.moreScrollView);
        moreMemberContent = view.findViewById(R.id.moreMemberContent);

        userNameText = view.findViewById(R.id.moreUserName);
        beansPillText = view.findViewById(R.id.moreBeansPillText);
        tierTitleText = view.findViewById(R.id.moreTierTitle);
        tierIllustration = view.findViewById(R.id.moreTierIllustration);
        m2ProgressTrack = view.findViewById(R.id.m2ProgressTrack);
        m2ProgressFill = view.findViewById(R.id.m2ProgressFill);
        m2ProgressLeft = view.findViewById(R.id.m2ProgressLeft);
        m2ProgressRight = view.findViewById(R.id.m2ProgressRight);
        tierProgressBar = view.findViewById(R.id.moreTierProgressBar);
        pointsToNextText = view.findViewById(R.id.morePointsToNextText);
        levelUpGiftBtn = view.findViewById(R.id.moreLevelUpGiftBtn);
        languageValueText = view.findViewById(R.id.moreLanguageValue);
        updateLanguageLabel();

        tierCircles = new View[] {
                view.findViewById(R.id.tierCircle1),
                view.findViewById(R.id.tierCircle2),
                view.findViewById(R.id.tierCircle3),
                view.findViewById(R.id.tierCircle4)
        };
        tierIcons = new ImageView[] {
                view.findViewById(R.id.tierIcon1),
                view.findViewById(R.id.tierIcon2),
                view.findViewById(R.id.tierIcon3),
                view.findViewById(R.id.tierIcon4)
        };
        tierLabels = new TextView[] {
                view.findViewById(R.id.tierLabel1),
                view.findViewById(R.id.tierLabel2),
                view.findViewById(R.id.tierLabel3),
                view.findViewById(R.id.tierLabel4)
        };

        applyInsets(view);
        bindClicks(view);

        TextView versionText = view.findViewById(R.id.moreVersionText);
        versionText.setText(getString(R.string.more_version_format, BuildConfig.VERSION_NAME));

        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
        syncMembership();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            render();
            syncMembership();
        }
    }

    public void refreshFromSync() {
        if (isAdded() && getView() != null) {
            render();
        }
    }

    private void syncMembership() {
        if (!isAdded()) return;
        Context ctx = requireContext();
        if (!SessionManager.isLoggedIn(ctx) || !com.coffeeshop.client.ui.common.NetworkUtils.isOnline(ctx)) {
            return;
        }
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(ctx, () -> {
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(this::render);
            }
        });
        com.coffeeshop.client.data.OrderRepository.fetchMyOrders(ctx, new com.coffeeshop.client.data.OrderRepository.OrdersCallback() {
            @Override
            public void onSuccess(java.util.List<com.coffeeshop.client.model.Order> orders) {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> render());
                }
            }

            @Override
            public void onError(String message, boolean authExpired) { }
        });
    }

    public void setBottomNavInsetHeight(int heightPx) {
        bottomNavInsetPx = heightPx;
        if (moreScrollView != null) {
            moreScrollView.setPadding(0, 0, 0, Math.max(dp(110), heightPx + dp(20)));
        }
    }

    private void applyInsets(View root) {
        final int padH = dp(20);
        final int padTop = dp(26);
        final int padBottom = dp(22);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            moreMemberContent.setPadding(padH, sys.top + padTop, padH, padBottom);
            int baseBottom = bottomNavInsetPx > 0 ? bottomNavInsetPx + dp(20) : (dp(110) + sys.bottom);
            moreScrollView.setPadding(0, 0, 0, baseBottom);
            return insets;
        });
    }

    private void bindClicks(View view) {
        view.findViewById(R.id.moreRedeemGiftBtn).setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openDeals(true);
            }
        });
        view.findViewById(R.id.moreMemberCodeBtn).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TierActivity.class)));
        View.OnClickListener openBenefits = v -> showTierBenefitsSheet();
        tierIllustration.setOnClickListener(openBenefits);
        tierTitleText.setOnClickListener(openBenefits);
        view.findViewById(R.id.moreTierBenefitsBtn).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TierActivity.class)));

        // 4c. Tiện ích
        view.findViewById(R.id.moreUtilOrders).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OrdersActivity.class)));
        view.findViewById(R.id.moreUtilBeans).setOnClickListener(v ->
                new PointsHistoryBottomSheet().show(getParentFragmentManager(), "PointsHistoryBottomSheet"));
        view.findViewById(R.id.moreUtilReviews).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReviewListActivity.class)));
        view.findViewById(R.id.moreUtilAddresses).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddressActivity.class)));

        // 4d. Tài khoản
        view.findViewById(R.id.moreRowProfile).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        view.findViewById(R.id.moreRowPassword).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class)));

        // 4e. Khác
        view.findViewById(R.id.moreRowAbout).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AboutActivity.class)));
        view.findViewById(R.id.moreRowSupport).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SupportActivity.class)));
        view.findViewById(R.id.moreRowLegal).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LegalActivity.class)));
        view.findViewById(R.id.moreRowLanguage).setOnClickListener(v -> showLanguagePickerSheet());

        // 4f. Đăng xuất
        view.findViewById(R.id.moreLogoutBtn).setOnClickListener(v -> confirmLogout());

        // 4g. Mạng xã hội (TODO: gắn link thật khi có)
        View.OnClickListener socialClick = v -> showComingSoon();
        view.findViewById(R.id.moreSocialFb).setOnClickListener(socialClick);
        view.findViewById(R.id.moreSocialTiktok).setOnClickListener(socialClick);
        view.findViewById(R.id.moreSocialIg).setOnClickListener(socialClick);
        view.findViewById(R.id.moreSocialYt).setOnClickListener(socialClick);
    }

    private void render() {
        if (getView() == null || !isAdded()) return;
        TextView reviewBadge = getView().findViewById(R.id.moreReviewBadge);
        if (reviewBadge != null) {
            int pendingReviews = new com.coffeeshop.client.data.RemoteReviewRepository(requireContext())
                    .getPendingReviews().size();
            reviewBadge.setVisibility(pendingReviews > 0 ? View.VISIBLE : View.GONE);
            reviewBadge.setText(String.valueOf(pendingReviews));
        }
        String storedName = SessionManager.getName(requireContext());
        String displayName = (storedName == null || storedName.trim().isEmpty())
                ? getString(R.string.home_guest_name)
                : storedName.trim();
        userNameText.setText(displayName);

        LoyaltyStore store = LoyaltyStore.getInstance();
        int beans = store.getBeansBalance();
        int qualifyingBeans = store.getTierQualifyingBeans();
        beansPillText.setText(formatNumber(beans));

        MemberTier currentTier = store.getCurrentTier();
        tierTitleText.setText(currentTier.titleWithEmoji());
        tierIllustration.setImageResource(illustrationFor(currentTier));

        MemberTier next = currentTier.nextTier();
        if (next == null) {
            m2ProgressLeft.setText(getString(R.string.more_m2_max_points_format, formatNumber(qualifyingBeans)));
            m2ProgressRight.setText(R.string.more_bloomed_max);
            pointsToNextText.setText(R.string.more_bloomed_max);
            levelUpGiftBtn.setText(getString(R.string.more_gift_level_up, currentTier.displayName));
            tierProgressBar.setProgress(100);
        } else {
            m2ProgressLeft.setText(getString(R.string.more_m2_progress_format,
                    formatNumber(qualifyingBeans), formatNumber(next.minPoints)));
            m2ProgressRight.setText(getString(R.string.more_m2_next_format, next.displayName));
            int remaining = store.getBeansToNext();
            pointsToNextText.setText(getString(R.string.more_points_to_next, remaining, next.displayName));
            levelUpGiftBtn.setText(getString(R.string.more_gift_level_up, next.displayName));
            int progress = Math.min(100, Math.max(8, Math.round(store.getTierProgress() * 100f)));
            tierProgressBar.setProgress(progress);
        }

        animateProgressBar(store.getTierProgress());
        if (com.coffeeshop.client.loyalty.LoyaltyStore.getInstance().isMembershipLoaded()) {
            checkLevelUp(currentTier);
        }

        MemberTier[] allTiers = MemberTier.values();
        int activeText = ContextCompat.getColor(requireContext(), R.color.mm_brown_text);
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.mm_brown_sub);
        int white = ContextCompat.getColor(requireContext(), R.color.mm_brown_card);
        int inactiveIcon = ContextCompat.getColor(requireContext(), R.color.mm_brown_tier_inactive);

        for (int i = 0; i < allTiers.length; i++) {
            boolean isCurrent = allTiers[i] == currentTier;
            tierCircles[i].setBackgroundResource(isCurrent
                    ? R.drawable.bg_brown_grad_oval
                    : R.drawable.bg_home_circle_white);
            tierIcons[i].setColorFilter(isCurrent ? white : inactiveIcon);
            tierLabels[i].setTextColor(isCurrent ? activeText : inactiveText);
            tierLabels[i].setTypeface(FontUtils.beVietnamPro(requireContext(), isCurrent ? 700 : 400));
        }
    }

    private void animateProgressBar(float fraction) {
        if (m2ProgressTrack == null || m2ProgressFill == null) return;
        final float clamped = Math.max(0f, Math.min(1f, fraction));
        Runnable startAnim = () -> {
            if (!isAdded() || m2ProgressTrack == null || m2ProgressFill == null) return;
            int trackWidth = m2ProgressTrack.getWidth();
            if (trackWidth <= 0) return;
            int targetWidth = clamped <= 0f ? 0 : Math.max(dp(8), Math.round(trackWidth * clamped));
            if (progressAnimator != null) progressAnimator.cancel();
            progressAnimator = ValueAnimator.ofInt(0, targetWidth);
            progressAnimator.setDuration(600L);
            progressAnimator.setInterpolator(new DecelerateInterpolator());
            progressAnimator.addUpdateListener(anim -> {
                ViewGroup.LayoutParams lp = m2ProgressFill.getLayoutParams();
                lp.width = (int) anim.getAnimatedValue();
                m2ProgressFill.setLayoutParams(lp);
            });
            progressAnimator.start();
        };
        if (m2ProgressTrack.getWidth() > 0) {
            m2ProgressTrack.post(startAnim);
        } else {
            m2ProgressTrack.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                           int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    if (right - left > 0) {
                        v.removeOnLayoutChangeListener(this);
                        v.post(startAnim);
                    }
                }
            });
        }
    }

    private void checkLevelUp(MemberTier currentTier) {
        String email = SessionManager.getEmail(requireContext());
        if (email == null || email.trim().isEmpty()) return;
        String key = KEY_LAST_TIER + "_" + email.trim().toLowerCase(Locale.ROOT);
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_LOYALTY, Context.MODE_PRIVATE);
        String saved = prefs.getString(key, null);
        if (saved != null) {
            try {
                MemberTier last = MemberTier.valueOf(saved);
                if (currentTier.ordinal() > last.ordinal()) {
                    tierIllustration.setScaleX(0.9f);
                    tierIllustration.setScaleY(0.9f);
                    tierIllustration.setAlpha(0f);
                    tierIllustration.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .alpha(1f)
                            .setDuration(300L)
                            .start();
                    View root = getView();
                    if (root != null) {
                        Snackbar.make(root,
                                getString(R.string.more_level_up_congrats, currentTier.displayName),
                                Snackbar.LENGTH_LONG).show();
                    }
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
        prefs.edit().putString(key, currentTier.name()).apply();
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

    private void showTierBenefitsSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_knit_snow);
        box.setPadding(dp(20), dp(16), dp(20), dp(28));

        TextView title = new TextView(requireContext());
        title.setText(R.string.more_tier_benefits_title);
        title.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_text));
        title.setTextSize(18f);
        title.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        box.addView(title);

        String[] lines = new String[] {
                "🌱 Hạt Mầm (0 Hạt Mộc): Tích luỹ Hạt Mộc mọi đơn hàng.",
                "🌿 Chồi Non (30 Hạt Mộc): Quà sinh nhật + ưu đãi riêng.",
                "🍃 Lá Xanh (200 Hạt Mộc): Freeship mỗi tháng + quà lên hạng.",
                "🌸 Hoa Gạo (600 Hạt Mộc): Đặc quyền ưu tiên & quà đặc biệt."
        };
        for (String line : lines) {
            TextView tv = new TextView(requireContext());
            tv.setText(line);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_text_dark));
            tv.setTextSize(14f);
            tv.setTypeface(FontUtils.beVietnamPro(requireContext(), 400));
            tv.setBackgroundResource(R.drawable.bg_brown_card);
            tv.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            box.addView(tv, lp);
        }
        dialog.setContentView(box);
        dialog.show();
    }

    private void confirmLogout() {
        new LogoutDialog().show(getParentFragmentManager(), "LogoutDialog");
    }

    private void updateLanguageLabel() {
        if (languageValueText == null || !isAdded()) return;
        String lang = LocaleHelper.getLanguage(requireContext());
        languageValueText.setText(LocaleHelper.LANG_EN.equals(lang)
                ? R.string.more_language_en
                : R.string.more_language_vi);
    }

    private void showLanguagePickerSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_knit_snow);
        box.setPadding(dp(20), dp(16), dp(20), dp(28));

        TextView title = new TextView(requireContext());
        title.setText(R.string.more_language_picker_title);
        title.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_text));
        title.setTextSize(18f);
        title.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        box.addView(title);

        String currentLang = LocaleHelper.getLanguage(requireContext());
        addLanguageOption(box, dialog, getString(R.string.more_language_vi),
                LocaleHelper.LANG_VI, LocaleHelper.LANG_VI.equals(currentLang));
        addLanguageOption(box, dialog, getString(R.string.more_language_en),
                LocaleHelper.LANG_EN, LocaleHelper.LANG_EN.equals(currentLang));

        dialog.setContentView(box);
        dialog.show();
    }

    private void addLanguageOption(LinearLayout parent, BottomSheetDialog dialog,
                                   String label, String langCode, boolean selected) {
        TextView row = new TextView(requireContext());
        row.setText(selected ? label + "  ✓" : label);
        row.setTextColor(ContextCompat.getColor(requireContext(),
                selected ? R.color.mm_brown_accent : R.color.mm_brown_text_dark));
        row.setTextSize(15f);
        row.setTypeface(FontUtils.beVietnamPro(requireContext(), selected ? 700 : 500));
        row.setBackgroundResource(selected ? R.drawable.bg_address_chip_selected : R.drawable.bg_brown_card);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        row.setOnClickListener(v -> {
            dialog.dismiss();
            if (!langCode.equals(LocaleHelper.getLanguage(requireContext()))) {
                LocaleHelper.setLanguage(requireContext(), langCode);
                updateLanguageLabel();
                MmToast.show(getActivity(),
                        getString(R.string.more_language_changed, label),
                        null);
            }
        });
        parent.addView(row, lp);
    }

    private void showMemberQrDialog() {
        if (!isAdded()) return;
        String email = SessionManager.getEmail(requireContext());
        String payload = (email != null && !email.trim().isEmpty())
                ? "MOCMIEN:" + email.trim()
                : "MOCMIEN:GUEST";

        android.app.Dialog dialog = new android.app.Dialog(requireContext());
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(24), dp(22), dp(24), dp(20));
        card.setBackgroundResource(R.drawable.bg_brown_card);

        TextView title = new TextView(requireContext());
        title.setText("Mã thành viên");
        title.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_text));
        title.setTextSize(17f);
        title.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        card.addView(title);

        TextView sub = new TextView(requireContext());
        sub.setText("Đưa mã này cho nhân viên tại quầy để tích Hạt Mộc");
        sub.setTextColor(ContextCompat.getColor(requireContext(), R.color.mm_brown_sub));
        sub.setTextSize(12.5f);
        sub.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        card.addView(sub, subLp);

        ImageView qrImg = new ImageView(requireContext());
        int sizePx = dp(190);
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(sizePx, sizePx);
        qrLp.topMargin = dp(16);
        try {
            com.google.zxing.common.BitMatrix matrix = new com.google.zxing.qrcode.QRCodeWriter().encode(
                    payload, com.google.zxing.BarcodeFormat.QR_CODE, sizePx, sizePx);
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                    sizePx, sizePx, android.graphics.Bitmap.Config.RGB_565);
            for (int x = 0; x < sizePx; x++) {
                for (int y = 0; y < sizePx; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? 0xFF491F12 : 0xFFFFFFFF);
                }
            }
            qrImg.setImageBitmap(bmp);
        } catch (Exception ignored) { }
        card.addView(qrImg, qrLp);

        TextView closeBtn = new TextView(requireContext());
        closeBtn.setText("Đóng");
        closeBtn.setTextColor(android.graphics.Color.WHITE);
        closeBtn.setTextSize(14f);
        closeBtn.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        closeBtn.setGravity(android.view.Gravity.CENTER);
        closeBtn.setBackgroundResource(R.drawable.bg_brown_grad_round);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        btnLp.topMargin = dp(18);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        card.addView(closeBtn, btnLp);

        dialog.setContentView(card);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            int width = Math.min(dp(320), getResources().getDisplayMetrics().widthPixels - dp(48));
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    private void showComingSoon() {
        Toast.makeText(requireContext(), R.string.more_coming_soon, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
