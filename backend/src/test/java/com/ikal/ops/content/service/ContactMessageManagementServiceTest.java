package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.content.repository.ContentCommandReceiptRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ContactMessageManagementServiceTest {
    @Test
    void resolvesWithAuthenticatedActorAuditMetadataAndReceipt() throws Exception {
        Instant now = Instant.parse("2026-08-20T12:00:00Z");
        ContactMessageRepository messages = mock(ContactMessageRepository.class);
        ContentCommandReceiptRepository receipts = mock(ContentCommandReceiptRepository.class);
        PermissionService permissions = mock(PermissionService.class);
        AuditService audits = mock(AuditService.class);
        ContactMessageManagementService service = new ContactMessageManagementService(
                messages, receipts, permissions, audits, Clock.fixed(now, ZoneOffset.UTC));
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "support",
                Set.of("content.manage"), Set.of());
        ContactMessage message = new ContactMessage(actor.ikalCompanyId(), "Ahmed", null,
                "+966501234567", "ahmed@example.com", "Please help", "/contact", "web", now);
        UUID id = assignId(message);
        when(messages.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
                .thenReturn(Optional.of(message));
        when(receipts.findByCompanyIdAndKey(actor.ikalCompanyId(), "resolve-1234"))
                .thenReturn(Optional.empty());

        var result = service.resolve(id, "  Customer contacted  ", "resolve-1234", actor);

        assertThat(result.status()).isEqualTo(ContactMessageStatus.RESOLVED);
        assertThat(result.resolvedBy()).isEqualTo(actor.userId());
        assertThat(result.resolvedAt()).isEqualTo(now);
        assertThat(result.resolutionNote()).isEqualTo("Customer contacted");
        verify(permissions).require(actor, "content.manage",
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        verify(messages).save(message);
        verify(receipts).save(any());
        verify(audits).record(any());
    }

    private static UUID assignId(ContactMessage message) throws Exception {
        UUID id = UUID.randomUUID();
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(message, id);
        return id;
    }
}
