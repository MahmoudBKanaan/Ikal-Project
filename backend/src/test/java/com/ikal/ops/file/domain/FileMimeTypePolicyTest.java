package com.ikal.ops.file.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class FileMimeTypePolicyTest {

    @Test
    void acceptsSupportedMimeTypesMatchingTheirExtensions() {
        FileMimeTypePolicy.validate("قائمة.png", "image/png");
        FileMimeTypePolicy.validate("سيرة.pdf", "application/pdf");
        FileMimeTypePolicy.validate("تقرير.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        FileMimeTypePolicy.validate("بيانات.csv", "text/csv");
        FileMimeTypePolicy.validate("simplified-tax-invoice.xml", "application/xml");
        FileMimeTypePolicy.validate("simplified-tax-invoice.xml", "text/xml");
    }

    @Test
    void rejectsMimeSpoofingAndUnsupportedTypes() {
        assertMimeMismatch("photo.png", "application/pdf");
        assertMimeMismatch("photo.jpg", "image/png");
        assertMimeMismatch("invoice.pdf", "image/jpeg");
        assertMimeMismatch("contract.doc", "application/pdf");
        assertMimeMismatch("contract.docx", "application/zip");
        assertMimeMismatch("report.xlsx", "application/vnd.ms-excel");
        assertMimeMismatch("customers.csv", "text/plain");
        assertMimeMismatch("notes.txt", "text/csv");
        assertThatThrownBy(() -> FileMimeTypePolicy.validate("archive.zip", "application/zip"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType does not match filename extension");
    }

    @Test
    void rejectsGenericBinaryMimeForKnownDocumentAndImageExtensions() {
        assertMimeMismatch("menu.png", "application/octet-stream");
        assertMimeMismatch("certificate.pdf", "application/octet-stream");
        assertMimeMismatch("employee-document.docx", "application/octet-stream");
    }

    private static void assertMimeMismatch(String filename, String contentType) {
        assertThatThrownBy(() -> FileMimeTypePolicy.validate(filename, contentType))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType does not match filename extension");
    }
}
