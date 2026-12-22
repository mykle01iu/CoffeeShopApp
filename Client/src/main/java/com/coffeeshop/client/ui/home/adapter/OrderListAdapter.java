package com.coffeeshop.client.ui.home.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.MenuCategory;
import com.coffeeshop.client.ui.home.OrderMenuCatalog;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** RecyclerView adapter nhiều viewType cho 8 nhóm món + header + footer trên màn Đặt hàng. */
public class OrderListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_TOPPING_HEADER = 1;
    public static final int TYPE_DRINK = 2;
    public static final int TYPE_TOPPING = 3;
    public static final int TYPE_FOOTER = 4;

    public interface Listener {
        void onEntryClick(OrderMenuCatalog.OrderEntry entry);
        void onEntryAddClick(OrderMenuCatalog.OrderEntry entry);
    }

    public static final class Row {
        public final int type;
        public final MenuCategory category;
        public final String categoryTitle;
        public final int headerImageRes;
        public final OrderMenuCatalog.OrderEntry entry;

        private Row(int type, MenuCategory category, String categoryTitle, int headerImageRes,
                    OrderMenuCatalog.OrderEntry entry) {
            this.type = type;
            this.category = category;
            this.categoryTitle = categoryTitle;
            this.headerImageRes = headerImageRes;
            this.entry = entry;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Map<MenuCategory, Integer> headerPositions = new EnumMap<>(MenuCategory.class);
    private final Listener listener;

    public OrderListAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitEntries(List<OrderMenuCatalog.OrderEntry> entries) {
        rows.clear();
        headerPositions.clear();
        String currentKey = null;
        for (OrderMenuCatalog.OrderEntry e : entries) {
            String key = e.categoryKey != null && !e.categoryKey.isEmpty()
                    ? e.categoryKey
                    : (e.category != null ? e.category.apiKey : "");
            if (!key.equals(currentKey)) {
                currentKey = key;
                if (e.category != null) {
                    headerPositions.put(e.category, rows.size());
                }
                String title = e.categoryName != null && !e.categoryName.isEmpty()
                        ? e.categoryName
                        : (e.category != null ? e.category.displayName : key);
                int headerImg = e.category != null ? e.category.headerImageRes : 0;
                boolean isToppingCat = e.isTopping || e.category == MenuCategory.TOPPING || "topping".equalsIgnoreCase(key);
                rows.add(new Row(isToppingCat ? TYPE_TOPPING_HEADER : TYPE_HEADER, e.category, title, headerImg, null));
            }
            rows.add(new Row(e.isTopping ? TYPE_TOPPING : TYPE_DRINK, e.category, e.categoryName, 0, e));
        }
        if (!rows.isEmpty()) {
            rows.add(new Row(TYPE_FOOTER, null, "", 0, null));
        }
        notifyDataSetChanged();
    }

    public int getHeaderPosition(MenuCategory cat) {
        Integer pos = headerPositions.get(cat);
        return pos == null ? -1 : pos;
    }

    public MenuCategory getCategoryAt(int position) {
        if (position < 0 || position >= rows.size()) return null;
        return rows.get(position).category;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(inf.inflate(R.layout.item_order_header, parent, false));
        }
        if (viewType == TYPE_TOPPING_HEADER) {
            return new SimpleHolder(inf.inflate(R.layout.item_order_topping_header, parent, false));
        }
        if (viewType == TYPE_TOPPING) {
            return new ToppingHolder(inf.inflate(R.layout.item_order_topping, parent, false));
        }
        if (viewType == TYPE_FOOTER) {
            return new SimpleHolder(inf.inflate(R.layout.item_order_footer_space, parent, false));
        }
        return new DrinkHolder(inf.inflate(R.layout.item_order_drink, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        Context ctx = holder.itemView.getContext();
        if (holder instanceof HeaderHolder) {
            HeaderHolder h = (HeaderHolder) holder;
            h.title.setText(row.categoryTitle);
            h.title.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            if (row.headerImageRes != 0) {
                h.bg.setImageResource(row.headerImageRes);
            } else {
                h.bg.setImageResource(R.color.mm_home_placeholder);
            }
        } else if (holder instanceof DrinkHolder) {
            DrinkHolder h = (DrinkHolder) holder;
            OrderMenuCatalog.OrderEntry e = row.entry;
            bindEntryImage(h.image, e.imageUrl, e.imageRes);
            h.name.setText(e.name);
            h.name.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            h.english.setText(e.englishName);
            h.english.setVisibility(e.englishName == null || e.englishName.isEmpty() ? View.GONE : View.VISIBLE);
            h.ingredients.setText(e.ingredients);
            h.ingredients.setVisibility(e.ingredients == null || e.ingredients.isEmpty() ? View.GONE : View.VISIBLE);
            h.price.setText(OrderMenuCatalog.formatDrinkPriceLine(e.priceM, e.priceL, e.singleSizeLabel));
            h.price.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            h.itemView.setOnClickListener(v -> { if (listener != null) listener.onEntryClick(e); });
            h.addBtn.setOnClickListener(v -> { if (listener != null) listener.onEntryAddClick(e); });
        } else if (holder instanceof ToppingHolder) {
            ToppingHolder h = (ToppingHolder) holder;
            OrderMenuCatalog.OrderEntry e = row.entry;
            bindEntryImage(h.image, e.imageUrl, e.imageRes);
            h.name.setText(e.name);
            h.name.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            h.english.setText(e.englishName);
            h.english.setVisibility(e.englishName == null || e.englishName.isEmpty() ? View.GONE : View.VISIBLE);
            h.price.setText(OrderMenuCatalog.formatPrice(e.priceM));
            h.price.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            h.itemView.setOnClickListener(v -> { if (listener != null) listener.onEntryClick(e); });
            h.addBtn.setOnClickListener(v -> { if (listener != null) listener.onEntryAddClick(e); });
        }
    }

    private static void bindEntryImage(ImageView image, String imageUrl, int imageRes) {
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            com.bumptech.glide.Glide.with(image)
                    .load(imageUrl.trim())
                    .centerCrop()
                    .into(image);
        } else {
            com.bumptech.glide.Glide.with(image).clear(image);
            if (imageRes != 0) {
                image.setImageResource(imageRes);
            } else {
                image.setImageDrawable(null);
            }
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static final class HeaderHolder extends RecyclerView.ViewHolder {
        final ImageView bg;
        final TextView title;

        HeaderHolder(@NonNull View v) {
            super(v);
            bg = v.findViewById(R.id.orderHeaderBg);
            title = v.findViewById(R.id.orderHeaderTitle);
        }
    }

    static final class DrinkHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, english, ingredients, price, addBtn;

        DrinkHolder(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.orderDrinkImage);
            name = v.findViewById(R.id.orderDrinkName);
            english = v.findViewById(R.id.orderDrinkEnglish);
            ingredients = v.findViewById(R.id.orderDrinkIngredients);
            price = v.findViewById(R.id.orderDrinkPrice);
            addBtn = v.findViewById(R.id.orderDrinkAddBtn);
        }
    }

    static final class ToppingHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, english, price, addBtn;

        ToppingHolder(@NonNull View v) {
            super(v);
            image = v.findViewById(R.id.orderToppingImage);
            name = v.findViewById(R.id.orderToppingName);
            english = v.findViewById(R.id.orderToppingEnglish);
            price = v.findViewById(R.id.orderToppingPrice);
            addBtn = v.findViewById(R.id.orderToppingAddBtn);
        }
    }

    static final class SimpleHolder extends RecyclerView.ViewHolder {
        SimpleHolder(@NonNull View v) { super(v); }
    }
}
