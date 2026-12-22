package com.coffeeshop.client.ui.auth;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.ApiOtpRepository;
import com.coffeeshop.client.data.OtpRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;
import java.util.Locale;

public class SetNewPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_OTP = "extra_otp";

    private String identifier = "";
    private String otp = "";
    private OtpRepository otpRepository;

    private EditText newPassInput;
    private EditText confirmPassInput;
    private View[] strengthSegments;
    private TextView ruleLengthView;
    private TextView ruleAlnumView;
    private TextView ruleSpecialView;
    private TextView errorView;
    private View saveButton;
    private ProgressBar saveProgress;
    private TextView saveLabel;
    private boolean inFlight = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_set_new_password);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        SystemInsets.applyTopMargin(findViewById(R.id.resetBackButton));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.resetContentContainer));

        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.resetVerifiedChip)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.resetTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.resetSaveLabel)).setTypeface(FontUtils.beVietnamPro(this, 700));

        identifier = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        otp = getIntent().getStringExtra(EXTRA_OTP);
        if (identifier == null || identifier.trim().isEmpty() || otp == null || otp.length() != 6) {
            finish();
            return;
        }
        otpRepository = new ApiOtpRepository(this);

        ((TextView) findViewById(R.id.resetAccountSub))
                .setText(getString(R.string.reset_account_sub, OtpViewModel.maskEmail(identifier)));

        newPassInput = findViewById(R.id.resetNewPassInput);
        confirmPassInput = findViewById(R.id.resetConfirmPassInput);
        strengthSegments = new View[]{
                findViewById(R.id.strengthSeg1),
                findViewById(R.id.strengthSeg2),
                findViewById(R.id.strengthSeg3),
                findViewById(R.id.strengthSeg4)
        };
        ruleLengthView = findViewById(R.id.ruleLength);
        ruleAlnumView = findViewById(R.id.ruleAlnum);
        ruleSpecialView = findViewById(R.id.ruleSpecial);
        errorView = findViewById(R.id.resetErrorText);
        saveButton = findViewById(R.id.resetSaveButton);
        saveProgress = findViewById(R.id.resetSaveProgress);
        saveLabel = findViewById(R.id.resetSaveLabel);

        findViewById(R.id.resetBackButton).setOnClickListener(v -> finish());
        bindEyeToggle(newPassInput, findViewById(R.id.resetNewPassEye));
        bindEyeToggle(confirmPassInput, findViewById(R.id.resetConfirmPassEye));

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                errorView.setVisibility(View.GONE);
                updateStrengthUi(newPassInput.getText().toString());
            }
        };
        newPassInput.addTextChangedListener(watcher);
        confirmPassInput.addTextChangedListener(watcher);
        confirmPassInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSave();
                return true;
            }
            return false;
        });

        saveButton.setOnClickListener(v -> attemptSave());
        updateStrengthUi("");
    }

    private static void bindEyeToggle(EditText input, ImageButton eye) {
        eye.setOnClickListener(v -> {
            int cursor = input.getSelectionStart();
            boolean showing = input.getTransformationMethod() instanceof HideReturnsTransformationMethod;
            if (showing) {
                input.setTransformationMethod(PasswordTransformationMethod.getInstance());
                eye.setImageResource(R.drawable.ic_visibility);
            } else {
                input.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                eye.setImageResource(R.drawable.ic_visibility_off);
            }
            if (cursor >= 0) input.setSelection(cursor);
        });
    }

    private void updateStrengthUi(String password) {
        boolean hasLength = hasMinLength(password);
        boolean hasAlnum = hasLetterAndDigit(password);
        boolean hasSpecial = hasUpperOrSpecial(password);
        int score = strengthScore(password);

        int onColor = ContextCompat.getColor(this, R.color.mm_hanoi_strength_on);
        int offColor = ContextCompat.getColor(this, R.color.mm_hanoi_strength_off);
        for (int i = 0; i < strengthSegments.length; i++) {
            strengthSegments[i].setBackgroundColor(i < score ? onColor : offColor);
        }

        bindRule(ruleLengthView, hasLength, R.string.reset_rule_length);
        bindRule(ruleAlnumView, hasAlnum, R.string.reset_rule_alnum);
        bindRule(ruleSpecialView, hasSpecial, R.string.reset_rule_special);

        boolean valid = isPasswordValid(password)
                && !confirmPassInput.getText().toString().isEmpty()
                && !inFlight;
        saveButton.setEnabled(valid);
        saveButton.setAlpha(valid ? 1f : 0.6f);
    }

    private void bindRule(TextView tv, boolean met, int textRes) {
        String label = getString(textRes);
        tv.setText((met ? "✓ " : "• ") + label);
        tv.setTextColor(ContextCompat.getColor(
                this, met ? R.color.mm_hanoi_verified_fg : R.color.mm_hanoi_sub));
    }

    private void attemptSave() {
        if (inFlight) return;
        String newPass = newPassInput.getText().toString();
        String confirmPass = confirmPassInput.getText().toString();

        if (!isPasswordValid(newPass)) {
            errorView.setText(getString(R.string.reset_rule_length));
            errorView.setVisibility(View.VISIBLE);
            return;
        }
        if (!newPass.equals(confirmPass)) {
            errorView.setText(getString(R.string.reset_mismatch_error));
            errorView.setVisibility(View.VISIBLE);
            return;
        }

        errorView.setVisibility(View.GONE);
        setLoading(true);
        otpRepository.resetPassword(identifier, otp, newPass, new OtpRepository.Callback() {
            @Override
            public void onSuccess() {
                if (!UiGuard.isAlive(SetNewPasswordActivity.this)) return;
                setLoading(false);
                MmToast.show(SetNewPasswordActivity.this, getString(R.string.reset_success_toast));
                setResult(RESULT_OK);
                Intent loginIntent = new Intent(SetNewPasswordActivity.this, EmailLoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, identifier);
                startActivity(loginIntent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (!UiGuard.isAlive(SetNewPasswordActivity.this)) return;
                setLoading(false);
                String lower = message != null ? message.toLowerCase(Locale.ROOT) : "";
                if (lower.contains("otp") || lower.contains("mã") || lower.contains("hết hạn")) {
                    Intent err = new Intent().putExtra(PasswordActivity.EXTRA_OTP_ERROR, message);
                    setResult(RESULT_CANCELED, err);
                    finish();
                    return;
                }
                errorView.setText(message);
                errorView.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        inFlight = loading;
        newPassInput.setEnabled(!loading);
        confirmPassInput.setEnabled(!loading);
        saveProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        saveLabel.setText(loading ? R.string.reset_saving_btn : R.string.reset_save_btn);
        saveButton.setEnabled(!loading);
    }

    public static boolean hasMinLength(String password) {
        return password != null && password.length() >= 8;
    }

    public static boolean hasLetterAndDigit(String password) {
        if (password == null) return false;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        return hasLetter && hasDigit;
    }

    public static boolean hasUpperOrSpecial(String password) {
        if (password == null) return false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c) || (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPasswordValid(String password) {
        return hasMinLength(password) && hasLetterAndDigit(password);
    }

    public static int strengthScore(String password) {
        if (password == null || password.isEmpty()) return 0;
        int score = 0;
        if (password.length() >= 4) score++;
        if (hasMinLength(password)) score++;
        if (hasLetterAndDigit(password)) score++;
        if (hasUpperOrSpecial(password) && hasMinLength(password)) score++;
        return score;
    }
}
