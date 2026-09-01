package com.ikal.ops.complaint.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Tag("unit")
class ComplaintRepositoryTest {
    @Test
    void exposesSoftDeleteAwareCustomerAndWorkflowQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(ComplaintRepository.class);
        Method byId = ComplaintRepository.class.getMethod(
                "findByIdAndDeletedAtIsNull", UUID.class);
        Method byCustomer = ComplaintRepository.class.getMethod(
                "findByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);
        Method byOrder = ComplaintRepository.class.getMethod(
                "findByOrderIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);
        Method byBrandStatus = ComplaintRepository.class.getMethod(
                "findByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc",
                UUID.class, ComplaintStatus.class);
        Method byAssigneeStatus = ComplaintRepository.class.getMethod(
                "findByAssignedToAndStatusAndDeletedAtIsNullOrderByCreatedAtAsc",
                UUID.class, ComplaintStatus.class);
        Method managementSearch = ComplaintRepository.class.getMethod(
                "searchManagementComplaints",
                UUID.class, UUID.class, UUID.class, UUID.class,
                ComplaintCategory.class, ComplaintStatus.class, boolean.class, String.class,
                Instant.class, Instant.class, Pageable.class);

        assertThat(byId.getReturnType()).isEqualTo(Optional.class);
        assertThat(byCustomer.getReturnType()).isEqualTo(List.class);
        assertThat(byOrder.getReturnType()).isEqualTo(List.class);
        assertThat(byBrandStatus.getReturnType()).isEqualTo(List.class);
        assertThat(byAssigneeStatus.getReturnType()).isEqualTo(List.class);
        assertThat(managementSearch.getReturnType()).isEqualTo(Page.class);
        assertThat(managementSearch.getAnnotation(Query.class).value())
                .contains("ComplaintStatus.OPEN", "ComplaintStatus.IN_REVIEW",
                        "ComplaintStatus.WAITING_CUSTOMER")
                .doesNotContain("ComplaintStatus.RESOLVED", "ComplaintStatus.REJECTED",
                        "ComplaintStatus.CLOSED");
    }
}
