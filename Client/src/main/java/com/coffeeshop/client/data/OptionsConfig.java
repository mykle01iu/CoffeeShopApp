package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.remote.dto.ProductDto;
import com.coffeeshop.client.model.IceLevel;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.model.Size;
import com.coffeeshop.client.model.SugarLevel;
import com.coffeeshop.client.model.Topping;
import com.coffeeshop.client.model.ToppingOption;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Cấu hình tuỳ chọn món (size, đường, đá, topping) đọc từ dữ liệu Backend qua CatalogStore. */
public final class OptionsConfig {
    public final boolean size;
    public final boolean sugar;
    public final boolean ice;
    public final boolean warm;
    public final List<ToppingOption> toppings;

    private OptionsConfig(boolean size, boolean sugar, boolean ice, boolean warm,
                          List<ToppingOption> toppings) {
        this.size = size;
        this.sugar = sugar;
        this.ice = ice;
        this.warm = warm;
        this.toppings = Collections.unmodifiableList(toppings);
    }

    public boolean hasOptions() {
        return size || sugar || ice || warm || !toppings.isEmpty();
    }

    public SelectedOptions defaults(Context context) {
        return new SelectedOptions(size ? Size.M : null,
                sugar ? SugarLevel.HUNDRED : null,
                ice ? IceLevel.NORMAL : null,
                Collections.emptyList(), false, "");
    }

    public static OptionsConfig forProduct(Product product) {
        if (product == null) {
            return new OptionsConfig(false, false, false, false, Collections.emptyList());
        }
        String category = normalize(product.category);
        String name = normalize(product.name);
        ProductDto dto = CatalogStore.dtoOf(product.id);

        if (dto != null) {
            boolean hasSize = dto.sizes != null && !dto.sizes.isEmpty();
            boolean supportsToppings = dto.customizationOptions == null
                    || dto.customizationOptions.supportsToppings == null
                    || Boolean.TRUE.equals(dto.customizationOptions.supportsToppings);
            List<ToppingOption> toppings = new ArrayList<>();
            if (supportsToppings && dto.toppings != null) {
                for (ProductDto.ToppingDto dt : dto.toppings) {
                    if (dt != null && dt.id != null && dt.id > 0 && dt.name != null && !dt.name.trim().isEmpty()) {
                        int price = dt.price != null ? dt.price.intValue() : 0;
                        toppings.add(new ToppingOption(String.valueOf(dt.id), dt.name.trim(), price));
                    }
                }
            }
            boolean hasSugar = dto.customizationOptions != null && dto.customizationOptions.sugarPercentages != null
                    ? !dto.customizationOptions.sugarPercentages.isEmpty()
                    : !containsAny(category, "banh", "cake", "pastry", "topping");
            boolean hasIce = dto.customizationOptions != null && dto.customizationOptions.iceLevels != null
                    ? !dto.customizationOptions.iceLevels.isEmpty()
                    : !containsAny(category, "banh", "cake", "pastry", "topping", "da xay", "sinh to", "smoothie", "frappe");
            boolean hasWarm = dto.customizationOptions != null && dto.customizationOptions.temperatures != null
                    ? !dto.customizationOptions.temperatures.isEmpty()
                    : name.contains("croissant");
            return new OptionsConfig(hasSize, hasSugar, hasIce, hasWarm, toppings);
        }

        boolean cake = containsAny(category, "banh", "cake", "pastry");
        boolean croissant = name.contains("croissant");
        if (cake && !croissant) {
            return new OptionsConfig(false, false, false, false, Collections.emptyList());
        }
        if (croissant) {
            return new OptionsConfig(false, false, false, true, Collections.emptyList());
        }
        boolean frozen = containsAny(category, "da xay", "sinh to", "smoothie", "frappe");
        return new OptionsConfig(true, true, !frozen, false, Collections.emptyList());
    }

    public static String displayCategory(Context context, Product product) {
        if (product != null && product.category != null && !product.category.isEmpty()) {
            return product.category;
        }
        return context.getString(R.string.options_other);
    }

    public static List<Topping> toppings(Product product, Set<String> selectedIds, Context context) {
        if (product == null || selectedIds == null || selectedIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Topping> result = new ArrayList<>();
        for (ToppingOption option : forProduct(product).toppings) {
            if (selectedIds.contains(option.id)) {
                result.add(new Topping(option.id, option.displayName(context), option.price));
            }
        }
        return result;
    }

    private static boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) {
            if (value.contains(candidate)) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        String decomposed = Normalizer.normalize(value == null ? "" : value.toLowerCase(Locale.ROOT),
                Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").replace('\u0111', 'd').trim();
    }
}
