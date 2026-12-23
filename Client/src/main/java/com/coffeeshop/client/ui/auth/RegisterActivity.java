package com.coffeeshop.client.ui.auth;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.HomeActivity;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {
    private static final String PREFS_PROFILE_LOCAL = "profile_local";
    private static final String[] ZODIAC = {
            "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    };

    private boolean registerInFlight;
    private String selectedSalutation = "Anh";

    private FireworksView fireworksView;
    private PetalsView petalsView;
    private View registerButtonWrapper;
    private View registerBtnShimmer;
    private final List<Animator> festiveAnimators = new ArrayList<>();
    private ObjectAnimator shimmerAnim;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        SystemInsets.applyTopMargin(findViewById(R.id.registerBackButton));
        SystemInsets.applyTopMargin(findViewById(R.id.lanternOverlay));
        SystemInsets.applyScrollImePadding(findViewById(R.id.registerScrollView));

        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.registerTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.registerHeading)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.salutationLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        TextView nameLabel = findViewById(R.id.nameLabel);
        TextView birthDateLabel = findViewById(R.id.birthDateLabel);
        TextView emailLabel = findViewById(R.id.emailLabel);
        TextView phoneLabel = findViewById(R.id.registerPhoneLabel);
        TextView passwordLabel = findViewById(R.id.passwordLabel);
        nameLabel.setTypeface(FontUtils.beVietnamPro(this, 600));
        birthDateLabel.setTypeface(FontUtils.beVietnamPro(this, 600));
        emailLabel.setTypeface(FontUtils.beVietnamPro(this, 600));
        phoneLabel.setTypeface(FontUtils.beVietnamPro(this, 600));
        passwordLabel.setTypeface(FontUtils.beVietnamPro(this, 600));
        setRequiredLabel(nameLabel, "Họ tên *");
        setRequiredLabel(birthDateLabel, "Ngày sinh *");
        setRequiredLabel(emailLabel, "Email *");
        setRequiredLabel(passwordLabel, "Mật khẩu *");

        fireworksView = findViewById(R.id.registerFireworks);
        petalsView = findViewById(R.id.registerPetals);
        registerButtonWrapper = findViewById(R.id.registerButtonWrapper);
        registerBtnShimmer = findViewById(R.id.registerBtnShimmer);

        TextView anhBtn = findViewById(R.id.salutationAnhBtn);
        TextView chiBtn = findViewById(R.id.salutationChiBtn);
        updateSalutationPills(anhBtn, chiBtn);
        anhBtn.setOnClickListener(v -> {
            selectedSalutation = "Anh";
            updateSalutationPills(anhBtn, chiBtn);
        });
        chiBtn.setOnClickListener(v -> {
            selectedSalutation = "Chị";
            updateSalutationPills(anhBtn, chiBtn);
        });

        EditText nameInput = findViewById(R.id.nameInput);
        EditText birthDateInput = findViewById(R.id.birthDateInput);
        EditText identifierInput = findViewById(R.id.registerEmailInput);
        EditText phoneInput = findViewById(R.id.registerPhoneInput);
        EditText passwordInput = findViewById(R.id.registerPasswordInput);
        View passwordBox = findViewById(R.id.registerPasswordBox);
        EditText confirmPasswordInput = findViewById(R.id.confirmPasswordInput);

        TextView nameError = findViewById(R.id.nameErrorText);
        TextView birthDateError = findViewById(R.id.birthDateErrorText);
        TextView emailError = findViewById(R.id.emailErrorText);
        TextView phoneError = findViewById(R.id.registerPhoneErrorText);
        TextView passwordError = findViewById(R.id.passwordErrorText);
        TextView confirmPasswordError = findViewById(R.id.confirmPasswordErrorText);
        TextView generalError = findViewById(R.id.registerGeneralErrorText);
        TextView existingEmailAction = findViewById(R.id.existingEmailAction);

        View zodiacRow = findViewById(R.id.birthDateZodiacRow);
        TextView zodiacChip = findViewById(R.id.birthDateZodiacChip);
        zodiacChip.setTypeface(FontUtils.beVietnamPro(this, 600));

        View emailSuggestRow = findViewById(R.id.emailSuggestRow);
        bindEmailChip(findViewById(R.id.emailSuggestGmail), identifierInput, emailSuggestRow, "@gmail.com");
        bindEmailChip(findViewById(R.id.emailSuggestYahoo), identifierInput, emailSuggestRow, "@yahoo.com");
        bindEmailChip(findViewById(R.id.emailSuggestOutlook), identifierInput, emailSuggestRow, "@outlook.com");

        View strengthRow = findViewById(R.id.tetStrengthRow);
        View[] strengthSegs = {
                findViewById(R.id.tetSeg1),
                findViewById(R.id.tetSeg2),
                findViewById(R.id.tetSeg3),
                findViewById(R.id.tetSeg4)
        };
        TextView strengthLabel = findViewById(R.id.tetStrengthLabel);
        strengthLabel.setTypeface(FontUtils.beVietnamPro(this, 600));

        attachInputFocusState(nameInput, nameInput, nameError);
        attachInputFocusState(identifierInput, identifierInput, emailError);
        attachInputFocusState(phoneInput, phoneInput, phoneError);
        attachInputFocusState(passwordInput, passwordBox, passwordError);

        ImageButton passwordVisibilityButton = findViewById(R.id.registerPasswordVisibilityButton);
        ImageButton confirmPasswordVisibilityButton = findViewById(R.id.confirmPasswordVisibilityButton);
        CheckBox termsCheckBox = findViewById(R.id.termsCheckBox);
        TextView registerButton = findViewById(R.id.registerButton);
        registerButton.setTypeface(FontUtils.beVietnamPro(this, 700));
        ProgressBar registerProgress = findViewById(R.id.registerProgress);
        View registerArrow = findViewById(R.id.registerArrowIcon);

        registerButtonWrapper.setClipToOutline(true);
        registerButtonWrapper.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int btnWidth = r - l;
            if (btnWidth > 0 && btnWidth != (or - ol)) {
                ViewGroup.LayoutParams lp = registerBtnShimmer.getLayoutParams();
                lp.width = Math.round(btnWidth * 0.30f);
                registerBtnShimmer.setLayoutParams(lp);
                startShimmerIfAllowed();
            }
        });

        findViewById(R.id.registerBackButton).setOnClickListener(view -> finish());
        findViewById(R.id.loginAction).setOnClickListener(view -> finish());
        findViewById(R.id.termsLegalAction).setOnClickListener(view ->
                Toast.makeText(this, R.string.register_terms_notice, Toast.LENGTH_SHORT).show());

        String initialEmail = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        if (AuthValidation.isValidEmail(initialEmail)) {
            identifierInput.setText(initialEmail.trim());
        } else if (AuthValidation.isValidIdentifier(initialEmail)) {
            phoneInput.setText(AuthValidation.normalizeIdentifier(initialEmail));
        }

        Runnable refreshButton = () -> {
            if (registerInFlight) return;
            boolean valid = AuthValidation.validateName(nameInput.getText().toString()) == null
                    && !birthDateInput.getText().toString().trim().isEmpty()
                    && AuthValidation.isValidEmail(identifierInput.getText().toString())
                    && AuthValidation.validatePhone(phoneInput.getText().toString(), false) == null
                    && isValidPassword(passwordInput.getText().toString())
                    && termsCheckBox.isChecked();
            registerButton.setEnabled(valid);
            registerButtonWrapper.setEnabled(valid);
            registerButtonWrapper.setAlpha(valid ? 1.0f : 0.5f);
        };

        addErrorClearingWatcher(nameInput, nameInput, nameError, refreshButton);
        addErrorClearingWatcher(phoneInput, phoneInput, phoneError, refreshButton);
        addErrorClearingWatcher(confirmPasswordInput, confirmPasswordInput, confirmPasswordError, refreshButton);

        identifierInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    clearError(emailError, identifierInput, identifierInput.hasFocus());
                }
                String text = s.toString().trim();
                emailSuggestRow.setVisibility(!text.isEmpty() && !text.contains("@") ? View.VISIBLE : View.GONE);
                refreshButton.run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        passwordInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    clearError(passwordError, passwordBox, passwordInput.hasFocus());
                }
                updateStrengthBar(s.toString(), strengthRow, strengthSegs, strengthLabel);
                refreshButton.run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        getSupportFragmentManager().setFragmentResultListener(BirthdayWheelSheet.REQUEST_KEY, this, (key, bundle) -> {
            int day = bundle.getInt(BirthdayWheelSheet.EXTRA_DAY);
            int month = bundle.getInt(BirthdayWheelSheet.EXTRA_MONTH);
            int year = bundle.getInt(BirthdayWheelSheet.EXTRA_YEAR);
            birthDateInput.setText(String.format(Locale.ROOT, "%02d/%02d/%04d", day, month, year));
            clearError(birthDateError, birthDateInput, false);
            zodiacChip.setText("Tuổi " + zodiacOf(year));
            zodiacRow.setVisibility(View.VISIBLE);
            refreshButton.run();
        });

        birthDateInput.setOnClickListener(view -> showBirthDateWheelSheet(birthDateInput));

        setupPasswordToggle(passwordInput, passwordVisibilityButton);
        setupPasswordToggle(confirmPasswordInput, confirmPasswordVisibilityButton);

        passwordInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE && registerButton.isEnabled()) {
                registerButton.performClick();
                return true;
            }
            return false;
        });

        refreshButton.run();

        registerButtonWrapper.setOnClickListener(view -> registerButton.performClick());
        registerButton.setOnClickListener(view -> {
            if (registerInFlight) return;
            String name = nameInput.getText().toString().trim();
            String birthDate = birthDateInput.getText().toString().trim();
            String identifier = identifierInput.getText().toString().trim();
            String phone = phoneInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            confirmPasswordInput.setText(password);

            clearError(nameError, nameInput, nameInput.hasFocus());
            clearError(birthDateError, birthDateInput, false);
            clearError(emailError, identifierInput, identifierInput.hasFocus());
            clearError(phoneError, phoneInput, phoneInput.hasFocus());
            clearError(passwordError, passwordBox, passwordInput.hasFocus());
            clearError(confirmPasswordError, confirmPasswordInput, false);
            generalError.setVisibility(View.GONE);
            existingEmailAction.setVisibility(View.GONE);

            AuthValidation.Error nameValidation = AuthValidation.validateName(name);
            if (nameValidation != null) {
                showError(nameError, nameInput, getString(AuthValidation.messageRes(nameValidation)));
                nameInput.requestFocus();
                return;
            }
            if (birthDate.isEmpty()) {
                showError(birthDateError, birthDateInput, "Vui lòng chọn ngày sinh.");
                return;
            }
            AuthValidation.Error emailValidation = AuthValidation.validateEmail(identifier);
            if (emailValidation != null) {
                showError(emailError, identifierInput, getString(AuthValidation.messageRes(emailValidation)));
                identifierInput.requestFocus();
                return;
            }
            AuthValidation.Error phoneValidation = AuthValidation.validatePhone(phone, false);
            if (phoneValidation != null) {
                showError(phoneError, phoneInput, getString(AuthValidation.messageRes(phoneValidation)));
                phoneInput.requestFocus();
                return;
            }
            if (!isValidPassword(password)) {
                showError(passwordError, passwordBox, "Mật khẩu tối thiểu 6 ký tự.");
                passwordInput.requestFocus();
                return;
            }
            if (!NetworkUtils.isOnline(this)) {
                Snack.show(findViewById(android.R.id.content), "Không kết nối được, thử lại", Snackbar.LENGTH_LONG).show();
                return;
            }

            hideKeyboard(passwordInput);
            registerButton.setEnabled(false);
            registerButtonWrapper.setAlpha(0.72f);
            registerButton.setText(R.string.register_processing);
            registerArrow.setVisibility(View.GONE);
            registerProgress.setVisibility(View.VISIBLE);
            registerInFlight = true;

            // TODO(backend): When POST /api/auth/register/send-otp is implemented on backend,
            // call OtpRepository.sendRegisterOtp(identifier) and open PasswordActivity with MODE_REGISTER.
            String backendGender = com.coffeeshop.client.ui.common.AvatarProvider.toBackendGender(selectedSalutation);
            AuthRepository.register(this, name, identifier, phone, password, birthDate, backendGender, new AuthRepository.Callback() {
                @Override
                public void onSuccess() {
                    if (!UiGuard.isAlive(RegisterActivity.this)) return;
                    registerInFlight = false;
                    com.coffeeshop.client.ui.common.AvatarProvider.saveSalutation(
                            RegisterActivity.this, identifier, selectedSalutation);
                    if (!phone.isEmpty()) {
                        com.coffeeshop.client.ui.common.AvatarProvider.saveSalutation(
                                RegisterActivity.this, phone, selectedSalutation);
                    }
                    // TODO: Bỏ PUT hồ sơ sau đăng ký khi backend triển khai birthday/gender trong API đăng ký
                    com.coffeeshop.client.data.ProfileRepository.updateProfile(
                            getApplicationContext(),
                            name,
                            phone.isEmpty() ? null : phone,
                            birthDate,
                            backendGender,
                            new com.coffeeshop.client.data.ProfileRepository.Callback() {
                                @Override public void onSuccess(com.coffeeshop.client.data.remote.dto.UserProfileDto profile) {
                                    com.coffeeshop.client.data.ProfileRepository.fetchMe(getApplicationContext(), null);
                                }
                                @Override public void onError(String message, boolean authExpired) {
                                    com.coffeeshop.client.data.ProfileRepository.fetchMe(getApplicationContext(), null);
                                }
                            });
                    if (getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, false)) {
                        setResult(RESULT_OK);
                        finish();
                        return;
                    }
                    Intent home = new Intent(RegisterActivity.this, HomeActivity.class);
                    home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(home);
                    finish();
                }

                @Override
                public void onError(String errorMessage) {
                    if (!UiGuard.isAlive(RegisterActivity.this)) return;
                    registerInFlight = false;
                    if (getString(R.string.auth_email_exists).equals(errorMessage)) {
                        showError(emailError, identifierInput, "Email đã được đăng ký");
                        existingEmailAction.setVisibility(View.VISIBLE);
                        existingEmailAction.setOnClickListener(v -> {
                            Intent intent = new Intent(RegisterActivity.this, EmailLoginActivity.class)
                                    .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, identifierInput.getText().toString().trim());
                            if (getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, false)) {
                                intent.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
                            }
                            startActivity(intent);
                        });
                    } else if ("Số điện thoại đã tồn tại".equals(errorMessage)
                            || "Số điện thoại Việt Nam không hợp lệ".equals(errorMessage)) {
                        showError(phoneError, phoneInput, errorMessage);
                        phoneInput.requestFocus();
                    } else if (getString(R.string.offline_message).equals(errorMessage)
                            || (errorMessage != null && errorMessage.toLowerCase(Locale.ROOT).contains("kết nối"))) {
                        Snack.show(findViewById(android.R.id.content), "Không kết nối được, thử lại", Snackbar.LENGTH_LONG).show();
                    } else {
                        generalError.setText(errorMessage);
                        generalError.setVisibility(View.VISIBLE);
                    }
                    refreshButton.run();
                    registerButton.setText("TIẾP TỤC");
                    registerArrow.setVisibility(View.VISIBLE);
                    registerProgress.setVisibility(View.GONE);
                }
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (fireworksView != null) fireworksView.start();
        if (petalsView != null) petalsView.start();
        startLanternAnimations();
        startShimmerIfAllowed();
    }

    @Override
    protected void onPause() {
        if (fireworksView != null) fireworksView.stop();
        if (petalsView != null) petalsView.stop();
        stopLanternAnimations();
        stopShimmer();
        super.onPause();
    }

    private void startLanternAnimations() {
        stopLanternAnimations();
        float scale = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (scale == 0f) return;

        int[] lanternIds = {R.id.lantern1, R.id.lantern2, R.id.lantern3};
        int[] glowIds = {R.id.lanternGlow1, R.id.lanternGlow2, R.id.lanternGlow3};
        long[] durations = {3000L, 3700L, 4300L};

        for (int i = 0; i < 3; i++) {
            View lantern = findViewById(lanternIds[i]);
            View glow = findViewById(glowIds[i]);
            if (lantern != null) {
                lantern.post(() -> {
                    lantern.setPivotX(lantern.getWidth() * 0.5f);
                    lantern.setPivotY(0f);
                });
                ObjectAnimator sway = ObjectAnimator.ofFloat(lantern, "rotation", -7f, 7f);
                sway.setDuration(durations[i]);
                sway.setRepeatCount(ValueAnimator.INFINITE);
                sway.setRepeatMode(ValueAnimator.REVERSE);
                sway.setInterpolator(new AccelerateDecelerateInterpolator());
                sway.start();
                festiveAnimators.add(sway);
            }
            if (glow != null) {
                ObjectAnimator pulse = ObjectAnimator.ofFloat(glow, "alpha", 0.35f, 0.8f);
                pulse.setDuration(2400L);
                pulse.setStartDelay(i * 400L);
                pulse.setRepeatCount(ValueAnimator.INFINITE);
                pulse.setRepeatMode(ValueAnimator.REVERSE);
                pulse.start();
                festiveAnimators.add(pulse);
            }
        }
    }

    private void stopLanternAnimations() {
        for (Animator a : festiveAnimators) {
            a.cancel();
        }
        festiveAnimators.clear();
    }

    private void startShimmerIfAllowed() {
        float scale = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (scale == 0f || registerButtonWrapper == null || registerBtnShimmer == null) {
            stopShimmer();
            return;
        }
        int btnWidth = registerButtonWrapper.getWidth();
        int shimmerWidth = registerBtnShimmer.getWidth();
        if (btnWidth <= 0 || shimmerWidth <= 0) return;

        stopShimmer();
        registerBtnShimmer.setVisibility(View.VISIBLE);
        shimmerAnim = ObjectAnimator.ofFloat(
                registerBtnShimmer, "translationX", -shimmerWidth, btnWidth + shimmerWidth);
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
        if (registerBtnShimmer != null) {
            registerBtnShimmer.setVisibility(View.INVISIBLE);
        }
    }

    private void setRequiredLabel(TextView tv, String text) {
        int idx = text.lastIndexOf('*');
        if (idx < 0) {
            tv.setText(text);
            return;
        }
        SpannableString sp = new SpannableString(text);
        sp.setSpan(new ForegroundColorSpan(0xFFD4363A), idx, idx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tv.setText(sp);
    }

    private void updateSalutationPills(TextView anhBtn, TextView chiBtn) {
        boolean isAnh = "Anh".equals(selectedSalutation);
        anhBtn.setBackgroundResource(isAnh ? R.drawable.bg_tet_pill_selected : R.drawable.bg_tet_pill_unselected);
        anhBtn.setText(isAnh ? "✓ Anh" : "Anh");
        anhBtn.setTextColor(isAnh ? 0xFFFFE6A8 : 0xFF9A3F2C);
        anhBtn.setTypeface(FontUtils.beVietnamPro(this, isAnh ? 600 : 400));

        chiBtn.setBackgroundResource(!isAnh ? R.drawable.bg_tet_pill_selected : R.drawable.bg_tet_pill_unselected);
        chiBtn.setText(!isAnh ? "✓ Chị" : "Chị");
        chiBtn.setTextColor(!isAnh ? 0xFFFFE6A8 : 0xFF9A3F2C);
        chiBtn.setTypeface(FontUtils.beVietnamPro(this, !isAnh ? 600 : 400));
    }

    private static void bindEmailChip(TextView chip, EditText emailInput, View row, String domain) {
        chip.setOnClickListener(v -> {
            String current = emailInput.getText().toString().trim();
            int at = current.indexOf('@');
            String local = at >= 0 ? current.substring(0, at) : current;
            String combined = local + domain;
            emailInput.setText(combined);
            emailInput.setSelection(combined.length());
            row.setVisibility(View.GONE);
        });
    }

    private void updateStrengthBar(String password, View row, View[] segs, TextView label) {
        if (password.isEmpty()) {
            row.setVisibility(View.GONE);
            return;
        }
        row.setVisibility(View.VISIBLE);
        int score = tetPasswordScore(password);
        for (int i = 0; i < segs.length; i++) {
            segs[i].setBackgroundColor(i < score ? 0xFFE2A33A : 0xFFF0DCD2);
        }
        String[] labels = {"Yếu", "Trung bình", "Khá", "Mạnh"};
        int idx = Math.max(0, Math.min(3, score - 1));
        label.setText(labels[idx]);
    }

    private void attachInputFocusState(EditText input, View box, TextView errorView) {
        input.setOnFocusChangeListener((v, focused) -> {
            if (errorView.getVisibility() == View.VISIBLE) {
                box.setBackgroundResource(R.drawable.bg_tet_input_error);
            } else {
                box.setBackgroundResource(focused ? R.drawable.bg_tet_input_focus : R.drawable.bg_tet_input_normal);
            }
        });
    }

    private void showBirthDateWheelSheet(EditText birthDateInput) {
        Calendar today = Calendar.getInstance();
        int year = today.get(Calendar.YEAR) - 18;
        int month = today.get(Calendar.MONTH) + 1;
        int day = today.get(Calendar.DAY_OF_MONTH);
        String existing = birthDateInput.getText().toString().trim();
        if (existing.matches("\\d{2}/\\d{2}/\\d{4}")) {
            String[] parts = existing.split("/");
            day = Integer.parseInt(parts[0]);
            month = Integer.parseInt(parts[1]);
            year = Integer.parseInt(parts[2]);
        }
        BirthdayWheelSheet.newInstance(day, month, year)
                .show(getSupportFragmentManager(), "birthday_wheel_sheet");
    }

    private static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6 && password.length() <= 64;
    }

    public static String zodiacOf(int year) {
        int idx = ((year - 4) % 12 + 12) % 12;
        return ZODIAC[idx];
    }

    public static int tetPasswordScore(String password) {
        if (password == null || password.isEmpty()) return 0;
        int score = 0;
        if (password.length() >= 8) score++;
        if (SetNewPasswordActivity.hasLetterAndDigit(password)) score++;
        boolean hasUpper = false;
        boolean hasSpecial = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) hasSpecial = true;
        }
        if (hasUpper) score++;
        if (hasSpecial) score++;
        return Math.max(1, score);
    }

    private void setupPasswordToggle(EditText input, ImageButton toggleButton) {
        toggleButton.setOnClickListener(view -> {
            int cursorPosition = input.getSelectionStart();
            boolean showingPassword = input.getTransformationMethod()
                    instanceof HideReturnsTransformationMethod;
            if (showingPassword) {
                input.setTransformationMethod(PasswordTransformationMethod.getInstance());
                toggleButton.setImageResource(R.drawable.ic_visibility);
                toggleButton.setContentDescription(getString(R.string.show_password));
            } else {
                input.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                toggleButton.setImageResource(R.drawable.ic_visibility_off);
                toggleButton.setContentDescription(getString(R.string.hide_password));
            }
            if (cursorPosition >= 0) input.setSelection(cursorPosition);
            input.requestFocus();
        });
    }

    private void addErrorClearingWatcher(EditText input, View box, TextView error, Runnable onChanged) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) clearError(error, box, input.hasFocus());
                onChanged.run();
            }

            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showError(TextView error, View box, String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
        box.setBackgroundResource(R.drawable.bg_tet_input_error);
    }

    private void clearError(TextView error, View box, boolean focused) {
        error.setText("");
        error.setVisibility(View.GONE);
        box.setBackgroundResource(focused ? R.drawable.bg_tet_input_focus : R.drawable.bg_tet_input_normal);
    }

    private void hideKeyboard(View view) {
        InputMethodManager inputManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputManager != null) inputManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
