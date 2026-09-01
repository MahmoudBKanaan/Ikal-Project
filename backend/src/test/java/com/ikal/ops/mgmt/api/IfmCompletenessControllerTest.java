package com.ikal.ops.mgmt.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.hr.service.EmployeeExactScopeAuthorizer;
import com.ikal.ops.mgmt.service.ManagementDocumentService;
import com.ikal.ops.payroll.service.PayrollService;
import com.ikal.ops.recruitment.service.JobApplicationParentAuthorizer;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IfmCompletenessControllerTest {
    @Mock private ManagementDocumentService documents;
    @Mock private PayrollService payroll;
    @Mock private EmployeeExactScopeAuthorizer employeeScope;
    @Mock private JobApplicationParentAuthorizer applicationScope;

    @Test
    void listsApplicationNotesThroughManagementDocuments() {
        UUID applicationId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "manager", Set.of("recruitment.application.read"), Set.of());
        when(documents.listByParent("APPLICATION_NOTE", applicationId, user)).thenReturn(List.of());

        var response = new IfmCompletenessController(documents, payroll, employeeScope, applicationScope)
                .applicationNotes(user, applicationId);

        assertThat(response.data()).isEmpty();
        verify(applicationScope).require(applicationId, user);
        verify(documents).listByParent("APPLICATION_NOTE", applicationId, user);
    }
}
