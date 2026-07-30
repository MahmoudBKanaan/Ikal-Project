package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.hr.domain.HRRequestStatus;
import com.ikal.ops.hr.repository.HRRequestRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class HRRequestListingPersistenceContractTest {
    @Test
    void repositoryProvidesExplicitTenantFilteredSearch() throws Exception {
        assertThat(HRRequestRepository.class.getMethod("searchAccessible", UUID.class,
                UUID.class, HRRequestStatus.class).getReturnType()).isEqualTo(List.class);
    }

    @Test
    void readPermissionIsSeededBilinguallyAndIdempotently() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V134__seed_hr_request_read_permission.sql"));
        assertThat(sql).contains("'hr.request.read'")
                .contains("'Read HR requests'")
                .contains("'عرض طلبات الموارد البشرية'")
                .contains("ON CONFLICT (code) DO UPDATE");
    }
}
