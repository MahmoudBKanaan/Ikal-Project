package com.ikal.ops.common.search;

/**
 * Reusable Arabic search normalization (SKB §8.6).
 *
 * <p><strong>Add reusable Arabic search normalization service.</strong>
 *
 * <p>Contract:
 *
 * <ul>
 *   <li>Store <strong>original</strong> text exactly as entered (display fields).
 *   <li>Store <strong>normalized_search_text</strong> separately for indexes/queries.
 *   <li>Normalize Arabic variants for <strong>search only</strong>, never for display.
 *   <li><strong>Add normalized search columns where SKB v3 requires Arabic search</strong>
 *       (Flyway V37: brands, app_users).
 * </ul>
 */
public interface ArabicSearchNormalizationService {

    /**
     * Produces a normalized search key from original text (names, menu items, content, etc.).
     *
     * <p>Does not modify the input string object; returns a new normalized form. {@code null}
     * input yields {@code null}. Blank input yields empty string after trim rules.
     */
    String normalizeForSearch(String original);

    /**
     * Produces a normalized token for phone / order-number style search (digit-focused).
     *
     * <p>Applies the same Arabic letter/diacritic rules as {@link #normalizeForSearch(String)},
     * then maps Arabic-Indic and Extended Arabic-Indic digits to Western digits so {@code ٥٥}
     * matches {@code 55}.
     */
    String normalizeForPhoneOrOrderSearch(String original);

    /**
     * Whether {@code query} matches {@code candidate} after both are normalized for general search.
     * Null-safe: both null → true; one null → false.
     */
    boolean matchesNormalized(String query, String candidate);
}
