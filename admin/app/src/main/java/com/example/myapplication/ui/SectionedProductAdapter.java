package com.example.myapplication.ui;

import android.graphics.Color;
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
        void onEdit(Product product);
        void onDelete(Product product);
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
            if (flatCategoryCode != null && flatCategoryCode.equalsIgnoreCase(categoryKey)) {
                if (group != null) for (Product product : group) entries.add(Entry.product(product));
                continue;
            }
            entries.add(Entry.header(category.name, category.description));
            if (group == null || group.isEmpty()) entries.add(Entry.empty());
            else for (Product product : group) entries.add(Entry.product(product));
        }
        for (Map.Entry<String, List<Product>> orphan : byCategory.entrySet()) {
            List<Product> group = orphan.getValue();
            if (flatCategoryCode == null || !flatCategoryCode.equalsIgnoreCase(orphan.getKey()))
                entries.add(Entry.header(orphan.getKey(), ""));
            for (Product product : group) {
                entries.add(Entry.product(product));
            }
        }
        notifyDataSetChanged();
    }

    @Override public int getItemViewType(int position) { return entries.get(position).type; }

    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        if (type == HEADER) {
            LinearLayout root = new LinearLayout(parent.getContext());
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(0, dp(parent, 18), 0, dp(parent, 8));
            TextView title = new TextView(parent.getContext());
            title.setTextColor(Color.rgb(46, 36, 31));
            title.setTextSize(21);
            title.setTypeface(null, Typeface.BOLD);
            root.addView(title);
            TextView description = new TextView(parent.getContext());
            description.setTextColor(Color.rgb(136, 125, 117));
            description.setTextSize(12);
            LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
            descriptionParams.topMargin = dp(parent, 4);
            root.addView(description, descriptionParams);
            return new HeaderHolder(root, title, description);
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
            header.description.setText(entry.description == null ? "" : entry.description);
            header.description.setVisibility(entry.description == null || entry.description.trim().isEmpty()
                    ? View.GONE : View.VISIBLE);
        } else if (holder instanceof ProductHolder) {
            Product product = entry.product;
            ProductHolder row = (ProductHolder) holder;
            row.name.setText(product.name);
            row.price.setText(NumberFormat.getNumberInstance(new Locale("vi", "VN"))
                    .format(product.price) + " đ");
            row.description.setText(product.description.isEmpty() ? "Chưa có mô tả" : product.description);
            ProductImageLoader.load(row.image, product.imageUri);
            row.availability.setText(product.available ? "\u0110ang kinh doanh" : "T\u1ea1m ng\u1eebng kinh doanh");
            row.availability.setTextColor(product.available
                    ? Color.rgb(39, 112, 65) : Color.rgb(160, 54, 48));
            row.edit.setOnClickListener(v -> listener.onEdit(product));
            row.delete.setOnClickListener(v -> listener.onDelete(product));
        }
    }

    @Override public int getItemCount() { return entries.size(); }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static final class Entry {
        final int type;
        final String title, description;
        final Product product;
        private Entry(int type, String title, String description, Product product) {
            this.type = type; this.title = title; this.description = description; this.product = product;
        }
        static Entry header(String title, String description) { return new Entry(HEADER, title, description, null); }
        static Entry product(Product product) { return new Entry(PRODUCT, null, null, product); }
        static Entry empty() { return new Entry(2, null, null, null); }
    }

    private static final class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView title, description;
        HeaderHolder(View item, TextView title, TextView description) {
            super(item); this.title = title; this.description = description;
        }
    }

    private static final class ProductHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, price, description, availability, edit, delete;
        ProductHolder(View item) {
            super(item);
            image = item.findViewById(R.id.product_image);
            name = item.findViewById(R.id.product_name);
            price = item.findViewById(R.id.product_price);
            description = item.findViewById(R.id.product_description);
            availability = item.findViewById(R.id.product_availability);
            edit = item.findViewById(R.id.edit_product);
            delete = item.findViewById(R.id.delete_product);
        }
    }

    private static final class EmptyHolder extends RecyclerView.ViewHolder {
        EmptyHolder(View item) { super(item); }
    }
}
