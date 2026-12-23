package com.example.myapplication.model;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class Product {
    public static final class SizeOption {
        public final long id;
        public final String size;
        public final double priceAddition;

        public SizeOption(long id, String size, double priceAddition) {
            this.id = id;
            this.size = size == null ? "" : size;
            this.priceAddition = priceAddition;
        }
    }

    public final int id;
    public final int categoryId;
    public final String categoryCode;
    public String name;
    public double price;
    public String description;
    public String imageUri;
    public boolean available;
    public boolean supportsSugar;
    public boolean supportsIce;
    public boolean supportsTemperature;
    public final List<SizeOption> sizes;
    public final List<ToppingOption> toppings;

    public static final class ToppingOption {
        public final long id;
        public final String name;
        public final double price;
        public ToppingOption(long id, String name, double price) {
            this.id = id;
            this.name = name == null ? "" : name;
            this.price = price;
        }
    }

    public Product(int id, int categoryId, String name, double price, String description, String imageUri) {
        this(id, categoryId, "", name, price, description, imageUri, true, null, null, false, false, false);
    }

    public Product(int id, String categoryCode, String name, double price, String description,
                   String imageUrl, boolean available) {
        this(id, -1, categoryCode, name, price, description, imageUrl, available, null, null, false, false, false);
    }

    public Product(int id, String categoryCode, String name, double price, String description,
                   String imageUrl, boolean available, List<SizeOption> sizes) {
        this(id, -1, categoryCode, name, price, description, imageUrl, available, sizes, null, false, false, false);
    }

    public Product(int id, String categoryCode, String name, double price, String description,
                   String imageUrl, boolean available, List<SizeOption> sizes,
                   List<ToppingOption> toppings, boolean supportsSugar, boolean supportsIce,
                   boolean supportsTemperature) {
        this(id, -1, categoryCode, name, price, description, imageUrl, available, sizes,
                toppings, supportsSugar, supportsIce, supportsTemperature);
    }

    private Product(int id, int categoryId, String categoryCode, String name, double price,
                    String description, String imageUri, boolean available, List<SizeOption> sizes,
                    List<ToppingOption> toppings, boolean supportsSugar, boolean supportsIce,
                    boolean supportsTemperature) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryCode = categoryCode == null ? "" : categoryCode;
        this.name = name;
        this.price = price;
        this.description = description == null ? "" : description;
        this.imageUri = imageUri;
        this.available = available;
        this.supportsSugar = supportsSugar;
        this.supportsIce = supportsIce;
        this.supportsTemperature = supportsTemperature;
        this.sizes = sizes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(sizes));
        this.toppings = toppings == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(toppings));
    }

    public SizeOption findSize(String sizeCode) {
        if (sizeCode == null) return null;
        for (SizeOption option : sizes) {
            if (sizeCode.equalsIgnoreCase(option.size)) return option;
        }
        return null;
    }

    public String formatPriceSummary() {
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        SizeOption sizeM = findSize("M");
        SizeOption sizeL = findSize("L");
        boolean singlePrice = categoryCode != null
                && categoryCode.toUpperCase(Locale.ROOT).contains("TOPPING");
        if (singlePrice) return nf.format(Math.round(price)) + "đ";
        StringBuilder summary = new StringBuilder("M: ")
                .append(nf.format(Math.round(price + (sizeM != null ? sizeM.priceAddition : 0))))
                .append("đ");
        if (sizeL != null) {
            summary.append("\nL: ").append(nf.format(Math.round(price + sizeL.priceAddition))).append("đ");
        }
        return summary.toString();
    }
}
