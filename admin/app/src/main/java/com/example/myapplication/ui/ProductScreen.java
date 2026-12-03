package com.example.myapplication.ui;

import android.app.Activity;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.auth.SessionManager;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.data.BackendApi.ProductSearchPage;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ProductScreen implements SectionedProductAdapter.Listener {
    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi api;
    private final SessionManager session;
    private final Category category;
    private SectionedProductAdapter adapter;
    private List<Product> categoryProducts = new ArrayList<>();
    private final List<Category> filterCategories = new ArrayList<>();
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;
    private EditText searchInput;
    private String selectedCategory;
    private Boolean selectedAvailability;
    private int selectedSortIndex;
    private int requestVersion;
    private boolean filtersReady;

    public ProductScreen(Activity activity, Navigator navigator, BackendApi api,
                         SessionManager session, Category category) {
        this.activity = activity;
        this.navigator = navigator;
        this.api = api;
        this.session = session;
        this.category = category;
        this.selectedCategory = category == null ? null : category.code;
    }

    public void show() {
        activity.setContentView(R.layout.products);
        activity.findViewById(R.id.back_products).setOnClickListener(v -> {
            if (category == null) navigator.showDashboard();
            else navigator.showCategories();
        });
        ((TextView) activity.findViewById(R.id.products_screen_heading))
                .setText(category == null ? "Tất cả sản phẩm" : "Sản phẩm");
        TextView categoryDescription = activity.findViewById(R.id.products_category_title);
        categoryDescription.setText("Tìm kiếm và lọc danh sách sản phẩm");
        categoryDescription.setVisibility(category == null ? View.VISIBLE : View.GONE);
        activity.findViewById(R.id.add_product).setOnClickListener(v -> showProductForm(null));
        RecyclerView list = activity.findViewById(R.id.products_list);
        searchInput = activity.findViewById(R.id.product_search);
        list.setLayoutManager(new LinearLayoutManager(activity));
        adapter = new SectionedProductAdapter(this);
        list.setAdapter(adapter);
        setupFilters();
        activity.findViewById(R.id.product_filter_button).setOnClickListener(v -> showFilters());
        setLoading();
        refreshList();
    }

    @Override public void onEdit(Product product) { showProductForm(product); }

    @Override public void onDelete(Product product) {
        AdminDialogs.confirmDelete(activity, "Xóa sản phẩm",
                "Bạn có chắc muốn xóa \"" + product.name + "\" khỏi danh mục "
                        + (category == null ? product.categoryCode : category.name) + " không?",
                () -> api.deleteProduct(product.id,
                        new BackendApi.Callback<Void>() {
                            @Override public void onSuccess(Void ignored) {
                                Toast.makeText(activity, "Đã xóa sản phẩm", Toast.LENGTH_SHORT).show();
                                refreshList();
                            }
                            @Override public void onError(BackendApi.ApiError error) { handleError(error); }
                        }));
    }

    private void showProductForm(Product product) {
        boolean editing = product != null;
        if (!editing && category == null && selectedCategory == null) {
            Toast.makeText(activity, "Chọn danh mục trước khi thêm sản phẩm.", Toast.LENGTH_SHORT).show();
            return;
        }
        View form = LayoutInflater.from(activity).inflate(R.layout.product_form, null, false);
        EditText nameInput = form.findViewById(R.id.input_product_name);
        EditText priceInput = form.findViewById(R.id.input_product_price);
        EditText descriptionInput = form.findViewById(R.id.input_product_description);
        EditText imageUrlInput = form.findViewById(R.id.input_product_image_url);
        CheckBox availableInput = form.findViewById(R.id.input_product_available);
        ImageView preview = form.findViewById(R.id.product_image_preview);
        TextView previewButton = form.findViewById(R.id.preview_product_image);

        String initialImage = editing ? product.imageUri : "";
        imageUrlInput.setText(initialImage == null ? "" : initialImage);
        ProductImageLoader.load(preview, initialImage);
        previewButton.setOnClickListener(v -> ProductImageLoader.load(preview,
                imageUrlInput.getText().toString().trim()));
        if (editing) {
            nameInput.setText(product.name);
            priceInput.setText(BigDecimal.valueOf(product.price).stripTrailingZeros().toPlainString());
            descriptionInput.setText(product.description);
            availableInput.setChecked(product.available);
        }

        String submitLabel = editing ? "Lưu" : "Thêm";
        AlertDialog dialog = AdminDialogs.form(activity,
                editing ? "Sửa sản phẩm" : "Thêm sản phẩm", form, submitLabel);
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String name = nameInput.getText().toString().trim();
                    String priceText = priceInput.getText().toString().trim().replace(',', '.');
                    String description = descriptionInput.getText().toString().trim();
                    String imageUrl = imageUrlInput.getText().toString().trim();
                    boolean available = availableInput.isChecked();

                    if (name.isEmpty()) { nameInput.setError("Vui lòng nhập tên sản phẩm"); return; }
                    if (name.length() > 255) { nameInput.setError("Tên sản phẩm tối đa 255 ký tự"); return; }
                    double price;
                    try { price = Double.parseDouble(priceText); }
                    catch (NumberFormatException exception) {
                        priceInput.setError("Vui lòng nhập giá hợp lệ");
                        return;
                    }
                    if (!Double.isFinite(price) || price <= 0) {
                        priceInput.setError("Giá phải lớn hơn 0");
                        return;
                    }
                    if (imageUrl.length() > 255 || !isHttpUrlOrEmpty(imageUrl)) {
                        imageUrlInput.setError("Ảnh phải là URL HTTP/HTTPS tối đa 255 ký tự");
                        return;
                    }
                    for (Product existing : categoryProducts) {
                        if (existing.id != (editing ? product.id : -1)
                                && existing.name.equalsIgnoreCase(name)) {
                            nameInput.setError("Tên sản phẩm đã tồn tại trong danh mục này");
                            return;
                        }
                    }

                    AdminDialogs.setSaving(dialog, submitLabel, true);
                    BackendApi.Callback<Product> callback = new BackendApi.Callback<Product>() {
                        @Override public void onSuccess(Product saved) {
                            if (!isVisible()) return;
                            Toast.makeText(activity, editing ? "Đã cập nhật sản phẩm" : "Đã thêm sản phẩm",
                                    Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            refreshList();
                        }

                        @Override public void onError(BackendApi.ApiError error) {
                            AdminDialogs.setSaving(dialog, submitLabel, false);
                            if (error.statusCode == 401 || error.statusCode == 403) {
                                dialog.dismiss();
                                handleError(error);
                            } else {
                                Toast.makeText(activity, error.message, Toast.LENGTH_LONG).show();
                            }
                        }
                    };
                    String categoryCode = editing ? product.categoryCode : selectedCategory;
                    if (editing) api.updateProduct(product, categoryCode, name, price, description,
                            imageUrl, available, callback);
                    else api.createProduct(categoryCode, name, price, description, imageUrl, available, callback);
                }));
        dialog.show();
    }

    private boolean isHttpUrlOrEmpty(String value) {
        if (value == null || value.isEmpty()) return true;
        try {
            Uri uri = Uri.parse(value);
            String scheme = uri.getScheme();
            return uri.getHost() != null && scheme != null
                    && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"));
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private void setupFilters() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!filtersReady) return;
                if (pendingSearch != null) searchHandler.removeCallbacks(pendingSearch);
                pendingSearch = ProductScreen.this::refreshList;
                searchHandler.postDelayed(pendingSearch, 350);
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        api.getCategories(new BackendApi.Callback<List<Category>>() {
            @Override public void onSuccess(List<Category> result) {
                if (!isVisible()) return;
                filterCategories.clear();
                if (result != null) filterCategories.addAll(result);
                filtersReady = true;
                updateFilterSummary();
                refreshList();
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (isVisible()) {
                    filtersReady = true;
                    refreshList();
                }
            }
        });
    }

    private String[] selectedSort() {
        switch (selectedSortIndex) {
            case 1: return new String[]{"name", "asc"};
            case 2: return new String[]{"price", "asc"};
            case 3: return new String[]{"price", "desc"};
            default: return new String[]{"createdAt", "desc"};
        }
    }

    private void showFilters() {
        View form = LayoutInflater.from(activity).inflate(R.layout.product_filter_dialog, null, false);
        android.widget.Spinner categorySpinner = form.findViewById(R.id.dialog_category_filter);
        android.widget.Spinner statusSpinner = form.findViewById(R.id.dialog_status_filter);
        android.widget.Spinner sortSpinner = form.findViewById(R.id.dialog_sort_filter);

        List<String> categoryLabels = new ArrayList<>();
        categoryLabels.add("Tất cả danh mục");
        for (Category item : filterCategories) categoryLabels.add(item.name);
        setSpinnerItems(categorySpinner, categoryLabels);
        setSpinnerItems(statusSpinner, Arrays.asList("Tất cả trạng thái", "Đang bán", "Ngừng bán"));
        setSpinnerItems(sortSpinner, Arrays.asList("Mới cập nhật", "Tên A–Z", "Giá tăng dần", "Giá giảm dần"));

        int categoryPosition = 0;
        if (selectedCategory != null) for (int i = 0; i < filterCategories.size(); i++) {
            if (selectedCategory.equalsIgnoreCase(filterCategories.get(i).code)) {
                categoryPosition = i + 1;
                break;
            }
        }
        categorySpinner.setSelection(categoryPosition);
        statusSpinner.setSelection(selectedAvailability == null ? 0 : selectedAvailability ? 1 : 2);
        sortSpinner.setSelection(selectedSortIndex);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Lọc sản phẩm")
                .setView(form)
                .setNegativeButton("Đóng", null)
                .setNeutralButton("Xóa lọc", null)
                .setPositiveButton("Áp dụng", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                int chosenCategory = categorySpinner.getSelectedItemPosition();
                selectedCategory = chosenCategory > 0 && chosenCategory <= filterCategories.size()
                        ? filterCategories.get(chosenCategory - 1).code : null;
                int chosenStatus = statusSpinner.getSelectedItemPosition();
                selectedAvailability = chosenStatus == 1 ? Boolean.TRUE
                        : chosenStatus == 2 ? Boolean.FALSE : null;
                selectedSortIndex = sortSpinner.getSelectedItemPosition();
                updateFilterSummary();
                refreshList();
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                selectedCategory = null;
                selectedAvailability = null;
                selectedSortIndex = 0;
                updateFilterSummary();
                refreshList();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private void setSpinnerItems(android.widget.Spinner spinner, List<String> values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void updateFilterSummary() {
        TextView summary = activity.findViewById(R.id.product_filter_summary);
        if (summary == null) return;
        List<String> active = new ArrayList<>();
        if (selectedCategory != null) for (Category item : filterCategories)
            if (selectedCategory.equalsIgnoreCase(item.code)) active.add(item.name);
        if (selectedAvailability != null) active.add(selectedAvailability ? "Đang bán" : "Ngừng bán");
        if (selectedSortIndex != 0) active.add(new String[]{"", "Tên A–Z", "Giá tăng", "Giá giảm"}[selectedSortIndex]);
        summary.setText(active.isEmpty() ? "Tất cả danh mục" : android.text.TextUtils.join(" · ", active));
    }

    private void refreshList() {
        TextView empty = activity.findViewById(R.id.products_empty);
        if (empty != null) {
            empty.setText("Đang tải sản phẩm...");
            empty.setVisibility(View.VISIBLE);
        }
        String query = searchInput.getText().toString();
        String categoryCode = selectedCategory;
        Boolean available = selectedAvailability;
        String[] sort = selectedSort();
        int currentVersion = ++requestVersion;
        TextView count = activity.findViewById(R.id.product_count);
        if (count != null) count.setText("Đang tải sản phẩm…");
        loadProductPage(query, categoryCode, available, sort[0], sort[1],
                currentVersion, 0, new ArrayList<>(), 0);
    }

    private void loadProductPage(String query, String categoryCode, Boolean available,
                                 String sortBy, String direction, int currentVersion,
                                 int requestedPage, List<Product> loaded, long totalElements) {
        api.searchProducts(query, categoryCode, available, requestedPage, 100,
                sortBy, direction, new BackendApi.Callback<ProductSearchPage>() {
            @Override public void onSuccess(ProductSearchPage result) {
                if (currentVersion != requestVersion) return;
                if (!isVisible()) return;
                loaded.addAll(result.products);
                long matchingCount = result.totalElements > 0 ? result.totalElements : totalElements;
                TextView count = activity.findViewById(R.id.product_count);
                if (count != null && result.totalPages > result.page + 1)
                    count.setText("Đang tải " + loaded.size() + "/" + matchingCount + " sản phẩm…");
                int nextPage = result.page + 1;
                if (nextPage < result.totalPages) {
                    loadProductPage(query, categoryCode, available, sortBy, direction,
                            currentVersion, nextPage, loaded, matchingCount);
                    return;
                }
                categoryProducts = loaded;
                boolean includeEmptyCategories = query.trim().isEmpty()
                        && categoryCode == null && available == null;
                String flatCategory = category != null && categoryCode != null
                        && category.code.equalsIgnoreCase(categoryCode) ? categoryCode : null;
                adapter.submit(filterCategories, categoryProducts, includeEmptyCategories, flatCategory);
                if (count != null) count.setText(matchingCount + " sản phẩm");
                TextView filterSummary = activity.findViewById(R.id.product_filter_summary);
                if (filterSummary != null) updateFilterSummary();
                TextView emptyView = activity.findViewById(R.id.products_empty);
                if (emptyView != null) {
                    emptyView.setText(query.trim().isEmpty()
                            ? "Không có sản phẩm phù hợp với bộ lọc."
                            : "Không tìm thấy sản phẩm phù hợp.");
                    emptyView.setVisibility(categoryProducts.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (currentVersion != requestVersion) return;
                if (!isVisible()) return;
                TextView emptyView = activity.findViewById(R.id.products_empty);
                if (emptyView != null) {
                    emptyView.setText("Không tải được sản phẩm. Vui lòng thử lại.");
                    emptyView.setVisibility(View.VISIBLE);
                }
                handleError(error);
            }
        });
    }

    private void setLoading() {
        TextView empty = activity.findViewById(R.id.products_empty);
        if (empty != null) {
            empty.setText("Đang tải sản phẩm...");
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
        return activity.findViewById(R.id.products_list) != null;
    }
}
