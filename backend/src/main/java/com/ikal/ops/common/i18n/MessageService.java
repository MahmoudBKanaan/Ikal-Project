package com.ikal.ops.common.i18n;

import com.ikal.ops.common.api.ApiMeta;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.stereotype.Service;

/**
 * Resolves localized messages from the application catalog (SKB §8.1, §8.4, §15.6).
 *
 * <p><strong>Add fallback-to-English behavior when Arabic message is missing.</strong>
 *
 * <p><strong>Add API tests for English fallback behavior.</strong> Wire-format coverage through
 * {@code GlobalExceptionHandler} is in {@code EnglishFallbackApiTest}.
 *
 * <p>Responsibilities:
 *
 * <ul>
 *   <li>Resolve messages for Arabic and English (and regional variants).
 *   <li>When the requested locale is Arabic (or any non-English locale) and the key is missing for
 *       that locale, fall back to the English message.
 *   <li>When English is also missing, return the message code (stable for clients/logs).
 *   <li>Never throw for a missing catalog key at the service boundary.
 * </ul>
 */
@Service
public class MessageService {

    /**
     * Default / fallback locale for message resolution (SKB §15.6 — English fallback).
     */
    public static final Locale DEFAULT_LOCALE = Locale.ENGLISH;

    private final MessageSource messageSource;

    public MessageService(MessageSource messageSource) {
        this.messageSource = Objects.requireNonNull(messageSource, "messageSource is required");
    }

    /**
     * Resolves {@code code} for the given locale, with English fallback when Arabic (or other
     * non-English) text is missing.
     */
    public String getMessage(String code, Locale locale) {
        return getMessage(code, null, locale);
    }

    /**
     * Resolves {@code code} with optional format args for the given locale, with English fallback
     * when Arabic (or other non-English) text is missing.
     *
     * <p><strong>Add fallback-to-English behavior when Arabic message is missing.</strong>
     */
    public String getMessage(String code, Object[] args, Locale locale) {
        String messageCode = Objects.requireNonNull(code, "code is required");
        Locale requested = normalizeLocale(locale);

        Optional<String> primary = resolve(messageCode, args, requested);
        if (primary.isPresent()) {
            return primary.get();
        }

        // Fallback-to-English when Arabic message is missing (SKB §15.6).
        // Also covers other non-English locales so partial translations still serve English text.
        if (shouldFallbackToEnglish(requested)) {
            Optional<String> english = resolve(messageCode, args, DEFAULT_LOCALE);
            if (english.isPresent()) {
                return english.get();
            }
        }

        return messageCode;
    }

    /**
     * Convenience overload using a locale tag ({@code ar}, {@code ar-SA}, {@code en}, …).
     */
    public String getMessage(String code, String localeTag) {
        return getMessage(code, null, localeFromTag(localeTag));
    }

    /**
     * Convenience overload with args and a locale tag.
     */
    public String getMessage(String code, Object[] args, String localeTag) {
        return getMessage(code, args, localeFromTag(localeTag));
    }

    /**
     * Returns {@code true} when the service would attempt English fallback for this locale (Arabic
     * and other non-English locales).
     */
    public static boolean shouldFallbackToEnglish(Locale locale) {
        Locale normalized = locale == null ? DEFAULT_LOCALE : locale;
        return !isEnglishLocale(normalized);
    }

    /**
     * Returns {@code true} for English primary language ({@code en}, {@code en-US}, …).
     */
    public static boolean isEnglishLocale(Locale locale) {
        if (locale == null) {
            return true;
        }
        String language = locale.getLanguage();
        return language != null && language.equalsIgnoreCase("en");
    }

    /**
     * Returns {@code true} for Arabic primary language ({@code ar}, {@code ar-SA}, …).
     */
    public static boolean isArabicLocale(Locale locale) {
        if (locale == null) {
            return false;
        }
        String language = locale.getLanguage();
        return language != null && language.equalsIgnoreCase("ar");
    }

    private Optional<String> resolve(String code, Object[] args, Locale locale) {
        try {
            String message = messageSource.getMessage(code, args, locale);
            if (message == null || message.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(message);
        } catch (NoSuchMessageException ex) {
            return Optional.empty();
        }
    }

    private static Locale normalizeLocale(Locale locale) {
        return locale == null ? DEFAULT_LOCALE : locale;
    }

    private static Locale localeFromTag(String localeTag) {
        if (localeTag == null || localeTag.isBlank()) {
            return DEFAULT_LOCALE;
        }
        String normalized = localeTag.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (ApiMeta.isArabicLocale(normalized)) {
            // Preserve region when present (ar-SA).
            return Locale.forLanguageTag(normalized);
        }
        if (ApiMeta.isEnglishLocale(normalized) || normalized.equals(ApiMeta.DEFAULT_LOCALE)) {
            return Locale.forLanguageTag(normalized.equals("en") ? "en" : normalized);
        }
        return Locale.forLanguageTag(normalized);
    }
}
