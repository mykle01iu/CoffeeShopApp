package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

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
import com.coffeeshop.client.loyalty.DemoLoyaltyRepository;
import com.coffeeshop.client.loyalty.LoyaltyRepository;
import com.coffeeshop.client.loyalty.MemberTier;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

/** Màn Khác: Thẻ thành viên, Hành trình nở hoa, Tiện ích, Tài khoản, Khác và Đăng xuất. */
public class MoreFragment extends Fragment {
    private final LoyaltyRepository repo = DemoLoyaltyRepository.getInstance();

    private View moreScrollView;
    private View moreMemberContent;
    private int bottomNavInsetPx = 0;

    private TextView userNameText, beansPillText, tierTitleText;
    private ProgressBar tierProgressBar;
    private TextView pointsToNextText, levelUpGiftBtn;
    private View[] tierCircles;
    private ImageView[] tierIcons;
    private TextView[] tierLabels;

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
        tierProgressBar = view.findViewById(R.id.moreTierProgressBar);
        pointsToNextText = view.findViewById(R.id.morePointsToNextText);
        levelUpGiftBtn = view.findViewById(R.id.moreLevelUpGiftBtn);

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
    }

    public void setBottomNavInsetHeight(int heightPx) {
        bottomNavInsetPx = heightPx;
        if (moreScrollView != null) {
            moreScrollView.setPadding(0, 0, 0, Math.max(dp(110), heightPx + dp(20)));
        }
    }

    private void applyInsets(View root) {
        final int padH = dp(20);
        final int padTop = dp(40);
        final int padBottom = dp(26);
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
                Toast.makeText(requireContext(), R.string.home_coming_soon, Toast.LENGTH_SHORT).show());
        view.findViewById(R.id.moreTierBenefitsBtn).setOnClickListener(v -> showTierBenefitsDialog());
        levelUpGiftBtn.setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.more_coming_soon, Toast.LENGTH_SHORT).show());
        view.findViewById(R.id.moreBirthdayGiftBtn).setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.more_coming_soon, Toast.LENGTH_SHORT).show());

        // 4c. Tiện ích
        view.findViewById(R.id.moreUtilOrders).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), OrdersActivity.class)));
        view.findViewById(R.id.moreUtilBeans).setOnClickListener(v ->
                new PointsHistoryBottomSheet().show(getParentFragmentManager(), "PointsHistoryBottomSheet"));
        // TODO: Mở màn Cửa hàng / Đánh giá đơn / Hộp thư khi triển khai.
        view.findViewById(R.id.moreUtilStores).setOnClickListener(v -> showComingSoon());
        view.findViewById(R.id.moreUtilReviews).setOnClickListener(v -> showComingSoon());
        view.findViewById(R.id.moreUtilAddresses).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddressActivity.class)));
        view.findViewById(R.id.moreUtilInbox).setOnClickListener(v -> showComingSoon());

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
        view.findViewById(R.id.moreRowLanguage).setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.more_coming_soon, Toast.LENGTH_SHORT).show());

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
        String storedName = SessionManager.getName(requireContext());
        String displayName = (storedName == null || storedName.trim().isEmpty())
                ? getString(R.string.home_guest_name)
                : storedName.trim();
        userNameText.setText(displayName);

        int beans = repo.getBeansBalance();
        beansPillText.setText(String.valueOf(beans));

        MemberTier currentTier = MemberTier.tierOf(beans);
        tierTitleText.setText(currentTier.displayName.toUpperCase(new Locale("vi", "VN")));

        MemberTier next = currentTier.nextTier();
        if (next == null) {
            pointsToNextText.setText(R.string.more_bloomed_max);
            levelUpGiftBtn.setText(getString(R.string.more_gift_level_up, currentTier.displayName));
            tierProgressBar.setProgress(100);
        } else {
            int remaining = MemberTier.pointsToNext(beans);
            pointsToNextText.setText(getString(R.string.more_points_to_next, remaining, next.displayName));
            levelUpGiftBtn.setText(getString(R.string.more_gift_level_up, next.displayName));
            int span = Math.max(1, next.minPoints - currentTier.minPoints);
            int progress = Math.min(100, Math.max(8, Math.round(((beans - currentTier.minPoints) * 100f) / span)));
            tierProgressBar.setProgress(progress);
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

    private void showTierBenefitsDialog() {
        String msg = "1. Hạt Mầm (0 Hạt Mộc): Tích luỹ Hạt Mộc mọi đơn hàng.\n"
                + "2. Chồi Non (200 Hạt Mộc): Quà sinh nhật + ưu đãi riêng.\n"
                + "3. Lá Xanh (600 Hạt Mộc): Freeship mỗi tháng + quà lên hạng.\n"
                + "4. Hoa Gạo (1.500 Hạt Mộc): Đặc quyền ưu tiên & quà đặc biệt.";
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.more_journey_title)
                .setMessage(msg)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_logout_title)
                .setMessage(R.string.profile_logout_message)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.profile_logout_confirm, (dialog, which) -> {
                    AuthRepository.logout(requireContext());
                    Intent intent = new Intent(requireContext(), EmailLoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    if (getActivity() != null) getActivity().finish();
                })
                .show();
    }

    private void showComingSoon() {
        Toast.makeText(requireContext(), R.string.more_coming_soon, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
