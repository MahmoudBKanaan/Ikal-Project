package com.ikal.ops.audit.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AuditDetailsMaskerTest {

    @Test
    void recursivelyMasksAuthenticationPaymentAndDocumentSecrets() {
        String masked = AuditDetailsMasker.mask(
                """
                {
                  "password": "Password123!",
                  "authentication": {
                    "refresh_token": "raw-refresh-token",
                    "otpValue": "123456"
                  },
                  "payments": [{"cardNumber": "4111111111111111", "cvv": "123"}],
                  "documentContent": "sensitive-document-body",
                  "cvContent": "private-cv-body",
                  "resume": "private-resume-body",
                  "coverLetter": "private-cover-letter",
                  "passportScan": "private-passport-image",
                  "ocrText": "private-extracted-text",
                  "attachmentData": "private-attachment-bytes",
                  "customerEmail": "customer@example.test",
                  "mobileNumber": "+966500000000",
                  "reason": "approved"
                }
                """);

        assertThat(masked)
                .contains("\"password\":\"[REDACTED]\"")
                .contains("\"refresh_token\":\"[REDACTED]\"")
                .contains("\"otpValue\":\"[REDACTED]\"")
                .contains("\"cardNumber\":\"[REDACTED]\"")
                .contains("\"cvv\":\"[REDACTED]\"")
                .contains("\"documentContent\":\"[REDACTED]\"")
                .contains("\"cvContent\":\"[REDACTED]\"")
                .contains("\"resume\":\"[REDACTED]\"")
                .contains("\"coverLetter\":\"[REDACTED]\"")
                .contains("\"passportScan\":\"[REDACTED]\"")
                .contains("\"ocrText\":\"[REDACTED]\"")
                .contains("\"attachmentData\":\"[REDACTED]\"")
                .contains("\"customerEmail\":\"[REDACTED]\"")
                .contains("\"mobileNumber\":\"[REDACTED]\"")
                .contains("\"reason\":\"approved\"")
                .doesNotContain("Password123!", "raw-refresh-token", "123456",
                        "4111111111111111", "sensitive-document-body", "private-cv-body",
                        "private-resume-body",
                        "private-cover-letter", "customer@example.test",
                        "private-passport-image", "private-extracted-text", "private-attachment-bytes",
                        "+966500000000");
    }

    @Test
    void preservesSafeOperationalDetailsAndNormalizesJson() {
        assertThat(AuditDetailsMasker.mask(" { \"roleId\": \"123\", \"changeType\": \"assigned\" } "))
                .isEqualTo("{\"roleId\":\"123\",\"changeType\":\"assigned\"}");
        assertThat(AuditDetailsMasker.mask(" ")).isNull();
    }

    @Test
    void masksSkbSensitiveAliasesRegardlessOfCaseOrSeparators() {
        String masked = AuditDetailsMasker.mask(
                """
                {
                  "PAN": "4111111111111111",
                  "card_expiry": "12/30",
                  "salaryAmount": 25000,
                  "total_compensation": {"base": 20000, "allowance": 5000},
                  "bank-account-number": "SA001234",
                  "national_id": "1000000000",
                  "date_of_birth": "1990-01-01",
                  "API-KEY": "private-api-key",
                  "session_cookie": ["private-cookie"],
                  "paymentStatus": "CAPTURED",
                  "employeeStatus": "ACTIVE"
                }
                """);

        assertThat(masked)
                .contains("\"PAN\":\"[REDACTED]\"")
                .contains("\"card_expiry\":\"[REDACTED]\"")
                .contains("\"salaryAmount\":\"[REDACTED]\"")
                .contains("\"total_compensation\":\"[REDACTED]\"")
                .contains("\"bank-account-number\":\"[REDACTED]\"")
                .contains("\"national_id\":\"[REDACTED]\"")
                .contains("\"date_of_birth\":\"[REDACTED]\"")
                .contains("\"API-KEY\":\"[REDACTED]\"")
                .contains("\"session_cookie\":\"[REDACTED]\"")
                .contains("\"paymentStatus\":\"CAPTURED\"")
                .contains("\"employeeStatus\":\"ACTIVE\"")
                .doesNotContain(
                        "4111111111111111", "12/30", "25000", "20000", "5000",
                        "SA001234", "1000000000", "1990-01-01", "private-api-key",
                        "private-cookie");
    }

    @Test
    void replacesEntireSensitiveObjectsAndArraysInsteadOfRetainingNestedValues() {
        String masked = AuditDetailsMasker.mask(
                """
                {
                  "paymentPayload": {"transactionId":"txn-private","status":"CAPTURED"},
                  "documentBytes": [1, 2, 3],
                  "safeMetadata": {"attemptCount": 2}
                }
                """);

        assertThat(masked)
                .contains("\"paymentPayload\":\"[REDACTED]\"")
                .contains("\"documentBytes\":\"[REDACTED]\"")
                .contains("\"safeMetadata\":{\"attemptCount\":2}")
                .doesNotContain("txn-private", "[1,2,3]");
    }

    @Test
    void rejectsInvalidOrNonObjectDetails() {
        assertThatThrownBy(() -> AuditDetailsMasker.mask("not-json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("detailsJson must be a valid JSON object");
        assertThatThrownBy(() -> AuditDetailsMasker.mask("[\"token\"]"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("detailsJson must be a JSON object");
    }
}
