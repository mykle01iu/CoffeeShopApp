package com.example.myapplication.ui;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.auth.SessionManager;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CategoryScreen implements CategoryAdapter.Listener {
    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi api;
    private final SessionManager session;
    private CategoryAdapter adapter;
    private EditText searchInput;
    private List<Category> categories = java.util.Collections.emptyList();

    public CategoryScreen(Activity activity, Navigator navigator, BackendApi api,
                          SessionManager session) {
        this.activity = activity;
        this.navigator = navigator;
        this.api = api;
        this.session = session;
    }

    public void show() {
        activity.setContentView(R.layout.categories);
        activity.findViewById(R.id.back_categories).setOnClickListener(v -> navigator.showMore());
        activity.findViewById(R.id.add_category).setOnClickListener(v -> showCategoryForm(null));
        searchInput = activity.findViewById(R.id.category_search);
        View clearSearch = activity.findViewById(R.id.category_search_clear);
        if (clearSearch != null) {
            clearSearch.setOnClickListener(v -> searchInput.setText(""));
        }
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (clearSearch != null) {
                    clearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                }
                applyFilter();
            }
        });
        RecyclerView list = activity.findViewById(R.id.categories_list);
        list.setLayoutManager(new LinearLayoutManager(activity));
        adapter = new CategoryAdapter(this);
        list.setAdapter(adapter);
        setLoading();
        refreshData();
    }

    @Override public void onOpen(Category category) { navigator.showProducts(category); }

    @Override public void onEdit(Category category) { showCategoryForm(category); }

    @Override public void onDelete(Category category) {
        api.getProducts(new BackendApi.Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> products) {
                if (!isVisible()) return;
                int count = 0;
                for (Product product : products) {
                    if (category.code.equalsIgnoreCase(product.categoryCode)) count++;
                }
                if (count > 0) {
                    Toast.makeText(activity,
                            "Hãy xóa " + count + " sản phẩm thuộc danh mục này trước.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                confirmDelete(category);
            }

            @Override public void onError(BackendApi.ApiError error) { handleError(error); }
        });
    }

    private void confirmDelete(Category category) {
        AdminDialogs.confirmDelete(activity, "Xóa danh mục",
                "Bạn có chắc muốn xóa danh mục \"" + category.name + "\" không?",
                () -> api.deleteCategory(category.id,
                        new BackendApi.Callback<Void>() {
                            @Override public void onSuccess(Void ignored) {
                                Toast.makeText(activity, "Đã xóa danh mục", Toast.LENGTH_SHORT).show();
                                refreshData();
                            }
                            @Override public void onError(BackendApi.ApiError error) { handleError(error); }
                        }));
    }

    private void showCategoryForm(Category category) {
        boolean editing = category != null;
        android.widget.LinearLayout wrapper = OrderUi.column(activity);
        wrapper.setPadding(0, OrderUi.dp(activity, 18), 0, OrderUi.dp(activity, 18));

        android.widget.LinearLayout header = OrderUi.column(activity);
        header.setPadding(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20), OrderUi.dp(activity, 4));
        TextView eyebrow = OrderUi.text(activity,
                editing ? "CHỈNH SỬA DANH MỤC" : "DANH MỤC MỚI", 10, OrderUi.COFFEE, true);
        eyebrow.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        eyebrow.setBackground(OrderUi.shape(android.graphics.Color.rgb(243, 232, 216),
                OrderUi.dp(activity, 12)));
        header.addView(eyebrow, OrderUi.params(-2, -2));

        TextView titleView = OrderUi.text(activity,
                editing ? "Sửa danh mục" : "Thêm danh mục", 20, OrderUi.INK, true);
        android.widget.LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        header.addView(titleView, titleParams);

        TextView subtitleView = OrderUi.text(activity,
                editing ? "Cập nhật tên, mô tả và trạng thái hiển thị."
                        : "Tạo nhóm món mới cho menu.",
                12, OrderUi.MUTED, false);
        android.widget.LinearLayout.LayoutParams subParams = OrderUi.params(-1, -2);
        subParams.topMargin = OrderUi.dp(activity, 3);
        header.addView(subtitleView, subParams);
        wrapper.addView(header);

        View form = LayoutInflater.from(activity).inflate(R.layout.category_form, wrapper, false);
        wrapper.addView(form);

        EditText codeInput = form.findViewById(R.id.input_category_code);
        EditText nameInput = form.findViewById(R.id.input_category_name);
        EditText descriptionInput = form.findViewById(R.id.input_category_description);
        CheckBox availableInput = form.findViewById(R.id.input_category_available);
        View availableField = form.findViewById(R.id.category_available_field);
        if (availableField != null) {
            availableField.setVisibility(editing ? View.VISIBLE : View.GONE);
        }
        if (editing) {
            codeInput.setText(category.code);
            codeInput.setEnabled(false); // Product.category refers to this stable code.
            codeInput.setAlpha(0.6f);
            nameInput.setText(category.name);
            descriptionInput.setText(category.description);
            availableInput.setChecked(category.available);
        }

        android.widget.LinearLayout actions = OrderUi.row(activity);
        actions.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 14),
                OrderUi.dp(activity, 20), 0);
        wrapper.addView(actions);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(wrapper).create();

        TextView cancelBtn = OrderUi.text(activity, "Hủy", 14, OrderUi.INK, true);
        cancelBtn.setGravity(android.view.Gravity.CENTER);
        cancelBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        cancelBtn.setBackground(OrderUi.shape(android.graphics.Color.rgb(243, 237, 231),
                OrderUi.dp(activity, 14)));
        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        actions.addView(cancelBtn, new android.widget.LinearLayout.LayoutParams(0, -2, 1f));

        String submitLabel = editing ? "Lưu thay đổi" : "Thêm danh mục";
        TextView submitBtn = OrderUi.text(activity, submitLabel, 14, android.graphics.Color.WHITE, true);
        submitBtn.setGravity(android.view.Gravity.CENTER);
        submitBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        submitBtn.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 14)));
        android.widget.LinearLayout.LayoutParams submitParams =
                new android.widget.LinearLayout.LayoutParams(0, -2, 1.3f);
        submitParams.leftMargin = OrderUi.dp(activity, 10);
        actions.addView(submitBtn, submitParams);

        submitBtn.setOnClickListener(button -> {
            String code = codeInput.getText().toString().trim().toUpperCase(Locale.ROOT);
            String name = nameInput.getText().toString().trim();
            String description = descriptionInput.getText().toString().trim();
            boolean available = !editing || availableInput.isChecked();
            if (code.isEmpty()) { codeInput.setError("Vui lòng nhập mã danh mục"); return; }
            if (code.length() > 50) { codeInput.setError("Mã danh mục tối đa 50 ký tự"); return; }
            if (name.isEmpty()) { nameInput.setError("Vui lòng nhập tên danh mục"); return; }
            for (Category existing : categories) {
                if (existing.id != (editing ? category.id : -1)
                        && existing.code.equalsIgnoreCase(code)) {
                    codeInput.setError("Mã danh mục đã tồn tại");
                    return;
                }
            }

            submitBtn.setEnabled(false);
            submitBtn.setText("Đang lưu…");
            BackendApi.Callback<Category> callback = new BackendApi.Callback<Category>() {
                @Override public void onSuccess(Category saved) {
                    if (!isVisible()) return;
                    Toast.makeText(activity, editing ? "Đã cập nhật danh mục" : "Đã thêm danh mục",
                            Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    refreshData();
                }

                @Override public void onError(BackendApi.ApiError error) {
                    submitBtn.setEnabled(true);
                    submitBtn.setText(submitLabel);
                    if (error.statusCode == 401 || error.statusCode == 403) {
                        dialog.dismiss();
                        handleError(error);
                    } else if (error.statusCode == 409) {
                        codeInput.setError(error.message);
                    } else {
                        Toast.makeText(activity, error.message, Toast.LENGTH_LONG).show();
                    }
                }
            };
            if (editing) api.updateCategory(category, code, name, description, available, callback);
            else api.createCategory(code, name, description, available, callback);
        });

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private void refreshData() {
        api.getCategories(new BackendApi.Callback<List<Category>>() {
            @Override public void onSuccess(List<Category> result) {
                if (!isVisible()) return;
                categories = result;
                TextView count = activity.findViewById(R.id.category_count);
                if (count != null) count.setText(categories.size() + " danh mục");
                applyFilter();
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (!isVisible()) return;
                TextView empty = activity.findViewById(R.id.categories_empty);
                if (empty != null) {
                    empty.setText("Không tải được danh mục. Kéo ra/vào lại màn hình để thử lại.");
                    empty.setVisibility(View.VISIBLE);
                }
                handleError(error);
            }
        });

        api.getProducts(new BackendApi.Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> products) {
                if (!isVisible()) return;
                Map<String, List<Product>> productsByCategory = new HashMap<>();
                for (Product product : products) {
                    String key = product.categoryCode.toUpperCase(Locale.ROOT);
                    List<Product> grouped = productsByCategory.get(key);
                    if (grouped == null) {
                        grouped = new java.util.ArrayList<>();
                        productsByCategory.put(key, grouped);
                    }
                    grouped.add(product);
                }
                adapter.setProductsByCategory(productsByCategory);
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (isVisible()) handleError(error);
            }
        });
    }

    private void applyFilter() {
        if (adapter == null) return;
        String query = searchInput == null
                ? ""
                : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Category> filtered = new java.util.ArrayList<>();
        for (Category category : categories) {
            String name = category.name == null ? "" : category.name.toLowerCase(Locale.ROOT);
            if (query.isEmpty() || name.contains(query)) {
                filtered.add(category);
            }
        }
        adapter.submitList(filtered);
        TextView empty = activity.findViewById(R.id.categories_empty);
        if (empty != null) {
            if (categories.isEmpty()) {
                empty.setText("Chưa có danh mục nào.\nBấm 'Thêm danh mục' để bắt đầu.");
                empty.setVisibility(View.VISIBLE);
            } else if (filtered.isEmpty()) {
                empty.setText("Không tìm thấy danh mục phù hợp.");
                empty.setVisibility(View.VISIBLE);
            } else {
                empty.setVisibility(View.GONE);
            }
        }
    }

    private void setLoading() {
        TextView empty = activity.findViewById(R.id.categories_empty);
        if (empty != null) {
            empty.setText("Đang tải danh mục...");
            empty.setVisibility(View.VISIBLE);
        }
    }

    private void handleError(BackendApi.ApiError error) {
        if (error.statusCode == 401 || error.statusCode == 403) {
            Toast.makeText(activity, error.message + " Đăng nhập lại để tiếp tục.", Toast.LENGTH_LONG).show();
            session.clear();
            navigator.showLogin();
            return;
        }
        Toast.makeText(activity, error.message, Toast.LENGTH_LONG).show();
    }

    private boolean isVisible() {
        return activity.findViewById(R.id.categories_list) != null;
    }
}
