package com.ikal.ops.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentRefundApprovalResult;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.dto.RefundPaymentRequest;
import com.ikal.ops.payment.service.ManagementPaymentService;
import com.ikal.ops.payment.service.PaymentFailureService;
import com.ikal.ops.payment.service.PaymentRefundApprovalService;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

class PaymentManagementControllerTest {
    private final ManagementPaymentService payments = mock(ManagementPaymentService.class);
    private final PaymentFailureService failures = mock(PaymentFailureService.class);
    private final PaymentRefundApprovalService refunds = mock(PaymentRefundApprovalService.class);
    private final PaymentManagementController controller =
            new PaymentManagementController(payments, failures, refunds);
    private final CurrentUser user = new CurrentUser(
            UUID.randomUUID(), UUID.randomUUID(), "operator",
            Set.of("payment.read", "payment.manage"), Set.of());

    @Test
    void exposesCanonicalPaymentContractsWithExplicitPermissions() throws Exception {
        assertThat(PaymentManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/payments");
        assertEndpoint("searchManagementPayments", GetMapping.class, "payment.read");
        assertEndpoint("getManagementPayment", GetMapping.class, "payment.read");
        assertEndpoint("verifyManagementPayment", PostMapping.class, "payment.manage");
        assertEndpoint("markManagementPaymentFailed", PostMapping.class, "payment.manage");
        assertEndpoint("refundManagementPayment", PostMapping.class, "payment.manage");
        assertEndpoint("retryManagementPayment", PostMapping.class, "payment.manage");
    }

    @Test
    void delegatesVerificationAndRequiresIdempotencyKey() {
        UUID paymentId = UUID.randomUUID();
        when(payments.verifyPayment(paymentId, user))
                .thenReturn(new PaymentVerificationResult(paymentId, PaymentStatus.CAPTURED));

        assertThat(controller.verifyManagementPayment(paymentId, user, "verify-1").data().status())
                .isEqualTo(PaymentStatus.CAPTURED);
        verify(payments).verifyPayment(paymentId, user);
        assertThatThrownBy(() -> controller.verifyManagementPayment(paymentId, user, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Idempotency-Key is required");
    }

    @Test
    void serializesRefundMoneyAsAnExactDecimalString() {
        UUID paymentId = UUID.randomUUID();
        when(refunds.approveRefund(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(user)))
                .thenReturn(new PaymentRefundApprovalResult(
                        paymentId, "refund-provider-1", PaymentStatus.PARTIALLY_REFUNDED,
                        new BigDecimal("10.2500"), "SAR"));

        var response = controller.refundManagementPayment(paymentId, user, "refund-1",
                new RefundPaymentRequest("10.2500", "Approved reconciliation"));

        assertThat(response.data().refundedAmount()).isEqualTo("10.2500");
        assertThat(response.data().status()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
    }

    private static void assertEndpoint(String name,
            Class<? extends java.lang.annotation.Annotation> mapping, String permission) {
        Method method = java.util.Arrays.stream(PaymentManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name))
                .findFirst().orElseThrow();
        assertThat(method.getAnnotation(mapping)).isNotNull();
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains(permission);
    }
}
