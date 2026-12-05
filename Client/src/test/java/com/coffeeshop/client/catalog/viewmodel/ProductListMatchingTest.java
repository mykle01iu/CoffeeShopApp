package com.coffeeshop.client.catalog.viewmodel;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.coffeeshop.client.catalog.model.Product;
import org.junit.Test;

public final class ProductListMatchingTest {
    @Test
    public void queryMatchesVietnameseNameWithoutDiacritics() {
        assertTrue(ProductListViewModel.matchesQuery("Trà đào cam sả", "tra dao"));
    }

    @Test
    public void queryIgnoresCaseAndMatchesAccentedCoffee() {
        assertTrue(ProductListViewModel.matchesQuery("Cà phê sữa đá", "CÀ PHÊ"));
    }

    @Test
    public void selectedCategoryIncludesOnlyProductsInThatCategory() {
        Product coffee = product("Cà phê sữa đá", "Cà phê");
        Product tea = product("Trà đào cam sả", "Trà");

        assertTrue(ProductListViewModel.matchesProduct(coffee, "", "Cà phê"));
        assertFalse(ProductListViewModel.matchesProduct(tea, "", "Cà phê"));
    }

    @Test
    public void emptyQueryAndAllCategoryIncludeEveryProduct() {
        assertTrue(ProductListViewModel.matchesProduct(
                product("Cà phê sữa đá", "Cà phê"), "", "Tất cả"));
        assertTrue(ProductListViewModel.matchesProduct(
                product("Trà đào cam sả", "Trà"), "", "Tất cả"));
    }

    private static Product product(String name, String category) {
        return new Product(1, name, category, 35000, 0, 0, "", 0);
    }
}
