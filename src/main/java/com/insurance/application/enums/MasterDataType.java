package com.insurance.application.enums;

/** The kinds of master data an administrator can bulk load. Order matters: products, customers, vehicles, then policies. */
public enum MasterDataType {
    PRODUCTS, CUSTOMERS, VEHICLES, POLICIES;

    public String slug() {
        return name().toLowerCase();
    }

    public static MasterDataType fromSlug(String slug) {
        for (MasterDataType t : values()) {
            if (t.slug().equalsIgnoreCase(slug)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown master data type");
    }
}
