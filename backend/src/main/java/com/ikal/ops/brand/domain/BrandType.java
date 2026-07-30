package com.ikal.ops.brand.domain;

public enum BrandType {
    DRIVE_THROUGH_CAFE,
    TRADITIONAL_KITCHEN,
    CASUAL_FAST_FOOD,
    ONLINE_ORDERING_RESTAURANT,
    GENERAL_RESTAURANT,

    /** Legacy broad category retained for existing database records. */
    RESTAURANT,

    /** Legacy deployment-model category retained for existing database records. */
    CLOUD
}
