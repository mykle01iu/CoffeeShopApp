package com.coffeeshop.client.ui.auth;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.ApiOtpRepository;
import com.coffeeshop.client.data.OtpRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class ForgotPasswordSheet extends BottomSheetDialogFragment {

    private static final String ARG_PREFILL = "arg_prefill";

    private View inputBox;
    private EditText identifierInput;
    private TextView errorText;
    private View sendBtn;
    private ProgressBar sendProgress;
    private TextView sendLabel;
    private boolean inFlight = false;
    private boolean hasError = false;

    public static ForgotPasswordSheet newInstance(String prefill) {
        ForgotPasswordSheet sheet = new ForgotPasswordSheet();
        Bundle args = new Bundle();
        args.putString(ARG_PREFILL, prefill);
        sheet.setArguments(args);
        return sheet;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundResource(android.R.color.transparent);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
            if (window != null) {
                window.setNavigationBarColor(Color.parseColor("#CFE9EC"));
                new WindowInsetsControllerCompat(window, window.getDecorView())
                        .setAppearanceLightNavigationBars(true);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_forgot_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);
        ((TextView) view.findViewById(R.id.forgotSheetTitle))
                .setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        sendLabel = view.findViewById(R.id.forgotSendLabel);
        sendLabel.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

        inputBox = view.findViewById(R.id.forgotInputBox);
        identifierInput = view.findViewById(R.id.forgotIdentifierInput);
        errorText = view.findViewById(R.id.forgotErrorText);
        sendBtn = view.findViewById(R.id.forgotSendBtn);
        sendProgress = view.findViewById(R.id.forgotSendProgress);

        View content = view.findViewById(R.id.forgotSheetContent);
        int baseBottom = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            int imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int navBottom = imeBottom > 0 ? 0 : insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + navBottom);
            return insets;
        });

        String prefill = getArguments() != null ? getArguments().getString(ARG_PREFILL) : null;
        if (prefill != null && !prefill.trim().isEmpty()) {
            identifierInput.setText(prefill.trim());
            identifierInput.setSelection(prefill.trim().length());
        }

        identifierInput.setOnFocusChangeListener((v, focused) -> updateInputBorder(focused));
        identifierInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (hasError) {
                    hasError = false;
                    errorText.setVisibility(View.GONE);
                    updateInputBorder(identifierInput.hasFocus());
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        identifierInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                attemptSend();
                return true;
            }
            return false;
        });
        sendBtn.setOnClickListener(v -> attemptSend());
    }

    private void updateInputBorder(boolean focused) {
        if (hasError) {
            inputBox.setBackgroundResource(R.drawable.bg_mt_input_pill_error);
        } else if (focused) {
            inputBox.setBackgroundResource(R.drawable.bg_mt_input_pill_focus);
        } else {
            inputBox.setBackgroundResource(R.drawable.bg_mt_input_pill);
        }
    }

    private void attemptSend() {
        if (inFlight || !isAdded()) return;
        String raw = identifierInput.getText().toString().trim();
        if (!AuthValidation.isValidIdentifier(raw)) {
            showError(getString(R.string.mt_login_error_format));
            return;
        }
        hasError = false;
        errorText.setVisibility(View.GONE);
        updateInputBorder(identifierInput.hasFocus());
        setLoading(true);

        String normalized = AuthValidation.normalizeIdentifier(raw);
        new ApiOtpRepository(requireContext()).sendResetOtp(normalized, new OtpRepository.Callback() {
            @Override
            public void onSuccess() {
                if (!isAdded() || getActivity() == null) return;
                setLoading(false);
                Intent otpIntent = new Intent(getActivity(), PasswordActivity.class)
                        .putExtra(PasswordActivity.EXTRA_MODE, PasswordActivity.MODE_RESET)
                        .putExtra(LocalAuthRepository.EXTRA_IDENTIFIER, normalized);
                dismissAllowingStateLoss();
                startActivity(otpIntent);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                setLoading(false);
                showError(message);
            }
        });
    }

    private void showError(String message) {
        hasError = true;
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
        updateInputBorder(identifierInput.hasFocus());
    }

    private void setLoading(boolean loading) {
        inFlight = loading;
        identifierInput.setEnabled(!loading);
        sendBtn.setEnabled(!loading);
        sendProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        sendLabel.setText(loading ? R.string.otp_confirm_loading : R.string.forgot_sheet_send);
    }
}
