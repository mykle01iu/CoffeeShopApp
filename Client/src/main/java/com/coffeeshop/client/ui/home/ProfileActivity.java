package com.coffeeshop.client.ui.home;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.PointsRepository;
import com.coffeeshop.client.data.UserRepository;
import com.coffeeshop.client.data.VoucherRepository;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.data.ProfileRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.UserProfile;
import com.coffeeshop.client.ui.auth.AuthChoiceActivity;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));

        ((TextView) findViewById(R.id.profileTitle)).setTypeface(FontUtils.lora(this, 600));

        findViewById(R.id.profileBackButton).setOnClickListener(view -> finish());

        // Edit Profile
        findViewById(R.id.profileEditButton).setOnClickListener(view ->
                startActivity(new Intent(this, EditProfileActivity.class)));

        // Points Card & History Sheet
        findViewById(R.id.profilePointsCard).setOnClickListener(view -> showPointsHistorySheet());

        // Menu Rows - Group 1: Đơn hàng & ưu đãi
        findViewById(R.id.profileOrdersRow).setOnClickListener(view ->
                startActivity(new Intent(this, OrdersActivity.class)));

        findViewById(R.id.profileVouchersRow).setOnClickListener(view -> showVouchersSheet());

        findViewById(R.id.profileFavoritesRow).setOnClickListener(view ->
                startActivity(new Intent(this, FavoritesActivity.class)));

        findViewById(R.id.profileMyReviewsRow).setOnClickListener(view -> showComingSoonToast("Đánh giá của tôi"));

        // Menu Rows - Group 2: Cá nhân
        findViewById(R.id.profileAddressRow).setOnClickListener(view ->
                startActivity(new Intent(this, AddressActivity.class)));

        findViewById(R.id.profilePaymentMethodRow).setOnClickListener(view -> showComingSoonToast("Phương thức thanh toán"));

        findViewById(R.id.profileReferralRow).setOnClickListener(view ->
                startActivity(new Intent(this, ReferralActivity.class)));

        // Menu Rows - Group 3: Bảo mật & cài đặt
        findViewById(R.id.profileChangePasswordRow).setOnClickListener(view -> Toast.makeText(this, R.string.profile_password_coming_soon, Toast.LENGTH_SHORT).show());

        findViewById(R.id.profileSettingsRow).setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));

        findViewById(R.id.profileSupportRow).setOnClickListener(view ->
                startActivity(new Intent(this, SupportActivity.class)));

        findViewById(R.id.profileAboutRow).setOnClickListener(view ->
                startActivity(new Intent(this, AboutActivity.class)));

        // Login / Logout buttons
        findViewById(R.id.profileLoginActionButton).setOnClickListener(view -> openAccountSignIn());

        findViewById(R.id.profileLogoutButton).setOnClickListener(view -> showLogoutConfirmationDialog());

        renderProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderProfile();
    }

    private void renderProfile() {
        boolean loggedIn = SessionManager.isLoggedIn(this);
        UserProfile user = UserRepository.getProfile(this);

        TextView nameText = findViewById(R.id.profileNameText);
        TextView identifierText = findViewById(R.id.profileIdentifierText);
        TextView pointsText = findViewById(R.id.profilePointsText);
        TextView tierText = findViewById(R.id.profileTierText);
        TextView voucherBadge = findViewById(R.id.profileVoucherBadgeText);
        ProgressBar pointsProgressBar = findViewById(R.id.profilePointsProgressBar);
        ImageView avatarImage = findViewById(R.id.profileAvatarImage);

        View loginButton = findViewById(R.id.profileLoginActionButton);
        View logoutButton = findViewById(R.id.profileLogoutButton);
        View editButton = findViewById(R.id.profileEditButton);

        nameText.setText(loggedIn ? SessionManager.getName(this) : getString(R.string.profile_guest_name));
        identifierText.setText(loggedIn ? SessionManager.getEmail(this) : getString(R.string.profile_login_to_sync));
        loginButton.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        logoutButton.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        editButton.setVisibility(loggedIn ? View.VISIBLE : View.GONE);
        if (loggedIn) ProfileRepository.fetchMe(this, new ProfileRepository.Callback() {
            @Override public void onSuccess(com.coffeeshop.client.data.remote.dto.UserProfileDto profile) { if (!isFinishing() && !isDestroyed()) { nameText.setText(profile.name); identifierText.setText(profile.email); } }
            @Override public void onError(String message, boolean authExpired) { if (authExpired) AuthExpiredHelper.handle(ProfileActivity.this, message, 802); }
        });

        if (user.avatarUri != null && !user.avatarUri.isEmpty()) {
            try {
                avatarImage.setImageURI(Uri.parse(user.avatarUri));
            } catch (Exception ignored) { }
        }

        int points = PointsRepository.getTotalPoints();
        String tier = PointsRepository.getTier();
        pointsText.setText(points + " điểm (Hạng " + tier + ")");
        if (pointsProgressBar != null) {
            pointsProgressBar.setMax(200);
            pointsProgressBar.setProgress(Math.min(200, points));
        }
        int remaining = PointsRepository.getRemainingToNextTier();
        if (remaining > 0) {
            tierText.setText("Còn " + remaining + " điểm nữa lên Hạng Vàng");
        } else {
            tierText.setText("Bạn đã đạt Hạng Vàng cao nhất");
        }

        if (voucherBadge != null) {
            int activeVouchers = VoucherRepository.getActiveCount();
            voucherBadge.setText(activeVouchers + " mã ›");
        }
    }

    private void showComingSoonToast(String featureName) {
        Toast.makeText(this, featureName + " - Tính năng sắp ra mắt", Toast.LENGTH_SHORT).show();
    }

    private void showPointsHistorySheet() {
        PointsHistoryBottomSheet sheet = new PointsHistoryBottomSheet();
        sheet.show(getSupportFragmentManager(), "PointsHistoryBottomSheet");
    }

    private void showVouchersSheet() {
        VoucherBottomSheet sheet = new VoucherBottomSheet();
        sheet.show(getSupportFragmentManager(), "VoucherBottomSheet");
    }



    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản không?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    AuthRepository.logout(this);
                    Intent intent = new Intent(this, AuthChoiceActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void openAccountSignIn() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
        startActivityForResult(intent, 802);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 802) renderProfile();
    }
}
