/**
 * Shared search helpers for the Ikal backend (SKB §8.6 Arabic Search).
 *
 * <p><strong>Add reusable Arabic search normalization service.</strong>
 *
 * <p><strong>Add reusable phone/order number normalization service.</strong>
 *
 * <p><strong>Add normalized search columns where SKB v3 requires Arabic search</strong> — DB column
 * {@code normalized_search_text} / {@code normalized_phone_search_text} (V37); values produced by
 * {@link com.ikal.ops.common.search.ArabicSearchNormalizer}.
 *
 * <p>Owns:
 *
 * <ul>
 *   <li>{@link com.ikal.ops.common.search.ArabicSearchNormalizer} — pure normalization rules
 *   <li>{@link com.ikal.ops.common.search.ArabicSearchNormalizationService} — bilingual text
 *       search keys
 *   <li>{@link com.ikal.ops.common.search.PhoneOrderNumberNormalizationService} — phone and order
 *       token keys (Arabic/Western digits, Saudi mobile forms)
 * </ul>
 */
package com.ikal.ops.common.search;
