package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.HomeActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;
import java.util.Locale;

public class RegisterActivity extends Activity {
    private static final String PREFS_PROFILE_LOCAL = "profile_local";
    private boolean registerInFlight;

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

        SystemInsets.applyTopMargin(findViewById(R.id.registerBrandText));
        SystemInsets.applyTopMargin(findViewById(R.id.registerBackButton));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.registerScrollView));

        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.registerBrandText)).setTypeface(FontUtils.italianno(this));
        ((TextView) findViewById(R.id.registerTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.registerHeading)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.salutationLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.nameLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.birthDateLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.emailLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));
        ((TextView) findViewById(R.id.passwordLabel)).setTypeface(FontUtils.beVietnamPro(this, 600));

        EditText nameInput = findViewById(R.id.nameInput);
        EditText identifierInput = findViewById(R.id.registerEmailInput);
        EditText passwordInput = findViewById(R.id.registerPasswordInput);
        EditText confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        EditText birthDateInput = findViewById(R.id.birthDateInput);

        TextView nameError = findViewById(R.id.nameErrorText);
        TextView birthDateError = findViewById(R.id.birthDateErrorText);
        TextView emailError = findViewById(R.id.emailErrorText);
        TextView passwordError = findViewById(R.id.passwordErrorText);
        TextView confirmPasswordError = findViewById(R.id.confirmPasswordErrorText);
        TextView generalError = findViewById(R.id.registerGeneralErrorText);
        TextView existingEmailAction = findViewById(R.id.existingEmailAction);

        ImageButton passwordVisibilityButton = findViewById(R.id.registerPasswordVisibilityButton);
        ImageButton confirmPasswordVisibilityButton = findViewById(R.id.confirmPasswordVisibilityButton);
        CheckBox termsCheckBox = findViewById(R.id.termsCheckBox);
        Button registerButton = findViewById(R.id.registerButton);
        registerButton.setTypeface(FontUtils.beVietnamPro(this, 700));
        ProgressBar registerProgress = findViewById(R.id.registerProgress);
        View registerArrow = findViewById(R.id.registerArrowIcon);

        findViewById(R.id.registerBackButton).setOnClickListener(view -> finish());
        findViewById(R.id.loginAction).setOnClickListener(view -> finish());
        findViewById(R.id.termsLegalAction).setOnClickListener(view ->
                Toast.makeText(this, R.string.register_terms_notice, Toast.LENGTH_SHORT).show());

        String initialEmail = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        if (AuthValidation.isValidEmail(initialEmail)) {
            identifierInput.setText(initialEmail.trim());
        }

        Runnable refreshButton = () -> {
            if (registerInFlight) return;
            boolean valid = AuthValidation.validateName(nameInput.getText().toString()) == null
                    && !birthDateInput.getText().toString().trim().isEmpty()
                    && AuthValidation.isValidEmail(identifierInput.getText().toString())
                    && isValidPassword(passwordInput.getText().toString())
                    && termsCheckBox.isChecked();
            registerButton.setEnabled(valid);
            registerButton.setAlpha(valid ? 1.0f : 0.5f);
        };

        addErrorClearingWatcher(nameInput, nameError, refreshButton);
        addErrorClearingWatcher(identifierInput, emailError, refreshButton);
        addErrorClearingWatcher(passwordInput, passwordError, refreshButton);
        addErrorClearingWatcher(confirmPasswordInput, confirmPasswordError, refreshButton);

        birthDateInput.setOnClickListener(view -> showBirthDateWheelSheet(birthDateInput, birthDateError, refreshButton));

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

        registerButton.setOnClickListener(view -> {
            if (registerInFlight) return;
            String name = nameInput.getText().toString().trim();
            String birthDate = birthDateInput.getText().toString().trim();
            String identifier = identifierInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            confirmPasswordInput.setText(password);

            clearError(nameError);
            clearError(birthDateError);
            clearError(emailError);
            clearError(passwordError);
            clearError(confirmPasswordError);
            clearError(generalError);
            existingEmailAction.setVisibility(View.GONE);

            AuthValidation.Error nameValidation = AuthValidation.validateName(name);
            if (nameValidation != null) {
                showError(nameError, AuthValidation.messageRes(nameValidation));
                nameInput.requestFocus();
                return;
            }
            if (birthDate.isEmpty()) {
                showErrorDirect(birthDateError, "Vui lòng chọn ngày sinh.");
                birthDateInput.requestFocus();
                return;
            }
            AuthValidation.Error emailValidation = AuthValidation.validateEmail(identifier);
            if (emailValidation != null) {
                showError(emailError, AuthValidation.messageRes(emailValidation));
                identifierInput.requestFocus();
                return;
            }
            if (!isValidPassword(password)) {
                showErrorDirect(passwordError, "Mật khẩu tối thiểu 6 ký tự.");
                passwordInput.requestFocus();
                return;
            }
            if (!NetworkUtils.isOnline(this)) {
                Snack.show(findViewById(android.R.id.content), "Không kết nối được, thử lại", Snackbar.LENGTH_LONG).show();
                return;
            }

            hideKeyboard(passwordInput);
            registerButton.setEnabled(false);
            registerButton.setAlpha(0.72f);
            registerButton.setText(R.string.register_processing);
            registerArrow.setVisibility(View.GONE);
            registerProgress.setVisibility(View.VISIBLE);
            registerInFlight = true;

            AuthRepository.register(this, name, identifier, password, new AuthRepository.Callback() {
                @Override
                public void onSuccess() {
                    if (!UiGuard.isAlive(RegisterActivity.this)) return;
                    registerInFlight = false;
                    String salutation = ((RadioGroup) findViewById(R.id.salutationGroup))
                            .getCheckedRadioButtonId() == R.id.salutationChi ? "Chị" : "Anh";
                    getSharedPreferences(PREFS_PROFILE_LOCAL, MODE_PRIVATE).edit()
                            .putString("salutation", salutation)
                            .putString("birth_date", birthDate)
                            .apply();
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
                        showErrorDirect(emailError, "Email đã được đăng ký");
                        existingEmailAction.setVisibility(View.VISIBLE);
                        existingEmailAction.setOnClickListener(v -> {
                            Intent intent = new Intent(RegisterActivity.this, PasswordActivity.class)
                                    .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, identifierInput.getText().toString().trim());
                            if (getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, false)) {
                                intent.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
                            }
                            startActivity(intent);
                        });
                    } else if (getString(R.string.offline_message).equals(errorMessage)
                            || (errorMessage != null && errorMessage.toLowerCase(Locale.ROOT).contains("kết nối"))) {
                        Snack.show(findViewById(android.R.id.content), "Không kết nối được, thử lại", Snackbar.LENGTH_LONG).show();
                    } else {
                        showErrorDirect(generalError, errorMessage);
                    }
                    refreshButton.run();
                    registerButton.setText("TIẾP TỤC");
                    registerArrow.setVisibility(View.VISIBLE);
                    registerProgress.setVisibility(View.GONE);
                }
            });
        });
    }

    private void showBirthDateWheelSheet(EditText birthDateInput, TextView birthDateError, Runnable refreshButton) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = getLayoutInflater().inflate(R.layout.bottom_sheet_birth_date, null);
        dialog.setContentView(sheet);
        if (sheet.getParent() instanceof View) {
            ((View) sheet.getParent()).setBackgroundColor(Color.TRANSPARENT);
        }

        ((TextView) sheet.findViewById(R.id.birthSheetTitle)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) sheet.findViewById(R.id.birthSheetSubtitle)).setTypeface(FontUtils.beVietnamPro(this, 400));
        Button doneButton = sheet.findViewById(R.id.birthSheetDoneButton);
        doneButton.setTypeface(FontUtils.beVietnamPro(this, 700));

        NumberPicker dayPicker = sheet.findViewById(R.id.birthDayPicker);
        NumberPicker monthPicker = sheet.findViewById(R.id.birthMonthPicker);
        NumberPicker yearPicker = sheet.findViewById(R.id.birthYearPicker);

        Calendar today = Calendar.getInstance();
        int maxYear = today.get(Calendar.YEAR);
        int minYear = 1930;

        yearPicker.setMinValue(minYear);
        yearPicker.setMaxValue(maxYear);
        yearPicker.setWrapSelectorWheel(false);

        String[] monthLabels = new String[12];
        for (int i = 0; i < 12; i++) {
            monthLabels[i] = "Tháng " + (i + 1);
        }
        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setDisplayedValues(monthLabels);

        int initYear = maxYear - 18;
        int initMonth = today.get(Calendar.MONTH) + 1;
        int initDay = today.get(Calendar.DAY_OF_MONTH);
        String existing = birthDateInput.getText().toString().trim();
        if (existing.matches("\\d{2}/\\d{2}/\\d{4}")) {
            String[] parts = existing.split("/");
            initDay = Integer.parseInt(parts[0]);
            initMonth = Integer.parseInt(parts[1]);
            initYear = Math.max(minYear, Math.min(maxYear, Integer.parseInt(parts[2])));
        }

        yearPicker.setValue(initYear);
        monthPicker.setValue(initMonth);
        dayPicker.setMinValue(1);
        dayPicker.setMaxValue(daysInMonth(initYear, initMonth));
        dayPicker.setValue(Math.min(initDay, dayPicker.getMaxValue()));

        hidePickerDividers(dayPicker);
        hidePickerDividers(monthPicker);
        hidePickerDividers(yearPicker);

        Runnable clampFutureAndDays = () -> {
            int y = yearPicker.getValue();
            int m = monthPicker.getValue();
            if (y == maxYear && m > today.get(Calendar.MONTH) + 1) {
                m = today.get(Calendar.MONTH) + 1;
                monthPicker.setValue(m);
            }
            int maxD = daysInMonth(y, m);
            if (y == maxYear && m == today.get(Calendar.MONTH) + 1) {
                maxD = Math.min(maxD, today.get(Calendar.DAY_OF_MONTH));
            }
            int prevDay = dayPicker.getValue();
            dayPicker.setMaxValue(maxD);
            if (prevDay > maxD) dayPicker.setValue(maxD);
        };

        yearPicker.setOnValueChangedListener((p, o, n) -> clampFutureAndDays.run());
        monthPicker.setOnValueChangedListener((p, o, n) -> clampFutureAndDays.run());

        doneButton.setOnClickListener(v -> {
            clampFutureAndDays.run();
            birthDateInput.setText(String.format(Locale.ROOT, "%02d/%02d/%04d",
                    dayPicker.getValue(), monthPicker.getValue(), yearPicker.getValue()));
            clearError(birthDateError);
            refreshButton.run();
            dialog.dismiss();
        });

        dialog.show();
    }

    private static int daysInMonth(int year, int month1Based) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month1Based - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    private static void hidePickerDividers(NumberPicker picker) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            picker.setSelectionDividerHeight(0);
        }
    }

    private static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6 && password.length() <= 64;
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

    private void addErrorClearingWatcher(EditText input, TextView error, Runnable onChanged) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) clearError(error);
                onChanged.run();
            }

            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void showError(TextView error, int messageId) {
        error.setText(messageId);
        error.setVisibility(View.VISIBLE);
    }

    private void showErrorDirect(TextView error, String message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }

    private void clearError(TextView error) {
        error.setText("");
        error.setVisibility(View.GONE);
    }

    private void hideKeyboard(View view) {
        InputMethodManager inputManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputManager != null) inputManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
