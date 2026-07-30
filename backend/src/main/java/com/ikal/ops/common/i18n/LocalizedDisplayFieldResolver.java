package com.ikal.ops.common.i18n;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.validation.WhitespaceNormalization;
import java.util.Locale;
import java.util.Optional;

/**
 * Reusable localized display-field resolver (SKB §8.4, §8.5).
 *
 * <p><strong>Add reusable localized display-field resolver.</strong>
 *
 * <p>For public/customer endpoints, resolve a single display value from bilingual AR/EN columns
 * according to the request locale:
 *
 * <ul>
 *   <li>{@code ar} / {@code ar-*} → prefer Arabic, fall back to English
 *   <li>{@code en} / {@code en-*} and other non-Arabic locales → prefer English, fall back to Arabic
 * </ul>
 *
 * <p>Management endpoints should still return both {@code nameAr} and {@code nameEn}; use this
 * resolver only when building {@code displayName} / localized public projections.
 *
 * <p>Does not mutate stored display fields and does not apply Arabic search normalization.
 */
public final class LocalizedDisplayFieldResolver {

    private LocalizedDisplayFieldResolver() {
    }

    /**
     * Resolves a bilingual pair to a single display string for the given locale tag.
     *
     * @param valueAr Arabic field (may be null/blank)
     * @param valueEn English field (may be null/blank)
     * @param locale locale tag such as {@code ar}, {@code ar-SA}, {@code en} (null → default en)
     * @return preferred non-blank value, or the other language, or {@code null} if both blank
     */
    public static String resolve(String valueAr, String valueEn, String locale) {
        return resolve(valueAr, valueEn, locale, null);
    }

    /**
     * Resolves a bilingual pair using a {@link Locale}.
     */
    public static String resolve(String valueAr, String valueEn, Locale locale) {
        return resolve(valueAr, valueEn, localeTag(locale), null);
    }

    /**
     * Resolves a bilingual pair, returning {@code defaultValue} when both sides are blank.
     */
    public static String resolve(String valueAr, String valueEn, String locale, String defaultValue) {
        String ar = normalizeField(valueAr);
        String en = normalizeField(valueEn);

        if (prefersArabic(locale)) {
            if (ar != null) {
                return ar;
            }
            if (en != null) {
                return en;
            }
            return defaultValue;
        }

        // English and other non-Arabic locales: prefer English, then Arabic.
        if (en != null) {
            return en;
        }
        if (ar != null) {
            return ar;
        }
        return defaultValue;
    }

    /**
     * Resolves using the locale from {@link RequestContext} when present; otherwise the API default
     * locale.
     */
    public static String resolve(String valueAr, String valueEn, RequestContext context) {
        String locale = context == null ? ApiMeta.DEFAULT_LOCALE : context.locale();
        return resolve(valueAr, valueEn, locale, null);
    }

    /**
     * Optional wrapper around {@link #resolve(String, String, String)}.
     */
    public static Optional<String> resolveOptional(String valueAr, String valueEn, String locale) {
        return Optional.ofNullable(resolve(valueAr, valueEn, locale, null));
    }

    /**
     * Resolves a public {@code displayName} from bilingual name fields (SKB §8.5).
     */
    public static String displayName(String nameAr, String nameEn, String locale) {
        return resolve(nameAr, nameEn, locale, null);
    }

    /**
     * Resolves a public display title (pages, jobs, legal documents).
     */
    public static String displayTitle(String titleAr, String titleEn, String locale) {
        return resolve(titleAr, titleEn, locale, null);
    }

    /**
     * Resolves a public display description / body preview.
     */
    public static String displayDescription(String descriptionAr, String descriptionEn, String locale) {
        return resolve(descriptionAr, descriptionEn, locale, null);
    }

    /**
     * Resolves a bilingual pair carried as a {@link BilingualText} value object.
     */
    public static String resolve(BilingualText bilingual, String locale) {
        if (bilingual == null) {
            return null;
        }
        return resolve(bilingual.textAr(), bilingual.textEn(), locale, null);
    }

    /**
     * Returns {@code true} when the locale should prefer Arabic display fields.
     */
    public static boolean prefersArabic(String locale) {
        return ApiMeta.isArabicLocale(locale);
    }

    /**
     * Returns {@code true} when the locale should prefer English display fields.
     *
     * <p>Non-Arabic locales (including English and the API default) prefer English.
     */
    public static boolean prefersEnglish(String locale) {
        return !prefersArabic(locale);
    }

    /**
     * Returns the primary language tag used for resolution ({@code ar} or {@code en}).
     */
    public static String primaryLanguage(String locale) {
        return prefersArabic(locale) ? "ar" : "en";
    }

    /**
     * Immutable bilingual text pair for service/mapper convenience.
     */
    public record BilingualText(String textAr, String textEn) {

        public BilingualText {
            textAr = normalizeField(textAr);
            textEn = normalizeField(textEn);
        }

        public static BilingualText of(String textAr, String textEn) {
            return new BilingualText(textAr, textEn);
        }

        public String resolve(String locale) {
            return LocalizedDisplayFieldResolver.resolve(textAr, textEn, locale, null);
        }

        public String resolve(Locale locale) {
            return LocalizedDisplayFieldResolver.resolve(textAr, textEn, locale);
        }

        public boolean isBlank() {
            return textAr == null && textEn == null;
        }
    }

    private static String localeTag(Locale locale) {
        if (locale == null) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        String language = locale.getLanguage();
        if (language == null || language.isBlank()) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        String country = locale.getCountry();
        if (country == null || country.isBlank()) {
            return language.toLowerCase(Locale.ROOT);
        }
        return language.toLowerCase(Locale.ROOT) + "-" + country.toLowerCase(Locale.ROOT);
    }

    /**
     * Trims ends; treats blank as absent. Does not collapse internal whitespace (display spelling
     * stays as stored).
     */
    private static String normalizeField(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = WhitespaceNormalization.trim(value);
        if (trimmed == null || trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }
}
