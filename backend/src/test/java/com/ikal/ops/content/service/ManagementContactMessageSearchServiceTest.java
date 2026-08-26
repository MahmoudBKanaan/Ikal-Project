package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.ManagementContactMessageSummary;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ManagementContactMessageSearchServiceTest {
    @Mock private ContactMessageRepository messages;
    @Mock private PermissionService permissions;

    @Test
    void authorizesCompanyScopeBeforeSearchingAndMapsTriageFields() throws Exception {
        CurrentUser actor = actor();
        ContactMessage message = message(actor.ikalCompanyId());
        when(messages.searchManagement(actor.ikalCompanyId(), ContactMessageStatus.NEW, "Ahmed"))
                .thenReturn(List.of(message));
        ManagementContactMessageSearchService service =
                new ManagementContactMessageSearchService(messages, permissions);

        List<ManagementContactMessageSummary> result =
                service.search(ContactMessageStatus.NEW, "  Ahmed  ", actor);

        var ordered = inOrder(permissions, messages);
        ordered.verify(permissions).require(actor,
                ManagementContactMessageSearchService.READ_PERMISSION,
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        ordered.verify(messages).searchManagement(
                actor.ikalCompanyId(), ContactMessageStatus.NEW, "Ahmed");
        assertThat(result).singleElement().satisfies(summary -> {
            assertThat(summary.id()).isEqualTo(message.getId());
            assertThat(summary.sourcePage()).isEqualTo("/contact");
            assertThat(summary.sourceApp()).isNull();
            assertThat(summary.status()).isEqualTo(ContactMessageStatus.NEW);
            assertThat(summary.submittedAt()).isEqualTo(message.getSubmittedAt());
        });
        String serialized = result.get(0).toString();
        assertThat(serialized).doesNotContain("Ahmed", "ahmed@example.com", "+966501234567",
                "أحتاج إلى المساعدة", "Help");
    }

    @Test
    void blankQueryBecomesUnfilteredCompanySearch() {
        CurrentUser actor = actor();
        when(messages.searchManagement(actor.ikalCompanyId(), null, null)).thenReturn(List.of());
        ManagementContactMessageSearchService service =
                new ManagementContactMessageSearchService(messages, permissions);

        assertThat(service.search(null, "   ", actor)).isEmpty();

        verify(messages).searchManagement(actor.ikalCompanyId(), null, null);
    }

    @Test
    void rejectsMissingActorAndOversizedQueryWithoutRepositoryAccess() {
        ManagementContactMessageSearchService service =
                new ManagementContactMessageSearchService(messages, permissions);

        assertThatThrownBy(() -> service.search(null, null, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> service.search(null, "q".repeat(256), actor()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("query is invalid");
    }

    @Test
    void deniedCompanyScopedPermissionPreventsContactPiiQuery() {
        CurrentUser actor = actor();
        RequiredScope companyScope = RequiredScope.ikalCompany(actor.ikalCompanyId());
        doThrow(new AccessDeniedException("denied")).when(permissions).require(
                actor, ManagementContactMessageSearchService.READ_PERMISSION, companyScope);
        ManagementContactMessageSearchService service =
                new ManagementContactMessageSearchService(messages, permissions);

        assertThatThrownBy(() -> service.search(ContactMessageStatus.NEW, null, actor))
                .isInstanceOf(AccessDeniedException.class);

        verify(messages, never()).searchManagement(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private static ContactMessage message(UUID companyId) throws Exception {
        ContactMessage message = new ContactMessage(companyId, "Ahmed", "ahmed@example.com",
                "+966501234567", "Help", "أحتاج إلى المساعدة", "/contact", null,
                Instant.parse("2026-07-15T08:00:00Z"));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(message, UUID.randomUUID());
        message.markCreated(UUID.randomUUID());
        return message;
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "content-manager",
                Set.of(ManagementContactMessageSearchService.READ_PERMISSION), Set.of());
    }
}
