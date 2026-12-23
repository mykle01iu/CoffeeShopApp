package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.UserRepository;
import com.coffeeshop.client.data.ProfileRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.UserProfile;
import com.coffeeshop.client.ui.auth.LocalAuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.auth.AuthValidation;
import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;
import java.util.Locale;

public class EditProfileActivity extends Activity {

    private static final int REQUEST_PICK_AVATAR = 1001;

    private ImageView avatarImage;
    private EditText nameInput, phoneInput, emailInput, birthdayInput;
    private TextView nameError, emailError;
    private TextView phoneError, genderNotUpdated;
    private RadioGroup genderRadioGroup;
    private RadioButton radioFemale, radioMale, radioOther;
    private Button saveButton;
    private boolean savingProfile;

    private String currentAvatarUri = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.editProfileTitle)).setTypeface(FontUtils.lora(this, 600));
        if (!SessionManager.isLoggedIn(this)) { Toast.makeText(this, R.string.profile_please_login, Toast.LENGTH_SHORT).show(); finish(); return; }

        findViewById(R.id.editProfileBack).setOnClickListener(v -> finish());

        avatarImage = findViewById(R.id.editAvatarImage);
        nameInput = findViewById(R.id.editNameInput);
        phoneInput = findViewById(R.id.editPhoneInput);
        nameInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100)});
        phoneInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(15)});
        emailInput = findViewById(R.id.editEmailInput);
        emailInput.setEnabled(false);
        emailInput.setFocusable(false);
        emailInput.setAlpha(0.62f);
        birthdayInput = findViewById(R.id.editBirthdayInput);

        nameError = findViewById(R.id.editNameError);
        emailError = findViewById(R.id.editEmailError);
        phoneError = findViewById(R.id.editPhoneError);

        genderRadioGroup = findViewById(R.id.editGenderRadioGroup);
        genderNotUpdated = findViewById(R.id.editGenderNotUpdated);
        radioFemale = findViewById(R.id.radioGenderFemale);
        radioMale = findViewById(R.id.radioGenderMale);
        radioOther = findViewById(R.id.radioGenderOther);
        genderRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (genderNotUpdated != null) {
                genderNotUpdated.setVisibility(checkedId == -1 ? View.VISIBLE : View.GONE);
            }
        });

        saveButton = findViewById(R.id.btnSaveProfile);

        findViewById(R.id.btnPickAvatar).setOnClickListener(v -> pickAvatarImage());
        findViewById(R.id.avatarFrame).setOnClickListener(v -> pickAvatarImage());

        birthdayInput.setOnClickListener(v -> showDatePicker());

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { validateForm(); }
            @Override public void afterTextChanged(Editable s) {}
        };

        nameInput.addTextChangedListener(watcher);
        phoneInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { phoneError.setVisibility(View.GONE); }
            @Override public void afterTextChanged(Editable s) { }
        });

        loadCurrentProfile();
        saveButton.setOnClickListener(v -> saveProfileChanges());
    }

    private void loadCurrentProfile() {
        UserProfile user = UserRepository.getProfile(this);
        boolean loggedIn = SessionManager.isLoggedIn(this);

        String currentName = loggedIn ? SessionManager.getName(this) : user.name;
        if (currentName.isEmpty()) currentName = user.name;
        String currentPhone = loggedIn ? SessionManager.getPhone(this) : user.phone;
        if (currentPhone.isEmpty()) currentPhone = user.phone;

        nameInput.setText(currentName);
        phoneInput.setText(currentPhone);
        emailInput.setText(SessionManager.getEmail(this));
        birthdayInput.setText(UserRepository.formatBirthdayDisplay(user.birthday));
        applyGenderSelection(UserRepository.formatGenderDisplay(user.gender));

        currentAvatarUri = user.avatarUri;
        com.coffeeshop.client.ui.common.AvatarProvider.bindProfileAvatar(this, avatarImage, currentAvatarUri);

        validateForm();

        if (loggedIn && NetworkUtils.isOnline(this)) {
            ProfileRepository.fetchMe(this, new ProfileRepository.Callback() {
                @Override public void onSuccess(com.coffeeshop.client.data.remote.dto.UserProfileDto profile) {
                    if (!UiGuard.isAlive(EditProfileActivity.this) || profile == null) return;
                    nameInput.setText(profile.name == null ? "" : profile.name.trim());
                    phoneInput.setText(profile.phone == null ? "" : profile.phone.trim());
                    if (profile.email != null && !profile.email.trim().isEmpty()) {
                        emailInput.setText(profile.email.trim());
                    }
                    birthdayInput.setText(UserRepository.formatBirthdayDisplay(profile.birthday));
                    applyGenderSelection(UserRepository.formatGenderDisplay(profile.gender));
                    if (profile.avatarUrl != null && !profile.avatarUrl.trim().isEmpty()) {
                        currentAvatarUri = profile.avatarUrl.trim();
                        com.coffeeshop.client.ui.common.AvatarProvider.bindProfileAvatar(
                                EditProfileActivity.this, avatarImage, currentAvatarUri);
                    }
                    validateForm();
                }
                @Override public void onError(String message, boolean authExpired) {
                    if (authExpired && UiGuard.isAlive(EditProfileActivity.this)) {
                        AuthExpiredHelper.handle(EditProfileActivity.this, message, 804);
                    }
                }
            });
        }
    }

    private void applyGenderSelection(String displayGender) {
        if ("Nam".equalsIgnoreCase(displayGender)) {
            radioMale.setChecked(true);
            if (genderNotUpdated != null) genderNotUpdated.setVisibility(View.GONE);
        } else if ("Nữ".equalsIgnoreCase(displayGender)) {
            radioFemale.setChecked(true);
            if (genderNotUpdated != null) genderNotUpdated.setVisibility(View.GONE);
        } else if ("Khác".equalsIgnoreCase(displayGender)) {
            radioOther.setChecked(true);
            if (genderNotUpdated != null) genderNotUpdated.setVisibility(View.GONE);
        } else {
            genderRadioGroup.clearCheck();
            if (genderNotUpdated != null) genderNotUpdated.setVisibility(View.VISIBLE);
        }
    }

    private void pickAvatarImage() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_PICK_AVATAR);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 804) { if (resultCode == RESULT_OK) { loadCurrentProfile(); saveProfileChanges(); } else finish(); return; }
        if (requestCode == REQUEST_PICK_AVATAR && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            String persisted = com.coffeeshop.client.ui.common.AvatarProvider.persistLocalAvatar(
                    this, imageUri, SessionManager.getEmail(this));
            if (persisted != null) {
                currentAvatarUri = persisted;
                com.coffeeshop.client.ui.common.AvatarProvider.bindProfileAvatar(this, avatarImage, currentAvatarUri);
            } else {
                Toast.makeText(this, "Không thể đọc ảnh đã chọn", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR) - 20;
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        String currentBirth = birthdayInput.getText().toString().trim();
        if (currentBirth.contains("/")) {
            try {
                String[] parts = currentBirth.split("/");
                if (parts.length == 3) {
                    day = Integer.parseInt(parts[0]);
                    month = Integer.parseInt(parts[1]) - 1;
                    year = Integer.parseInt(parts[2]);
                }
            } catch (Exception ignored) { }
        }

        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            String selected = String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y);
            birthdayInput.setText(selected);
        }, year, month, day);

        dialog.show();
    }

    private void validateForm() {
        String name = nameInput.getText().toString().trim();
        AuthValidation.Error error = AuthValidation.validateName(name);
        boolean isValid = error == null;
        if (error != null) {
            nameError.setText(AuthValidation.messageRes(error));
            nameError.setVisibility(View.VISIBLE);
        } else {
            nameError.setVisibility(View.GONE);
        }

        emailError.setVisibility(View.GONE);

        saveButton.setEnabled(isValid);
    }

    private void saveProfileChanges() {
        if (savingProfile) return;
        String name = nameInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();
        String email = SessionManager.getEmail(this);
        String birthday = birthdayInput.getText().toString().trim();

        String gender = "";
        if (radioFemale.isChecked()) {
            gender = "Nữ";
        } else if (radioMale.isChecked()) {
            gender = "Nam";
        } else if (radioOther.isChecked()) {
            gender = "Khác";
        }

        AuthValidation.Error nameValidation = AuthValidation.validateName(name);
        if (nameValidation != null) { nameError.setText(AuthValidation.messageRes(nameValidation)); nameError.setVisibility(View.VISIBLE); return; }
        if (AuthValidation.validatePhone(phone, false) != null) { phoneError.setText(AuthValidation.messageRes(AuthValidation.Error.PHONE_INVALID)); phoneError.setVisibility(View.VISIBLE); return; }
        phoneError.setVisibility(View.GONE);
        if (!NetworkUtils.isOnline(this)) {
            com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.offline_message, Snackbar.LENGTH_LONG).show();
            return;
        }
        saveButton.setEnabled(false); saveButton.setText(R.string.profile_saving);
        savingProfile = true;
        final String selectedGender = gender;
        String backendGender = selectedGender.isEmpty()
                ? null
                : com.coffeeshop.client.ui.common.AvatarProvider.toBackendGender(selectedGender);
        String birthdayArg = birthday.isEmpty() ? null : birthday;
        String phoneArg = phone.isEmpty() ? null : phone;
        ProfileRepository.updateProfile(this, name, phoneArg, birthdayArg, backendGender, new ProfileRepository.Callback() {
            @Override public void onSuccess(com.coffeeshop.client.data.remote.dto.UserProfileDto profile) {
                if (!UiGuard.isAlive(EditProfileActivity.this)) return;
                savingProfile = false;
                if (!selectedGender.isEmpty()) {
                    com.coffeeshop.client.ui.common.AvatarProvider.saveSalutation(
                            EditProfileActivity.this, email, selectedGender);
                }
                if (currentAvatarUri != null && !currentAvatarUri.isEmpty()) {
                    com.coffeeshop.client.ui.common.AvatarProvider.saveAvatarUrl(
                            EditProfileActivity.this, profile != null ? profile.id : null, email, currentAvatarUri);
                }
                UserProfile oldUser = UserRepository.getProfile(EditProfileActivity.this);
                String savedBirthday = profile != null
                        ? UserRepository.formatBirthdayDisplay(profile.birthday)
                        : birthday;
                String savedGender = profile != null
                        ? UserRepository.formatGenderDisplay(profile.gender)
                        : selectedGender;
                String savedName = (profile != null && profile.name != null) ? profile.name.trim() : name;
                String savedPhone = (profile != null && profile.phone != null) ? profile.phone.trim() : phone;
                UserRepository.saveProfile(EditProfileActivity.this, new UserProfile(
                        savedName, savedPhone, email, savedBirthday, savedGender,
                        currentAvatarUri, oldUser.points, oldUser.tier));
                LocalAuthRepository.updateUserProfile(EditProfileActivity.this, savedName, savedPhone, null);
                Toast.makeText(EditProfileActivity.this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
                finish();
            }
            @Override public void onError(String message, boolean authExpired) {
                if (!UiGuard.isAlive(EditProfileActivity.this)) return;
                savingProfile = false;
                nameError.setText(message); nameError.setVisibility(View.VISIBLE); saveButton.setEnabled(true); saveButton.setText(R.string.profile_save);
                if (authExpired) AuthExpiredHelper.handle(EditProfileActivity.this, message, 804);
            }
        });
    }

}
