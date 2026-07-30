package com.ikal.ops.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SensitiveLogSanitizerTest {

    @Test
    void redactsPasswordAssignmentsJsonAndCredentialUris() {
        String raw = "password=PlainText123, "
                + "passwd:AnotherSecret; "
                + "{\"password\":\"JsonSecret\",\"status\":\"failed\"} "
                + "jdbc:postgresql://ikal_user:DatabaseSecret@db.internal:5432/ikal";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("password=[REDACTED]")
                .contains("passwd:[REDACTED]")
                .contains("\"password\":\"[REDACTED]\"")
                .contains("ikal_user:[REDACTED]@db.internal")
                .contains("\"status\":\"failed\"")
                .doesNotContain("PlainText123", "AnotherSecret", "JsonSecret", "DatabaseSecret");
    }

    @Test
    void preservesSafeMessagesAndNulls() {
        assertThat(SensitiveLogSanitizer.redactAuthenticationSecrets("Authentication failed for request 123"))
                .isEqualTo("Authentication failed for request 123");
        assertThat(SensitiveLogSanitizer.redactAuthenticationSecrets(null)).isNull();
    }

    @Test
    void redactsOtpValuesWithoutRemovingSafeOtpMetadata() {
        String raw = "otp=123456, otpCode:654321; "
                + "{\"otpValue\":\"111222\",\"otpStatus\":\"PENDING\",\"attemptCount\":2} "
                + "https://api.example.test/verify?phone=966500000000&verification_code=987654";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("otp=[REDACTED]")
                .contains("otpCode:[REDACTED]")
                .contains("\"otpValue\":\"[REDACTED]\"")
                .contains("verification_code=[REDACTED]")
                .contains("\"otpStatus\":\"PENDING\"")
                .contains("\"attemptCount\":2")
                .doesNotContain("123456", "654321", "111222", "987654");
    }

    @Test
    void redactsRawTokensFromFieldsHeadersUrlsAndFreeTextJwtValues() {
        String raw = "Authorization: Bearer header.payload.signature, "
                + "{\"accessToken\":\"access-secret\",\"refreshToken\":\"refresh-secret\"} "
                + "resetToken=reset-secret "
                + "https://app.example.test/callback?state=safe&token=query-secret "
                + "JWT eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjMifQ.signatureValue";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("Authorization: Bearer [REDACTED]")
                .contains("\"accessToken\":\"[REDACTED]\"")
                .contains("\"refreshToken\":\"[REDACTED]\"")
                .contains("resetToken=[REDACTED]")
                .contains("state=safe&token=[REDACTED]")
                .doesNotContain(
                        "header.payload.signature",
                        "access-secret",
                        "refresh-secret",
                        "reset-secret",
                        "query-secret",
                        "eyJhbGciOiJIUzI1NiJ9");
    }

    @Test
    void redactsRawPaymentDataButPreservesSafePaymentMetadata() {
        String raw = "cardNumber=4111111111111111 cvv:123 "
                + "{\"pan\":\"5555 5555 5555 4444\",\"paymentToken\":\"provider-secret\","
                + "\"paymentStatus\":\"AUTHORIZED\",\"transactionId\":\"txn-42\"} "
                + "card presented as 4012-8888-8888-1881 "
                + "https://pay.example.test/submit?card_expiry=12%2F30&state=safe";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("cardNumber=[REDACTED]")
                .contains("cvv:[REDACTED]")
                .contains("\"pan\":\"[REDACTED]\"")
                .contains("\"paymentToken\":\"[REDACTED]\"")
                .contains("card presented as [REDACTED-PAN]")
                .contains("card_expiry=[REDACTED]&state=safe")
                .contains("\"paymentStatus\":\"AUTHORIZED\"")
                .contains("\"transactionId\":\"txn-42\"")
                .doesNotContain(
                        "4111111111111111",
                        "5555 5555 5555 4444",
                        "4012-8888-8888-1881",
                        "provider-secret",
                        "12%2F30");
    }

    @Test
    void redactsCvAndApplicationDocumentContentsButPreservesDocumentMetadata() {
        String raw = "cv=Senior Java engineer with private employment history; "
                + "{\"resumeContent\":\"Confidential résumé body\","
                + "\"coverLetter\":\"Private cover letter\",\"fileName\":\"candidate-cv.pdf\","
                + "\"documentId\":\"doc-42\"} "
                + "https://jobs.example.test/apply?state=safe&cover_letter=encoded-private-content";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("cv=[REDACTED];")
                .contains("\"resumeContent\":\"[REDACTED]\"")
                .contains("\"coverLetter\":\"[REDACTED]\"")
                .contains("cover_letter=[REDACTED]")
                .contains("\"fileName\":\"candidate-cv.pdf\"")
                .contains("\"documentId\":\"doc-42\"")
                .doesNotContain(
                        "private employment history",
                        "Confidential résumé body",
                        "Private cover letter",
                        "encoded-private-content");
    }

    @Test
    void redactsSensitiveDocumentPayloadsButPreservesProcessingMetadata() {
        String raw = "{\"passportScan\":\"base64-passport-image\","
                + "\"ocrText\":\"private \\\"quoted\\\" identity text\","
                + "\"attachmentData\":\"binary-contract-data\","
                + "\"fileName\":\"passport.pdf\",\"mimeType\":\"application/pdf\","
                + "\"documentStatus\":\"SCANNED\"} "
                + "contractContent=confidential contract clauses; "
                + "https://docs.example.test/process?id=doc-7&file_content=encoded-document";

        String redacted = SensitiveLogSanitizer.redactAuthenticationSecrets(raw);

        assertThat(redacted)
                .contains("\"passportScan\":\"[REDACTED]\"")
                .contains("\"ocrText\":\"[REDACTED]\"")
                .contains("\"attachmentData\":\"[REDACTED]\"")
                .contains("contractContent=[REDACTED];")
                .contains("file_content=[REDACTED]")
                .contains("\"fileName\":\"passport.pdf\"")
                .contains("\"mimeType\":\"application/pdf\"")
                .contains("\"documentStatus\":\"SCANNED\"")
                .doesNotContain(
                        "base64-passport-image",
                        "private \\\"quoted\\\" identity text",
                        "binary-contract-data",
                        "confidential contract clauses",
                        "encoded-document");
    }
}
