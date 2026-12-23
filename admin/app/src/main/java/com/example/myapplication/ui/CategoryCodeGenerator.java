package com.example.myapplication.ui;

import com.example.myapplication.model.Category;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Creates stable backend category codes without asking the admin to enter one. */
final class CategoryCodeGenerator {
    private CategoryCodeGenerator() { }

    static String uniqueCode(String name, List<Category> categories) {
        String source = name == null ? "" : name.trim().replace('đ', 'd').replace('Đ', 'D');
        String normalized = Normalizer.normalize(source, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (normalized.isEmpty()) normalized = "CATEGORY";
        if (normalized.length() > 42) normalized = normalized.substring(0, 42).replaceAll("_+$", "");

        String candidate = normalized;
        int suffix = 2;
        while (exists(candidate, categories)) {
            String tail = "_" + suffix++;
            candidate = normalized.substring(0, Math.min(normalized.length(), 50 - tail.length())) + tail;
        }
        return candidate;
    }

    static boolean isToppingCategory(String code, List<Category> categories) {
        String normalizedCode = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (normalizedCode.contains("TOPPING")) return true;
        if (categories == null) return false;
        for (Category category : categories) {
            if (category == null || category.code == null
                    || !category.code.equalsIgnoreCase(normalizedCode)) continue;
            return category.name != null
                    && category.name.toLowerCase(Locale.ROOT).contains("topping");
        }
        return false;
    }

    private static boolean exists(String code, List<Category> categories) {
        if (categories == null) return false;
        for (Category category : categories) {
            if (category != null && category.code != null && category.code.equalsIgnoreCase(code)) return true;
        }
        return false;
    }
}
