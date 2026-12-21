package com.insurance.application.enums;

/** The types of insurance the company provides. Only vehicle policies are tied to vehicles. */
public enum InsuranceCategory {
    VEHICLE("Vehicle", "bi-car-front", true),
    HEALTH("Health", "bi-heart-pulse", false),
    LIFE("Life", "bi-person-hearts", false),
    HOME("Home", "bi-house-heart", false),
    TRAVEL("Travel", "bi-airplane", false);

    private final String label;
    private final String icon;
    private final boolean requiresVehicle;

    InsuranceCategory(String label, String icon, boolean requiresVehicle) {
        this.label = label;
        this.icon = icon;
        this.requiresVehicle = requiresVehicle;
    }

    public String getLabel() { return label; }

    public String getIcon() { return icon; }

    public boolean isRequiresVehicle() { return requiresVehicle; }
}
