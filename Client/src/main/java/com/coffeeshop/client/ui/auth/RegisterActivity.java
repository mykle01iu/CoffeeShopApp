package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.HomeActivity;
import com.google.android.material.snackbar.Snackbar;

public class RegisterActivity extends Activity {
    private boolean registerInFlight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.registerTitle)).setTypeface(FontUtils.lora(this, 600));

        EditText nameInput = findViewById(R.id.nameInput);
        EditText identifierInput = findViewById(R.id.registerEmailInput);
        EditText passwordInput = findViewById(R.id.registerPasswordInput);
        EditText confirmPasswordInput = findViewById(R.id.confirmPasswordInput);

        TextView nameError = findViewById(R.id.nameErrorText);
        TextView emailError = findViewById(R.id.emailErrorText);
        TextView passwordError = findViewById(R.id.passwordErrorText);
        TextView confirmPasswordError = findViewById(R.id.confirmPasswordErrorText);
        TextView generalError = findViewById(R.id.registerGeneralErrorText);

        ImageButton passwordVisibilityButton = findViewById(R.id.registerPasswordVisibilityButton);
        ImageButton confirmPasswordVisibilityButton = findViewById(R.id.confirmPasswordVisibilityButton);
        CheckBox termsCheckBox = findViewById(R.id.termsCheckBox);
        Button registerButton = findViewById(R.id.registerButton);
        ProgressBar registerProgress = findViewById(R.id.registerProgress);
        View registerArrow = findViewById(R.id.registerArrowIcon);

        findViewById(R.id.registerBackButton).setOnClickListener(view -> finish());
        findViewById(R.id.loginAction).setOnClickListener(view -> finish());
        findViewById(R.id.termsLegalAction).setOnClickListener(view ->
                Toast.makeText(this, R.string.register_terms_notice, Toast.LENGTH_SHORT).show());

        addErrorClearingWatcher(nameInput, nameError);
        addErrorClearingWatcher(identifierInput, emailError);
        addErrorClearingWatcher(passwordInput, passwordError);
        addErrorClearingWatcher(confirmPasswordInput, confirmPasswordError);

        // Initial terms checkbox state lock
        registerButton.setEnabled(false);
        registerButton.setAlpha(0.5f);

        termsCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            clearError(generalError);
            if (isChecked) {
                registerButton.setEnabled(true);
                registerButton.setAlpha(1.0f);
            } else {
                registerButton.setEnabled(false);
                registerButton.setAlpha(0.5f);
            }
        });

        setupPasswordToggle(passwordInput, passwordVisibilityButton);
        setupPasswordToggle(confirmPasswordInput, confirmPasswordVisibilityButton);

        confirmPasswordInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                if (registerButton.isEnabled()) {
                    registerButton.performClick();
                }
                return true;
            }
            return false;
        });

        registerButton.setOnClickListener(view -> {
            if (registerInFlight) return;
            String name = nameInput.getText().toString().trim();
            String identifier = identifierInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            String confirmPassword = confirmPasswordInput.getText().toString();

            clearError(nameError);
            clearError(emailError);
            clearError(passwordError);
            clearError(confirmPasswordError);
            clearError(generalError);

            AuthValidation.Error nameValidation = AuthValidation.validateName(name);
            if (nameValidation != null) {
                showError(nameError, AuthValidation.messageRes(nameValidation));
                nameInput.requestFocus();
                return;
            }
            AuthValidation.Error emailValidation = AuthValidation.validateEmail(identifier);
            if (emailValidation != null) {
                showError(emailError, AuthValidation.messageRes(emailValidation));
                identifierInput.requestFocus();
                return;
            }
            AuthValidation.Error passwordValidation = AuthValidation.validatePasswordRegister(password);
            if (passwordValidation != null) {
                showError(passwordError, AuthValidation.messageRes(passwordValidation));
                passwordInput.requestFocus();
                return;
            }
            AuthValidation.Error confirmValidation = AuthValidation.validateConfirmPassword(password, confirmPassword);
            if (confirmValidation != null) {
                showError(confirmPasswordError, AuthValidation.messageRes(confirmValidation));
                confirmPasswordInput.requestFocus();
                return;
            }
            if (!termsCheckBox.isChecked()) {
                showError(generalError, R.string.register_error_terms_required);
                termsCheckBox.requestFocus();
                return;
            }
            if (!NetworkUtils.isOnline(this)) {
                com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.offline_message, Snackbar.LENGTH_LONG).show();
                return;
            }

            hideKeyboard(confirmPasswordInput);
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
                    if (getString(R.string.auth_email_exists).equals(errorMessage)) showErrorDirect(emailError, errorMessage);
                    else showErrorDirect(generalError, errorMessage);
                    registerButton.setEnabled(termsCheckBox.isChecked());
                    registerButton.setAlpha(termsCheckBox.isChecked() ? 1.0f : 0.5f);
                    registerButton.setText(R.string.register_create_button);
                    registerArrow.setVisibility(View.VISIBLE);
                    registerProgress.setVisibility(View.GONE);
                }
            });
        });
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

    private void addErrorClearingWatcher(EditText input, TextView error) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) clearError(error);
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
