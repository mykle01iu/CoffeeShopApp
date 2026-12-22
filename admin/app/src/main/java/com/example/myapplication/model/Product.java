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
    public final List<SizeOption> sizes;

    public Product(int id, int categoryId, String name, double price, String description, String imageUri) {
        this(id, categoryId, "", name, price, description, imageUri, true, null);
    }

    public Product(int id, String categoryCode, String name, double price, String description,
                   String imageUrl, boolean available) {
        this(id, -1, categoryCode, name, price, description, imageUrl, available, null);
    }

    public Product(int id, String categoryCode, String name, double price, String description,
                   String imageUrl, boolean available, List<SizeOption> sizes) {
        this(id, -1, categoryCode, name, price, description, imageUrl, available, sizes);
    }

    private Product(int id, int categoryId, String categoryCode, String name, double price,
                    String description, String imageUri, boolean available, List<SizeOption> sizes) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryCode = categoryCode == null ? "" : categoryCode;
        this.name = name;
        this.price = price;
        this.description = description == null ? "" : description;
        this.imageUri = imageUri;
        this.available = available;
        this.sizes = sizes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(sizes));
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
        SizeOption sizeXL = findSize("XL");
        StringBuilder summary = new StringBuilder("M: ")
                .append(nf.format(Math.round(price + (sizeM != null ? sizeM.priceAddition : 0))))
                .append("đ");
        if (sizeL != null) {
            summary.append("\nL: ").append(nf.format(Math.round(price + sizeL.priceAddition))).append("đ");
        }
        if (sizeXL != null) {
            summary.append("\nXL: ").append(nf.format(Math.round(price + sizeXL.priceAddition))).append("đ");
        }
        return summary.toString();
    }
}
