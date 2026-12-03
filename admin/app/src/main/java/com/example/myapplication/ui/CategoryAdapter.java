package com.example.myapplication.ui;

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
    public interface Listener {
        void onOpen(Category category);
        void onEdit(Category category);
        void onDelete(Category category);
    }

    private final List<Category> categories = new ArrayList<>();
    private final Listener listener;
    private Map<String, List<Product>> productsByCategory = new HashMap<>();

    public CategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Category> items) {
        categories.clear();
        categories.addAll(items);
        notifyDataSetChanged();
    }

    public void setProductsByCategory(Map<String, List<Product>> products) {
        productsByCategory = new HashMap<>(products);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Category category = categories.get(position);
        holder.name.setText(category.name);
        holder.availability.setText(category.available ? "\u0110ang kinh doanh" : "T\u1ea1m ng\u1eebng kinh doanh");
        holder.availability.setTextColor(category.available
                ? android.graphics.Color.rgb(39, 112, 65) : android.graphics.Color.rgb(160, 54, 48));
        holder.description.setText(category.description == null || category.description.isEmpty()
                ? "Chưa có mô tả" : category.description);
        List<Product> products = productsByCategory.get(category.code.toUpperCase(java.util.Locale.ROOT));
        int count = products == null ? 0 : products.size();
        holder.productCount.setText(count + " sản phẩm");
        holder.productsPreview.removeAllViews();
        if (products != null) {
            int shown = Math.min(3, products.size());
            for (int i = 0; i < shown; i++) {
                Product product = products.get(i);
                View row = LayoutInflater.from(holder.itemView.getContext())
                        .inflate(R.layout.item_product, holder.productsPreview, false);
                ((TextView) row.findViewById(R.id.product_name)).setText(product.name);
                TextView price = row.findViewById(R.id.product_price);
                price.setText(java.text.NumberFormat.getNumberInstance(new java.util.Locale("vi", "VN"))
                        .format(product.price) + " đ");
                ((TextView) row.findViewById(R.id.product_description)).setText(
                        product.description.isEmpty() ? "Chưa có mô tả" : product.description);
                ProductImageLoader.load((ImageView) row.findViewById(R.id.product_image), product.imageUri);
                row.findViewById(R.id.edit_product).setVisibility(View.GONE);
                row.findViewById(R.id.delete_product).setVisibility(View.GONE);
                TextView availability = row.findViewById(R.id.product_availability);
                availability.setText(product.available ? "\u0110ang kinh doanh" : "T\u1ea1m ng\u1eebng kinh doanh");
                availability.setTextColor(product.available
                        ? android.graphics.Color.rgb(39, 112, 65) : android.graphics.Color.rgb(160, 54, 48));
                row.setOnClickListener(v -> listener.onOpen(category));
                holder.productsPreview.addView(row);
            }
        }
        holder.edit.setOnClickListener(v -> listener.onEdit(category));
        holder.delete.setOnClickListener(v -> listener.onDelete(category));
        holder.itemView.setOnClickListener(v -> listener.onOpen(category));
    }

    @Override public int getItemCount() { return categories.size(); }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final TextView name, availability, description, productCount, edit, delete;
        final LinearLayout productsPreview;
        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.category_name);
            availability = itemView.findViewById(R.id.category_availability);
            description = itemView.findViewById(R.id.category_description);
            productCount = itemView.findViewById(R.id.category_product_count);
            productsPreview = itemView.findViewById(R.id.category_products_preview);
            edit = itemView.findViewById(R.id.edit_category);
            delete = itemView.findViewById(R.id.delete_category);
        }
    }
}
