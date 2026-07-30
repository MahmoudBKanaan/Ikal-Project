package com.ikal.ops.payment.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ClientPaidStatusRejectionTest {
    private final ObjectMapper mapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Test
    void paymentIntentRequestExposesNoClientWritablePaymentStatus() {
        assertThat(Arrays.stream(CreatePaymentIntentCommand.class.getRecordComponents())
                .map(component -> component.getType()))
                .noneMatch(type -> type == PaymentStatus.class || type == Boolean.class || type == boolean.class);
        assertThat(Arrays.stream(CreatePaymentIntentCommand.class.getRecordComponents())
                .map(component -> component.getName().toLowerCase(Locale.ROOT)))
                .noneMatch(Set.of("status", "paymentstatus", "paid", "ispaid")::contains);
    }

    @Test
    void noClientPaymentCommandDeclaresWritableStateFields() {
        for (Class<?> commandType : List.of(
                CreatePaymentIntentCommand.class,
                RequestPaymentRefundCommand.class,
                ApprovePaymentRefundCommand.class)) {
            assertThat(Arrays.stream(commandType.getRecordComponents())
                            .map(component -> component.getType()))
                    .as("%s component types", commandType.getSimpleName())
                    .noneMatch(type -> type == PaymentStatus.class || type == Boolean.class || type == boolean.class);
            assertThat(Arrays.stream(commandType.getRecordComponents())
                            .map(component -> component.getName().toLowerCase(Locale.ROOT)))
                    .as("%s component names", commandType.getSimpleName())
                    .noneMatch(Set.of(
                            "status", "paymentstatus", "paymentstate", "paid", "ispaid",
                            "captured", "authorized")::contains);
        }
    }

    @Test
    void rejectsCapturedStatusEvenWhenUnknownPropertiesAreGloballyIgnored() {
        assertRejected("status", "\"CAPTURED\"");
    }

    @Test
    void rejectsPaidFlagEvenWhenUnknownPropertiesAreGloballyIgnored() {
        assertRejected("paid", "true");
    }

    @Test
    void rejectsPaymentStatusAliasEvenWhenUnknownPropertiesAreGloballyIgnored() {
        assertRejected("paymentStatus", "\"AUTHORIZED\"");
    }

    @Test
    void rejectsEveryClientSubmittedPaymentStatusValue() {
        for (PaymentStatus status : PaymentStatus.values()) {
            assertRejected("status", "\"" + status.name() + "\"");
        }
    }

    @Test
    void rejectsCommonPaidStateAliasesAndShortcuts() {
        assertRejected("payment_status", "\"CAPTURED\"");
        assertRejected("paymentState", "\"CAPTURED\"");
        assertRejected("isPaid", "true");
        assertRejected("captured", "true");
        assertRejected("authorized", "true");
        assertRejected("paidAt", "\"2026-07-14T12:00:00Z\"");
    }

    @Test
    void rejectsNestedOrNullValuedPaidStatusAttempts() {
        assertRejected("payment", "{\"status\":\"CAPTURED\",\"paid\":true}");
        assertRejected("status", "null");
        assertRejected("paid", "null");
    }

    @Test
    void refundRequestRejectsEveryClientPaymentStateAlias() {
        for (String field : Set.of(
                "status", "paymentStatus", "payment_state", "paid", "isPaid", "captured")) {
            assertRefundRequestRejected(field);
        }
    }

    @Test
    void refundApprovalRejectsEveryClientPaymentStateAlias() {
        for (String field : Set.of(
                "status", "paymentStatus", "payment_state", "paid", "isPaid", "captured")) {
            assertRefundApprovalRejected(field);
        }
    }

    @Test
    void rejectsClientSubmittedCvvEvenWhenUnknownPropertiesAreGloballyIgnored() {
        assertRejected("cvv", "\"123\"");
    }

    @Test
    void rejectsClientSubmittedPaymentTokenEvenWhenUnknownPropertiesAreGloballyIgnored() {
        assertRejected("paymentToken", "\"tok_private\"");
    }

    @Test
    void acceptsOnlyClientSelectablePaymentIntentFields() throws Exception {
        CreatePaymentIntentCommand command = mapper.readValue(json(null, null),
                CreatePaymentIntentCommand.class);

        assertThat(command.method()).isEqualTo(PaymentMethod.MADA);
        assertThat(command.providerCode()).isEqualTo("MOYASAR");
    }

    private void assertRejected(String field, String value) {
        assertThatThrownBy(() -> mapper.readValue(json(field, value),
                CreatePaymentIntentCommand.class))
                .isInstanceOf(JsonMappingException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class)
                .rootCause()
                .hasMessage("client payment field is not accepted: " + field);
    }

    private void assertRefundRequestRejected(String field) {
        String json = """
                {
                  "paymentId": "7e9459b1-49e6-4fc4-8bf0-d25c311bab73",
                  "amount": 10.0000,
                  "reason": "Customer request",
                  "%s": "CAPTURED"
                }
                """.formatted(field);
        assertClientFieldRejected(json, RequestPaymentRefundCommand.class, field);
    }

    private void assertRefundApprovalRejected(String field) {
        String json = """
                {
                  "paymentId": "7e9459b1-49e6-4fc4-8bf0-d25c311bab73",
                  "amount": 10.0000,
                  "reason": "Approved refund",
                  "idempotencyKey": "refund-1018",
                  "%s": "CAPTURED"
                }
                """.formatted(field);
        assertClientFieldRejected(json, ApprovePaymentRefundCommand.class, field);
    }

    private void assertClientFieldRejected(String json, Class<?> commandType, String field) {
        assertThatThrownBy(() -> mapper.readValue(json, commandType))
                .isInstanceOf(JsonMappingException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class)
                .rootCause()
                .hasMessage("client payment field is not accepted: " + field);
    }

    private static String json(String extraField, String extraValue) {
        String extra = extraField == null ? "" : ",\"" + extraField + "\":" + extraValue;
        return """
                {
                  "orderId": "7e9459b1-49e6-4fc4-8bf0-d25c311bab73",
                  "method": "MADA",
                  "providerCode": "MOYASAR",
                  "returnUrl": "https://ikal.example/payments/return"%s
                }
                """.formatted(extra);
    }
}
