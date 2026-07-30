package com.ikal.ops.complaint.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class ComplaintReplyRepositoryTest {
    @Test
    void exposesChronologicalManagementAndCustomerVisibleReplyQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(ComplaintReplyRepository.class);
        assertThat(ComplaintReplyRepository.class.getMethod(
                        "findByComplaintIdOrderByCreatedAtAscIdAsc", UUID.class)
                .getReturnType()).isEqualTo(List.class);
        assertThat(ComplaintReplyRepository.class.getMethod(
                        "findByComplaintIdAndCustomerVisibleTrueOrderByCreatedAtAscIdAsc",
                        UUID.class)
                .getReturnType()).isEqualTo(List.class);
    }
}
