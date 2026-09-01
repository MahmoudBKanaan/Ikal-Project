package com.ikal.ops.payment.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PaginationRequest;
import org.junit.jupiter.api.Test;

class PaymentSearchQueryTest {
    @Test
    void normalizesProviderForTheCaseInsensitiveRepositoryComparison() {
        PaymentSearchQuery query = new PaymentSearchQuery(
                null, null, null, null, null, null, "  Moyasar  ",
                null, null, PaginationRequest.defaults());

        assertThat(query.provider()).isEqualTo("MOYASAR");
    }

    @Test
    void keepsAnOmittedProviderNullForUnfilteredOrderPaymentSearches() {
        PaymentSearchQuery query = new PaymentSearchQuery(
                null, null, null, null, null, null, "   ",
                null, null, PaginationRequest.defaults());

        assertThat(query.provider()).isNull();
    }
}
