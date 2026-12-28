package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.AddressFormatter;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Sổ địa chỉ đã lưu / Chọn địa chỉ giao hàng (tone nâu be). */
public class AddressActivity extends AppCompatActivity implements AddressRepository.Listener {
    public static final String EXTRA_PICK_MODE = "extra_pick_mode";
    public static final String EXTRA_SELECTED_ADDRESS = "extra_selected_address";

    private AddressRepository repo;
    private LinearLayout listContainer;
    private View emptyBox;
    private boolean pickMode;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_address);
        FontUtils.applyInter(findViewById(android.R.id.content));

        repo = AddressRepository.get(this);
        pickMode = getIntent().getBooleanExtra(EXTRA_PICK_MODE, false);

        View topBar = findViewById(R.id.addressTopBar);
        View scroll = findViewById(R.id.addressScrollView);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.addressRoot), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(0, sys.top, 0, 0);
            scroll.setPadding(0, 0, 0, sys.bottom);
            return insets;
        });

        TextView title = findViewById(R.id.addressScreenTitle);
        title.setText(pickMode ? R.string.address_picker_title : R.string.more_util_addresses);

        findViewById(R.id.addressBackBtn).setOnClickListener(v -> finish());
        findViewById(R.id.addressAddBtn).setOnClickListener(v ->
                AddressDialogs.showForm(this, null, a -> render()));

        listContainer = findViewById(R.id.addressListContainer);
        emptyBox = findViewById(R.id.addressEmptyBox);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repo != null) {
            repo.addListener(this);
            repo.syncFromServer(this, this::render);
        }
        render();
    }

    @Override
    protected void onPause() {
        if (repo != null) repo.removeListener(this);
        super.onPause();
    }

    @Override
    public void onAddressesChanged(List<Address> ignored) {
        runOnUiThread(this::render);
    }

    private void render() {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        List<Address> rows = repo.getAddresses();
        if (rows.isEmpty()) {
            listContainer.setVisibility(View.GONE);
            emptyBox.setVisibility(View.VISIBLE);
            return;
        }
        listContainer.setVisibility(View.VISIBLE);
        emptyBox.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Address a : rows) {
            View card = inflater.inflate(R.layout.item_address_book, listContainer, false);
            FontUtils.applyInter(card);
            card.setBackgroundResource(a.isDefault
                    ? R.drawable.bg_addr_card_default
                    : R.drawable.bg_addr_card_normal);

            ((ImageView) card.findViewById(R.id.addrBookIcon)).setImageResource(iconFor(a.label));
            ((TextView) card.findViewById(R.id.addrBookLabel)).setText(labelFor(a.label));
            card.findViewById(R.id.addrBookDefaultBadge).setVisibility(a.isDefault ? View.VISIBLE : View.GONE);
            ((TextView) card.findViewById(R.id.addrBookReceiver)).setText(a.receiverName + " · " + a.phone);
            ((TextView) card.findViewById(R.id.addrBookAddress)).setText(AddressFormatter.format(a));

            View editLink = card.findViewById(R.id.addrBookEdit);
            View defaultLink = card.findViewById(R.id.addrBookDefault);
            View deleteLink = card.findViewById(R.id.addrBookDelete);

            defaultLink.setVisibility(a.isDefault ? View.GONE : View.VISIBLE);

            editLink.setOnClickListener(v ->
                    AddressDialogs.showForm(this, a, updated -> render()));
            defaultLink.setOnClickListener(v -> {
                repo.setDefault(a.id);
                repo.setSelected(a.id);
                render();
                MmToast.show(this, getString(R.string.address_saved_toast),
                        AddressFormatter.format(a), R.drawable.ic_addr_pin, null, null);
            });
            deleteLink.setOnClickListener(v -> confirmDelete(a));

            card.setOnClickListener(v -> {
                if (pickMode) {
                    repo.setSelected(a.id);
                    Intent res = new Intent();
                    res.putExtra(EXTRA_SELECTED_ADDRESS, a);
                    setResult(RESULT_OK, res);
                    finish();
                }
            });

            listContainer.addView(card);
        }
    }

    private void confirmDelete(Address a) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.address_book_delete_title)
                .setMessage(AddressFormatter.format(a))
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.address_delete, (d, w) -> {
                    repo.delete(a.id);
                    MmToast.show(this, getString(R.string.address_deleted_toast),
                            AddressFormatter.format(a), R.drawable.ic_addr_pin, null, null);
                })
                .show();
    }

    private static int iconFor(Address.AddressLabel label) {
        if (label == Address.AddressLabel.OFFICE) return R.drawable.ic_addr_work;
        if (label == Address.AddressLabel.OTHER) return R.drawable.ic_addr_other;
        return R.drawable.ic_addr_home;
    }

    private String labelFor(Address.AddressLabel label) {
        if (label == Address.AddressLabel.OFFICE) return getString(R.string.address_office_label);
        if (label == Address.AddressLabel.OTHER) return getString(R.string.address_other_label);
        return getString(R.string.address_home_label);
    }
}
