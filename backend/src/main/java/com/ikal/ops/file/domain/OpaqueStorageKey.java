package com.ikal.ops.file.domain;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Server-generated object-storage identifier that contains no client filename or business data. */
public final class OpaqueStorageKey {
    private static final Pattern FORMAT = Pattern.compile(
            "files/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private OpaqueStorageKey() {
    }

    public static String generate() {
        return "files/" + UUID.randomUUID();
    }

    public static String requireValid(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("storageKey is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!FORMAT.matcher(normalized).matches()) {
            throw new IllegalArgumentException("storageKey must be an opaque server-generated key");
        }
        return normalized;
    }
}
