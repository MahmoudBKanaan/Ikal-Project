package com.ikal.ops.file.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class FileUploadTicketTest {
    private static final Instant EXPIRES_AT = Instant.parse("2026-07-15T12:10:00Z");

    @Test
    void createsPendingTenantScopedTicketAndCompletesExactlyOnceBeforeExpiry() {
        UUID companyId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(companyId, UUID.randomUUID());

        assertThat(ticket.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(ticket.getPurpose()).isEqualTo(FilePurpose.EMPLOYEE_DOCUMENT);
        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        ticket.complete(EXPIRES_AT.minusSeconds(1));
        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.COMPLETED);
        assertThatThrownBy(() -> ticket.complete(EXPIRES_AT.minusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("upload ticket has already been completed");
    }

    @Test
    void rejectsCompletionAtOrAfterExpiry() {
        FileUploadTicket ticket = ticket(UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> ticket.complete(EXPIRES_AT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("upload ticket has expired");
        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
    }

    @Test
    void abandonsPendingTicketsWithoutCompletingThem() {
        UUID actorId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(UUID.randomUUID(), actorId);

        ticket.abandon(actorId);

        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        assertThat(ticket.isDeleted()).isTrue();
        assertThat(ticket.getDeletedBy()).isEqualTo(actorId);
    }

    @Test
    void bindsPublicCompletionTokenOnceOnlyForAnonymousTicket() {
        String hash = "a".repeat(64);
        FileUploadTicket ticket = ticket(UUID.randomUUID(), null);

        ticket.bindPublicCompletionTokenHash(hash);
        assertThat(ticket.matchesPublicCompletionTokenHash(hash)).isTrue();
        assertThat(ticket.matchesPublicCompletionTokenHash("b".repeat(64))).isFalse();
        assertThatThrownBy(() -> ticket.bindPublicCompletionTokenHash(hash))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ticket(UUID.randomUUID(), UUID.randomUUID())
                .bindPublicCompletionTokenHash(hash))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mapsSensitiveTicketMetadataWithStringEnums() throws Exception {
        assertThat(FileUploadTicket.class.getSuperclass()).isEqualTo(IkalScopedEntity.class);
        assertThat(FileUploadTicket.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(FileUploadTicket.class.getAnnotation(Table.class).name())
                .isEqualTo("file_upload_tickets");
        Column storageKey = FileUploadTicket.class.getDeclaredField("storageKey")
                .getAnnotation(Column.class);
        assertThat(storageKey.unique()).isTrue();
        assertThat(storageKey.length()).isEqualTo(1024);
        assertThat(FileUploadTicket.class.getDeclaredField("purpose")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(FileUploadTicket.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static FileUploadTicket ticket(UUID companyId, UUID uploadedBy) {
        return new FileUploadTicket(companyId, "document.pdf", "document.pdf",
                OpaqueStorageKey.generate(), "application/pdf", 1024,
                FilePurpose.EMPLOYEE_DOCUMENT, uploadedBy, EXPIRES_AT);
    }
}
