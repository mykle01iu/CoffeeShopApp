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
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.StateView;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.UiGuard;

public class ProfileActivity extends AppCompatActivity {
    private boolean fetchingProfile;
    private StateView profileState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        profileState = new StateView(findViewById(R.id.profileStateView));
        SystemInsets.applyEdgeToEdge(this);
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

        findViewById(R.id.profileMyReviewsRow).setOnClickListener(view -> showComingSoonToast(getString(R.string.profile_reviews_coming_soon)));

        // Menu Rows - Group 2: Cá nhân
        findViewById(R.id.profileAddressRow).setOnClickListener(view ->
                startActivity(new Intent(this, AddressActivity.class)));

        findViewById(R.id.profilePaymentMethodRow).setOnClickListener(view -> showComingSoonToast(getString(R.string.profile_payment_coming_soon)));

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
        if (loggedIn) {
            String savedName = SessionManager.getName(this);
            if (savedName == null || savedName.trim().isEmpty()) {
                findViewById(R.id.profileContent).setVisibility(View.GONE);
                profileState.showLoading();
                loadProfile(nameText, identifierText, true);
            } else {
                profileState.showContent();
                findViewById(R.id.profileContent).setVisibility(View.VISIBLE);
                if (NetworkUtils.isOnline(this)) loadProfile(nameText, identifierText, false);
            }
        }

        if (user.avatarUri != null && !user.avatarUri.isEmpty()) {
            try {
                avatarImage.setImageURI(Uri.parse(user.avatarUri));
            } catch (Exception ignored) { }
        }

        int points = PointsRepository.getTotalPoints();
        String tier = PointsRepository.getTier();
        pointsText.setText(getString(R.string.profile_points_summary, points, tier));
        if (pointsProgressBar != null) {
            pointsProgressBar.setMax(200);
            pointsProgressBar.setProgress(Math.min(200, points));
        }
        int remaining = PointsRepository.getRemainingToNextTier();
        if (remaining > 0) {
            tierText.setText(getString(R.string.profile_points_to_gold, remaining));
        } else {
            tierText.setText(R.string.profile_gold_reached);
        }

        if (voucherBadge != null) {
            int activeVouchers = VoucherRepository.getActiveCount();
            voucherBadge.setText(getString(R.string.profile_voucher_count, activeVouchers));
        }
    }

    private void loadProfile(TextView nameText, TextView emailText, boolean requiredForDisplay) {
        if (fetchingProfile || !SessionManager.isLoggedIn(this)) return;
        if (!NetworkUtils.isOnline(this)) {
            if (requiredForDisplay) profileState.showError(getString(R.string.offline_message), v -> loadProfile(nameText, emailText, true));
            return;
        }
        fetchingProfile = true;
        ProfileRepository.fetchMe(this, new ProfileRepository.Callback() {
            @Override public void onSuccess(com.coffeeshop.client.data.remote.dto.UserProfileDto profile) {
                fetchingProfile = false;
                if (!UiGuard.isAlive(ProfileActivity.this)) return;
                if (profile != null) {
                    nameText.setText(profile.name == null ? "" : profile.name);
                    emailText.setText(profile.email == null ? "" : profile.email);
                }
                profileState.showContent();
                findViewById(R.id.profileContent).setVisibility(View.VISIBLE);
            }
            @Override public void onError(String message, boolean authExpired) {
                fetchingProfile = false;
                if (!UiGuard.isAlive(ProfileActivity.this)) return;
                if (authExpired) AuthExpiredHelper.handle(ProfileActivity.this, message, 802);
                else if ((SessionManager.getName(ProfileActivity.this) == null || SessionManager.getName(ProfileActivity.this).trim().isEmpty())) {
                    findViewById(R.id.profileContent).setVisibility(View.GONE);
                    profileState.showError(message, v -> loadProfile(nameText, emailText, true));
                }
            }
        });
    }

    private void showComingSoonToast(String featureName) {
        Toast.makeText(this, getString(R.string.profile_coming_soon_format, featureName), Toast.LENGTH_SHORT).show();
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
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_logout_title)
                .setMessage(R.string.profile_logout_message)
                .setPositiveButton(R.string.profile_logout_confirm, (dialog, which) -> {
                    AuthRepository.logout(this);
                    Intent intent = new Intent(this, EmailLoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.common_cancel, null)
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
