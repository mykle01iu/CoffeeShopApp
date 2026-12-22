package com.coffeeshop.client.ui.auth;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.HomeActivity;

import java.util.ArrayList;
import java.util.List;

/** Màn 3: Đăng nhập gộp Email/SĐT + Mật khẩu (kiểu MT5C "Mùa nước nổi"). */
public class EmailLoginActivity extends AppCompatActivity {

    private EditText identifierInput;
    private EditText passwordInput;
    private View identifierBox;
    private View passwordBox;
    private TextView errorView;
    private View loginBtn;
    private ProgressBar loginSpinner;
    private TextView loginBtnText;
    private ImageButton passwordToggle;

    private boolean passwordVisible = false;
    private boolean loggingIn = false;
    private final List<Animator> activeAnimators = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_email_login);
        FontUtils.applyInter(findViewById(android.R.id.content));

        SystemInsets.applyTopMargin(findViewById(R.id.emailBackButton));
        SystemInsets.applyTopMargin(findViewById(R.id.emailLanguage));
        SystemInsets.applyScrollImePadding(findViewById(R.id.mtLoginScroll));

        ImageView bgImage = findViewById(R.id.mtLoginBgImage);
        int mienTayRes = getResources().getIdentifier("bg_login_mientay", "drawable", getPackageName());
        bgImage.setImageResource(mienTayRes != 0 ? mienTayRes : R.drawable.bg_login);

        ((TextView) findViewById(R.id.mtEyebrow)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.emailWelcomeText)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.mtForgotPassword)).setTypeface(FontUtils.beVietnamPro(this, 600));

        if (SessionManager.consumeExpired(this)) {
            Toast.makeText(this, R.string.session_expired_message, Toast.LENGTH_LONG).show();
        }

        identifierInput = findViewById(R.id.emailLoginInput);
        passwordInput = findViewById(R.id.mtPasswordInput);
        identifierBox = findViewById(R.id.mtIdentifierBox);
        passwordBox = findViewById(R.id.mtPasswordBox);
        errorView = findViewById(R.id.emailLoginError);
        loginBtn = findViewById(R.id.emailContinueButton);
        loginSpinner = findViewById(R.id.mtLoginSpinner);
        loginBtnText = findViewById(R.id.mtLoginBtnText);
        passwordToggle = findViewById(R.id.mtPasswordToggle);

        loginBtnText.setTypeface(FontUtils.beVietnamPro(this, 700));

        String saved = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        if (saved != null && !saved.trim().isEmpty()) {
            identifierInput.setText(saved.trim());
        }

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearErrors();
                updateLoginButtonState();
            }
            @Override public void afterTextChanged(Editable s) { }
        };
        identifierInput.addTextChangedListener(watcher);
        passwordInput.addTextChangedListener(watcher);

        passwordToggle.setOnClickListener(v -> togglePasswordVisibility());
        findViewById(R.id.emailBackButton).setOnClickListener(v -> finish());
        findViewById(R.id.emailLanguage).setOnClickListener(
                v -> MmToast.show(this, "Sắp có tiếng Anh"));
        findViewById(R.id.mtForgotPassword).setOnClickListener(v -> showForgotPasswordSheet());

        loginBtn.setOnClickListener(v -> attemptLogin());
        updateLoginButtonState();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String saved = intent != null ? intent.getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER) : null;
        if (saved != null && !saved.trim().isEmpty()) {
            identifierInput.setText(saved.trim());
            passwordInput.setText("");
            passwordInput.requestFocus();
        }
    }

    private void showForgotPasswordSheet() {
        String currentId = identifierInput.getText().toString().trim();
        ForgotPasswordSheet.newInstance(currentId)
                .show(getSupportFragmentManager(), "forgot_password_sheet");
    }

    @Override
    protected void onResume() {
        super.onResume();
        startAmbientAnimations();
    }

    @Override
    protected void onPause() {
        stopAmbientAnimations();
        super.onPause();
    }

    private void togglePasswordVisibility() {
        passwordVisible = !passwordVisible;
        int sel = passwordInput.getSelectionEnd();
        passwordInput.setTransformationMethod(passwordVisible
                ? HideReturnsTransformationMethod.getInstance()
                : PasswordTransformationMethod.getInstance());
        passwordToggle.setImageResource(passwordVisible ? R.drawable.ic_mt_eye_off : R.drawable.ic_mt_eye);
        if (sel >= 0) passwordInput.setSelection(Math.min(sel, passwordInput.length()));
    }

    private void updateLoginButtonState() {
        boolean ready = !loggingIn
                && identifierInput.getText().toString().trim().length() > 0
                && passwordInput.getText().toString().length() > 0;
        loginBtn.setEnabled(ready);
        loginBtn.setAlpha(ready ? 1.0f : 0.5f);
    }

    private void clearErrors() {
        errorView.setVisibility(View.GONE);
        identifierBox.setBackgroundResource(R.drawable.bg_mt_input_pill);
        passwordBox.setBackgroundResource(R.drawable.bg_mt_input_pill);
    }

    private void setLoading(boolean loading) {
        loggingIn = loading;
        identifierInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
        passwordToggle.setEnabled(!loading);
        loginSpinner.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginBtnText.setText(loading ? R.string.mt_login_loading : R.string.mt_login_cta);
        updateLoginButtonState();
    }

    private void attemptLogin() {
        if (loggingIn) return;
        String identifier = identifierInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (!AuthValidation.isValidIdentifier(identifier)) {
            identifierBox.setBackgroundResource(R.drawable.bg_mt_input_pill_error);
            errorView.setText(R.string.mt_login_error_format);
            errorView.setVisibility(View.VISIBLE);
            return;
        }
        if (password.isEmpty()) {
            passwordBox.setBackgroundResource(R.drawable.bg_mt_input_pill_error);
            return;
        }
        if (!NetworkUtils.isOnline(this)) {
            MmToast.showError(this, getString(R.string.mt_login_error_network), null);
            return;
        }

        clearErrors();
        setLoading(true);

        AuthRepository.login(this, identifier, password, new AuthRepository.Callback() {
            @Override
            public void onSuccess() {
                if (!UiGuard.isAlive(EmailLoginActivity.this)) return;
                setLoading(false);
                if (getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, false)) {
                    setResult(RESULT_OK);
                    finish();
                    return;
                }
                Intent home = new Intent(EmailLoginActivity.this, HomeActivity.class);
                home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(home);
                finish();
            }

            @Override
            public void onError(String errorMessage) {
                if (!UiGuard.isAlive(EmailLoginActivity.this)) return;
                setLoading(false);
                if (!NetworkUtils.isOnline(EmailLoginActivity.this)) {
                    MmToast.showError(EmailLoginActivity.this, getString(R.string.mt_login_error_network), null);
                    return;
                }
                identifierBox.setBackgroundResource(R.drawable.bg_mt_input_pill_error);
                passwordBox.setBackgroundResource(R.drawable.bg_mt_input_pill_error);
                errorView.setText(R.string.mt_login_error_credentials);
                errorView.setVisibility(View.VISIBLE);
            }
        });
    }

    private void startAmbientAnimations() {
        stopAmbientAnimations();
        if (isReducedMotionEnabled()) return;

        int screenW = getResources().getDisplayMetrics().widthPixels;
        float startX = -dp(60);
        float endX = screenW + dp(50);

        startDrift(findViewById(R.id.mtLucBinh1), startX, endX, 26_000L, 4_000L);
        startDrift(findViewById(R.id.mtLucBinh2), startX, endX, 32_000L, 18_000L);
        startDrift(findViewById(R.id.mtLucBinh3), startX, endX, 30_000L, 10_000L);

        View dragonfly = findViewById(R.id.mtChuonChuon);
        if (dragonfly != null) {
            ObjectAnimator dx = ObjectAnimator.ofFloat(dragonfly, View.TRANSLATION_X, 0f, dp(8));
            dx.setDuration(3_000L);
            dx.setRepeatCount(ValueAnimator.INFINITE);
            dx.setRepeatMode(ValueAnimator.REVERSE);

            ObjectAnimator dy = ObjectAnimator.ofFloat(dragonfly, View.TRANSLATION_Y, 0f, -dp(6));
            dy.setDuration(3_000L);
            dy.setRepeatCount(ValueAnimator.INFINITE);
            dy.setRepeatMode(ValueAnimator.REVERSE);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(dx, dy);
            set.start();
            activeAnimators.add(set);
        }
    }

    private void startDrift(View view, float startX, float endX, long durationMs, long playOffsetMs) {
        if (view == null) return;
        ObjectAnimator anim = ObjectAnimator.ofFloat(view, View.TRANSLATION_X, startX, endX);
        anim.setDuration(durationMs);
        anim.setInterpolator(new LinearInterpolator());
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.RESTART);
        anim.setCurrentPlayTime(playOffsetMs);
        anim.start();
        activeAnimators.add(anim);
    }

    private void stopAmbientAnimations() {
        for (Animator a : activeAnimators) {
            a.cancel();
        }
        activeAnimators.clear();
    }

    private boolean isReducedMotionEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) {
            return true;
        }
        float scale = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        return scale == 0f;
    }

    private float dp(int dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}
