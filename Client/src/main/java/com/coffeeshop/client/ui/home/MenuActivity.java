package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup;
import com.coffeeshop.client.ui.home.adapter.MenuProductAdapter;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.StateView;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.catalog.data.CatalogStore;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MenuActivity extends Activity {
    public static final String EXTRA_CATEGORY = "extra_category";
    private boolean offlineNoticeShown;
    private List<DrinkProduct> products = MenuCatalog.getProducts();
    private final Map<String, Boolean> favorites = new LinkedHashMap<>();
    private android.content.SharedPreferences preferences;
    private RecyclerView productRows;
    private MenuProductAdapter productAdapter;
    private TextView resultCount;
    private TextView emptyState;
    private String category = "all";
    private TextView selectedChip;
    private StateView catalogState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        findViewById(R.id.menuTitle).setFocusable(true);
        ((TextView) findViewById(R.id.menuTitle)).setTypeface(FontUtils.lora(this, 500));
        // Nút góc trên mở giỏ hàng (Danh sách món vẫn mở được từ màn Đơn hàng / Voucher).
        findViewById(R.id.openCatalogList).setOnClickListener(view ->
                startActivity(new Intent(this, CartActivity.class)));
        updateCartButton();
        preferences = getSharedPreferences("moc_mien_home", MODE_PRIVATE);
        productRows = findViewById(R.id.menuProductRows);
        int columns = getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2;
        productRows.setLayoutManager(new GridLayoutManager(this, columns));
        productRows.setNestedScrollingEnabled(false);
        productAdapter = new MenuProductAdapter(new MenuProductAdapter.Actions() {
            @Override public boolean isFavorite(DrinkProduct product) { return Boolean.TRUE.equals(favorites.get(product.id)); }
            @Override public void onOpen(DrinkProduct product) { addToCart(product); }
            @Override public void onProductClick(DrinkProduct product) {
                try { startActivity(new Intent(MenuActivity.this, com.coffeeshop.client.catalog.ui.ProductDetailActivity.class)
                        .putExtra(com.coffeeshop.client.catalog.ui.ProductDetailActivity.EXTRA_PRODUCT_ID, Integer.parseInt(product.id))); }
                catch (NumberFormatException ignored) { }
            }
            @Override public void onFavorite(DrinkProduct product) { toggleFavorite(product); }
        });
        productRows.setAdapter(productAdapter);
        resultCount = findViewById(R.id.menuResultCount);
        emptyState = findViewById(R.id.menuEmptyState);
        catalogState = new StateView(findViewById(R.id.menuCatalogState));
        loadState();
        String initialCategory = getIntent().getStringExtra(EXTRA_CATEGORY);
        if (initialCategory != null && !initialCategory.trim().isEmpty()) {
            category = initialCategory.trim().toLowerCase(Locale.ROOT);
        }
        createCategories();
        setupSearch();
        if (CatalogStore.isLoaded()) { products = MenuCatalog.getProducts(); renderProducts(""); catalogState.showContent(); }
        else { productRows.setVisibility(View.GONE); catalogState.showLoading(); ensureCatalogLoaded(); }
        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCartButton();
        if (!CatalogStore.isLoaded()) ensureCatalogLoaded();
        if (CatalogStore.isLoaded() && !NetworkUtils.isOnline(this) && !offlineNoticeShown) {
            offlineNoticeShown = true;
            Snack.show(findViewById(android.R.id.content), R.string.offline_catalog_stale,
                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        offlineNoticeShown = false;
        super.onPause();
    }

    private void ensureCatalogLoaded() {
        if (CatalogStore.isLoaded()) { products=MenuCatalog.getProducts(); catalogState.showContent(); createCategories(); renderProducts(currentQuery()); return; }
        catalogState.showLoading(); productRows.setVisibility(View.GONE);
        CatalogStore.load(this, new CatalogStore.LoadCallback() {
            @Override public void onLoaded() { if (UiGuard.isAlive(MenuActivity.this)) { products=MenuCatalog.getProducts(); catalogState.showContent(); createCategories(); renderProducts(currentQuery()); } }
            @Override public void onError(String message) { if (UiGuard.isAlive(MenuActivity.this)) catalogState.showError(message, view -> ensureCatalogLoaded()); }
        });
    }

    /** Hiển thị "Giỏ hàng (n)" với n là tổng số ly trong giỏ. */
    private void updateCartButton() {
        TextView cartButton = findViewById(R.id.openCatalogList);
        int count = CartRepository.totalQuantity(this);
        cartButton.setText(count > 0 ? getString(R.string.menu_cart_button_count, count) : getString(R.string.menu_cart_button));
    }

    private void loadState() {
        for (DrinkProduct product : products) {
            favorites.put(product.id, preferences.getBoolean("favorite_" + product.id, false));
        }
    }

    private void createCategories() {
        LinearLayout container = findViewById(R.id.menuCategoryContainer);
        List<String> keys = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        keys.add("all");
        labels.add(getString(R.string.category_all));
        if (com.coffeeshop.client.catalog.data.CatalogStore.isLoaded()) {
            // Danh mục thật từ GET /api/categories
            for (com.coffeeshop.client.catalog.data.CatalogStore.CategoryItem item
                    : com.coffeeshop.client.catalog.data.CatalogStore.getCategories()) {
                keys.add(item.key());
                labels.add(item.name);
            }
        } else {
            String[] fallbackKeys = {"coffee", "tea", "smoothie", "latte", "snack"};
            int[] fallbackLabels = {R.string.category_coffee, R.string.category_tea,
                    R.string.category_smoothie, R.string.category_latte, R.string.category_snacks};
            for (int i = 0; i < fallbackKeys.length; i++) {
                keys.add(fallbackKeys[i]);
                labels.add(getString(fallbackLabels[i]));
            }
        }
        for (int i = 0; i < keys.size(); i++) {
            TextView chip = new TextView(this);
            chip.setText(labels.get(i));
            chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.text_caption));
            chip.setTypeface(FontUtils.inter(this, 600));
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
            params.setMarginEnd(dp(8));
            container.addView(chip, params);
            String key = keys.get(i);
            chip.setOnClickListener(view -> selectCategory(key, chip));
            if (key.equals(category) || (selectedChip == null && i == 0)) selectedChip = chip;
        }
        updateChipStyles();
    }

    private void selectCategory(String value, TextView chip) {
        category = value;
        selectedChip = chip;
        updateChipStyles();
        renderProducts(currentQuery());
    }

    private void updateChipStyles() {
        LinearLayout container = findViewById(R.id.menuCategoryContainer);
        for (int i = 0; i < container.getChildCount(); i++) {
            TextView chip = (TextView) container.getChildAt(i);
            boolean active = chip == selectedChip;
            chip.setBackgroundResource(active ? R.drawable.bg_category_chip_selected : R.drawable.bg_category_chip);
            chip.setTextColor(getColor(active ? R.color.coffee_surface : R.color.coffee_muted));
        }
    }

    private void setupSearch() {
        EditText input = findViewById(R.id.menuSearchInput);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderProducts(s.toString()); }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private String currentQuery() {
        return ((EditText) findViewById(R.id.menuSearchInput)).getText().toString();
    }

    private void renderProducts(String query) {
        String normalized = normalize(query);
        List<DrinkProduct> visible = new ArrayList<>();
        for (DrinkProduct product : products) {
            boolean matchesCategory = category.equals("all") || product.category.equals(category);
            boolean matchesQuery = normalized.isEmpty() || normalize(product.name).contains(normalized)
                    || normalize(product.description).contains(normalized);
            if (matchesCategory && matchesQuery) visible.add(product);
        }
        productAdapter.submitList(visible);
        resultCount.setText(getString(R.string.menu_result_count, visible.size()));
        boolean empty = visible.isEmpty();
        productRows.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptyState.setText(normalized.isEmpty() ? R.string.home_category_empty : R.string.home_search_empty);
    }

    private void bindCard(LinearLayout row, DrinkProduct product, int width) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_drink, row, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (row.getChildCount() == 0) params.setMarginEnd(dp(12));
        row.addView(card, params);
        ((ImageView) card.findViewById(R.id.drinkImage)).setImageResource(product.imageRes);
        ((ImageView) card.findViewById(R.id.drinkImage)).setContentDescription(product.name);
        TextView rating = card.findViewById(R.id.drinkRating);
        rating.setVisibility(product.rating > 0f ? View.VISIBLE : View.GONE);
        if (product.rating > 0f) rating.setText(getString(R.string.home_rating_format, product.rating));
        TextView name = card.findViewById(R.id.drinkName);
        name.setText(product.name);
        name.setTypeface(FontUtils.inter(this, 600));
        ((TextView) card.findViewById(R.id.drinkDescription)).setText(product.description);
        TextView price = card.findViewById(R.id.drinkPrice);
        int productId;
        try { productId = Integer.parseInt(product.id); } catch (NumberFormatException ignored) { productId = -1; }
        com.coffeeshop.client.catalog.model.Product catalogProduct = null;
        for (com.coffeeshop.client.catalog.model.Product candidate : ProductRepository.getProducts()) if (candidate.id == productId) catalogProduct = candidate;
        int shownPrice = catalogProduct == null ? product.priceVnd : new com.coffeeshop.client.model.CartItem(catalogProduct, com.coffeeshop.client.data.OptionsConfig.forProduct(catalogProduct).defaults(this), 1).getUnitPrice();
        price.setText(MoneyFormat.format(this, shownPrice));
        price.setTypeface(FontUtils.inter(this, 700));
        ImageButton favorite = card.findViewById(R.id.favoriteDrinkButton);
        updateFavoriteIcon(favorite, product);
        favorite.setOnClickListener(view -> toggleFavorite(product));
        TextView add = card.findViewById(R.id.addDrinkButton);
        add.setContentDescription(getString(R.string.home_add_product, product.name));
        add.setOnClickListener(view -> addToCart(product));
        card.setOnClickListener(view -> addToCart(product));
    }

    private void updateFavoriteIcon(ImageButton button, DrinkProduct product) {
        boolean favorite = Boolean.TRUE.equals(this.favorites.get(product.id));
        button.setImageResource(favorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);
        button.setContentDescription(getString(favorite ? R.string.home_favorite_removed : R.string.home_favorite_added,
                product.name));
    }

    private void toggleFavorite(DrinkProduct product) {
        boolean value = !Boolean.TRUE.equals(favorites.get(product.id));
        favorites.put(product.id, value);
        preferences.edit().putBoolean("favorite_" + product.id, value).apply();
        Toast.makeText(this, getString(value ? R.string.home_favorite_added : R.string.home_favorite_removed,
                product.name), Toast.LENGTH_SHORT).show();
        renderProducts(currentQuery());
    }

    private void addToCart(DrinkProduct product) {
        int id;
        try { id=Integer.parseInt(product.id); } catch(Exception ignored) { id=MenuCatalog.getProducts().indexOf(product)+1; }
        for(com.coffeeshop.client.catalog.model.Product item:com.coffeeshop.client.catalog.data.ProductRepository.getProducts()) {
            if(item.id!=id) continue;
            ProductOptionsSheet.show(this,item,null,(options,quantity)->{
                CartRepository.ChangeResult result = CartRepository.add(this,item,options,quantity);
                if (result != CartRepository.ChangeResult.OK) { showCartLimit(result); return; }
                loadState();
                updateCartButton();
                String size=options.size==null?getString(R.string.options_no_size):options.size.label;
                com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content),getString(R.string.options_added_snackbar,item.name,size,CartRepository.totalQuantity(this)),com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
            });
            return;
        }
    }
    private void setupNavigation() {
        findViewById(R.id.navHomeItem).setOnClickListener(view -> {
            finish();
        });
        findViewById(R.id.navMenuItem).setOnClickListener(view -> productRows.smoothScrollToPosition(0));
        findViewById(R.id.navOrdersItem).setOnClickListener(view -> startActivity(new Intent(this, OrdersActivity.class)));
        View.OnClickListener profile = view -> startActivity(new Intent(this, ProfileActivity.class));
        findViewById(R.id.navProfileItem).setOnClickListener(profile);
    }

    private void showCartLimit(CartRepository.ChangeResult result) {
        com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), result == CartRepository.ChangeResult.LIMIT_PRODUCTS ? R.string.cart_limit_products : R.string.cart_limit_quantity, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
    }

    private String normalize(String value) {
        String decomposed = Normalizer.normalize(value == null ? "" : value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace('\u0111', 'd').trim();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
