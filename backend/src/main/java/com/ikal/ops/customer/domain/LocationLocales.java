package com.ikal.ops.customer.domain;

/** Locale matching for bilingual National Address catalogue rows. */
public final class LocationLocales {
    private LocationLocales() {
    }

    public static boolean isArabic(String locale) {
        return locale != null && locale.toLowerCase().startsWith("ar");
    }
}
