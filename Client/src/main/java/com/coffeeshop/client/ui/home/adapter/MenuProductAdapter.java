package com.coffeeshop.client.ui.home.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.ui.common.ImageLoader;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.home.DrinkProduct;

public final class MenuProductAdapter extends ListAdapter<DrinkProduct, MenuProductAdapter.Holder> {
    public interface Actions { boolean isFavorite(DrinkProduct p); void onOpen(DrinkProduct p); void onProductClick(DrinkProduct p); void onFavorite(DrinkProduct p); }
    private final Actions actions;
    public MenuProductAdapter(Actions actions) { super(DIFF); this.actions = actions; }
    private static final DiffUtil.ItemCallback<DrinkProduct> DIFF = new DiffUtil.ItemCallback<DrinkProduct>() {
        @Override public boolean areItemsTheSame(@NonNull DrinkProduct a, @NonNull DrinkProduct b) { return a.id.equals(b.id); }
        @Override public boolean areContentsTheSame(@NonNull DrinkProduct a, @NonNull DrinkProduct b) {
            return a.name.equals(b.name) && a.priceVnd == b.priceVnd && a.description.equals(b.description) && a.rating == b.rating;
        }
    };
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_drink, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        DrinkProduct item = getItem(position);
        Product product = null;
        for (Product candidate : CatalogStore.getProducts()) if (String.valueOf(candidate.id).equals(item.id)) { product = candidate; break; }
        if (product != null) ImageLoader.load(h.image, product); else h.image.setImageResource(item.imageRes);
        h.image.setContentDescription(item.name);
        h.name.setText(item.name);
        h.description.setText(item.description);
        h.rating.setVisibility(item.rating > 0 ? View.VISIBLE : View.GONE);
        if (item.rating > 0) h.rating.setText(h.itemView.getContext().getString(R.string.home_rating_format, item.rating));
        int price = product == null ? item.priceVnd : product.price;
        h.price.setText(MoneyFormat.format(h.itemView.getContext(), price));
        boolean favorite = actions.isFavorite(item);
        h.favorite.setImageResource(favorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_border);
        h.favorite.setOnClickListener(v -> actions.onFavorite(item));
        h.add.setOnClickListener(v -> actions.onOpen(item));
        h.itemView.setOnClickListener(v -> actions.onProductClick(item));
    }
    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView image; final TextView rating, name, description, price, add; final ImageButton favorite;
        Holder(View v) { super(v); image=v.findViewById(R.id.drinkImage); rating=v.findViewById(R.id.drinkRating); name=v.findViewById(R.id.drinkName); description=v.findViewById(R.id.drinkDescription); price=v.findViewById(R.id.drinkPrice); favorite=v.findViewById(R.id.favoriteDrinkButton); add=v.findViewById(R.id.addDrinkButton); }
    }
}
