package com.ikal.ops.file.domain;

import java.util.Locale;
import java.util.Set;

/** Validates uploaded filename extensions without trusting them as content-type evidence. */
public final class FileExtensionPolicy {
    private static final Set<String> EXECUTABLE_EXTENSIONS = Set.of(
            "apk", "app", "bat", "class", "cmd", "com", "cpl", "dex", "dll", "dmg",
            "elf", "exe", "hta", "ipa", "jar", "js", "jse", "lnk", "msi", "msp",
            "php", "pl", "ps1", "py", "rb", "reg", "scr", "sh", "vb", "vbe", "vbs",
            "war", "wsf");

    private FileExtensionPolicy() {
    }

    public static void validateMatching(String originalFilename, String safeDisplayFilename) {
        String originalExtension = requireSafeExtension(originalFilename);
        String displayExtension = requireSafeExtension(safeDisplayFilename);
        if (!originalExtension.equals(displayExtension)) {
            throw new IllegalArgumentException("filename extensions must match");
        }
    }

    static String requireSafeExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            throw new IllegalArgumentException("filename extension is required");
        }
        String extension = filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!extension.matches("[a-z0-9]{1,16}") || EXECUTABLE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("filename extension is not allowed");
        }
        return extension;
    }
}
