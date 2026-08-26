package com.ikal.ops.customer.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerAddress;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerMaskingTest {

    @Test
    void managementSummaryDoesNotExposeRawPhoneWithoutSensitiveRead() {
        Customer customer = new Customer(
                UUID.randomUUID(), null, "سارة العتيبي", "+966501234567", "sara@example.com");

        ManagementCustomerSummary response = ManagementCustomerSummary.from(customer, false);

        assertThat(response.phone()).isEqualTo("********4567");
        assertThat(response.toString()).doesNotContain("+966501234567");
        assertThat(response.fullName()).isEqualTo("سارة العتيبي");
    }

    @Test
    void managementAddressDoesNotExposeLocationOrCoordinatesWithoutSensitiveRead() {
        CustomerAddress address = new CustomerAddress(
                UUID.randomUUID(), "المنزل", "الرياض", "الياسمين",
                "شارع أنس بن مالك، مبنى ١٠",
                new BigDecimal("24.713600"), new BigDecimal("46.675300"), true);

        ManagementCustomerAddressResponse response =
                ManagementCustomerAddressResponse.from(
                        address, false, null, null, null, null);

        assertThat(response.city()).isEqualTo("***");
        assertThat(response.district()).isEqualTo("***");
        assertThat(response.addressLine()).isEqualTo("***");
        assertThat(response.latitude()).isNull();
        assertThat(response.longitude()).isNull();
        assertThat(response.toString())
                .doesNotContain(
                        "الرياض", "الياسمين", "شارع أنس بن مالك",
                        "24.713600", "46.675300");
        assertThat(response.label()).isEqualTo("المنزل");
        assertThat(response.defaultAddress()).isTrue();
    }
}
