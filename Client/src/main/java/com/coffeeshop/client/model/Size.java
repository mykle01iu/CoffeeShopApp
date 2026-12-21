package com.coffeeshop.client.model;
public enum Size {
    M("M","480ml",0), L("L","600ml",10000);
    public final String label, volume; public final int priceDelta;
    Size(String label,String volume,int priceDelta){this.label=label;this.volume=volume;this.priceDelta=priceDelta;}
    public static Size fromName(String name) { return "L".equalsIgnoreCase(name) ? L : M; }
}
