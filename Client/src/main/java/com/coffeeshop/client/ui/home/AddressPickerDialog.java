package com.coffeeshop.client.ui.home;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.AddressFormatter;
import com.coffeeshop.client.ui.common.FontUtils;

import java.util.ArrayList;
import java.util.List;

/** Hộp thoại chọn địa chỉ giao hàng gọn, tone nâu be (mẫu D3). */
public class AddressPickerDialog extends DialogFragment {
    private static final String ARG_SELECTED_ID = "selected_id";

    public interface OnAddressSelectedListener {
        void onSelected(@NonNull Address address);
    }

    private OnAddressSelectedListener listener;
    private RecyclerView recyclerView;
    private View emptyText;
    private TextView confirmBtn;
    private AddressAdapter adapter;
    private String selectedId;
    private final List<Address> items = new ArrayList<>();

    public static AddressPickerDialog newInstance(@Nullable Address selected) {
        AddressPickerDialog dialog = new AddressPickerDialog();
        Bundle args = new Bundle();
        if (selected != null) {
            args.putString(ARG_SELECTED_ID, selected.id);
        }
        dialog.setArguments(args);
        return dialog;
    }

    public void setOnAddressSelectedListener(@Nullable OnAddressSelectedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedId = savedInstanceState.getString(ARG_SELECTED_ID);
        } else if (getArguments() != null) {
            selectedId = getArguments().getString(ARG_SELECTED_ID);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedId != null) {
            outState.putString(ARG_SELECTED_ID, selectedId);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCancelable(true);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_address_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        recyclerView = view.findViewById(R.id.pickerRecyclerView);
        emptyText = view.findViewById(R.id.pickerEmptyText);
        confirmBtn = view.findViewById(R.id.pickerConfirmBtn);

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new AddressAdapter();
        recyclerView.setAdapter(adapter);

        view.findViewById(R.id.pickerAddBtn).setOnClickListener(v -> openAddSheet());
        view.findViewById(R.id.pickerCancelBtn).setOnClickListener(v -> dismissAllowingStateLoss());
        confirmBtn.setOnClickListener(v -> {
            if (items.isEmpty()) {
                openAddSheet();
                return;
            }
            Address chosen = findSelectedAddress();
            if (chosen != null) {
                AddressRepository.get(requireContext()).setSelected(chosen.id);
                if (listener != null) {
                    listener.onSelected(chosen);
                }
            }
            dismissAllowingStateLoss();
        });

        reloadList();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog == null || dialog.getWindow() == null) return;
        Window window = dialog.getWindow();
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int width = Math.min(dp(360), dm.widthPixels - dp(48));
        window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.dimAmount = 0.45f;
        lp.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
        window.setAttributes(lp);
    }

    private void reloadList() {
        if (!isAdded()) return;
        AddressRepository repo = AddressRepository.get(requireContext());
        items.clear();
        items.addAll(repo.getAddresses());

        if (items.isEmpty()) {
            selectedId = null;
            recyclerView.setVisibility(View.GONE);
            emptyText.setVisibility(View.VISIBLE);
            confirmBtn.setText(R.string.address_picker_add_action);
            return;
        }

        recyclerView.setVisibility(View.VISIBLE);
        emptyText.setVisibility(View.GONE);
        confirmBtn.setText(R.string.address_confirm);

        if (findSelectedAddress() == null) {
            Address fallback = repo.getSelected();
            if (fallback == null) fallback = repo.getDefault();
            selectedId = fallback != null ? fallback.id : items.get(0).id;
        }
        adapter.notifyDataSetChanged();

        // Tối đa cao 4 dòng rồi cuộn bên trong hộp
        recyclerView.post(() -> {
            if (!isAdded() || recyclerView == null) return;
            int maxHeight = dp(256);
            ViewGroup.LayoutParams lp = recyclerView.getLayoutParams();
            int desired = items.size() > 4 ? maxHeight : ViewGroup.LayoutParams.WRAP_CONTENT;
            if (lp.height != desired) {
                lp.height = desired;
                recyclerView.setLayoutParams(lp);
            }
        });
    }

    private void openAddSheet() {
        AddressSheet sheet = AddressSheet.newInstance(null);
        sheet.setOnAddressConfirmedListener(added -> {
            selectedId = added.id;
            reloadList();
        });
        sheet.show(getParentFragmentManager(), "AddressSheetAdd");
    }

    private void openEditSheet(@NonNull Address existing) {
        AddressSheet sheet = AddressSheet.newInstance(existing);
        sheet.setOnAddressConfirmedListener(updated -> reloadList());
        sheet.show(getParentFragmentManager(), "AddressSheetEdit");
    }

    @Nullable
    private Address findSelectedAddress() {
        if (selectedId == null) return null;
        for (Address a : items) {
            if (selectedId.equals(a.id)) {
                return a;
            }
        }
        return null;
    }

    private static int iconFor(Address.AddressLabel label) {
        if (label == Address.AddressLabel.OFFICE) return R.drawable.ic_addr_work;
        if (label == Address.AddressLabel.OTHER) return R.drawable.ic_addr_other;
        return R.drawable.ic_addr_home;
    }

    private String labelFor(Address.AddressLabel label) {
        if (label == Address.AddressLabel.OFFICE) {
            return getString(R.string.address_office_label);
        }
        if (label == Address.AddressLabel.OTHER) {
            return getString(R.string.address_other_label);
        }
        return getString(R.string.address_home_label);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class AddressAdapter extends RecyclerView.Adapter<AddressAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_address_row, parent, false);
            FontUtils.applyInter(row);
            return new Holder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Address a = items.get(position);
            boolean isSelected = a.id != null && a.id.equals(selectedId);
            h.radio.setBackgroundResource(isSelected
                    ? R.drawable.bg_address_radio_on
                    : R.drawable.bg_address_radio_off);
            h.typeIcon.setImageResource(iconFor(a.label));
            h.title.setText(getString(R.string.address_picker_title_format,
                    labelFor(a.label), a.receiverName));
            h.defaultBadge.setVisibility(a.isDefault ? View.VISIBLE : View.GONE);
            h.address.setText(AddressFormatter.format(a));
            h.divider.setVisibility(position == items.size() - 1 ? View.GONE : View.VISIBLE);

            h.container.setOnClickListener(v -> {
                selectedId = a.id;
                notifyDataSetChanged();
            });
            h.editBtn.setOnClickListener(v -> openEditSheet(a));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final View container;
            final View radio;
            final ImageView typeIcon;
            final TextView title;
            final TextView defaultBadge;
            final TextView address;
            final View editBtn;
            final View divider;

            Holder(@NonNull View itemView) {
                super(itemView);
                container = itemView.findViewById(R.id.rowContainer);
                radio = itemView.findViewById(R.id.rowRadio);
                typeIcon = itemView.findViewById(R.id.rowTypeIcon);
                title = itemView.findViewById(R.id.rowTitle);
                defaultBadge = itemView.findViewById(R.id.rowDefaultBadge);
                address = itemView.findViewById(R.id.rowAddress);
                editBtn = itemView.findViewById(R.id.rowEditBtn);
                divider = itemView.findViewById(R.id.rowDivider);
            }
        }
    }
}
