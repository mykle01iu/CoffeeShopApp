// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
package com.coffeeshop.client.data;

import android.content.Context;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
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
        int id = product.id;
        String category = normalize(product.category);
        String name = normalize(product.name);
        boolean remote = CatalogStore.isLoaded();

        // API products use database IDs. Classify them by category name instead.
        boolean cake = containsAny(category, "banh", "cake", "pastry");
        boolean croissant = name.contains("croissant");
        if (!remote) {
            cake = cake || id == 13 || id == 15;
            croissant = croissant || id == 14;
        }
        if (cake && !croissant) return new OptionsConfig(false, false, false, false,
                new ArrayList<>());
        if (croissant) return new OptionsConfig(false, false, false, true,
                new ArrayList<>());

        boolean coffee = containsAny(category, "ca phe", "coffee");
        boolean tea = !coffee && containsAny(category, "tra", "tea");
        boolean frozen = !coffee && !tea
                && containsAny(category, "da xay", "sinh to", "smoothie", "frappe");
        boolean other = !coffee && !tea && !frozen
                && containsAny(category, "khac", "other", "misc");

        if (!remote) {
            coffee = coffee || (id >= 1 && id <= 3);
            tea = !coffee && (tea || (id >= 4 && id <= 10));
            frozen = !coffee && !tea && (frozen || id == 11);
            other = !coffee && !tea && !frozen && (other || id == 12);
        }

        List<ToppingOption> toppings = new ArrayList<>();
        toppings.add(new ToppingOption("cascara_jelly", R.string.mm_topping_cascara, 15000));
        toppings.add(new ToppingOption("oolong_boba", R.string.mm_topping_oolong, 10000));
        toppings.add(new ToppingOption("rice_boba", R.string.mm_topping_rice, 10000));
        toppings.add(new ToppingOption("vanilla_pearl", R.string.mm_topping_vanilla, 10000));
        return new OptionsConfig(true, true, !frozen, false, toppings);
    }

    public static String displayCategory(Context context, Product product) {
        if (CatalogStore.isLoaded() && product.category != null && !product.category.isEmpty()) {
            return product.category;
        }
        int id = product.id;
        if (id <= 3) return context.getString(R.string.category_coffee_catalog);
        if (id <= 10) return context.getString(R.string.category_tea_catalog);
        if (id == 11) return context.getString(R.string.options_frozen);
        if (id == 12) return context.getString(R.string.options_other);
        return context.getString(R.string.options_cake);
    }

    public static List<Topping> toppings(Product product, Set<String> selectedIds, Context context) {
        List<Topping> result = new ArrayList<>();
        for (ToppingOption option : forProduct(product).toppings) {
            if (selectedIds.contains(option.id)) {
                result.add(new Topping(option.id, context.getString(option.nameRes), option.price));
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
