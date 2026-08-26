package com.ikal.ops.file.integration;

public record PrivateObjectMetadata(String contentType, long sizeBytes) {

    public boolean matches(String expectedContentType, long expectedSizeBytes) {
        return sizeBytes == expectedSizeBytes
                && mediaType(contentType).equalsIgnoreCase(mediaType(expectedContentType));
    }

    private static String mediaType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        int separator = value.indexOf(';');
        return (separator < 0 ? value : value.substring(0, separator)).trim();
    }
}
