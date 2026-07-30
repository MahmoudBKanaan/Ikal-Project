package com.ikal.ops.payment.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentCommandValidationTest {
    @Test
    void normalizesValidRefundRequestAndApprovalCommands() {
        UUID paymentId = UUID.randomUUID();
        RequestPaymentRefundCommand request = new RequestPaymentRefundCommand(
                paymentId, new BigDecimal("10.0000"), "  Duplicate order  ");
        ApprovePaymentRefundCommand approval = new ApprovePaymentRefundCommand(
                paymentId, new BigDecimal("10.0000"), "  Approved refund  ",
                " refund:payment-123 ");

        assertThat(request.reason()).isEqualTo("Duplicate order");
        assertThat(approval.reason()).isEqualTo("Approved refund");
        assertThat(approval.idempotencyKey()).isEqualTo("refund:payment-123");
    }

    @Test
    void rejectsInvalidRefundMoneyAndUnsafeReasons() {
        UUID paymentId = UUID.randomUUID();

        assertThatThrownBy(() -> new RequestPaymentRefundCommand(
                paymentId, BigDecimal.ZERO, "reason"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("refund amount is invalid");
        assertThatThrownBy(() -> new RequestPaymentRefundCommand(
                paymentId, new BigDecimal("1.00001"), "reason"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("refund amount is invalid");
        assertThatThrownBy(() -> new ApprovePaymentRefundCommand(
                paymentId, BigDecimal.ONE, "<script>unsafe</script>", "refund-1"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("refund reason is invalid");
    }

    @Test
    void requiresSafeProviderIdempotencyKeyForRefundApproval() {
        UUID paymentId = UUID.randomUUID();

        assertThatThrownBy(() -> new ApprovePaymentRefundCommand(
                paymentId, BigDecimal.ONE, "Approved", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("idempotencyKey is required");
        assertThatThrownBy(() -> new ApprovePaymentRefundCommand(
                paymentId, BigDecimal.ONE, "Approved", "refund key with spaces"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("idempotencyKey is invalid");
    }
}
