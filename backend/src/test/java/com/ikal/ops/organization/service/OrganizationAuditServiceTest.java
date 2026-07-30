package com.ikal.ops.organization.service;

import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrganizationAuditServiceTest {
    @Mock private AuditService auditService;

    @Test
    void createsOrganizationAuditEventsThroughServiceBoundary() {
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        OrganizationAuditService service = new OrganizationAuditService(auditService);

        service.recordSensitiveRead("ikal_company", companyId);
        service.recordSensitiveWrite("department", departmentId);

        verify(auditService).recordSensitiveRead("ikal_company", companyId);
        verify(auditService).recordSensitiveWrite("department", departmentId);
    }
}
