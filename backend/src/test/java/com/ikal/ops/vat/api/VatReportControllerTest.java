package com.ikal.ops.vat.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.vat.service.VatManagementService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VatReportControllerTest {
    @Mock private VatManagementService vat;

    @Test
    void listsVatReportsForTheRequestedLegalEntity() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "finance", Set.of("vat.read"), Set.of());
        when(vat.listReports(legalEntityId, user)).thenReturn(List.of());

        var response = new VatReportController(vat).list(user, legalEntityId);

        assertThat(response.data()).isEmpty();
        verify(vat).listReports(legalEntityId, user);
    }
}
