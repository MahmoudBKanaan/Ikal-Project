package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.complaint.dto.CreateCustomerComplaintRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("unit")
class CustomerComplaintAccessContractTest {

    @Test
    void customerComplaintSurfaceIsAuthenticatedAndHasNoCallerControlledCustomerId() {
        RequestMapping mapping = CustomerComplaintController.class.getAnnotation(RequestMapping.class);
        assertThat(mapping.value()).containsExactly("/api/v1/customer/complaints");

        Method list = Arrays.stream(CustomerComplaintController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("list")).findFirst().orElseThrow();
        Method create = Arrays.stream(CustomerComplaintController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("create")).findFirst().orElseThrow();
        assertThat(list.getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(create.getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(Arrays.stream(list.getParameters()).map(Parameter::getName))
                .doesNotContain("customerId");
        assertThat(Arrays.stream(create.getParameters()).map(Parameter::getName))
                .doesNotContain("customerId");
        assertThat(Arrays.stream(CreateCustomerComplaintRequest.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName)).doesNotContain("customerId");
    }

    @Test
    void customerProjectionCannotExposeOwnershipOrInternalWorkflowFields() {
        assertThat(Arrays.stream(CustomerComplaintSummary.class.getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName))
                .doesNotContain("customerId", "description", "assignedTo", "deletedAt",
                        "deletedBy", "updatedBy", "version");
    }
}
