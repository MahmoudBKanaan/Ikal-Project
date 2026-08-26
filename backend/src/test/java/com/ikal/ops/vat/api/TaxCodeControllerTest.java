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
class TaxCodeControllerTest {
    @Mock private VatManagementService vat;

    @Test
    void listsTaxCodesForTheRequestedLegalEntity() {
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "finance", Set.of("vat.read"), Set.of());
        when(vat.listCodes(legalEntityId, user)).thenReturn(List.of());

        var response = new TaxCodeController(vat).list(user, legalEntityId);

        assertThat(response.data()).isEmpty();
        verify(vat).listCodes(legalEntityId, user);
    }
}
