package com.example.myapplication.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Product;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Product rows grouped under category headings. */
final class SectionedProductAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    interface Listener {
        void onOpen(Product product);
        void onEdit(Product product);
        void onDelete(Product product);
        void onAvailabilityChange(Product product, boolean available);
    }

    private static final int HEADER = 0;
    private static final int PRODUCT = 1;
    private final List<Entry> entries = new ArrayList<>();
    private final Listener listener;

    SectionedProductAdapter(Listener listener) { this.listener = listener; }

    void submit(List<Category> categories, List<Product> products, boolean includeEmptyCategories,
                String flatCategoryCode) {
        entries.clear();
        Map<String, List<Product>> byCategory = new HashMap<>();
        if (products != null) for (Product product : products) {
            String key = product.categoryCode.toUpperCase(Locale.ROOT);
            List<Product> group = byCategory.get(key);
            if (group == null) {
                group = new ArrayList<>();
                byCategory.put(key, group);
            }
            group.add(product);
        }
        if (categories != null) for (Category category : categories) {
            String categoryKey = category.code.toUpperCase(Locale.ROOT);
            List<Product> group = byCategory.remove(categoryKey);
            if ((group == null || group.isEmpty()) && !includeEmptyCategories) continue;
            if (flatCategoryCode != null && ("*".equals(flatCategoryCode)
                    || flatCategoryCode.equalsIgnoreCase(categoryKey))) {
                if (group != null) for (Product product : group) entries.add(Entry.product(product));
                continue;
            }
            entries.add(Entry.header(category.code, category.name, category.description,
                    group == null ? 0 : group.size()));
            if (group == null || group.isEmpty()) entries.add(Entry.empty());
            else for (Product product : group) entries.add(Entry.product(product));
        }
        for (Map.Entry<String, List<Product>> orphan : byCategory.entrySet()) {
            List<Product> group = orphan.getValue();
            if (flatCategoryCode == null || (!"*".equals(flatCategoryCode)
                    && !flatCategoryCode.equalsIgnoreCase(orphan.getKey())))
                entries.add(Entry.header(orphan.getKey(), orphan.getKey(), "", group.size()));
            for (Product product : group) {
                entries.add(Entry.product(product));
            }
        }
        notifyDataSetChanged();
    }

    int findCategoryPosition(String categoryCode) {
        if (categoryCode == null) return 0;
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.type == HEADER && categoryCode.equalsIgnoreCase(entry.categoryCode)) {
                return i;
            }
        }
        return -1;
    }

    @Override public int getItemViewType(int position) { return entries.get(position).type; }

    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        if (type == HEADER) {
            LinearLayout root = new LinearLayout(parent.getContext());
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(0, dp(parent, 14), 0, dp(parent, 8));

            LinearLayout titleRow = new LinearLayout(parent.getContext());
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            root.addView(titleRow);

            View accent = new View(parent.getContext());
            GradientDrawable accentBg = new GradientDrawable();
            accentBg.setColor(OrderUi.COFFEE);
            accentBg.setCornerRadius(dp(parent, 3));
            accent.setBackground(accentBg);
            LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(
                    dp(parent, 4), dp(parent, 18));
            accentParams.rightMargin = dp(parent, 8);
            titleRow.addView(accent, accentParams);

            TextView title = new TextView(parent.getContext());
            title.setTextColor(Color.rgb(46, 36, 31));
            title.setTextSize(17);
            title.setTypeface(null, Typeface.BOLD);
            titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView countBadge = new TextView(parent.getContext());
            countBadge.setTextColor(OrderUi.COFFEE);
            countBadge.setTextSize(11);
            countBadge.setTypeface(null, Typeface.BOLD);
            countBadge.setPadding(dp(parent, 9), dp(parent, 3), dp(parent, 9), dp(parent, 3));
            GradientDrawable countBg = new GradientDrawable();
            countBg.setColor(Color.rgb(243, 232, 216));
            countBg.setCornerRadius(dp(parent, 10));
            countBadge.setBackground(countBg);
            titleRow.addView(countBadge);

            TextView description = new TextView(parent.getContext());
            description.setTextColor(Color.rgb(136, 125, 117));
            description.setTextSize(12);
            LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
            descriptionParams.topMargin = dp(parent, 3);
            descriptionParams.leftMargin = dp(parent, 12);
            root.addView(description, descriptionParams);
            return new HeaderHolder(root, title, description, countBadge);
        }
        if (type == PRODUCT) {
            View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
            return new ProductHolder(row);
        }
        TextView empty = new TextView(parent.getContext());
        empty.setTextColor(Color.rgb(136, 125, 117));
        empty.setTextSize(13);
        empty.setText("Chưa có sản phẩm trong danh mục này.");
        empty.setPadding(0, dp(parent, 8), 0, dp(parent, 14));
        return new EmptyHolder(empty);
    }

    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Entry entry = entries.get(position);
        if (holder instanceof HeaderHolder) {
            HeaderHolder header = (HeaderHolder) holder;
            header.title.setText(entry.title);
            header.countBadge.setText(entry.count + " món");
            header.description.setText(entry.description == null ? "" : entry.description);
            header.description.setVisibility(entry.description == null || entry.description.trim().isEmpty()
                    ? View.GONE : View.VISIBLE);
        } else if (holder instanceof ProductHolder) {
            Product product = entry.product;
            ProductHolder row = (ProductHolder) holder;
            row.name.setText(product.name);
            row.prices.removeAllViews();
            Product.SizeOption sizeM = product.findSize("M");
            boolean singlePrice = CategoryCodeGenerator.isToppingCategory(product.categoryCode, null);
            addPriceRow(row.prices, singlePrice ? "Giá" : "M",
                    product.price + (!singlePrice && sizeM != null ? sizeM.priceAddition : 0));
            Product.SizeOption sizeL = product.findSize("L");
            if (!singlePrice && sizeL != null) addPriceRow(row.prices, "L", product.price + sizeL.priceAddition);
            applyAvailabilityStatus(row.status, product.available);
            row.status.setVisibility(View.VISIBLE);
            String description = product.description == null ? "" : product.description.trim();
            row.description.setText(description);
            row.description.setVisibility(description.isEmpty() ? View.GONE : View.VISIBLE);
            ProductImageLoader.load(row.image, product.imageUri);
            row.availability.setOnCheckedChangeListener(null);
            row.availability.setChecked(product.available);
            row.availability.setOnCheckedChangeListener((button, checked) -> {
                row.status.animate().cancel();
                row.status.animate().alpha(0f).setDuration(70).withEndAction(() -> {
                    applyAvailabilityStatus(row.status, checked);
                    row.status.animate().alpha(1f).setDuration(120).start();
                }).start();
                listener.onAvailabilityChange(product, checked);
            });
            row.itemView.setOnClickListener(null);
            row.itemView.setClickable(false);
            row.edit.setOnClickListener(v -> {
                v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction(() -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
                    listener.onEdit(product);
                }).start();
            });
        }
    }

    private void addPriceRow(LinearLayout container, String size, double price) {
        LinearLayout line = new LinearLayout(container.getContext());
        line.setGravity(android.view.Gravity.CENTER_VERTICAL);
        line.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, -2);
        lineParams.topMargin = dp(container, 2);
        container.addView(line, lineParams);

        TextView sizeLabel = new TextView(container.getContext());
        sizeLabel.setText(size);
        sizeLabel.setTextSize(11);
        sizeLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        sizeLabel.setTextColor(OrderUi.COFFEE);
        sizeLabel.setGravity(android.view.Gravity.CENTER);
        sizeLabel.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), dp(container, 8)));
        line.addView(sizeLabel, new LinearLayout.LayoutParams(dp(container, 30), dp(container, 22)));

        TextView amount = new TextView(container.getContext());
        NumberFormat format = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        format.setMaximumFractionDigits(0);
        amount.setText(format.format(Math.round(price)) + " đ");
        amount.setTextSize(14);
        amount.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        amount.setTextColor(OrderUi.INK);
        LinearLayout.LayoutParams amountParams = new LinearLayout.LayoutParams(-2, -2);
        amountParams.leftMargin = dp(container, 8);
        line.addView(amount, amountParams);
    }

    private int dp(View view, float value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    @Override public int getItemCount() { return entries.size(); }

    private void showProductActions(View anchor, Product product) {
        androidx.appcompat.app.AlertDialog dialog =
                new androidx.appcompat.app.AlertDialog.Builder(anchor.getContext())
                        .setTitle(product.name)
                        .setItems(new String[]{"Sửa sản phẩm", "Xóa sản phẩm"}, (opened, which) -> {
                            if (which == 0) listener.onEdit(product);
                            else listener.onDelete(product);
                        })
                        .setNegativeButton("Đóng", null)
                        .create();
        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                GradientDrawable background = new GradientDrawable();
                background.setColor(Color.WHITE);
                background.setCornerRadius(dp(anchor, 22));
                background.setStroke(dp(anchor, 1), Color.rgb(236, 226, 216));
                dialog.getWindow().setBackgroundDrawable(background);
            }
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(OrderUi.COFFEE);
        });
        dialog.show();
    }

    private static void applyAvailabilityStatus(TextView statusView, boolean available) {
        statusView.setText(available ? "Đang bán" : "Dừng bán");
        statusView.setTextColor(available ? Color.rgb(39, 112, 65) : Color.rgb(160, 54, 48));
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(available ? Color.rgb(220, 244, 228) : Color.rgb(252, 226, 224));
        pill.setCornerRadius(dp(statusView, 12));
        statusView.setBackground(pill);
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static final class Entry {
        final int type;
        final String categoryCode, title, description;
        final Product product;
        final int count;
        private Entry(int type, String categoryCode, String title, String description,
                      Product product, int count) {
            this.type = type; this.categoryCode = categoryCode; this.title = title;
            this.description = description; this.product = product; this.count = count;
        }
        static Entry header(String categoryCode, String title, String description, int count) {
            return new Entry(HEADER, categoryCode, title, description, null, count);
        }
        static Entry product(Product product) { return new Entry(PRODUCT, null, null, null, product, 0); }
        static Entry empty() { return new Entry(2, null, null, null, null, 0); }
    }

    private static final class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView title, description, countBadge;
        HeaderHolder(View item, TextView title, TextView description, TextView countBadge) {
            super(item); this.title = title; this.description = description; this.countBadge = countBadge;
        }
    }

    private static final class ProductHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, description, status;
        final LinearLayout prices;
        final View edit;
        final ProductToggleView availability;
        ProductHolder(View item) {
            super(item);
            image = item.findViewById(R.id.product_image);
            name = item.findViewById(R.id.product_name);
            prices = item.findViewById(R.id.product_price_list);
            description = item.findViewById(R.id.product_description);
            status = item.findViewById(R.id.product_availability);
            availability = item.findViewById(R.id.product_available_toggle);
            edit = item.findViewById(R.id.edit_product);
        }
    }

    private static final class EmptyHolder extends RecyclerView.ViewHolder {
        EmptyHolder(View item) { super(item); }
    }
}
