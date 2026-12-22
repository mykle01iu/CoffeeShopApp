package com.coffeeshop.client.ui.home;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Outline;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.data.UserRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.AddressFormatter;
import com.coffeeshop.client.ui.auth.AuthValidation;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;
import java.util.Locale;

/** BottomSheet nhập thông tin giao hàng tone nâu be. */
public class AddressSheet extends BottomSheetDialogFragment {
    public static final String REQUEST_KEY = "address_sheet_result";
    public static final String EXTRA_ADDRESS = "address";
    private static final String ARG_EXISTING = "existing";

    // TODO: Nạp danh sách đầy đủ phường/quận từ res/raw khi bổ sung dữ liệu địa giới hành chính.
    private static final String[] SAMPLE_DISTRICTS = {
            "Ba Đình", "Hoàn Kiếm", "Đống Đa", "Hai Bà Trưng", "Cầu Giấy",
            "Thanh Xuân", "Tây Hồ", "Hoàng Mai", "Long Biên", "Hà Đông", "Nam Từ Liêm", "Bắc Từ Liêm"
    };
    private static final String[] SAMPLE_WARDS = {
            "Phúc Xá", "Trúc Bạch", "Hàng Bạc", "Hàng Bông", "Láng Hạ", "Trung Hòa",
            "Dịch Vọng", "Nhân Chính", "Thanh Xuân Trung", "Mỹ Đình 1", "Văn Quán"
    };
    private static final String[] SAMPLE_CITIES = {
            "Hà Nội", "TP. Hồ Chí Minh", "Hải Phòng", "Đà Nẵng", "Cần Thơ"
    };

    public interface OnAddressConfirmedListener {
        void onAddressConfirmed(Address address);
    }

    private Address existing;
    private OnAddressConfirmedListener directListener;
    private Address.AddressLabel selectedLabel = Address.AddressLabel.HOME;

    private NestedScrollView scrollView;
    private EditText nameInput, phoneInput, streetInput;
    private AutoCompleteTextView wardInput, districtInput, cityInput;
    private TextView nameError, phoneError, streetError, wardError, districtError;
    private View chipHome, chipOffice, chipOther;
    private ImageView chipHomeIcon, chipOfficeIcon, chipOtherIcon;
    private TextView chipHomeText, chipOfficeText, chipOtherText;
    private SwitchMaterial saveSwitch, defaultSwitch;
    private View defaultRow, defaultDivider;

    private ActivityResultLauncher<String[]> locationPermissionLauncher;

    public static AddressSheet newInstance(@Nullable Address existing) {
        AddressSheet sheet = new AddressSheet();
        Bundle args = new Bundle();
        if (existing != null) args.putSerializable(ARG_EXISTING, existing);
        sheet.setArguments(args);
        return sheet;
    }

    public void setOnAddressConfirmedListener(@Nullable OnAddressConfirmedListener listener) {
        this.directListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            existing = (Address) getArguments().getSerializable(ARG_EXISTING);
        }
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                            || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                    if (granted) {
                        fillFromCurrentLocation();
                    } else if (getView() != null) {
                        Snackbar.make(getView(), R.string.address_location_denied, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            dialog.getWindow().setDimAmount(0.45f);
        }
        dialog.setOnShowListener(d -> {
            FrameLayout sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                sheet.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                int maxH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.92f);
                ViewGroup.LayoutParams lp = sheet.getLayoutParams();
                lp.height = maxH;
                sheet.setLayoutParams(lp);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(sheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_address, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        final float radius = 24 * getResources().getDisplayMetrics().density;
        view.setClipToOutline(true);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight() + Math.round(radius), radius);
            }
        });

        scrollView = view.findViewById(R.id.addressSheetScroll);
        nameInput = view.findViewById(R.id.addressNameInput);
        phoneInput = view.findViewById(R.id.addressPhoneInput);
        streetInput = view.findViewById(R.id.addressStreetInput);
        wardInput = view.findViewById(R.id.addressWardInput);
        districtInput = view.findViewById(R.id.addressDistrictInput);
        cityInput = view.findViewById(R.id.addressCityInput);

        nameError = view.findViewById(R.id.addressNameError);
        phoneError = view.findViewById(R.id.addressPhoneError);
        streetError = view.findViewById(R.id.addressStreetError);
        wardError = view.findViewById(R.id.addressWardError);
        districtError = view.findViewById(R.id.addressDistrictError);

        chipHome = view.findViewById(R.id.addressChipHome);
        chipOffice = view.findViewById(R.id.addressChipOffice);
        chipOther = view.findViewById(R.id.addressChipOther);
        chipHomeIcon = view.findViewById(R.id.addressChipHomeIcon);
        chipOfficeIcon = view.findViewById(R.id.addressChipOfficeIcon);
        chipOtherIcon = view.findViewById(R.id.addressChipOtherIcon);
        chipHomeText = view.findViewById(R.id.addressChipHomeText);
        chipOfficeText = view.findViewById(R.id.addressChipOfficeText);
        chipOtherText = view.findViewById(R.id.addressChipOtherText);

        saveSwitch = view.findViewById(R.id.addressSaveSwitch);
        defaultSwitch = view.findViewById(R.id.addressDefaultSwitch);
        defaultRow = view.findViewById(R.id.addressDefaultRow);
        defaultDivider = view.findViewById(R.id.addressDefaultDivider);

        View bottomBar = view.findViewById(R.id.addressBottomBar);
        ViewCompat.setOnApplyWindowInsetsListener(bottomBar, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, sys.bottom);
            return insets;
        });

        setupDropdowns();
        populateInitialValues();
        bindListeners(view);
    }

    private void setupDropdowns() {
        Context ctx = requireContext();
        wardInput.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_dropdown_item_1line, SAMPLE_WARDS));
        districtInput.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_dropdown_item_1line, SAMPLE_DISTRICTS));
        cityInput.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_dropdown_item_1line, SAMPLE_CITIES));
        wardInput.setOnClickListener(v -> wardInput.showDropDown());
        districtInput.setOnClickListener(v -> districtInput.showDropDown());
        cityInput.setOnClickListener(v -> cityInput.showDropDown());
    }

    private void populateInitialValues() {
        if (existing == null) {
            String name = SessionManager.getName(requireContext());
            String phone = SessionManager.getPhone(requireContext());
            if (phone == null || phone.trim().isEmpty()) {
                phone = UserRepository.getProfile(requireContext()).phone;
            }
            if (name != null) nameInput.setText(name.trim());
            if (phone != null) phoneInput.setText(phone.trim());
            cityInput.setText(getString(R.string.address_default_city), false);
            selectedLabel = Address.AddressLabel.HOME;
            saveSwitch.setChecked(true);
            defaultSwitch.setChecked(false);
        } else {
            nameInput.setText(existing.receiverName);
            phoneInput.setText(existing.phone);
            streetInput.setText(existing.street);
            wardInput.setText(existing.ward, false);
            districtInput.setText(existing.district, false);
            cityInput.setText(existing.city, false);
            selectedLabel = existing.label;
            saveSwitch.setChecked(true);
            defaultSwitch.setChecked(existing.isDefault);
        }
        updateChipSelection();
        updateDefaultVisibility(saveSwitch.isChecked());
    }

    private void bindListeners(View root) {
        clearErrorOnType(nameInput, nameError);
        clearErrorOnType(phoneInput, phoneError);
        clearErrorOnType(streetInput, streetError);
        clearErrorOnType(wardInput, wardError);
        clearErrorOnType(districtInput, districtError);

        chipHome.setOnClickListener(v -> { selectedLabel = Address.AddressLabel.HOME; updateChipSelection(); });
        chipOffice.setOnClickListener(v -> { selectedLabel = Address.AddressLabel.OFFICE; updateChipSelection(); });
        chipOther.setOnClickListener(v -> { selectedLabel = Address.AddressLabel.OTHER; updateChipSelection(); });

        saveSwitch.setOnCheckedChangeListener((b, checked) -> updateDefaultVisibility(checked));

        root.findViewById(R.id.addressSheetCloseBtn).setOnClickListener(v -> dismiss());
        root.findViewById(R.id.addressCancelBtn).setOnClickListener(v -> dismiss());
        root.findViewById(R.id.addressConfirmBtn).setOnClickListener(v -> validateAndSubmit());
        root.findViewById(R.id.addressUseLocationBtn).setOnClickListener(v -> requestCurrentLocation());
    }

    private void updateDefaultVisibility(boolean saveChecked) {
        int vis = saveChecked ? View.VISIBLE : View.GONE;
        defaultRow.setVisibility(vis);
        defaultDivider.setVisibility(vis);
        if (!saveChecked) defaultSwitch.setChecked(false);
    }

    private void updateChipSelection() {
        applyChipStyle(chipHome, chipHomeIcon, chipHomeText, selectedLabel == Address.AddressLabel.HOME);
        applyChipStyle(chipOffice, chipOfficeIcon, chipOfficeText, selectedLabel == Address.AddressLabel.OFFICE);
        applyChipStyle(chipOther, chipOtherIcon, chipOtherText, selectedLabel == Address.AddressLabel.OTHER);
    }

    private void applyChipStyle(View chip, ImageView icon, TextView label, boolean selected) {
        int active = ContextCompat.getColor(requireContext(), R.color.mm_brown_accent);
        int normal = ContextCompat.getColor(requireContext(), R.color.mm_address_chip_text);
        chip.setBackgroundResource(selected ? R.drawable.bg_address_chip_selected : R.drawable.bg_address_chip_normal);
        icon.setColorFilter(selected ? active : normal);
        label.setTextColor(selected ? active : normal);
        label.setTypeface(FontUtils.beVietnamPro(requireContext(), selected ? 700 : 500));
    }

    private void requestCurrentLocation() {
        Context ctx = requireContext();
        boolean fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            fillFromCurrentLocation();
        } else {
            locationPermissionLauncher.launch(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void fillFromCurrentLocation() {
        Context ctx = requireContext().getApplicationContext();
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            if (getView() != null) Snackbar.make(getView(), R.string.address_location_unavailable, Snackbar.LENGTH_SHORT).show();
            return;
        }
        Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if (loc == null) loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
        if (loc == null) {
            if (getView() != null) Snackbar.make(getView(), R.string.address_location_unavailable, Snackbar.LENGTH_SHORT).show();
            return;
        }
        final Location target = loc;
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(ctx, new Locale("vi", "VN"));
                List<android.location.Address> list = geocoder.getFromLocation(target.getLatitude(), target.getLongitude(), 1);
                if (list != null && !list.isEmpty() && isAdded()) {
                    android.location.Address geo = list.get(0);
                    String line = geo.getThoroughfare();
                    if (geo.getSubThoroughfare() != null && line != null) {
                        line = geo.getSubThoroughfare() + " " + line;
                    }
                    final String fStreet = line != null ? line : (geo.getFeatureName() != null ? geo.getFeatureName() : "");
                    final String fWard = geo.getSubLocality() != null ? geo.getSubLocality() : "";
                    final String fDistrict = geo.getSubAdminArea() != null ? geo.getSubAdminArea() : "";
                    final String fCity = geo.getAdminArea() != null ? geo.getAdminArea() : "";
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        if (!fStreet.isEmpty()) streetInput.setText(fStreet);
                        if (!fWard.isEmpty()) wardInput.setText(fWard, false);
                        if (!fDistrict.isEmpty()) districtInput.setText(fDistrict, false);
                        if (!fCity.isEmpty()) cityInput.setText(fCity, false);
                    });
                } else if (isAdded() && getView() != null) {
                    requireActivity().runOnUiThread(() ->
                            Snackbar.make(getView(), R.string.address_location_unavailable, Snackbar.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                if (isAdded() && getView() != null) {
                    requireActivity().runOnUiThread(() ->
                            Snackbar.make(getView(), R.string.address_location_unavailable, Snackbar.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private void validateAndSubmit() {
        String name = nameInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();
        String street = streetInput.getText().toString().trim();
        String ward = wardInput.getText().toString().trim();
        String district = districtInput.getText().toString().trim();
        String city = cityInput.getText().toString().trim();
        if (city.isEmpty()) city = getString(R.string.address_default_city);

        View firstError = null;

        AuthValidation.Error nameErr = AuthValidation.validateName(name);
        if (nameErr != null) {
            nameError.setText(AuthValidation.messageRes(nameErr));
            nameError.setVisibility(View.VISIBLE);
            firstError = nameInput;
        } else {
            nameError.setVisibility(View.GONE);
        }

        if (AuthValidation.validatePhone(phone, true) != null) {
            phoneError.setText(R.string.address_error_phone);
            phoneError.setVisibility(View.VISIBLE);
            if (firstError == null) firstError = phoneInput;
        } else {
            phoneError.setVisibility(View.GONE);
        }

        if (street.isEmpty()) {
            streetError.setText(R.string.address_error_required);
            streetError.setVisibility(View.VISIBLE);
            if (firstError == null) firstError = streetInput;
        } else {
            streetError.setVisibility(View.GONE);
        }

        if (ward.isEmpty()) {
            wardError.setText(R.string.address_error_required);
            wardError.setVisibility(View.VISIBLE);
            if (firstError == null) firstError = wardInput;
        } else {
            wardError.setVisibility(View.GONE);
        }

        if (district.isEmpty()) {
            districtError.setText(R.string.address_error_required);
            districtError.setVisibility(View.VISIBLE);
            if (firstError == null) firstError = districtInput;
        } else {
            districtError.setVisibility(View.GONE);
        }

        if (firstError != null) {
            final View target = firstError;
            scrollView.post(() -> {
                scrollView.smoothScrollTo(0, Math.max(0, target.getTop() - 40));
                target.requestFocus();
            });
            return;
        }

        Address result = new Address(
                existing == null ? "" : existing.id,
                name,
                AuthValidation.normalizeIdentifier(phone),
                street,
                ward,
                district,
                city,
                selectedLabel,
                defaultSwitch.isChecked()
        );

        if (saveSwitch.isChecked()) {
            AddressRepository repo = AddressRepository.get(requireContext());
            if (existing == null) result = repo.add(result);
            else repo.update(result);
            MmToast.show(getActivity(),
                    getString(R.string.address_saved_toast),
                    AddressFormatter.format(result),
                    R.drawable.ic_pin_location,
                    null,
                    null);
        }

        Bundle bundle = new Bundle();
        bundle.putSerializable(EXTRA_ADDRESS, result);
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, bundle);
        if (directListener != null) directListener.onAddressConfirmed(result);
        dismiss();
    }

    private static void clearErrorOnType(EditText input, TextView error) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                error.setText("");
                error.setVisibility(View.GONE);
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }
}
