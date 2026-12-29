package com.example.myapplication.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
        holder.availability.setText(category.available ? "Đang kinh doanh" : "Tạm ngừng");
        holder.availability.setTextColor(category.available
                ? Color.rgb(39, 112, 65) : Color.rgb(160, 54, 48));
        holder.availability.setBackground(OrderUi.shape(
                category.available ? Color.rgb(220, 244, 228) : Color.rgb(252, 226, 224),
                OrderUi.dp(holder.itemView.getContext(), 12)));

        String desc = category.description == null ? "" : category.description.trim();
        holder.description.setText(desc.isEmpty() ? "Chưa có mô tả cho danh mục này" : desc);

        List<Product> products = productsByCategory.get(category.code.toUpperCase(Locale.ROOT));
        int count = products == null ? 0 : products.size();
        holder.productCount.setText(category.code + "  ·  " + count + " sản phẩm");

        holder.productsPreview.removeAllViews();
        if (products != null && !products.isEmpty()) {
            holder.productsPreview.setVisibility(View.VISIBLE);
            holder.productsPreview.setPadding(
                    OrderUi.dp(holder.itemView.getContext(), 12),
                    OrderUi.dp(holder.itemView.getContext(), 8),
                    OrderUi.dp(holder.itemView.getContext(), 12),
                    OrderUi.dp(holder.itemView.getContext(), 8));
            holder.productsPreview.setBackground(OrderUi.shape(
                    Color.rgb(250, 246, 242),
                    OrderUi.dp(holder.itemView.getContext(), 12)));

            int shown = Math.min(3, products.size());
            NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
            for (int i = 0; i < shown; i++) {
                Product product = products.get(i);
                LinearLayout row = OrderUi.row(holder.itemView.getContext());
                if (i > 0) {
                    LinearLayout.LayoutParams p = OrderUi.params(-1, -2);
                    p.topMargin = OrderUi.dp(holder.itemView.getContext(), 4);
                    row.setLayoutParams(p);
                }
                TextView pName = OrderUi.text(holder.itemView.getContext(), "• " + product.name,
                        13, OrderUi.INK, false);
                pName.setMaxLines(1);
                pName.setEllipsize(android.text.TextUtils.TruncateAt.END);
                row.addView(pName, new LinearLayout.LayoutParams(0, -2, 1f));

                TextView pPrice = OrderUi.text(holder.itemView.getContext(),
                        nf.format(product.price) + " đ", 12, OrderUi.COFFEE, true);
                row.addView(pPrice);
                holder.productsPreview.addView(row);
            }
            if (products.size() > shown) {
                TextView more = OrderUi.text(holder.itemView.getContext(),
                        "+" + (products.size() - shown) + " món khác", 11, OrderUi.MUTED, false);
                LinearLayout.LayoutParams moreParams = OrderUi.params(-1, -2);
                moreParams.topMargin = OrderUi.dp(holder.itemView.getContext(), 4);
                holder.productsPreview.addView(more, moreParams);
            }
        } else {
            holder.productsPreview.setVisibility(View.GONE);
        }

        holder.open.setBackground(OrderUi.shape(Color.rgb(243, 237, 231),
                OrderUi.dp(holder.itemView.getContext(), 12)));
        holder.edit.setBackground(OrderUi.shape(Color.rgb(247, 232, 216),
                OrderUi.dp(holder.itemView.getContext(), 12)));
        holder.delete.setBackground(OrderUi.shape(Color.rgb(252, 226, 224),
                OrderUi.dp(holder.itemView.getContext(), 12)));

        UiMotion.attachPressFeedback(holder.open, 0.94f);
        UiMotion.attachPressFeedback(holder.edit, 0.94f);
        UiMotion.attachPressFeedback(holder.delete, 0.94f);
        UiMotion.attachPressFeedback(holder.itemView, 0.98f);
        holder.open.setOnClickListener(v -> listener.onOpen(category));
        holder.edit.setOnClickListener(v -> listener.onEdit(category));
        holder.delete.setOnClickListener(v -> listener.onDelete(category));
        holder.itemView.setOnClickListener(v -> listener.onOpen(category));
    }

    @Override public int getItemCount() { return categories.size(); }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final TextView name, availability, description, productCount, open, edit, delete;
        final LinearLayout productsPreview;
        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.category_name);
            availability = itemView.findViewById(R.id.category_availability);
            description = itemView.findViewById(R.id.category_description);
            productCount = itemView.findViewById(R.id.category_product_count);
            productsPreview = itemView.findViewById(R.id.category_products_preview);
            open = itemView.findViewById(R.id.open_category);
            edit = itemView.findViewById(R.id.edit_category);
            delete = itemView.findViewById(R.id.delete_category);
        }
    }
}
