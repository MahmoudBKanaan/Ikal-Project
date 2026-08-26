package com.ikal.ops.file.domain;

import java.util.Map;
import java.util.Set;

/** Cross-checks the declared MIME type against the validated filename extension. */
public final class FileMimeTypePolicy {
    private static final Map<String, Set<String>> ALLOWED_BY_EXTENSION = Map.ofEntries(
            Map.entry("png", Set.of("image/png")),
            Map.entry("jpg", Set.of("image/jpeg")),
            Map.entry("jpeg", Set.of("image/jpeg")),
            Map.entry("webp", Set.of("image/webp")),
            Map.entry("gif", Set.of("image/gif")),
            Map.entry("pdf", Set.of("application/pdf")),
            Map.entry("doc", Set.of("application/msword")),
            Map.entry("docx", Set.of(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document")),
            Map.entry("xls", Set.of("application/vnd.ms-excel")),
            Map.entry("xlsx", Set.of(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),
            Map.entry("csv", Set.of("text/csv", "application/csv")),
            Map.entry("txt", Set.of("text/plain")),
            Map.entry("xml", Set.of("application/xml", "text/xml")),
            Map.entry("bin", Set.of("application/octet-stream")));

    private FileMimeTypePolicy() {
    }

    public static void validate(String filename, String contentType) {
        String extension = FileExtensionPolicy.requireSafeExtension(filename);
        Set<String> allowed = ALLOWED_BY_EXTENSION.get(extension);
        if (allowed == null || !allowed.contains(contentType)) {
            throw new IllegalArgumentException("contentType does not match filename extension");
        }
    }
}
