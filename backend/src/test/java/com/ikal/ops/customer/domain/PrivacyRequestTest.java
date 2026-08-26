package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.BusinessRuleException;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PrivacyRequestTest {
    @Test
    void resolveRequiresAuditAcknowledgementAndApprovedOutcome() {
        PrivacyRequest request = new PrivacyRequest(
                UUID.randomUUID(), PrivacyRequestType.EXPORT, "Need a copy", UUID.randomUUID());

        assertThatThrownBy(() -> request.resolve(
                        PrivacyRequestOutcome.COMPLETED, "Approved export", null, false, 0L,
                        UUID.randomUUID()))
                .isInstanceOf(BusinessRuleException.class);

        request.resolve(
                PrivacyRequestOutcome.REJECTED, "Not eligible under retention", "Rejected", true, 0L,
                UUID.randomUUID());
        assertThat(request.getStatus()).isEqualTo(PrivacyRequestStatus.REJECTED);
        assertThat(request.getOutcome()).isEqualTo(PrivacyRequestOutcome.REJECTED);

        assertThatThrownBy(() -> request.resolve(
                        PrivacyRequestOutcome.COMPLETED, "Second resolve", null, true, 0L,
                        UUID.randomUUID()))
                .isInstanceOf(BusinessRuleException.class);
    }
}
