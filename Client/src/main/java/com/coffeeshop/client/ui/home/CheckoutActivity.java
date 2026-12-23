package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.VoucherRepository;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.model.PaymentMethod;
import com.coffeeshop.client.model.Voucher;
import com.coffeeshop.client.model.VoucherType;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.auth.AuthValidation;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.google.android.material.snackbar.Snackbar;


public class CheckoutActivity extends AppCompatActivity {
    private static final int REQUEST_LOGIN = 701;

    private TextView addressText, voucherText, subtotalText, shippingText, discountText, totalText, noteError;
    private Address deliveryInfo;
    private Button btnPlaceOrder;
    private RadioGroup paymentGroup;
    private RadioButton radioCash, radioWallet, radioCard;
    private EditText noteInput;

    private Voucher selectedVoucher = null;
    private boolean placing;
    private int previousRequestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Order alreadyCompleted = OrderRepository.consumeCompletedOrder();
        if (alreadyCompleted != null) {
            openOrderSuccess(alreadyCompleted);
            return;
        }
        setContentView(R.layout.activity_checkout);
        if (CartRepository.getSelectedItems(this).isEmpty()) {
            Toast.makeText(this, R.string.checkout_no_selected_items, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        SystemInsets.applyEdgeToEdge(this);
        FontUtils.applyInter(findViewById(android.R.id.content));

        ((TextView) findViewById(R.id.checkoutTitle)).setTypeface(FontUtils.lora(this, 600));

        findViewById(R.id.checkoutBack).setOnClickListener(v -> finish());

        addressText = findViewById(R.id.checkoutAddressText);
        View card = (View) addressText.getParent().getParent();
        card.setClickable(true);
        card.setOnClickListener(v -> changeDeliveryInfo());
        deliveryInfo = savedInstanceState == null ? AddressRepository.get(this).getSelected()
                : (Address) savedInstanceState.getSerializable("checkout.delivery");
        addressText.setOnClickListener(v -> changeDeliveryInfo());
        voucherText = findViewById(R.id.checkoutVoucherText);
        paymentGroup = findViewById(R.id.paymentMethodGroup);
        radioCash = findViewById(R.id.radioCash);
        radioWallet = findViewById(R.id.radioWallet);
        radioCard = findViewById(R.id.radioCard);
        noteInput = findViewById(R.id.checkoutNoteInput);
        if (savedInstanceState != null) {
            int checkedPayment = savedInstanceState.getInt("checkout.payment", R.id.radioCash);
            paymentGroup.check(checkedPayment);
            noteInput.setText(savedInstanceState.getString("checkout.note", noteInput.getText().toString()));
            String voucherCode = savedInstanceState.getString("checkout.voucher");
            selectedVoucher = voucherCode == null ? null : VoucherRepository.getVoucherByCode(voucherCode);
        }
        TextView noteCounter = findViewById(R.id.checkoutNoteCounter);
        noteError = findViewById(R.id.checkoutNoteError);
        updateNoteCounter(noteCounter);
        noteInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) { }
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) { updateNoteCounter(noteCounter); noteError.setVisibility(View.GONE); }
            @Override public void afterTextChanged(Editable s) { }
        });
        pruneUnavailableAfterCatalogLoad();

        subtotalText = findViewById(R.id.summarySubtotalText);
        shippingText = findViewById(R.id.summaryShippingText);
        discountText = findViewById(R.id.summaryDiscountText);
        totalText = findViewById(R.id.summaryTotalText);

        findViewById(R.id.checkoutVoucherRow).setOnClickListener(v -> openVoucherPicker());
        paymentGroup.setOnCheckedChangeListener((group, checkedId) -> calculateSummary());
        shippingText.setOnClickListener(v -> {
            if (!previewReady && !previewInFlight) calculateSummary();
        });

        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        btnPlaceOrder.setOnClickListener(v -> performPlaceOrder());

        checkPreselectedVoucher();
        renderDeliveryInfo();
        calculateSummary();
        if (OrderRepository.isPlaceOrderInFlight()) {
            placing = true;
            startPlacingState();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        OrderRepository.setCheckoutListener(this, new OrderRepository.PlaceOrderCallback() {
            @Override public void onSuccess(Order order) { handleOrderSuccess(order); }
            @Override public void onError(String message, boolean authExpired) { handlePlaceOrderError(message, authExpired); }
        });
        Order completed = OrderRepository.consumeCompletedOrder();
        if (completed != null) {
            handleOrderSuccess(completed);
            return;
        }
        if (placing && !OrderRepository.isPlaceOrderInFlight()) {
            placing = false;
            restorePlaceOrderButton();
            restoreOrientation();
        }
        checkPreselectedVoucher();
        calculateSummary();
        renderDeliveryInfo();
    }

    @Override protected void onPause() {
        OrderRepository.clearCheckoutListener(this);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (deliveryInfo != null) out.putSerializable("checkout.delivery", deliveryInfo);
        if (paymentGroup != null && paymentGroup.getCheckedRadioButtonId() != -1) out.putInt("checkout.payment", paymentGroup.getCheckedRadioButtonId());
        if (selectedVoucher != null) out.putString("checkout.voucher", selectedVoucher.code);
        if (noteInput != null) out.putString("checkout.note", noteInput.getText().toString());
        super.onSaveInstanceState(out);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_LOGIN && resultCode == RESULT_OK && SessionManager.isLoggedIn(this)) {
            com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.checkout_login_returned, Snackbar.LENGTH_LONG).show();
        }
    }

    private void changeDeliveryInfo() {
        if (AddressRepository.get(this).getAddresses().isEmpty()) {
            AddressDialogs.showForm(this, null, a -> {
                deliveryInfo = a;
                renderDeliveryInfo();
                calculateSummary();
            });
        } else {
            AddressDialogs.showPicker(this, deliveryInfo, a -> {
                deliveryInfo = a;
                renderDeliveryInfo();
                calculateSummary();
            });
        }
    }

    private void renderDeliveryInfo() {
        boolean ready = deliveryInfo != null;
        updatePlaceOrderButtonState();
        TextView warning=findViewById(R.id.checkoutAddressWarning);
        if(warning!=null) warning.setVisibility(ready?View.GONE:View.VISIBLE);
        if (ready) {
            findViewById(R.id.checkoutAddressCard).setBackgroundResource(R.drawable.bg_product_card);
            ((android.widget.ImageView)findViewById(R.id.checkoutAddressIcon)).setImageResource(R.drawable.ic_location);
            addressText.setText(deliveryInfo.receiverName+"  ·  "+deliveryInfo.phone+"\n"+deliveryInfo.getFullAddress()+"\n"+
                    getString(deliveryInfo.label==Address.AddressLabel.HOME?R.string.address_home_label:deliveryInfo.label==Address.AddressLabel.OFFICE?R.string.address_office_label:R.string.address_other_label)+
                    (isSavedAddress(deliveryInfo)?"":"  ·  "+getString(R.string.delivery_one_time))+"  ·  "+getString(R.string.delivery_change));
        } else {
            findViewById(R.id.checkoutAddressCard).setBackgroundResource(R.drawable.bg_address_empty);
            ((android.widget.ImageView)findViewById(R.id.checkoutAddressIcon)).setImageResource(android.R.drawable.ic_input_add);
            addressText.setText(R.string.delivery_enter);
        }
    }

    private boolean isSavedAddress(Address address) {
        for (Address saved : AddressRepository.get(this).getAddresses()) if (saved.id.equals(address.id)) return true;
        return false;
    }

    private void checkPreselectedVoucher() {
        if (selectedVoucher != null) return;
        String preselectedCode = VoucherRepository.getSelectedVoucherCode(this);
        if (preselectedCode != null && !preselectedCode.isEmpty()) {
            Voucher v = VoucherRepository.getVoucherByCode(preselectedCode);
            int subtotal = CartRepository.selectedSubtotal(this);
            if (v != null && VoucherRepository.validate(this, v.code, subtotal) == null) {
                selectedVoucher = v;
            }
        }
    }

    private void openVoucherPicker() {
        int subtotal = CartRepository.selectedSubtotal(this);
        VoucherPickerBottomSheet picker = new VoucherPickerBottomSheet(subtotal, voucher -> {
            selectedVoucher = voucher;
            if (voucher != null) {
                VoucherRepository.setSelectedVoucherCode(this, voucher.code);
            }
            calculateSummary();
        });
        picker.show(getSupportFragmentManager(), "VoucherPickerBottomSheet");
    }

    private int previewSubtotal = 0;
    private int previewShippingFee = 0;
    private int previewDiscount = 0;
    private int previewTotal = -1;
    private boolean previewInFlight = false;
    private boolean previewReady = false;
    private int previewRequestSeq = 0;

    private void updatePlaceOrderButtonState() {
        if (btnPlaceOrder == null || placing) return;
        boolean loggedIn = SessionManager.isLoggedIn(this);
        boolean canPlace = deliveryInfo != null && (!loggedIn || (previewReady && !previewInFlight));
        btnPlaceOrder.setEnabled(canPlace);
        btnPlaceOrder.setAlpha(canPlace ? 1f : 0.55f);
    }

    private void calculateSummary() {
        int subtotal = CartRepository.selectedSubtotal(this);

        if (selectedVoucher != null) {
            String validationError = VoucherRepository.validate(this, selectedVoucher.code, subtotal);
            if (validationError != null) {
                Toast.makeText(this, getString(R.string.checkout_voucher_invalid, selectedVoucher.code), Toast.LENGTH_LONG).show();
                selectedVoucher = null;
                VoucherRepository.clearSelectedVoucherCode(this);
            }
        }

        if (selectedVoucher != null) {
            voucherText.setText(selectedVoucher.code + " ✖");
            voucherText.setOnClickListener(v -> {
                selectedVoucher = null;
                VoucherRepository.clearSelectedVoucherCode(this);
                calculateSummary();
                findViewById(R.id.checkoutVoucherRow).setOnClickListener(view -> openVoucherPicker());
            });
        } else {
            voucherText.setText(R.string.checkout_choose_voucher);
            findViewById(R.id.checkoutVoucherRow).setOnClickListener(v -> openVoucherPicker());
        }

        subtotalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(this, subtotal));

        if (!SessionManager.isLoggedIn(this)) {
            previewRequestSeq++;
            previewInFlight = false;
            previewReady = false;
            previewTotal = -1;
            shippingText.setText("--");
            discountText.setText("--");
            totalText.setText("--");
            updatePlaceOrderButtonState();
            return;
        }

        if (deliveryInfo == null) {
            previewRequestSeq++;
            previewInFlight = false;
            previewReady = false;
            previewTotal = -1;
            shippingText.setText("--");
            discountText.setText("--");
            totalText.setText("--");
            updatePlaceOrderButtonState();
            return;
        }

        if (!NetworkUtils.isOnline(this)) {
            previewRequestSeq++;
            previewInFlight = false;
            previewReady = false;
            previewTotal = -1;
            shippingText.setText(R.string.checkout_fee_error);
            discountText.setText("--");
            totalText.setText("--");
            updatePlaceOrderButtonState();
            com.coffeeshop.client.ui.common.Snack.show(
                    findViewById(android.R.id.content), R.string.offline_message, Snackbar.LENGTH_LONG)
                    .setAction(R.string.state_retry, v -> calculateSummary()).show();
            return;
        }

        final int seq = ++previewRequestSeq;
        previewInFlight = true;
        previewReady = false;
        shippingText.setText(R.string.checkout_calculating_fee);
        discountText.setText(R.string.checkout_calculating_fee);
        totalText.setText(R.string.checkout_calculating_fee);
        updatePlaceOrderButtonState();

        PaymentMethod method = selectedPaymentMethod();
        String note = noteInput != null ? noteInput.getText().toString().trim() : "";
        String voucherCode = selectedVoucher == null ? null : selectedVoucher.code;
        OrderRepository.previewOrderRemote(this, method, deliveryInfo, note, voucherCode,
                new OrderRepository.PreviewCallback() {
                    @Override
                    public void onSuccess(int sub, int shipFee, int disc, int tot) {
                        if (!UiGuard.isAlive(CheckoutActivity.this) || seq != previewRequestSeq) return;
                        previewInFlight = false;
                        previewReady = true;
                        previewSubtotal = sub;
                        previewShippingFee = shipFee;
                        previewDiscount = disc;
                        previewTotal = tot;
                        subtotalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, sub));
                        shippingText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, shipFee));
                        discountText.setText("-" + com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, disc));
                        totalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, tot));
                        if (selectedVoucher != null) {
                            voucherText.setText(selectedVoucher.code + " (-"
                                    + com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, disc) + ") ✖");
                        }
                        updatePlaceOrderButtonState();
                    }

                    @Override
                    public void onError(String message) {
                        if (!UiGuard.isAlive(CheckoutActivity.this) || seq != previewRequestSeq) return;
                        previewInFlight = false;
                        previewReady = false;
                        previewTotal = -1;
                        if (voucherCode != null) {
                            String errMsg = (message != null && !message.trim().isEmpty())
                                    ? message
                                    : getString(R.string.checkout_voucher_invalid, voucherCode);
                            Toast.makeText(CheckoutActivity.this, errMsg, Toast.LENGTH_LONG).show();
                            selectedVoucher = null;
                            VoucherRepository.clearSelectedVoucherCode(CheckoutActivity.this);
                            calculateSummary();
                            return;
                        }
                        shippingText.setText(R.string.checkout_fee_error);
                        discountText.setText("--");
                        totalText.setText("--");
                        updatePlaceOrderButtonState();
                        String err = (message != null && !message.trim().isEmpty())
                                ? message : getString(R.string.order_create_error);
                        com.coffeeshop.client.ui.common.Snack.show(
                                findViewById(android.R.id.content), err, Snackbar.LENGTH_LONG)
                                .setAction(R.string.state_retry, v -> calculateSummary()).show();
                    }
                });
    }

    private PaymentMethod selectedPaymentMethod() {
        int checkedId = paymentGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.radioWallet) return PaymentMethod.WALLET;
        if (checkedId == R.id.radioCard) return PaymentMethod.CARD;
        return PaymentMethod.CASH;
    }

    private void performPlaceOrder() {
        if (placing) return;
        if (CartRepository.getSelectedItems(this).isEmpty()) {
            Toast.makeText(this, R.string.checkout_no_selected_items, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (!SessionManager.isLoggedIn(this)) {
            openLoginForResult();
            return;
        }

        PaymentMethod method = PaymentMethod.CASH;
        int checkedId = paymentGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.radioWallet) {
            method = PaymentMethod.WALLET;
        } else if (checkedId == R.id.radioCard) {
            method = PaymentMethod.CARD;
        }

        if (deliveryInfo == null) return;
        String note = noteInput.getText().toString().trim();
        AuthValidation.Error noteValidation = AuthValidation.validateNote(note, 200);
        if (noteValidation != null) {
            noteError.setText(AuthValidation.messageRes(noteValidation));
            noteError.setVisibility(View.VISIBLE);
            return;
        }
        if (!NetworkUtils.isOnline(this)) {
            com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.offline_message, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (!previewReady || previewInFlight || previewTotal < 0) {
            calculateSummary();
            return;
        }
        startPlacingState();
        final PaymentMethod finalMethod = method;
        final String finalNote = note;
        final String voucherCode = selectedVoucher == null ? null : selectedVoucher.code;
        final int expectedTotal = previewTotal;
        final int expectedShipping = previewShippingFee;
        final int expectedDiscount = previewDiscount;
        final int seq = ++previewRequestSeq;
        OrderRepository.previewOrderRemote(this, finalMethod, deliveryInfo, finalNote, voucherCode,
                new OrderRepository.PreviewCallback() {
                    @Override
                    public void onSuccess(int sub, int shipFee, int disc, int tot) {
                        if (!UiGuard.isAlive(CheckoutActivity.this) || seq != previewRequestSeq) return;
                        previewSubtotal = sub;
                        previewShippingFee = shipFee;
                        previewDiscount = disc;
                        previewTotal = tot;
                        previewReady = true;
                        subtotalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, sub));
                        shippingText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, shipFee));
                        discountText.setText("-" + com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, disc));
                        totalText.setText(com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, tot));
                        if (selectedVoucher != null) {
                            voucherText.setText(selectedVoucher.code + " (-"
                                    + com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, disc) + ") ✖");
                        }
                        if (tot != expectedTotal || shipFee != expectedShipping || disc != expectedDiscount) {
                            placing = false;
                            restorePlaceOrderButton();
                            restoreOrientation();
                            new androidx.appcompat.app.AlertDialog.Builder(CheckoutActivity.this)
                                    .setTitle(R.string.checkout_price_changed_title)
                                    .setMessage(getString(
                                            R.string.checkout_price_changed_message,
                                            com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, expectedTotal),
                                            com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, tot),
                                            com.coffeeshop.client.ui.common.MoneyFormat.format(CheckoutActivity.this, shipFee)))
                                    .setPositiveButton(R.string.checkout_price_confirm_cta, (d, w) -> {
                                        startPlacingState();
                                        submitOrderToBackend(finalMethod, finalNote, shipFee, disc, voucherCode);
                                    })
                                    .setNegativeButton(android.R.string.cancel, (d, w) -> calculateSummary())
                                    .show();
                            return;
                        }
                        submitOrderToBackend(finalMethod, finalNote, shipFee, disc, voucherCode);
                    }

                    @Override
                    public void onError(String message) {
                        if (!UiGuard.isAlive(CheckoutActivity.this) || seq != previewRequestSeq) return;
                        placing = false;
                        previewReady = false;
                        previewTotal = -1;
                        shippingText.setText(R.string.checkout_fee_error);
                        discountText.setText("--");
                        totalText.setText("--");
                        restorePlaceOrderButton();
                        restoreOrientation();
                        String err = (message != null && !message.trim().isEmpty())
                                ? message : getString(R.string.order_create_error);
                        com.coffeeshop.client.ui.common.Snack.show(
                                findViewById(android.R.id.content), err, Snackbar.LENGTH_LONG)
                                .setAction(R.string.state_retry, v -> calculateSummary()).show();
                    }
                });
    }

    private void submitOrderToBackend(PaymentMethod method, String note, int shippingFee, int discount, String voucherCode) {
        OrderRepository.placeOrderRemote(this, method, deliveryInfo, note, shippingFee, discount, voucherCode, new OrderRepository.PlaceOrderCallback() {
            @Override
            public void onSuccess(Order order) {
                handleOrderSuccess(order);
            }

            @Override
            public void onError(String message, boolean authExpired) {
                handlePlaceOrderError(message, authExpired);
            }
        });
    }

    private void handlePlaceOrderError(String message, boolean authExpired) {
        if (!UiGuard.isAlive(this)) return;
        if (OrderRepository.isPlaceOrderInFlight()) {
            placing = true;
            btnPlaceOrder.setEnabled(false);
            btnPlaceOrder.setAlpha(0.6f);
            btnPlaceOrder.setText(R.string.checkout_placing_order);
            return;
        }
        placing = false;
        restorePlaceOrderButton();
        restoreOrientation();
        if (authExpired) {
            AuthExpiredHelper.handle(this, message, REQUEST_LOGIN);
        } else {
            com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG)
                    .setAction(R.string.state_retry, v -> performPlaceOrder()).show();
        }
    }

    private void handleOrderSuccess(Order order) {
        if (!UiGuard.isAlive(this)) return;
        OrderRepository.consumeCompletedOrder();
        VoucherRepository.clearSelectedVoucherCode(this);
        com.coffeeshop.client.loyalty.RemoteLoyaltySync.syncMembershipAndVouchers(this, null);
        placing = false;
        restorePlaceOrderButton();
        restoreOrientation();
        openOrderSuccess(order);
    }

    private void openOrderSuccess(Order order) {
        Intent intent = new Intent(this, OrderSuccessActivity.class);
        intent.putExtra("orderId", order.id);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void openLoginForResult() {
        Intent login = new Intent(this, com.coffeeshop.client.ui.auth.EmailLoginActivity.class);
        login.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
        startActivityForResult(login, REQUEST_LOGIN);
    }

    private void startPlacingState() {
        placing = true;
        previousRequestedOrientation = getRequestedOrientation();
        int orientation = getResources().getConfiguration().orientation;
        setRequestedOrientation(orientation == Configuration.ORIENTATION_LANDSCAPE
                ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        btnPlaceOrder.setEnabled(false);
        btnPlaceOrder.setAlpha(0.6f);
        btnPlaceOrder.setText(R.string.checkout_placing_order);
    }

    private void restorePlaceOrderButton() {
        btnPlaceOrder.setText(R.string.checkout_place_order_button);
        updatePlaceOrderButtonState();
    }

    private void restoreOrientation() {
        setRequestedOrientation(previousRequestedOrientation);
    }

    private void updateNoteCounter(TextView counter) {
        if (counter != null) counter.setText(getString(R.string.checkout_note_counter, noteInput.getText().length()));
    }

    private void pruneUnavailableAfterCatalogLoad() {
        if (CatalogStore.isLoaded()) {
            showPrunedCount(CartRepository.pruneUnavailable(this));
            return;
        }
        CatalogStore.load(this, new CatalogStore.LoadCallback() {
            @Override public void onLoaded() {
                if (UiGuard.isAlive(CheckoutActivity.this)) showPrunedCount(CartRepository.pruneUnavailable(CheckoutActivity.this));
            }
            @Override public void onError(String message) { }
        });
    }

    private void showPrunedCount(int count) {
        if (count > 0) {
            Toast.makeText(this, getString(R.string.checkout_pruned_unavailable, count), Toast.LENGTH_SHORT).show();
            calculateSummary();
        }
    }
}
