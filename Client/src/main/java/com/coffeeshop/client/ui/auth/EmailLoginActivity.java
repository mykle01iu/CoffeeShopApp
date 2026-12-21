package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;

public class EmailLoginActivity extends Activity {
    private static final int REQUEST_PASSWORD = 710;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_email_login);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        SystemInsets.applyTopMargin(findViewById(R.id.emailBackButton));
        SystemInsets.applyTopMargin(findViewById(R.id.emailLanguage));
        SystemInsets.applyBottomImeMargin(findViewById(R.id.emailFormContainer));

        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.emailBrandName)).setTypeface(FontUtils.italianno(this));
        ((TextView) findViewById(R.id.emailWelcomeText)).setTypeface(FontUtils.beVietnamPro(this, 500));

        if (SessionManager.consumeExpired(this)) {
            Toast.makeText(this, R.string.session_expired_message, Toast.LENGTH_LONG).show();
        }

        EditText email = findViewById(R.id.emailLoginInput);
        TextView error = findViewById(R.id.emailLoginError);
        String saved = getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);
        if (AuthValidation.isValidIdentifier(saved)) {
            email.setText(saved.trim());
        }

        View next = findViewById(R.id.emailContinueButton);
        updateButtonState(next, AuthValidation.isValidIdentifier(email.getText().toString()));
        ((TextView) next).setTypeface(FontUtils.beVietnamPro(this, 700));

        email.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) { }

            @Override
            public void onTextChanged(CharSequence s, int st, int before, int count) {
                updateButtonState(next, AuthValidation.isValidIdentifier(s.toString()));
                error.setVisibility(View.GONE);
            }

            @Override
            public void afterTextChanged(Editable e) { }
        });

        findViewById(R.id.emailBackButton).setOnClickListener(v -> finish());
        findViewById(R.id.emailLanguage).setOnClickListener(
                v -> Toast.makeText(this, "Sắp có tiếng Anh", Toast.LENGTH_SHORT).show());

        next.setOnClickListener(v -> {
            String value = email.getText().toString().trim();
            if (!AuthValidation.isValidIdentifier(value)) {
                error.setText("Email hoặc số điện thoại không hợp lệ");
                error.setVisibility(View.VISIBLE);
                return;
            }
            Intent i = new Intent(this, PasswordActivity.class)
                    .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, value);
            if (getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, false)) {
                i.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
                startActivityForResult(i, REQUEST_PASSWORD);
            } else {
                startActivity(i);
            }
        });
    }

    private static void updateButtonState(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1.0f : 0.5f);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQUEST_PASSWORD) {
            if (result == RESULT_OK) {
                setResult(RESULT_OK);
            }
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) {
            AuthExpiredHelper.onLoginFinished();
        }
        super.onDestroy();
    }
}
