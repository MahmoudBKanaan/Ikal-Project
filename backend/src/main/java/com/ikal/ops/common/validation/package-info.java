/**
 * Shared request validation helpers for the Ikal backend (SKB §8.7, §9.5).
 *
 * <p><strong>Add validation against control characters in request text fields where
 * appropriate.</strong>
 *
 * <p><strong>Add reusable Arabic-safe string validation utilities.</strong>
 *
 * <p><strong>Add reusable Unicode code-point length validator.</strong>
 *
 * <p><strong>Add reusable whitespace normalization utility.</strong>
 *
 * <p><strong>Add reusable dangerous HTML/script detection utility.</strong>
 *
 * <p><strong>Add reusable rich-text sanitizer for trusted CMS fields.</strong>
 *
 * <p><strong>Add maximum page-size enforcement.</strong> ({@link
 * com.ikal.ops.common.validation.MaxPageSize})
 *
 * <p><strong>Add money value validation utilities.</strong> ({@link
 * com.ikal.ops.common.validation.ValidMoney})
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong> ({@link
 * com.ikal.ops.common.validation.ValidCurrency})
 *
 * <p>Owns:
 *
 * <ul>
 *   <li>{@link com.ikal.ops.common.validation.UnicodeCodePointLength} /
 *       {@link com.ikal.ops.common.validation.CodePointLength} — length by code points
 *   <li>{@link com.ikal.ops.common.validation.WhitespaceNormalization} — collapse/trim whitespace
 *   <li>{@link com.ikal.ops.common.validation.DangerousHtmlDetection} — dangerous HTML/script detect
 *   <li>{@link com.ikal.ops.common.validation.RichTextSanitizer} — allowlist sanitizer for CMS HTML
 *   <li>{@link com.ikal.ops.common.validation.ArabicSafeStringUtils} — Arabic-safe checks
 *   <li>{@link com.ikal.ops.common.validation.ArabicSafeText} /
 *       {@link com.ikal.ops.common.validation.ArabicSafeTextValidator}
 *   <li>{@link com.ikal.ops.common.validation.NoControlCharacters} /
 *       {@link com.ikal.ops.common.validation.TextControlCharacterRules}
 *   <li>{@link com.ikal.ops.common.validation.MaxPageSize} /
 *       {@link com.ikal.ops.common.validation.MaxPageSizeValidator} — page size / limit cap
 *   <li>{@link com.ikal.ops.common.validation.ValidMoney} /
 *       {@link com.ikal.ops.common.validation.ValidMoneyValidator} — money {@code BigDecimal}
 *       amounts ({@code numeric(19, 4)})
 *   <li>{@link com.ikal.ops.common.validation.ValidCurrency} /
 *       {@link com.ikal.ops.common.validation.ValidCurrencyValidator} — ISO 4217 / SAR-first
 *       currency codes
 * </ul>
 *
 * <p>Apply {@code @CodePointLength}, {@code @NoControlCharacters}, and/or {@code @ArabicSafeText}
 * on free-text request DTO fields. Apply {@code @MaxPageSize} on page size / limit fields. Apply
 * {@code @ValidMoney} on money amount fields and {@code @ValidCurrency} on currency fields. Do not
 * use text constraints on binary/base64 payloads.
 */
package com.ikal.ops.common.validation;
