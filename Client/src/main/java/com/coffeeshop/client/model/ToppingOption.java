package com.coffeeshop.client.model;

import android.content.Context;

public final class ToppingOption {
    public final String id;
    public final int nameRes;
    public final String name;
    public final int price;

    public ToppingOption(String id, int nameRes, int price) {
        this.id = id;
        this.nameRes = nameRes;
        this.name = null;
        this.price = price;
    }

    public ToppingOption(String id, String name, int price) {
        this.id = id;
        this.nameRes = 0;
        this.name = name;
        this.price = price;
    }

    public String displayName(Context context) {
        if (name != null && !name.trim().isEmpty()) return name.trim();
        return nameRes != 0 && context != null ? context.getString(nameRes) : "";
    }
}
