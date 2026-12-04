package com.coffeeshop.client.ui.common;

import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;

/** Tải ảnh sản phẩm có cache và thu nhỏ theo kích thước ImageView. */
public final class ImageLoader {
    private ImageLoader() { }

    public static void load(ImageView view, Product product) {
        Object source = R.drawable.logo_moc_mien_icon;
        if (product != null && product.imageRes != 0 && product.imageRes != R.drawable.logo_moc_mien_icon) {
            source = product.imageRes;
        } else if (product != null && product.imageUrl != null && !product.imageUrl.trim().isEmpty()) {
            source = product.imageUrl.trim();
        }
        Glide.with(view).load(source).placeholder(R.drawable.logo_moc_mien_icon)
                .error(R.drawable.logo_moc_mien_icon).centerCrop()
                .transition(DrawableTransitionOptions.withCrossFade(150)).into(view);
    }

    public static void load(ImageView view, com.coffeeshop.client.model.Product product) {
        Product catalogProduct = null;
        if (product != null) {
            try {
                int id = Integer.parseInt(product.getId());
                for (Product candidate : com.coffeeshop.client.catalog.data.CatalogStore.getProducts()) {
                    if (candidate.id == id) { catalogProduct = candidate; break; }
                }
            } catch (NumberFormatException ignored) { }
        }
        if (catalogProduct != null) {
            load(view, catalogProduct);
        } else {
            Glide.with(view).load(product == null ? R.drawable.logo_moc_mien_icon : product.getImageRes())
                    .placeholder(R.drawable.logo_moc_mien_icon).error(R.drawable.logo_moc_mien_icon)
                    .centerCrop().transition(DrawableTransitionOptions.withCrossFade(150)).into(view);
        }
    }

    public static void load(ImageView view, int productId, int fallbackImageRes) {
        for (Product product : com.coffeeshop.client.catalog.data.CatalogStore.getProducts()) {
            if (product.id == productId) { load(view, product); return; }
        }
        Glide.with(view).load(fallbackImageRes == 0 ? R.drawable.logo_moc_mien_icon : fallbackImageRes)
                .placeholder(R.drawable.logo_moc_mien_icon).error(R.drawable.logo_moc_mien_icon)
                .centerCrop().transition(DrawableTransitionOptions.withCrossFade(150)).into(view);
    }
}
