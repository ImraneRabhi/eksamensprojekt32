package com.example.examensprojekt32.model;

public enum BookingStatus {

    PENDING("Afventer betaling"),
    CONFIRMED("Bekræftet"),
    CANCELLED("Aflyst"),
    COMPLETED("Gennemført"),
    NO_SHOW("Udeblevet");

    private final String displayName;

    BookingStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}