package com.ikal.ops.common.i18n;

import java.util.Locale;
import java.util.Objects;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

@Service
public class MessageService {

    private static final Locale DEFAULT_LOCALE = Locale.ENGLISH;

    private final MessageSource messageSource;

    public MessageService(MessageSource messageSource) {
        this.messageSource = Objects.requireNonNull(messageSource, "messageSource is required");
    }

    public String getMessage(String code, Locale locale) {
        return getMessage(code, null, locale);
    }

    public String getMessage(String code, Object[] args, Locale locale) {
        String messageCode = Objects.requireNonNull(code, "code is required");
        return messageSource.getMessage(messageCode, args, messageCode, normalizeLocale(locale));
    }

    private Locale normalizeLocale(Locale locale) {
        return locale == null ? DEFAULT_LOCALE : locale;
    }
}
