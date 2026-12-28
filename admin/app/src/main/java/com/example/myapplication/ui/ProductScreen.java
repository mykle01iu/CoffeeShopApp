package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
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
import android.widget.LinearLayout;
import android.widget.Spinner;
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
    private final Runnable onBack;
    private SectionedProductAdapter adapter;
    private List<Product> categoryProducts = new ArrayList<>();
    private final List<Category> filterCategories = new ArrayList<>();
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;
    private EditText searchInput;
    private LinearLayout categoryChips;
    private String selectedCategory;
    private String highlightedCategory;
    private Boolean selectedAvailability;
    private int selectedSortIndex;
    private int requestVersion;
    private boolean filtersReady;
    private boolean categoriesLoaded;

    public ProductScreen(Activity activity, Navigator navigator, BackendApi api,
                         SessionManager session, Category category) {
        this(activity, navigator, api, session, category, null);
    }

    public ProductScreen(Activity activity, Navigator navigator, BackendApi api,
                         SessionManager session, Category category, Runnable onBack) {
        this.activity = activity;
        this.navigator = navigator;
        this.api = api;
        this.session = session;
        this.category = category;
        this.onBack = onBack != null ? onBack : navigator::showCategoryManagement;
        this.selectedCategory = category == null ? null : category.code;
        this.highlightedCategory = this.selectedCategory;
    }

    public void show() {
        navigator.clearSubScreenBack();
        AdminTabBar.setContent(activity, R.layout.products);
        View back = activity.findViewById(R.id.back_products);
        back.setVisibility(category == null ? View.GONE : View.VISIBLE);
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> onBack.run());
        ((TextView) activity.findViewById(R.id.products_screen_heading))
                .setText(category == null ? "Menu" : category.name);
        TextView categoryDescription = activity.findViewById(R.id.products_category_title);
        categoryDescription.setText(category == null
                ? "Quản lý món và trạng thái kinh doanh"
                : (category.description == null || category.description.trim().isEmpty()
                        ? "Danh mục " + category.code : category.description));
        categoryDescription.setVisibility(View.VISIBLE);
        View addProductBtn = activity.findViewById(R.id.add_product);
        UiMotion.attachPressFeedback(addProductBtn, 0.94f);
        addProductBtn.setOnClickListener(v -> showProductForm(null));
        View manageCategories = activity.findViewById(R.id.manage_categories_shortcut);
        if (manageCategories != null) {
            UiMotion.attachPressFeedback(manageCategories, 0.94f);
            manageCategories.setOnClickListener(v -> showAddCategoryDialog());
        }
        RecyclerView list = activity.findViewById(R.id.products_list);
        searchInput = activity.findViewById(R.id.product_search);
        View clearSearch = activity.findViewById(R.id.product_search_clear);
        if (clearSearch != null) {
            clearSearch.setOnClickListener(v -> searchInput.setText(""));
        }
        categoryChips = activity.findViewById(R.id.product_category_chips);
        list.setLayoutManager(new LinearLayoutManager(activity));
        adapter = new SectionedProductAdapter(this);
        list.setAdapter(adapter);
        renderStatusTabs();
        setupFilters();
        View filterBtn = activity.findViewById(R.id.product_filter_button);
        UiMotion.attachPressFeedback(filterBtn, 0.94f);
        filterBtn.setOnClickListener(v -> showFilters());
        setLoading();
        refreshList();
        AdminTabBar.install(activity, navigator, AdminTabBar.MENU);
    }

    @Override public void onOpen(Product product) { showProductDetailDialog(product); }

    @Override public void onEdit(Product product) { showProductForm(product); }

    private void showProductDetailDialog(Product product) {
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        ImageView image = new ImageView(activity);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setAdjustViewBounds(true);
        image.setPadding(OrderUi.dp(activity, 8), OrderUi.dp(activity, 8),
                OrderUi.dp(activity, 8), OrderUi.dp(activity, 8));
        android.graphics.drawable.GradientDrawable imageBg = new android.graphics.drawable.GradientDrawable();
        imageBg.setColor(Color.rgb(250, 246, 242));
        imageBg.setCornerRadius(OrderUi.dp(activity, 16));
        imageBg.setStroke(OrderUi.dp(activity, 1), Color.rgb(238, 229, 221));
        image.setBackground(imageBg);
        image.setClipToOutline(true);
        ProductImageLoader.load(image, product.imageUri);
        root.addView(image, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 196)));

        LinearLayout badges = OrderUi.row(activity);
        LinearLayout.LayoutParams badgesParams = OrderUi.params(-1, -2);
        badgesParams.topMargin = OrderUi.dp(activity, 14);
        root.addView(badges, badgesParams);

        String categoryName = product.categoryCode;
        for (Category item : filterCategories) {
            if (item.code != null && item.code.equalsIgnoreCase(product.categoryCode)) {
                categoryName = item.name;
                break;
            }
        }
        TextView categoryPill = OrderUi.text(activity, categoryName, 11, OrderUi.COFFEE, true);
        categoryPill.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 5),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 5));
        categoryPill.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 12)));
        badges.addView(categoryPill);

        TextView statusPill = OrderUi.text(activity,
                product.available ? "Đang bán" : "Dừng bán", 11,
                product.available ? Color.rgb(39, 112, 65) : Color.rgb(160, 54, 48), true);
        statusPill.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 5),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 5));
        statusPill.setBackground(OrderUi.shape(
                product.available ? Color.rgb(220, 244, 228) : Color.rgb(252, 226, 224),
                OrderUi.dp(activity, 12)));
        LinearLayout.LayoutParams statusParams = OrderUi.params(-2, -2);
        statusParams.leftMargin = OrderUi.dp(activity, 8);
        badges.addView(statusPill, statusParams);

        TextView title = OrderUi.text(activity, product.name, 20, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 12);
        root.addView(title, titleParams);

        TextView price = OrderUi.text(activity, product.formatPriceSummary(), 17, OrderUi.COFFEE, true);
        LinearLayout.LayoutParams priceParams = OrderUi.params(-1, -2);
        priceParams.topMargin = OrderUi.dp(activity, 4);
        root.addView(price, priceParams);

        String desc = product.description == null ? "" : product.description.trim();
        TextView description = OrderUi.text(activity,
                desc.isEmpty() ? "Chưa có mô tả cho sản phẩm này." : desc,
                14, desc.isEmpty() ? OrderUi.MUTED : Color.rgb(92, 79, 71), false);
        LinearLayout.LayoutParams descParams = OrderUi.params(-1, -2);
        descParams.topMargin = OrderUi.dp(activity, 10);
        root.addView(description, descParams);

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams actionsParams = OrderUi.params(-1, -2);
        actionsParams.topMargin = OrderUi.dp(activity, 18);
        root.addView(actions, actionsParams);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(root)
                .create();

        TextView closeBtn = OrderUi.text(activity, "Đóng", 14, OrderUi.INK, true);
        closeBtn.setGravity(android.view.Gravity.CENTER);
        closeBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        closeBtn.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 14)));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(0, -2, 1f);
        actions.addView(closeBtn, closeParams);

        TextView deleteBtn = OrderUi.text(activity, "Xóa", 14, Color.rgb(160, 54, 48), true);
        deleteBtn.setGravity(android.view.Gravity.CENTER);
        deleteBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        deleteBtn.setBackground(OrderUi.shape(Color.rgb(252, 226, 224), OrderUi.dp(activity, 14)));
        deleteBtn.setOnClickListener(v -> {
            dialog.dismiss();
            onDelete(product);
        });
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(0, -2, 1f);
        deleteParams.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(deleteBtn, deleteParams);

        TextView editBtn = OrderUi.text(activity, "Sửa món", 14, Color.WHITE, true);
        editBtn.setGravity(android.view.Gravity.CENTER);
        editBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        editBtn.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 14)));
        editBtn.setOnClickListener(v -> {
            dialog.dismiss();
            showProductForm(product);
        });
        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(0, -2, 1.3f);
        editParams.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(editBtn, editParams);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    @Override public void onAvailabilityChange(Product product, boolean available) {
        boolean previous = product.available;
        product.available = available;
        api.updateProduct(product, product.categoryCode, product.name, product.price,
                product.description, product.imageUri, available, new BackendApi.Callback<Product>() {
                    @Override public void onSuccess(Product saved) {
                        product.available = saved == null ? available : saved.available;
                        if (product.available != available && adapter != null) adapter.notifyDataSetChanged();
                        if ("TOPPING".equalsIgnoreCase(product.categoryCode)) {
                            api.syncToppingCatalog(new BackendApi.Callback<List<Product.ToppingOption>>() {
                                @Override public void onSuccess(List<Product.ToppingOption> ignored) { }
                                @Override public void onError(BackendApi.ApiError error) {
                                    Toast.makeText(activity, "Trạng thái món đã lưu nhưng chưa đồng bộ topping: "
                                            + error.message, Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    }

                    @Override public void onError(BackendApi.ApiError error) {
                        product.available = previous;
                        if (adapter != null) adapter.notifyDataSetChanged();
                        handleError(error);
                    }
                });
    }

    @Override public void onDelete(Product product) {
        AdminDialogs.confirmDelete(activity, "Xóa sản phẩm",
                "Bạn có chắc muốn xóa \"" + product.name + "\" khỏi danh mục "
                        + (category == null ? product.categoryCode : category.name) + " không?",
                () -> api.deleteProduct(product.id,
                        new BackendApi.Callback<Void>() {
                            @Override public void onSuccess(Void ignored) {
                                Runnable refresh = () -> {
                                    Toast.makeText(activity, "Đã xóa sản phẩm", Toast.LENGTH_SHORT).show();
                                    if (activity.findViewById(R.id.product_form_root) != null) show();
                                    else refreshList();
                                };
                                if ("TOPPING".equalsIgnoreCase(product.categoryCode)) {
                                    api.setToppingAvailabilityByName(product.name, false,
                                            new BackendApi.Callback<Void>() {
                                                @Override public void onSuccess(Void result) { refresh.run(); }
                                                @Override public void onError(BackendApi.ApiError error) {
                                                    Toast.makeText(activity, "Đã xóa sản phẩm nhưng chưa ẩn topping: "
                                                            + error.message, Toast.LENGTH_LONG).show();
                                                    refresh.run();
                                                }
                                            });
                                } else refresh.run();
                            }
                            @Override public void onError(BackendApi.ApiError error) { handleError(error); }
                        }));
    }

    private void showProductForm(Product product) {
        boolean editing = product != null;
        if (!editing && category == null && selectedCategory == null && !categoriesLoaded) {
            Toast.makeText(activity, "Đang tải danh mục, vui lòng thử lại.", Toast.LENGTH_SHORT).show();
            return;
        }
        View form = LayoutInflater.from(activity).inflate(R.layout.product_form, null, false);
        EditText nameInput = form.findViewById(R.id.input_product_name);
        EditText priceInput = form.findViewById(R.id.input_product_price);
        EditText priceLInput = form.findViewById(R.id.input_product_price_l);
        EditText descriptionInput = form.findViewById(R.id.input_product_description);
        EditText imageUrlInput = form.findViewById(R.id.input_product_image_url);
        CheckBox availableInput = form.findViewById(R.id.input_product_available);
        CheckBox supportsSugarInput = form.findViewById(R.id.input_product_supports_sugar);
        CheckBox supportsIceInput = form.findViewById(R.id.input_product_supports_ice);
        CheckBox supportsToppingsInput = form.findViewById(R.id.input_product_supports_toppings);
        final List<Product.ToppingOption> availableToppings = new ArrayList<>();
        final boolean[] toppingOptionsLoaded = {false};
        final boolean[] currentToppingsLoaded = {!editing};
        final boolean[] availableToppingsLoaded = {false};
        if (editing) {
            supportsSugarInput.setChecked(product.supportsSugar);
            supportsIceInput.setChecked(product.supportsIce);
            supportsToppingsInput.setChecked(!product.toppings.isEmpty());
        }
        api.syncToppingCatalog(new BackendApi.Callback<List<Product.ToppingOption>>() {
            @Override public void onSuccess(List<Product.ToppingOption> toppings) {
                if (activity.findViewById(R.id.product_form_root) == null) return;
                availableToppings.clear();
                if (toppings != null) availableToppings.addAll(toppings);
                availableToppingsLoaded[0] = true;
                toppingOptionsLoaded[0] = currentToppingsLoaded[0];
                supportsToppingsInput.setEnabled(!availableToppings.isEmpty());
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (activity.findViewById(R.id.product_form_root) != null) {
                    Toast.makeText(activity, "Không tải được danh sách topping: " + error.message,
                            Toast.LENGTH_LONG).show();
                    toppingOptionsLoaded[0] = false;
                }
            }
        });
        if (editing) api.getProductToppings(product.id, new BackendApi.Callback<List<Product.ToppingOption>>() {
            @Override public void onSuccess(List<Product.ToppingOption> toppings) {
                if (activity.findViewById(R.id.product_form_root) == null) return;
                supportsToppingsInput.setChecked(toppings != null && !toppings.isEmpty());
                currentToppingsLoaded[0] = true;
                toppingOptionsLoaded[0] = availableToppingsLoaded[0];
            }
            @Override public void onError(BackendApi.ApiError error) {
                currentToppingsLoaded[0] = true;
                toppingOptionsLoaded[0] = availableToppingsLoaded[0];
            }
        });
        View availableField = form.findViewById(R.id.product_available_field);
        if (availableField != null) {
            availableField.setVisibility(View.GONE);
        }
        ImageView preview = form.findViewById(R.id.product_image_preview);
        TextView previewStatus = form.findViewById(R.id.product_image_preview_status);
        LinearLayout categoryField = form.findViewById(R.id.product_category_field);
        TextView categoryValueText = form.findViewById(R.id.input_product_category_text);
        TextView formTitle = form.findViewById(R.id.product_form_title);
        TextView formSubtitle = form.findViewById(R.id.product_form_subtitle);
        android.widget.Button submitButton = form.findViewById(R.id.product_form_submit);
        View deleteButton = form.findViewById(R.id.product_form_delete);
        deleteButton.setVisibility(editing ? View.VISIBLE : View.GONE);
        deleteButton.setOnClickListener(v -> onDelete(product));
        formTitle.setText(editing ? "Sửa sản phẩm" : "Thêm sản phẩm");
        formSubtitle.setText(editing ? "Cập nhật thông tin món trong menu." : "Nhập thông tin món mới cho menu.");
        submitButton.setText(editing ? "Lưu sản phẩm" : "Thêm sản phẩm");

        String initialImage = editing ? product.imageUri : "";
        imageUrlInput.setText(initialImage == null ? "" : initialImage);
        loadProductPreview(preview, previewStatus, initialImage);
        imageUrlInput.addTextChangedListener(new TextWatcher() {
            private final Handler handler = new Handler(Looper.getMainLooper());
            private Runnable pending;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (pending != null) handler.removeCallbacks(pending);
                String value = s.toString().trim();
                pending = () -> loadProductPreview(preview, previewStatus, value);
                handler.postDelayed(pending, 500);
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        final java.util.List<Product.SizeOption> existingSizes = new java.util.ArrayList<>();
        if (editing) {
            nameInput.setText(product.name);
            Product.SizeOption sizeM = product.findSize("M");
            boolean singlePrice = CategoryCodeGenerator.isToppingCategory(product.categoryCode, filterCategories);
            double displayedPriceM = product.price + (!singlePrice && sizeM != null ? sizeM.priceAddition : 0);
            priceInput.setText(BigDecimal.valueOf(displayedPriceM).stripTrailingZeros().toPlainString());
            descriptionInput.setText(product.description);
            availableInput.setChecked(product.available);
            existingSizes.addAll(product.sizes);
            Product.SizeOption sizeL = product.findSize("L");
            if (sizeL != null) {
                priceLInput.setText(BigDecimal.valueOf(product.price + sizeL.priceAddition)
                        .stripTrailingZeros().toPlainString());
            }
            api.getProductSizes(product.id, new BackendApi.Callback<List<Product.SizeOption>>() {
                @Override public void onSuccess(List<Product.SizeOption> sizes) {
                    if (activity.findViewById(R.id.product_form_root) == null || sizes == null) return;
                    existingSizes.clear();
                    existingSizes.addAll(sizes);
                    if (priceLInput.getText().toString().trim().isEmpty()) {
                        for (Product.SizeOption s : sizes) {
                            if ("L".equalsIgnoreCase(s.size)) {
                                priceLInput.setText(BigDecimal.valueOf(product.price + s.priceAddition)
                                        .stripTrailingZeros().toPlainString());
                                break;
                            }
                        }
                    }
                }
                @Override public void onError(BackendApi.ApiError error) { }
            });
        }

        boolean chooseCategory = !editing && category == null;
        categoryField.setVisibility(chooseCategory ? View.VISIBLE : View.GONE);
        final String[] formCategoryCode = {
                editing ? product.categoryCode
                        : category != null ? category.code
                        : selectedCategory != null ? selectedCategory
                        : (!filterCategories.isEmpty() ? filterCategories.get(0).code : null)
        };
        applyProductPriceMode(form, formCategoryCode[0]);
        if (chooseCategory) {
            if (filterCategories.isEmpty()) {
                Toast.makeText(activity, "Hãy thêm danh mục trước khi thêm món.", Toast.LENGTH_LONG).show();
                return;
            }
            if (categoryValueText != null) {
                categoryValueText.setText(categoryNameForCode(formCategoryCode[0]));
            }
            categoryField.setOnClickListener(v -> showProductCategoryPicker(formCategoryCode[0], chosen -> {
                formCategoryCode[0] = chosen.code;
                applyProductPriceMode(form, chosen.code);
                if (categoryValueText != null) {
                    categoryValueText.setText(chosen.name);
                }
            }));
        }

        String submitLabel = editing ? "Lưu sản phẩm" : "Thêm sản phẩm";
        Runnable backFromForm = () -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            show();
        };
        navigator.setSubScreenBack(backFromForm);
        View formBack = form.findViewById(R.id.product_form_back);
        UiMotion.attachPressFeedback(formBack, 0.92f);
        formBack.setOnClickListener(v -> backFromForm.run());
        UiMotion.attachPressFeedback(submitButton, 0.97f);
        UiMotion.attachPressFeedback(deleteButton, 0.95f);
        AdminTabBar.setContent(activity, form, UiMotion.TransitionType.PUSH);
        AdminTabBar.install(activity, navigator, AdminTabBar.MENU);
        submitButton.setOnClickListener(button -> {
                    String name = nameInput.getText().toString().trim();
                    if (!toppingOptionsLoaded[0]) {
                        Toast.makeText(activity, "Chờ tải danh sách topping thành công rồi lưu sản phẩm.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String priceText = priceInput.getText().toString().trim().replace(',', '.');
                    String description = descriptionInput.getText().toString().trim();
                    String imageUrl = imageUrlInput.getText().toString().trim();
                    boolean available = editing ? product.available : true;
                    boolean singlePrice = CategoryCodeGenerator.isToppingCategory(
                            formCategoryCode[0], filterCategories);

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
                    String priceLText = priceLInput.getText().toString().trim().replace(',', '.');
                    final boolean hasSizeL = !singlePrice && !priceLText.isEmpty();
                    double parsedPriceL = price;
                    if (hasSizeL) {
                        try { parsedPriceL = Double.parseDouble(priceLText); }
                        catch (NumberFormatException exception) {
                            priceLInput.setError("Vui lòng nhập giá Size L hợp lệ");
                            return;
                        }
                        if (!Double.isFinite(parsedPriceL) || parsedPriceL < price) {
                            priceLInput.setError("Giá Size L phải lớn hơn hoặc bằng giá Size M");
                            return;
                        }
                    }
                    final double additionL = hasSizeL ? Math.max(0, parsedPriceL - price) : 0;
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

                    submitButton.setEnabled(false);
                    submitButton.setText("Đang lưu…");
                    BackendApi.Callback<Product> callback = new BackendApi.Callback<Product>() {
                        @Override public void onSuccess(Product saved) {
                            if (activity.findViewById(R.id.product_form_root) == null) return;
                            int targetId = saved != null ? saved.id : (editing ? product.id : -1);
                            if (targetId <= 0) {
                                Toast.makeText(activity, editing ? "Đã cập nhật sản phẩm" : "Đã thêm sản phẩm",
                                        Toast.LENGTH_SHORT).show();
                                show();
                                return;
                            }
                            syncProductSizes(targetId, existingSizes, singlePrice, hasSizeL, additionL, () -> {
                                if (activity.findViewById(R.id.product_form_root) == null) return;
                                List<Long> chosenToppings = new ArrayList<>();
                                if (!singlePrice && supportsToppingsInput.isChecked()) {
                                    for (Product.ToppingOption topping : availableToppings) chosenToppings.add(topping.id);
                                }
                                Runnable afterToppingLinks = () -> {
                                    if (activity.findViewById(R.id.product_form_root) == null) return;
                                    Runnable finishSave = () -> {
                                        Toast.makeText(activity, editing ? "Đã cập nhật sản phẩm" : "Đã thêm sản phẩm",
                                                Toast.LENGTH_SHORT).show();
                                        show();
                                    };
                                    if ("TOPPING".equalsIgnoreCase(formCategoryCode[0])) {
                                        api.syncToppingCatalog(new BackendApi.Callback<List<Product.ToppingOption>>() {
                                            @Override public void onSuccess(List<Product.ToppingOption> ignored) {
                                                if (editing && "TOPPING".equalsIgnoreCase(product.categoryCode)
                                                        && !product.name.equalsIgnoreCase(name)) {
                                                    api.setToppingAvailabilityByName(product.name, false,
                                                            new BackendApi.Callback<Void>() {
                                                                @Override public void onSuccess(Void result) { finishSave.run(); }
                                                                @Override public void onError(BackendApi.ApiError error) {
                                                                    Toast.makeText(activity, "Sản phẩm đã lưu nhưng chưa ẩn tên topping cũ: "
                                                                            + error.message, Toast.LENGTH_LONG).show();
                                                                    finishSave.run();
                                                                }
                                                            });
                                                } else finishSave.run();
                                            }
                                            @Override public void onError(BackendApi.ApiError error) {
                                                Toast.makeText(activity, "Sản phẩm đã lưu nhưng chưa đồng bộ topping: "
                                                        + error.message, Toast.LENGTH_LONG).show();
                                                finishSave.run();
                                            }
                                        });
                                    } else finishSave.run();
                                };
                                if (singlePrice) afterToppingLinks.run();
                                else syncProductToppings(targetId, chosenToppings, afterToppingLinks);
                            });
                        }

                        @Override public void onError(BackendApi.ApiError error) {
                            submitButton.setEnabled(true);
                            submitButton.setText(submitLabel);
                            if (error.statusCode == 401 || error.statusCode == 403) {
                                handleError(error);
                            } else {
                                Toast.makeText(activity, error.message, Toast.LENGTH_LONG).show();
                            }
                        }
                    };
                    String categoryCode = formCategoryCode[0];
                    if (categoryCode == null || categoryCode.trim().isEmpty()) {
                        Toast.makeText(activity, "Vui lòng chọn danh mục cho món.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean supportsSugar = !singlePrice && supportsSugarInput.isChecked();
                    boolean supportsIce = !singlePrice && supportsIceInput.isChecked();
                    if (editing) api.updateProduct(product, categoryCode, name, price, description,
                            imageUrl, available, supportsSugar, supportsIce, product.supportsTemperature, callback);
                    else api.createProduct(categoryCode, name, price, description, imageUrl, available,
                            supportsSugar, supportsIce, false, callback);
                });
    }

    private void syncProductToppings(int productId, List<Long> selectedIds, Runnable onDone) {
        api.getProductToppings(productId, new BackendApi.Callback<List<Product.ToppingOption>>() {
            @Override public void onSuccess(List<Product.ToppingOption> existing) {
                java.util.Set<Long> oldIds = new java.util.HashSet<>();
                if (existing != null) for (Product.ToppingOption t : existing) oldIds.add(t.id);
                java.util.Set<Long> newIds = new java.util.HashSet<>(selectedIds);
                int changes = 0;
                for (Long id : newIds) if (!oldIds.contains(id)) changes++;
                for (Long id : oldIds) if (!newIds.contains(id)) changes++;
                if (changes == 0) { onDone.run(); return; }
                final int[] remaining = {changes};
                final String[] errorText = {null};
                for (Long id : newIds) if (!oldIds.contains(id)) {
                    api.addProductTopping(productId, id, new BackendApi.Callback<Void>() {
                        @Override public void onSuccess(Void result) { finish(); }
                        @Override public void onError(BackendApi.ApiError error) { errorText[0] = error.message; finish(); }
                        private void finish() { if (--remaining[0] == 0) finishToppingSync(errorText[0], onDone); }
                    });
                }
                for (Long id : oldIds) if (!newIds.contains(id)) {
                    api.deleteProductTopping(productId, id, new BackendApi.Callback<Void>() {
                        @Override public void onSuccess(Void result) { finish(); }
                        @Override public void onError(BackendApi.ApiError error) { errorText[0] = error.message; finish(); }
                        private void finish() { if (--remaining[0] == 0) finishToppingSync(errorText[0], onDone); }
                    });
                }
            }
            @Override public void onError(BackendApi.ApiError error) {
                Toast.makeText(activity, "Món đã lưu nhưng không tải được topping hiện tại: " + error.message,
                        Toast.LENGTH_LONG).show();
                onDone.run();
            }
        });
    }

    private void finishToppingSync(String error, Runnable onDone) {
        if (error != null) Toast.makeText(activity, "Món đã lưu nhưng chưa lưu đủ topping: " + error,
                Toast.LENGTH_LONG).show();
        onDone.run();
    }

    private void applyProductPriceMode(View form, String categoryCode) {
        boolean singlePrice = CategoryCodeGenerator.isToppingCategory(categoryCode, filterCategories);
        View customizationField = form.findViewById(R.id.product_customization_field);
        if (customizationField != null) customizationField.setVisibility(singlePrice ? View.GONE : View.VISIBLE);
        View sizeLField = form.findViewById(R.id.product_price_l_field);
        if (sizeLField != null) sizeLField.setVisibility(singlePrice ? View.GONE : View.VISIBLE);
        View sugarField = form.findViewById(R.id.input_product_supports_sugar);
        if (sugarField != null) sugarField.setVisibility(singlePrice ? View.GONE : View.VISIBLE);
        View iceField = form.findViewById(R.id.input_product_supports_ice);
        if (iceField != null) iceField.setVisibility(singlePrice ? View.GONE : View.VISIBLE);
        TextView priceMLabel = form.findViewById(R.id.product_price_m_label);
        if (priceMLabel != null) {
            priceMLabel.setText(singlePrice ? "Gi\u00e1 s\u1ea3n ph\u1ea9m" : "Gi\u00e1 Size M");
        }
        EditText priceMInput = form.findViewById(R.id.input_product_price);
        if (priceMInput != null) {
            priceMInput.setHint(singlePrice ? "Nh\u1eadp gi\u00e1 s\u1ea3n ph\u1ea9m" : "Nh\u1eadp gi\u00e1 Size M");
        }
    }

    private void syncProductSizes(int productId, List<Product.SizeOption> existingSizes,
                                  boolean singlePrice, boolean hasSizeL,
                                  double additionL, Runnable onDone) {
        Product.SizeOption existingM = null;
        Product.SizeOption existingL = null;
        for (Product.SizeOption size : existingSizes) {
            if ("M".equalsIgnoreCase(size.size)) existingM = size;
            else if ("L".equalsIgnoreCase(size.size)) existingL = size;
        }

        List<Runnable> tasks = new java.util.ArrayList<>();
        final int[] remaining = {0};
        final String[] firstError = {null};
        Runnable stepDone = () -> {
            remaining[0]--;
            if (remaining[0] <= 0) {
                if (firstError[0] != null) {
                    Toast.makeText(activity, "M\u00f3n \u0111\u00e3 l\u01b0u nh\u01b0ng ch\u01b0a l\u01b0u \u0111\u1ee7 size: " + firstError[0],
                            Toast.LENGTH_LONG).show();
                }
                onDone.run();
            }
        };

        if (singlePrice) {
            for (Product.SizeOption size : existingSizes) {
                long sizeId = size.id;
                tasks.add(() -> api.deleteProductSize(sizeId, new BackendApi.Callback<Void>() {
                    @Override public void onSuccess(Void r) { stepDone.run(); }
                    @Override public void onError(BackendApi.ApiError e) {
                        if (firstError[0] == null) firstError[0] = e.message;
                        stepDone.run();
                    }
                }));
            }
        } else {
            if (existingM == null) {
                tasks.add(() -> api.addProductSize(productId, "M", 0, new BackendApi.Callback<Product.SizeOption>() {
                    @Override public void onSuccess(Product.SizeOption r) { stepDone.run(); }
                    @Override public void onError(BackendApi.ApiError e) {
                        if (firstError[0] == null) firstError[0] = e.message;
                        stepDone.run();
                    }
                }));
            } else if (existingM.priceAddition != 0) {
                long mId = existingM.id;
                tasks.add(() -> api.updateProductSize(mId, "M", 0, new BackendApi.Callback<Product.SizeOption>() {
                    @Override public void onSuccess(Product.SizeOption r) { stepDone.run(); }
                    @Override public void onError(BackendApi.ApiError e) {
                        if (firstError[0] == null) firstError[0] = e.message;
                        stepDone.run();
                    }
                }));
            }

            if (hasSizeL) {
                if (existingL == null) {
                    tasks.add(() -> api.addProductSize(productId, "L", additionL, new BackendApi.Callback<Product.SizeOption>() {
                        @Override public void onSuccess(Product.SizeOption r) { stepDone.run(); }
                        @Override public void onError(BackendApi.ApiError e) {
                            if (firstError[0] == null) firstError[0] = e.message;
                            stepDone.run();
                        }
                    }));
                } else {
                    long lId = existingL.id;
                    tasks.add(() -> api.updateProductSize(lId, "L", additionL, new BackendApi.Callback<Product.SizeOption>() {
                        @Override public void onSuccess(Product.SizeOption r) { stepDone.run(); }
                        @Override public void onError(BackendApi.ApiError e) {
                            if (firstError[0] == null) firstError[0] = e.message;
                            stepDone.run();
                        }
                    }));
                }
            } else if (existingL != null) {
                long lId = existingL.id;
                tasks.add(() -> api.deleteProductSize(lId, new BackendApi.Callback<Void>() {
                    @Override public void onSuccess(Void r) { stepDone.run(); }
                    @Override public void onError(BackendApi.ApiError e) {
                        if (firstError[0] == null) firstError[0] = e.message;
                        stepDone.run();
                    }
                }));
            }

            for (Product.SizeOption size : existingSizes) {
                if (!"XL".equalsIgnoreCase(size.size)) continue;
                long sizeId = size.id;
                tasks.add(() -> api.deleteProductSize(sizeId, new BackendApi.Callback<Void>() {
                    @Override public void onSuccess(Void r) { stepDone.run(); }
                    @Override public void onError(BackendApi.ApiError e) {
                        if (firstError[0] == null) firstError[0] = e.message;
                        stepDone.run();
                    }
                }));
            }
        }

        if (tasks.isEmpty()) {
            onDone.run();
            return;
        }
        remaining[0] = tasks.size();
        for (Runnable task : tasks) task.run();
    }

    private interface CategoryPickedListener {
        void onPicked(Category category);
    }

    private String categoryNameForCode(String code) {
        if (code != null) {
            for (Category item : filterCategories) {
                if (item.code != null && item.code.equalsIgnoreCase(code)) {
                    return item.name;
                }
            }
        }
        return "Chọn danh mục";
    }

    private void showProductCategoryPicker(String currentCode, CategoryPickedListener listener) {
        LinearLayout wrapper = OrderUi.column(activity);
        wrapper.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        TextView eyebrow = OrderUi.text(activity, "CHỌN DANH MỤC", 10, OrderUi.COFFEE, true);
        eyebrow.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        eyebrow.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 12)));
        wrapper.addView(eyebrow, OrderUi.params(-2, -2));

        TextView title = OrderUi.text(activity, "Danh mục sản phẩm", 19, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        wrapper.addView(title, titleParams);

        TextView subtitle = OrderUi.text(activity,
                "Chọn nhóm món phù hợp cho sản phẩm", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subParams = OrderUi.params(-1, -2);
        subParams.topMargin = OrderUi.dp(activity, 3);
        wrapper.addView(subtitle, subParams);

        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        LinearLayout list = OrderUi.column(activity);
        scroll.addView(list);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, -2);
        scrollParams.topMargin = OrderUi.dp(activity, 14);
        wrapper.addView(scroll, scrollParams);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(wrapper).create();

        for (Category item : filterCategories) {
            boolean isSelected = currentCode != null && currentCode.equalsIgnoreCase(item.code);
            LinearLayout row = OrderUi.row(activity);
            row.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 11),
                    OrderUi.dp(activity, 12), OrderUi.dp(activity, 11));
            android.graphics.drawable.GradientDrawable rowBg = new android.graphics.drawable.GradientDrawable();
            rowBg.setColor(isSelected ? Color.rgb(248, 241, 234) : Color.rgb(252, 249, 246));
            rowBg.setCornerRadius(OrderUi.dp(activity, 14));
            rowBg.setStroke(OrderUi.dp(activity, 1),
                    isSelected ? OrderUi.COFFEE : Color.rgb(236, 226, 216));
            row.setBackground(rowBg);

            TextView dot = OrderUi.text(activity, isSelected ? "✓" : "•", 13,
                    isSelected ? Color.WHITE : OrderUi.COFFEE, true);
            dot.setGravity(android.view.Gravity.CENTER);
            dot.setBackground(OrderUi.shape(
                    isSelected ? OrderUi.COFFEE : Color.rgb(243, 232, 216),
                    OrderUi.dp(activity, 10)));
            row.addView(dot, new LinearLayout.LayoutParams(
                    OrderUi.dp(activity, 28), OrderUi.dp(activity, 28)));

            LinearLayout textCol = OrderUi.column(activity);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1f);
            textParams.leftMargin = OrderUi.dp(activity, 10);
            textParams.rightMargin = OrderUi.dp(activity, 8);
            row.addView(textCol, textParams);
            textCol.addView(OrderUi.text(activity, item.name, 14, OrderUi.INK, true));
            if (item.description != null && !item.description.trim().isEmpty()) {
                TextView desc = OrderUi.text(activity, item.description.trim(), 11, OrderUi.MUTED, false);
                desc.setMaxLines(1);
                desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
                textCol.addView(desc);
            }

            TextView rightHint = OrderUi.text(activity, isSelected ? "Đang chọn" : "›",
                    isSelected ? 11 : 19, isSelected ? OrderUi.COFFEE : OrderUi.MUTED, isSelected);
            row.addView(rightHint);

            row.setOnClickListener(v -> {
                listener.onPicked(item);
                dialog.dismiss();
            });

            LinearLayout.LayoutParams rowParams = OrderUi.params(-1, -2);
            rowParams.bottomMargin = OrderUi.dp(activity, 8);
            list.addView(row, rowParams);
        }

        TextView closeBtn = OrderUi.text(activity, "Đóng", 14, OrderUi.INK, true);
        closeBtn.setGravity(android.view.Gravity.CENTER);
        closeBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        closeBtn.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 14)));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = OrderUi.params(-1, -2);
        closeParams.topMargin = OrderUi.dp(activity, 10);
        wrapper.addView(closeBtn, closeParams);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private void loadProductPreview(ImageView preview, TextView status, String imageUrl) {
        preview.setVisibility(View.VISIBLE);
        ProductImageLoader.load(preview, imageUrl, (loaded, message) -> {
            status.setText(message);
            if (!loaded && (imageUrl == null || imageUrl.trim().isEmpty())) {
                preview.setVisibility(View.GONE);
            } else {
                preview.setVisibility(View.VISIBLE);
            }
        });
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
                View clearBtn = activity.findViewById(R.id.product_search_clear);
                if (clearBtn != null) {
                    UiMotion.setVisibleAnimated(clearBtn, s.length() > 0);
                }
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
                categoriesLoaded = true;
                filtersReady = true;
                renderCategoryChips();
                updateFilterSummary();
                refreshList();
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (isVisible()) {
                    categoriesLoaded = true;
                    filtersReady = true;
                    renderCategoryChips();
                    refreshList();
                }
            }
        });
    }

    private void renderCategoryChips() {
        if (categoryChips == null) return;
        categoryChips.removeAllViews();
        addCategoryChip("Tất cả", null, highlightedCategory == null);
        int visibleCount = Math.min(3, filterCategories.size());
        for (int i = 0; i < visibleCount; i++) {
            Category item = filterCategories.get(i);
            addCategoryChip(item.name, item.code,
                    highlightedCategory != null && highlightedCategory.equalsIgnoreCase(item.code));
        }
        boolean selectedInOther = false;
        for (int i = visibleCount; i < filterCategories.size(); i++) {
            if (highlightedCategory != null && highlightedCategory.equalsIgnoreCase(filterCategories.get(i).code)) {
                selectedInOther = true;
                break;
            }
        }
        TextView otherChip = makeCategoryChip("Khác", selectedInOther);
        otherChip.setOnClickListener(v -> showOtherCategories(v, visibleCount));
        LinearLayout.LayoutParams otherParams = OrderUi.params(-2, OrderUi.dp(activity, 38));
        categoryChips.addView(otherChip, otherParams);
    }

    private void addCategoryChip(String label, String code, boolean selected) {
        TextView chip = makeCategoryChip(label, selected);
        chip.setOnClickListener(v -> jumpToCategory(code));
        LinearLayout.LayoutParams params = OrderUi.params(-2, OrderUi.dp(activity, 38));
        params.rightMargin = OrderUi.dp(activity, 7);
        categoryChips.addView(chip, params);
    }

    private void jumpToCategory(String code) {
        highlightedCategory = code;
        renderCategoryChips();
        if (selectedCategory != null && (code == null || !selectedCategory.equalsIgnoreCase(code))) {
            selectedCategory = null;
            updateFilterSummary();
            refreshList();
            return;
        }
        scrollToCategory(code);
    }

    private void scrollToCategory(String code) {
        RecyclerView list = activity.findViewById(R.id.products_list);
        if (list == null || adapter == null) return;
        int pos = adapter.findCategoryPosition(code);
        if (pos >= 0 && list.getLayoutManager() instanceof LinearLayoutManager) {
            if (code != null) {
                list.addOnScrollListener(new RecyclerView.OnScrollListener() {
                    @Override public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                            recyclerView.removeOnScrollListener(this);
                            highlightCategoryAt(recyclerView, pos);
                        }
                    }
                });
            }
            androidx.recyclerview.widget.LinearSmoothScroller scroller =
                    new androidx.recyclerview.widget.LinearSmoothScroller(activity) {
                        @Override protected int getVerticalSnapPreference() {
                            return SNAP_TO_START;
                        }

                        @Override protected float calculateSpeedPerPixel(
                                android.util.DisplayMetrics displayMetrics) {
                            return 90f / displayMetrics.densityDpi;
                        }
                    };
            scroller.setTargetPosition(pos);
            list.getLayoutManager().startSmoothScroll(scroller);
            if (code != null) {
                list.postDelayed(() -> {
                    if (list.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) {
                        highlightCategoryAt(list, pos);
                    }
                }, 120);
            }
        } else if (code != null) {
            Toast.makeText(activity, "Danh mục này hiện chưa có món phù hợp.", Toast.LENGTH_SHORT).show();
        }
    }

    private void highlightCategoryAt(RecyclerView list, int position) {
        RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(position);
        if (holder == null) return;
        View target = holder.itemView;
        target.animate().cancel();
        target.setTranslationX(OrderUi.dp(activity, 6));
        target.setAlpha(0.72f);
        target.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(320)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();

        android.graphics.drawable.GradientDrawable flash = new android.graphics.drawable.GradientDrawable();
        flash.setCornerRadius(OrderUi.dp(activity, 14));
        int strokeWidth = OrderUi.dp(activity, 1);
        android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(1f, 0f);
        animator.setDuration(900);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(value -> {
            float fraction = (float) value.getAnimatedValue();
            int fillAlpha = Math.round(90 * fraction);
            int strokeAlpha = Math.round(130 * fraction);
            flash.setColor(Color.argb(fillAlpha, 243, 230, 214));
            flash.setStroke(strokeWidth, Color.argb(strokeAlpha, 198, 165, 138));
            target.setBackground(flash);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                target.setBackground(null);
            }
        });
        animator.start();
    }

    private TextView makeCategoryChip(String label, boolean selected) {
        TextView chip = new TextView(activity);
        chip.setText(label);
        chip.setTextSize(13);
        chip.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        chip.setTextColor(selected ? Color.WHITE : OrderUi.INK);
        chip.setGravity(android.view.Gravity.CENTER);
        chip.setPadding(OrderUi.dp(activity, 15), 0, OrderUi.dp(activity, 15), 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? OrderUi.COFFEE : Color.WHITE);
        bg.setCornerRadius(OrderUi.dp(activity, 20));
        if (!selected) {
            bg.setStroke(OrderUi.dp(activity, 1), Color.rgb(234, 224, 216));
        }
        chip.setBackground(bg);
        UiMotion.attachPressFeedback(chip, 0.94f);
        if (selected) UiMotion.pulseSelection(chip);
        return chip;
    }

    private void showOtherCategories(View anchor, int firstOtherIndex) {
        LinearLayout wrapper = OrderUi.column(activity);
        wrapper.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        TextView eyebrow = OrderUi.text(activity, "DANH MỤC MỞ RỘNG", 10, OrderUi.COFFEE, true);
        eyebrow.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        eyebrow.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 12)));
        wrapper.addView(eyebrow, OrderUi.params(-2, -2));

        TextView title = OrderUi.text(activity, "Danh mục khác", 19, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        wrapper.addView(title, titleParams);

        TextView subtitle = OrderUi.text(activity,
                "Chọn danh mục để lọc món trong menu", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subParams = OrderUi.params(-1, -2);
        subParams.topMargin = OrderUi.dp(activity, 3);
        wrapper.addView(subtitle, subParams);

        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        LinearLayout list = OrderUi.column(activity);
        scroll.addView(list);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, -2);
        scrollParams.topMargin = OrderUi.dp(activity, 14);
        wrapper.addView(scroll, scrollParams);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(wrapper).create();

        if (firstOtherIndex < filterCategories.size()) {
            TextView catLabel = OrderUi.text(activity, "DANH MỤC KHÁC", 11, OrderUi.MUTED, true);
            LinearLayout.LayoutParams catLabelParams = OrderUi.params(-1, -2);
            catLabelParams.bottomMargin = OrderUi.dp(activity, 8);
            list.addView(catLabel, catLabelParams);

            for (int i = firstOtherIndex; i < filterCategories.size(); i++) {
                Category item = filterCategories.get(i);
                boolean isSelected = highlightedCategory != null
                        && highlightedCategory.equalsIgnoreCase(item.code);
                LinearLayout row = OrderUi.row(activity);
                row.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 11),
                        OrderUi.dp(activity, 12), OrderUi.dp(activity, 11));
                android.graphics.drawable.GradientDrawable rowBg = new android.graphics.drawable.GradientDrawable();
                rowBg.setColor(isSelected ? Color.rgb(248, 241, 234) : Color.rgb(252, 249, 246));
                rowBg.setCornerRadius(OrderUi.dp(activity, 14));
                rowBg.setStroke(OrderUi.dp(activity, 1),
                        isSelected ? OrderUi.COFFEE : Color.rgb(236, 226, 216));
                row.setBackground(rowBg);

                TextView dot = OrderUi.text(activity, isSelected ? "✓" : "•", 13,
                        isSelected ? Color.WHITE : OrderUi.COFFEE, true);
                dot.setGravity(android.view.Gravity.CENTER);
                dot.setBackground(OrderUi.shape(
                        isSelected ? OrderUi.COFFEE : Color.rgb(243, 232, 216),
                        OrderUi.dp(activity, 10)));
                row.addView(dot, new LinearLayout.LayoutParams(
                        OrderUi.dp(activity, 28), OrderUi.dp(activity, 28)));

                LinearLayout textCol = OrderUi.column(activity);
                LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1f);
                textParams.leftMargin = OrderUi.dp(activity, 10);
                row.addView(textCol, textParams);
                textCol.addView(OrderUi.text(activity, item.name, 14, OrderUi.INK, true));
                if (item.description != null && !item.description.trim().isEmpty()) {
                    TextView desc = OrderUi.text(activity, item.description.trim(), 11, OrderUi.MUTED, false);
                    desc.setMaxLines(1);
                    desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    textCol.addView(desc);
                }

                TextView rightHint = OrderUi.text(activity, isSelected ? "Đang chọn" : "›",
                        isSelected ? 11 : 19, isSelected ? OrderUi.COFFEE : OrderUi.MUTED, isSelected);
                row.addView(rightHint);

                row.setOnClickListener(v -> {
                    dialog.dismiss();
                    jumpToCategory(item.code);
                });

                LinearLayout.LayoutParams rowParams = OrderUi.params(-1, -2);
                rowParams.bottomMargin = OrderUi.dp(activity, 8);
                list.addView(row, rowParams);
            }
        } else {
            TextView emptyOther = OrderUi.text(activity, "Chưa có thêm danh mục nào khác.",
                    13, OrderUi.MUTED, false);
            emptyOther.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 10),
                    OrderUi.dp(activity, 12), OrderUi.dp(activity, 10));
            emptyOther.setBackground(OrderUi.shape(Color.rgb(250, 246, 242), OrderUi.dp(activity, 12)));
            LinearLayout.LayoutParams emptyParams = OrderUi.params(-1, -2);
            emptyParams.bottomMargin = OrderUi.dp(activity, 10);
            list.addView(emptyOther, emptyParams);
        }

        TextView closeBtn = OrderUi.text(activity, "Đóng", 14, OrderUi.INK, true);
        closeBtn.setGravity(android.view.Gravity.CENTER);
        closeBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        closeBtn.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 14)));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = OrderUi.params(-1, -2);
        closeParams.topMargin = OrderUi.dp(activity, 14);
        wrapper.addView(closeBtn, closeParams);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private void showAddCategoryDialog() {
        View form = LayoutInflater.from(activity).inflate(R.layout.category_form, null, false);
        EditText nameInput = form.findViewById(R.id.input_category_name);
        EditText descriptionInput = form.findViewById(R.id.input_category_description);
        CheckBox availableInput = form.findViewById(R.id.input_category_available);
        View availableField = form.findViewById(R.id.category_available_field);
        if (availableField != null) {
            availableField.setVisibility(View.GONE);
        }

        String submitLabel = "Thêm danh mục";
        AlertDialog dialog = AdminDialogs.form(activity, "Thêm danh mục", form, submitLabel);
        dialog.setOnShowListener(ignored -> {
            AdminDialogs.applyRoundedWindow(activity, dialog);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setTextColor(OrderUi.COFFEE);
            positive.setOnClickListener(button -> {
                String name = nameInput.getText().toString().trim();
                String description = descriptionInput.getText().toString().trim();
                boolean available = true;
                if (name.isEmpty()) { nameInput.setError("Vui lòng nhập tên danh mục"); return; }
                String code = CategoryCodeGenerator.uniqueCode(name, filterCategories);

                AdminDialogs.setSaving(dialog, submitLabel, true);
                api.createCategory(code, name, description, available,
                        new BackendApi.Callback<Category>() {
                            @Override public void onSuccess(Category saved) {
                                if (!isVisible()) return;
                                Toast.makeText(activity, "Đã thêm danh mục", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                                api.getCategories(new BackendApi.Callback<List<Category>>() {
                                    @Override public void onSuccess(List<Category> result) {
                                        if (!isVisible()) return;
                                        filterCategories.clear();
                                        if (result != null) filterCategories.addAll(result);
                                        if (saved != null && saved.code != null) {
                                            selectedCategory = saved.code;
                                        }
                                        renderCategoryChips();
                                        updateFilterSummary();
                                        refreshList();
                                    }
                                    @Override public void onError(BackendApi.ApiError error) {
                                        refreshList();
                                    }
                                });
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
                        });
            });
        });
        dialog.show();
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
        LinearLayout wrapper = OrderUi.column(activity);
        wrapper.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        TextView eyebrow = OrderUi.text(activity, "BỘ LỌC SẢN PHẨM", 10, OrderUi.COFFEE, true);
        eyebrow.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        eyebrow.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 12)));
        wrapper.addView(eyebrow, OrderUi.params(-2, -2));

        TextView title = OrderUi.text(activity, "Lọc sản phẩm", 19, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(-1, -2);
        titleParams.topMargin = OrderUi.dp(activity, 10);
        wrapper.addView(title, titleParams);

        TextView subtitle = OrderUi.text(activity,
                "Chọn danh mục, trạng thái và thứ tự", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subParams = OrderUi.params(-1, -2);
        subParams.topMargin = OrderUi.dp(activity, 3);
        wrapper.addView(subtitle, subParams);

        final String[] draftCategory = {selectedCategory};
        final Boolean[] draftAvailability = {selectedAvailability};
        final int[] draftSort = {selectedSortIndex};

        // Section 1: Category chips
        TextView catLabel = OrderUi.text(activity, "DANH MỤC", 11, OrderUi.MUTED, true);
        LinearLayout.LayoutParams catLabelParams = OrderUi.params(-1, -2);
        catLabelParams.topMargin = OrderUi.dp(activity, 16);
        catLabelParams.bottomMargin = OrderUi.dp(activity, 8);
        wrapper.addView(catLabel, catLabelParams);

        android.widget.HorizontalScrollView catScroll = new android.widget.HorizontalScrollView(activity);
        catScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout catRow = OrderUi.row(activity);
        catScroll.addView(catRow);
        wrapper.addView(catScroll, OrderUi.params(-1, -2));

        // Section 2: Availability status
        TextView statusLabel = OrderUi.text(activity, "TRẠNG THÁI KINH DOANH", 11, OrderUi.MUTED, true);
        LinearLayout.LayoutParams statusLabelParams = OrderUi.params(-1, -2);
        statusLabelParams.topMargin = OrderUi.dp(activity, 16);
        statusLabelParams.bottomMargin = OrderUi.dp(activity, 8);
        wrapper.addView(statusLabel, statusLabelParams);

        LinearLayout statusRow = OrderUi.row(activity);
        wrapper.addView(statusRow, OrderUi.params(-1, -2));

        // Section 3: Sort options (2x2 grid)
        TextView sortLabel = OrderUi.text(activity, "SẮP XẾP", 11, OrderUi.MUTED, true);
        LinearLayout.LayoutParams sortLabelParams = OrderUi.params(-1, -2);
        sortLabelParams.topMargin = OrderUi.dp(activity, 16);
        sortLabelParams.bottomMargin = OrderUi.dp(activity, 8);
        wrapper.addView(sortLabel, sortLabelParams);

        LinearLayout sortGrid = OrderUi.column(activity);
        wrapper.addView(sortGrid, OrderUi.params(-1, -2));

        final Runnable[] refreshDialogUi = new Runnable[1];
        refreshDialogUi[0] = () -> {
            catRow.removeAllViews();
            addFilterChip(catRow, "Tất cả", draftCategory[0] == null, OrderUi.COFFEE, Color.WHITE, () -> {
                draftCategory[0] = null;
                refreshDialogUi[0].run();
            });
            for (Category item : filterCategories) {
                boolean active = draftCategory[0] != null && draftCategory[0].equalsIgnoreCase(item.code);
                addFilterChip(catRow, item.name, active, OrderUi.COFFEE, Color.WHITE, () -> {
                    draftCategory[0] = item.code;
                    refreshDialogUi[0].run();
                });
            }

            statusRow.removeAllViews();
            addEqualPill(statusRow, "Tất cả", draftAvailability[0] == null,
                    Color.rgb(243, 232, 216), OrderUi.COFFEE, 0, () -> {
                        draftAvailability[0] = null;
                        refreshDialogUi[0].run();
                    });
            addEqualPill(statusRow, "● Đang bán", Boolean.TRUE.equals(draftAvailability[0]),
                    Color.rgb(220, 244, 228), Color.rgb(39, 112, 65), 8, () -> {
                        draftAvailability[0] = Boolean.TRUE;
                        refreshDialogUi[0].run();
                    });
            addEqualPill(statusRow, "● Dừng bán", Boolean.FALSE.equals(draftAvailability[0]),
                    Color.rgb(252, 226, 224), Color.rgb(160, 54, 48), 8, () -> {
                        draftAvailability[0] = Boolean.FALSE;
                        refreshDialogUi[0].run();
                    });

            sortGrid.removeAllViews();
            String[] sortNames = {"Mới cập nhật", "Tên A–Z", "Giá tăng dần", "Giá giảm dần"};
            for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
                LinearLayout row = OrderUi.row(activity);
                if (rowIdx > 0) {
                    LinearLayout.LayoutParams rp = OrderUi.params(-1, -2);
                    rp.topMargin = OrderUi.dp(activity, 8);
                    row.setLayoutParams(rp);
                }
                for (int colIdx = 0; colIdx < 2; colIdx++) {
                    int idx = rowIdx * 2 + colIdx;
                    addEqualPill(row, sortNames[idx], draftSort[0] == idx,
                            Color.rgb(243, 232, 216), OrderUi.COFFEE, colIdx == 0 ? 0 : 8, () -> {
                                draftSort[0] = idx;
                                refreshDialogUi[0].run();
                            });
                }
                sortGrid.addView(row);
            }
        };
        refreshDialogUi[0].run();

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams actionsParams = OrderUi.params(-1, -2);
        actionsParams.topMargin = OrderUi.dp(activity, 20);
        wrapper.addView(actions, actionsParams);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(wrapper).create();

        TextView resetBtn = OrderUi.text(activity, "Đặt lại", 13, OrderUi.MUTED, true);
        resetBtn.setGravity(android.view.Gravity.CENTER);
        resetBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        resetBtn.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 14)));
        resetBtn.setOnClickListener(v -> {
            selectedCategory = null;
            highlightedCategory = null;
            selectedAvailability = null;
            selectedSortIndex = 0;
            renderCategoryChips();
            renderStatusTabs();
            updateFilterSummary();
            refreshList();
            dialog.dismiss();
        });
        actions.addView(resetBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView closeBtn = OrderUi.text(activity, "Đóng", 13, OrderUi.INK, true);
        closeBtn.setGravity(android.view.Gravity.CENTER);
        closeBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        closeBtn.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 14)));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(0, -2, 1f);
        closeParams.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(closeBtn, closeParams);

        TextView applyBtn = OrderUi.text(activity, "Áp dụng", 13, Color.WHITE, true);
        applyBtn.setGravity(android.view.Gravity.CENTER);
        applyBtn.setPadding(0, OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12));
        applyBtn.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 14)));
        applyBtn.setOnClickListener(v -> {
            selectedCategory = draftCategory[0];
            highlightedCategory = selectedCategory;
            selectedAvailability = draftAvailability[0];
            selectedSortIndex = draftSort[0];
            renderCategoryChips();
            renderStatusTabs();
            updateFilterSummary();
            refreshList();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams applyParams = new LinearLayout.LayoutParams(0, -2, 1.3f);
        applyParams.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(applyBtn, applyParams);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private void addFilterChip(LinearLayout parent, String label, boolean selected,
                               int activeBg, int activeFg, Runnable onClick) {
        TextView chip = OrderUi.text(activity, label, 13, selected ? activeFg : OrderUi.INK, selected);
        chip.setGravity(android.view.Gravity.CENTER);
        chip.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 8),
                OrderUi.dp(activity, 14), OrderUi.dp(activity, 8));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? activeBg : Color.rgb(252, 249, 246));
        bg.setCornerRadius(OrderUi.dp(activity, 18));
        if (!selected) {
            bg.setStroke(OrderUi.dp(activity, 1), Color.rgb(236, 226, 216));
        }
        chip.setBackground(bg);
        chip.setOnClickListener(v -> onClick.run());
        LinearLayout.LayoutParams params = OrderUi.params(-2, -2);
        params.rightMargin = OrderUi.dp(activity, 8);
        parent.addView(chip, params);
    }

    private void addEqualPill(LinearLayout parent, String label, boolean selected,
                              int activeBg, int activeFg, int leftMarginDp, Runnable onClick) {
        TextView pill = OrderUi.text(activity, label, 12,
                selected ? activeFg : OrderUi.MUTED, selected);
        pill.setGravity(android.view.Gravity.CENTER);
        pill.setPadding(OrderUi.dp(activity, 8), OrderUi.dp(activity, 10),
                OrderUi.dp(activity, 8), OrderUi.dp(activity, 10));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? activeBg : Color.rgb(252, 249, 246));
        bg.setCornerRadius(OrderUi.dp(activity, 14));
        bg.setStroke(OrderUi.dp(activity, 1),
                selected ? activeBg : Color.rgb(236, 226, 216));
        pill.setBackground(bg);
        pill.setOnClickListener(v -> onClick.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        if (leftMarginDp > 0) params.leftMargin = OrderUi.dp(activity, leftMarginDp);
        parent.addView(pill, params);
    }

    private void setSpinnerItems(android.widget.Spinner spinner, List<String> values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity,
                R.layout.item_filter_spinner, values);
        adapter.setDropDownViewResource(R.layout.item_filter_spinner_dropdown);
        spinner.setAdapter(adapter);
    }

    private void renderStatusTabs() {
        LinearLayout tabs = activity.findViewById(R.id.product_status_tabs);
        if (tabs == null) return;
        tabs.removeAllViews();
        addStatusTab(tabs, "Tất cả", null, OrderUi.COFFEE, Color.rgb(243, 232, 216));
        addStatusTab(tabs, "● Đang bán", Boolean.TRUE, Color.rgb(39, 112, 65), Color.rgb(220, 244, 228));
        addStatusTab(tabs, "● Dừng bán", Boolean.FALSE, Color.rgb(160, 54, 48), Color.rgb(252, 226, 224));
    }

    private void addStatusTab(LinearLayout parent, String label, Boolean value,
                              int activeTextColor, int activeBgColor) {
        boolean selected = (value == null && selectedAvailability == null)
                || (value != null && value.equals(selectedAvailability));
        TextView tab = new TextView(activity);
        tab.setText(label);
        tab.setTextSize(12);
        tab.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        tab.setTextColor(selected ? activeTextColor : OrderUi.MUTED);
        tab.setPadding(OrderUi.dp(activity, 11), OrderUi.dp(activity, 6),
                OrderUi.dp(activity, 11), OrderUi.dp(activity, 6));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(selected ? activeBgColor : Color.WHITE);
        bg.setCornerRadius(OrderUi.dp(activity, 14));
        bg.setStroke(OrderUi.dp(activity, 1),
                selected ? activeBgColor : Color.rgb(236, 226, 216));
        tab.setBackground(bg);
        tab.setOnClickListener(v -> {
            selectedAvailability = value;
            renderStatusTabs();
            updateFilterSummary();
            refreshList();
        });
        LinearLayout.LayoutParams params = OrderUi.params(-2, -2);
        params.rightMargin = OrderUi.dp(activity, 6);
        parent.addView(tab, params);
    }

    private void updateFilterSummary() {
        View row = activity.findViewById(R.id.product_filter_summary_row);
        TextView summary = activity.findViewById(R.id.product_filter_summary);
        if (summary == null) return;
        List<String> active = new ArrayList<>();
        if (selectedCategory != null) for (Category item : filterCategories)
            if (selectedCategory.equalsIgnoreCase(item.code)) active.add("Danh mục: " + item.name);
        if (selectedSortIndex != 0) active.add("Sắp xếp: " + new String[]{"", "Tên A–Z", "Giá tăng", "Giá giảm"}[selectedSortIndex]);
        if (row != null) row.setVisibility(active.isEmpty() ? View.GONE : View.VISIBLE);
        summary.setText(android.text.TextUtils.join("  ·  ", active));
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
                boolean includeEmptyCategories = false;
                String flatCategory = categoryCode;
                adapter.submit(filterCategories, categoryProducts, includeEmptyCategories, flatCategory);
                if (highlightedCategory != null && selectedCategory == null) {
                    scrollToCategory(highlightedCategory);
                }
                if (count != null) count.setText(matchingCount + " món");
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
