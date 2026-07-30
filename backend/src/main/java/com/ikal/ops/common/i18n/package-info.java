/**
 * Internationalization helpers for the Ikal backend (SKB §8.1, §8.4, §8.5, §15.6).
 *
 * <p><strong>Add reusable localized display-field resolver.</strong>
 *
 * <p><strong>Expand Arabic and English message bundles.</strong>
 *
 * <p><strong>Add fallback-to-English behavior when Arabic message is missing.</strong>
 *
 * <p>Owns:
 *
 * <ul>
 *   <li>{@link com.ikal.ops.common.i18n.MessageService} — message catalog resolution (AR/EN) with
 *       English fallback when Arabic text is missing
 *   <li>{@link com.ikal.ops.common.i18n.MessageCatalog} — expanded AR/EN catalog key registry
 *   <li>{@link com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver} — bilingual display fields
 *       for public/customer responses ({@code displayName}, titles, descriptions)
 * </ul>
 *
 * <p>Resource bundles: {@code i18n/messages_en.properties}, {@code i18n/messages_ar.properties}
 * (must keep the same keys). Bean Validation: {@code ValidationMessages.properties} /
 * {@code ValidationMessages_ar.properties}.
 */
package com.ikal.ops.common.i18n;
