package com.coffeeshop.client.ui.auth;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.ApiOtpRepository;
import com.coffeeshop.client.data.OtpRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;

public class PasswordActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "extra_otp_mode";
    public static final String MODE_REGISTER = "MODE_REGISTER";
    public static final String MODE_RESET = "MODE_RESET";
    public static final String EXTRA_OTP_ERROR = "extra_otp_error";
    private static final int REQUEST_SET_NEW_PASSWORD = 712;

    private OtpViewModel viewModel;
    private OtpRepository otpRepository;
    private String mode = MODE_RESET;
    private String identifier = "";

    private EditText hiddenInput;
    private final View[] boxes = new View[6];
    private final TextView[] digits = new TextView[6];
    private final View[] cursors = new View[6];
    private View boxRow;
    private TextView errorText;
    private TextView resendText;
    private View confirmButton;
    private ProgressBar confirmProgress;
    private TextView confirmLabel;

    private CountDownTimer countDownTimer;
    private final Handler cursorHandler = new Handler(Looper.getMainLooper());
    private boolean cursorVisible = true;
    private boolean inFlight = false;
    private boolean showingError = false;
    private String lastAutoSubmittedCode = "";

    private final Runnable cursorBlinkRunnable = new Runnable() {
        @Override
        public void run() {
            cursorVisible = !cursorVisible;
            updateCursorVisibility();
            cursorHandler.postDelayed(this, 500L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_password);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        SystemInsets.applyTopMargin(findViewById(R.id.passwordBackButton));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.otpContentContainer));

        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.otpEyebrow)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.otpTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.otpConfirmLabel)).setTypeface(FontUtils.beVietnamPro(this, 700));

        String rawIdentifier = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        if (!AuthValidation.isValidIdentifier(rawIdentifier)) {
            startActivity(new Intent(this, EmailLoginActivity.class));
            finish();
            return;
        }
        identifier = AuthValidation.normalizeIdentifier(rawIdentifier);
        String extraMode = getIntent().getStringExtra(EXTRA_MODE);
        if (MODE_REGISTER.equals(extraMode)) {
            mode = MODE_REGISTER;
        } else {
            mode = MODE_RESET;
        }

        viewModel = new ViewModelProvider(this).get(OtpViewModel.class);
        otpRepository = new ApiOtpRepository(this);

        bindViews();
        bindSubtitle();
        bindOtpInput();

        findViewById(R.id.passwordBackButton).setOnClickListener(v -> finish());
        confirmButton.setOnClickListener(v -> attemptSubmit());

        if (!viewModel.getOtpCode().isEmpty()) {
            hiddenInput.setText(viewModel.getOtpCode());
            hiddenInput.setSelection(viewModel.getOtpCode().length());
        }
        renderBoxes(viewModel.getOtpCode());

        if (viewModel.getCountdownEndMs() <= 0L) {
            viewModel.resetCountdown(System.currentTimeMillis());
        }
        startCountdown();
    }

    private void bindViews() {
        hiddenInput = findViewById(R.id.otpHiddenInput);
        boxRow = findViewById(R.id.otpBoxRow);
        errorText = findViewById(R.id.otpErrorText);
        resendText = findViewById(R.id.otpResendText);
        confirmButton = findViewById(R.id.otpConfirmButton);
        confirmProgress = findViewById(R.id.otpConfirmProgress);
        confirmLabel = findViewById(R.id.otpConfirmLabel);

        int[] boxIds = {R.id.otpBox0, R.id.otpBox1, R.id.otpBox2, R.id.otpBox3, R.id.otpBox4, R.id.otpBox5};
        int[] digitIds = {R.id.otpDigit0, R.id.otpDigit1, R.id.otpDigit2, R.id.otpDigit3, R.id.otpDigit4, R.id.otpDigit5};
        int[] cursorIds = {R.id.otpCursor0, R.id.otpCursor1, R.id.otpCursor2, R.id.otpCursor3, R.id.otpCursor4, R.id.otpCursor5};
        for (int i = 0; i < 6; i++) {
            boxes[i] = findViewById(boxIds[i]);
            digits[i] = findViewById(digitIds[i]);
            digits[i].setTypeface(FontUtils.beVietnamPro(this, 700));
            cursors[i] = findViewById(cursorIds[i]);
        }
    }

    private void bindSubtitle() {
        TextView subtitleView = findViewById(R.id.otpSubtitle);
        String prefix = getString(R.string.otp_sent_prefix);
        String masked = OtpViewModel.maskEmail(identifier);
        String sep = " · ";
        String change = getString(R.string.otp_change_link);

        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(prefix);
        int maskedStart = sb.length();
        sb.append(masked);
        sb.setSpan(new StyleSpan(Typeface.BOLD), maskedStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(
                new ForegroundColorSpan(ContextCompat.getColor(this, R.color.mm_hanoi_title)),
                maskedStart,
                sb.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(sep);
        int changeStart = sb.length();
        sb.append(change);
        sb.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                finish();
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(ContextCompat.getColor(PasswordActivity.this, R.color.mm_hanoi_brown));
                ds.setUnderlineText(false);
                ds.setFakeBoldText(true);
            }
        }, changeStart, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        subtitleView.setText(sb);
        subtitleView.setMovementMethod(LinkMovementMethod.getInstance());
        subtitleView.setHighlightColor(Color.TRANSPARENT);
    }

    private void bindOtpInput() {
        View wrapper = findViewById(R.id.otpBoxesWrapper);
        View.OnClickListener focusListener = v -> focusOtpInput();
        wrapper.setOnClickListener(focusListener);
        for (View box : boxes) {
            box.setOnClickListener(focusListener);
        }

        hiddenInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String digitsOnly = extractDigits(s.toString());
                if (!digitsOnly.equals(s.toString())) {
                    hiddenInput.setText(digitsOnly);
                    hiddenInput.setSelection(digitsOnly.length());
                    return;
                }
                if (showingError && !digitsOnly.isEmpty()) {
                    showingError = false;
                    errorText.setVisibility(View.GONE);
                }
                viewModel.setOtpCode(digitsOnly);
                renderBoxes(digitsOnly);
                if (digitsOnly.length() < 6) {
                    lastAutoSubmittedCode = "";
                } else if (!digitsOnly.equals(lastAutoSubmittedCode) && !inFlight) {
                    lastAutoSubmittedCode = digitsOnly;
                    attemptSubmit();
                }
            }
        });

        hiddenInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSubmit();
                return true;
            }
            return false;
        });

        hiddenInput.post(this::focusOtpInput);
    }

    private void focusOtpInput() {
        if (inFlight) return;
        hiddenInput.requestFocus();
        hiddenInput.setSelection(hiddenInput.getText().length());
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(hiddenInput, InputMethodManager.SHOW_IMPLICIT);
        }
        android.widget.ScrollView scroll = findViewById(R.id.otpScrollView);
        if (scroll != null) {
            scroll.postDelayed(() -> scroll.fullScroll(View.FOCUS_DOWN), 220L);
        }
    }

    private void renderBoxes(String code) {
        int len = code.length();
        for (int i = 0; i < 6; i++) {
            if (i < len) {
                digits[i].setText(String.valueOf(code.charAt(i)));
            } else {
                digits[i].setText("");
            }

            if (showingError) {
                boxes[i].setBackgroundResource(R.drawable.bg_otp_box_error);
            } else if (i < len) {
                boxes[i].setBackgroundResource(R.drawable.bg_otp_box_filled);
            } else if (i == len) {
                boxes[i].setBackgroundResource(R.drawable.bg_otp_box_active);
            } else {
                boxes[i].setBackgroundResource(R.drawable.bg_otp_box_empty);
            }
        }
        updateCursorVisibility();

        boolean ready = len == 6 && !inFlight;
        confirmButton.setEnabled(ready);
        confirmButton.setAlpha(ready ? 1f : 0.55f);
    }

    private void updateCursorVisibility() {
        String code = viewModel != null ? viewModel.getOtpCode() : "";
        int activeIndex = code.length();
        for (int i = 0; i < 6; i++) {
            boolean show = !showingError && !inFlight && i == activeIndex && cursorVisible;
            cursors[i].setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    private void startCountdown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        long remaining = viewModel.remainingMs(System.currentTimeMillis());
        if (remaining <= 0L) {
            showResendLink();
            return;
        }
        countDownTimer = new CountDownTimer(remaining, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (!UiGuard.isAlive(PasswordActivity.this)) return;
                int secs = (int) Math.max(0L, (millisUntilFinished + 999L) / 1000L);
                int mins = secs / 60;
                int rem = secs % 60;
                String timeStr = getString(R.string.otp_resend_countdown_time, mins, rem);
                String prefix = getString(R.string.otp_resend_countdown_prefix);
                SpannableStringBuilder sb = new SpannableStringBuilder(prefix);
                int start = sb.length();
                sb.append(timeStr);
                sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(
                        new ForegroundColorSpan(ContextCompat.getColor(PasswordActivity.this, R.color.mm_hanoi_title)),
                        start,
                        sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                resendText.setText(sb);
                resendText.setMovementMethod(null);
            }

            @Override
            public void onFinish() {
                if (!UiGuard.isAlive(PasswordActivity.this)) return;
                showResendLink();
            }
        }.start();
    }

    private void showResendLink() {
        String prefix = getString(R.string.otp_resend_countdown_prefix);
        String action = getString(R.string.otp_resend_now);
        SpannableStringBuilder sb = new SpannableStringBuilder(prefix);
        int start = sb.length();
        sb.append(action);
        sb.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                resendOtp();
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                ds.setColor(ContextCompat.getColor(PasswordActivity.this, R.color.mm_hanoi_brown));
                ds.setUnderlineText(false);
                ds.setFakeBoldText(true);
            }
        }, start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        resendText.setText(sb);
        resendText.setMovementMethod(LinkMovementMethod.getInstance());
        resendText.setHighlightColor(Color.TRANSPARENT);
    }

    private void resendOtp() {
        if (inFlight) return;
        setLoading(true);
        OtpRepository.Callback callback = new OtpRepository.Callback() {
            @Override
            public void onSuccess() {
                if (!UiGuard.isAlive(PasswordActivity.this)) return;
                setLoading(false);
                showingError = false;
                errorText.setVisibility(View.GONE);
                hiddenInput.setText("");
                viewModel.setOtpCode("");
                viewModel.resetCountdown(System.currentTimeMillis());
                startCountdown();
                MmToast.show(PasswordActivity.this, getString(R.string.otp_resend_now));
            }

            @Override
            public void onError(String message) {
                if (!UiGuard.isAlive(PasswordActivity.this)) return;
                setLoading(false);
                MmToast.showError(PasswordActivity.this, message, null);
            }
        };

        if (MODE_REGISTER.equals(mode)) {
            otpRepository.sendRegisterOtp(identifier, callback);
        } else {
            otpRepository.sendResetOtp(identifier, callback);
        }
    }

    private void attemptSubmit() {
        if (inFlight) return;
        String code = viewModel.getOtpCode();
        if (code.length() != 6) return;

        if (MODE_REGISTER.equals(mode)) {
            // Backend does not yet expose POST /api/auth/register/send-otp; never bypass OTP in release.
            showOtpError(getString(R.string.otp_register_backend_todo), false);
            return;
        }

        Intent intent = new Intent(this, SetNewPasswordActivity.class)
                .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, identifier)
                .putExtra(SetNewPasswordActivity.EXTRA_OTP, code);
        startActivityForResult(intent, REQUEST_SET_NEW_PASSWORD);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SET_NEW_PASSWORD) {
            if (resultCode == RESULT_OK) {
                setResult(RESULT_OK);
                finish();
                return;
            }
            if (data != null && data.hasExtra(EXTRA_OTP_ERROR)) {
                String msg = data.getStringExtra(EXTRA_OTP_ERROR);
                showOtpError(msg != null ? msg : getString(R.string.otp_error_invalid), true);
            }
        }
    }

    private void showOtpError(String message, boolean clearDigits) {
        showingError = true;
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
        if (clearDigits) {
            lastAutoSubmittedCode = "";
            viewModel.setOtpCode("");
            hiddenInput.setText("");
        }
        renderBoxes(viewModel.getOtpCode());
        float delta = 6f * getResources().getDisplayMetrics().density;
        ObjectAnimator shake = ObjectAnimator.ofFloat(
                boxRow, "translationX", 0f, -delta, delta, -delta, delta, 0f);
        shake.setDuration(300L);
        shake.start();
    }

    private void setLoading(boolean loading) {
        inFlight = loading;
        hiddenInput.setEnabled(!loading);
        confirmProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        confirmLabel.setText(loading ? R.string.otp_confirm_loading : R.string.otp_confirm_btn);
        renderBoxes(viewModel.getOtpCode());
    }

    private static String extractDigits(String input) {
        StringBuilder out = new StringBuilder(6);
        for (int i = 0; i < input.length() && out.length() < 6; i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9') {
                out.append(c);
            }
        }
        return out.toString();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cursorHandler.removeCallbacks(cursorBlinkRunnable);
        cursorHandler.postDelayed(cursorBlinkRunnable, 500L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        cursorHandler.removeCallbacks(cursorBlinkRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        cursorHandler.removeCallbacks(cursorBlinkRunnable);
    }
}
