package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.BusinessRuleException.BusinessRuleViolation;
import com.ikal.ops.common.i18n.MessageCatalog;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link BusinessRuleException} (SKB §15.4).
 *
 * <p><strong>Add {@code BusinessRuleException}.</strong>
 */
@Tag("unit")
class BusinessRuleExceptionTest {

    @Test
    void genericUsesStandardBusinessRuleMessageKey() {
        BusinessRuleException exception = BusinessRuleException.generic();

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.BUSINESS_RULE_VIOLATION));
        assertThat(exception.violation()).contains(BusinessRuleViolation.RULE_VIOLATION);
        assertThat(exception.messageKey()).isEmpty();
        assertThat(exception).isInstanceOf(RuntimeException.class);
    }

    @Test
    void ofUsesViolationCatalogKey() {
        BusinessRuleException exception = BusinessRuleException.of(BusinessRuleViolation.INVALID_TRANSITION);

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION);
        assertThat(exception.violation()).contains(BusinessRuleViolation.INVALID_TRANSITION);
    }

    @Test
    void forMessageKeyUsesExplicitKey() {
        BusinessRuleException exception = BusinessRuleException.forMessageKey("business.order.empty");

        assertThat(exception.resolvedMessageKey()).isEqualTo("business.order.empty");
        assertThat(exception.messageKey()).contains("business.order.empty");
        assertThat(exception.violation()).isEmpty();
    }

    @Test
    void convenienceFactoriesResolveExpectedKeys() {
        assertThat(BusinessRuleException.invalidTransition().resolvedMessageKey())
                .isEqualTo(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION);
        assertThat(BusinessRuleException.alreadyActive().resolvedMessageKey())
                .isEqualTo("business.state.already_active");
        assertThat(BusinessRuleException.alreadyInactive().resolvedMessageKey())
                .isEqualTo("business.state.already_inactive");
        assertThat(BusinessRuleException.duplicateCode().resolvedMessageKey())
                .isEqualTo("business.duplicate.code");
        assertThat(BusinessRuleException.duplicateCarrierCode().field()).contains("code");
        assertThat(BusinessRuleException.duplicateCarrierWhatsapp().resolvedMessageKey())
                .isEqualTo("business.duplicate.carrier_whatsapp");
        assertThat(BusinessRuleException.duplicateCarrierWhatsapp().field()).contains("whatsappNumber");
        assertThat(BusinessRuleException.duplicateCarrierEmployee().field()).contains("employeeId");
        assertThat(BusinessRuleException.duplicateCarrierUser().field()).contains("userId");
        assertThat(BusinessRuleException.duplicateUsername().resolvedMessageKey())
                .isEqualTo("business.duplicate.username");
        assertThat(BusinessRuleException.duplicateUsername().field()).contains("displayName");
        assertThat(BusinessRuleException.duplicateEmail().resolvedMessageKey())
                .isEqualTo("business.duplicate.email");
        assertThat(BusinessRuleException.duplicateEmail().field()).contains("email");
        assertThat(BusinessRuleException.duplicatePhone().resolvedMessageKey())
                .isEqualTo("business.duplicate.phone");
        assertThat(BusinessRuleException.duplicatePhone().field()).contains("phone");
        assertThat(BusinessRuleException.clientTotalRejected().resolvedMessageKey())
                .isEqualTo(MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED);
        assertThat(BusinessRuleException.orderItemUnavailable().resolvedMessageKey())
                .isEqualTo("business.order.item_unavailable");
        assertThat(BusinessRuleException.orderEmpty().resolvedMessageKey()).isEqualTo("business.order.empty");
        assertThat(BusinessRuleException.paymentNotVerified().resolvedMessageKey())
                .isEqualTo("business.payment.not_verified");
        assertThat(BusinessRuleException.paymentAlreadyCaptured().resolvedMessageKey())
                .isEqualTo("business.payment.already_captured");
        assertThat(BusinessRuleException.refundNotAllowed().resolvedMessageKey())
                .isEqualTo("business.refund.not_allowed");
    }

    @Test
    void forMessageKeyRejectsNullBlankAndUnsafeKeys() {
        assertThatThrownBy(() -> BusinessRuleException.forMessageKey(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> BusinessRuleException.forMessageKey(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessRuleException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BusinessRuleException.forMessageKey("Business.Rule"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ofRejectsNullViolation() {
        assertThatThrownBy(() -> BusinessRuleException.of(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void messageUsesStableDetailWithoutSecrets() {
        assertThat(BusinessRuleException.clientTotalRejected().getMessage())
                .isEqualTo(MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED)
                .doesNotContain("password")
                .doesNotContain("token");
    }
}
