package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards the SKB boundary that payment capture changes order payment state only in PaymentService. */
@Tag("unit")
class PaymentCaptureOrderStateBoundaryTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path PAYMENT_DOMAIN = MAIN_JAVA.resolve(Path.of(
            "com", "ikal", "ops", "payment", "domain", "Payment.java"));
    private static final Path PAYMENT_SERVICES = MAIN_JAVA.resolve(Path.of(
            "com", "ikal", "ops", "payment", "service"));
    private static final Path ORDER_DOMAIN = MAIN_JAVA.resolve(Path.of(
            "com", "ikal", "ops", "order", "domain", "Order.java"));

    @Test
    void paymentCaptureCommandIsOwnedByPaymentServiceContract() throws Exception {
        Method method = PaymentCaptureService.class.getMethod(
                "markPaymentCaptured", UUID.class, CurrentUser.class);

        assertThat(Modifier.isPublic(method.getModifiers())).isTrue();
        assertThat(method.getReturnType()).isEqualTo(PaymentVerificationResult.class);
        assertThat(method.getDeclaringClass()).isEqualTo(PaymentCaptureService.class);
    }

    @Test
    void onlyTrustedPaymentServiceImplementationsInvokeCapturedDomainTransition() throws Exception {
        List<Path> callers;
        try (var sources = Files.walk(MAIN_JAVA)) {
            callers = sources
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.equals(PAYMENT_DOMAIN))
                    .filter(PaymentCaptureOrderStateBoundaryTest::containsMarkCapturedCall)
                    .toList();
        }

        assertThat(callers)
                .allSatisfy(path -> assertThat(path).startsWith(PAYMENT_SERVICES))
                .extracting(path -> path.getFileName().toString())
                .containsExactlyInAnyOrder(
                        "DefaultManagementPaymentService.java",
                        "DefaultPaymentCaptureService.java",
                        "DefaultPaymentVerificationService.java",
                        "DefaultPaymentWebhookService.java");
    }

    @Test
    void orderAggregateExposesNoIndependentPaidStateMutationBackdoor() throws Exception {
        String orderSource = Files.readString(ORDER_DOMAIN, StandardCharsets.UTF_8);

        assertThat(orderSource)
                .doesNotContain("PaymentStatus", "paymentStatus", "paidStatus")
                .doesNotContain("markPaid(", "setPaid(", "setPaymentStatus(", "capturePayment(");
    }

    private static boolean containsMarkCapturedCall(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).contains(".markCaptured()");
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}
