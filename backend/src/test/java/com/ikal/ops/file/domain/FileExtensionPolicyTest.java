package com.ikal.ops.file.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class FileExtensionPolicyTest {

    @Test
    void acceptsCaseInsensitiveMatchingSafeExtensionsIncludingArabicNames() {
        FileExtensionPolicy.validateMatching("السيرة الذاتية.PDF", "السيرة الذاتية.pdf");

        assertThat(FileExtensionPolicy.requireSafeExtension("قائمة.صورة.PNG"))
                .isEqualTo("png");
    }

    @Test
    void rejectsMissingMalformedMismatchedAndExecutableExtensions() {
        assertThatThrownBy(() -> FileExtensionPolicy.validateMatching("README", "README"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extension is required");
        assertThatThrownBy(() -> FileExtensionPolicy.validateMatching("file.p@df", "file.p@df"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extension is not allowed");
        assertThatThrownBy(() -> FileExtensionPolicy.validateMatching("photo.png", "photo.jpg"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extensions must match");
        assertThatThrownBy(() -> FileExtensionPolicy.validateMatching(
                        "invoice.pdf.exe", "invoice.pdf.exe"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extension is not allowed");
    }

    @Test
    void blocksExecutableAndScriptExtensionFamilies() {
        for (String extension : new String[] {
                "exe", "dll", "com", "msi", "jar", "class", "dex", "apk",
                "bat", "cmd", "ps1", "sh", "js", "vbs", "py", "php", "lnk"
        }) {
            assertThatThrownBy(() -> FileExtensionPolicy.requireSafeExtension(
                            "renamed-payload." + extension))
                    .as("extension %s must be blocked", extension)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("filename extension is not allowed");
        }
    }
}
