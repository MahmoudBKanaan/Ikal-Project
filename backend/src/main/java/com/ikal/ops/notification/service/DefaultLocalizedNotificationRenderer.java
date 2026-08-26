package com.ikal.ops.notification.service;

import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/** Safely renders the selected English or Arabic template without evaluating expressions. */
@Service
public class DefaultLocalizedNotificationRenderer implements LocalizedNotificationRenderer {
    private static final Pattern PLACEHOLDER = Pattern.compile(
            "\\{\\{([A-Za-z][A-Za-z0-9_]*)\\}\\}", Pattern.UNICODE_CASE);

    @Override
    public LocalizedNotificationContent render(
            NotificationTemplate template, String locale, Map<String, String> variables) {
        return render(template, locale, variables, true);
    }

    @Override
    public LocalizedNotificationContent preview(
            NotificationTemplate template, String locale, Map<String, String> variables) {
        return render(template, locale, variables, false);
    }

    private LocalizedNotificationContent render(
            NotificationTemplate template, String locale, Map<String, String> variables,
            boolean requireActive) {
        NotificationTemplate requiredTemplate = Objects.requireNonNull(
                template, "template is required");
        if (requireActive && requiredTemplate.getStatus() != TemplateStatus.ACTIVE) {
            throw new IllegalStateException("notification template is inactive");
        }
        String normalizedLocale = normalizeLocale(locale);
        Map<String, String> safeVariables = variables == null ? Map.of() : Map.copyOf(variables);
        String titleTemplate = normalizedLocale.equals("ar")
                ? requiredTemplate.getTitleAr() : requiredTemplate.getTitleEn();
        String messageTemplate = normalizedLocale.equals("ar")
                ? requiredTemplate.getBodyAr() : requiredTemplate.getBodyEn();
        String title = renderText(titleTemplate, safeVariables, "title", 255);
        String message = renderText(messageTemplate, safeVariables, "message", 10000);
        return new LocalizedNotificationContent(normalizedLocale, title, message);
    }

    private static String renderText(
            String template, Map<String, String> variables, String field, int maximumLength) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer rendered = new StringBuffer();
        while (matcher.find()) {
            String name = matcher.group(1);
            if (!variables.containsKey(name)) {
                throw new IllegalArgumentException("missing notification variable: " + name);
            }
            String value = requireSafeVariable(name, variables.get(name));
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(rendered);
        String result = rendered.toString();
        if (result.contains("{{") || result.contains("}}")) {
            throw new IllegalArgumentException("notification template contains invalid placeholder");
        }
        if (result.codePointCount(0, result.length()) > maximumLength) {
            throw new IllegalArgumentException(field + " is too long after rendering");
        }
        return result;
    }

    private static String requireSafeVariable(String name, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("notification variable is required: " + name);
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 1000
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("notification variable is invalid: " + name);
        }
        return normalized;
    }

    private static String normalizeLocale(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("locale is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals("en") && !normalized.equals("ar")) {
            throw new IllegalArgumentException("locale is invalid");
        }
        return normalized;
    }
}
