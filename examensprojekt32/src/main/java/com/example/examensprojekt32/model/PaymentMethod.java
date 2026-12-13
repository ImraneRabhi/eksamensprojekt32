package com.example.examensprojekt32.model;

public enum PaymentMethod {

    CARD("Kort"),
    MOBILEPAY("MobilePay");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}