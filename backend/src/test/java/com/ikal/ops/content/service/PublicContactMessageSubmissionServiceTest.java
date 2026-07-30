package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.PublicContactMessageRequest;
import com.ikal.ops.content.dto.PublicContactMessageSubmissionResponse;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicContactMessageSubmissionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-15T08:00:00Z");

    @Mock private IkalCompanyRepository companies;
    @Mock private ContactMessageRepository messages;
    @Mock private ContactFormAbuseProtection abuseProtection;

    @Test
    void checksAbuseThenActiveCompanyAndPersistsServerOwnedSubmission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        IkalCompany company = mock(IkalCompany.class);
        when(company.getId()).thenReturn(companyId);
        when(companies.findByCodeAndStatusAndDeletedAtIsNull("IKAL", CompanyStatus.ACTIVE))
                .thenReturn(Optional.of(company));
        when(messages.save(org.mockito.ArgumentMatchers.any(ContactMessage.class)))
                .thenAnswer(invocation -> {
                    ContactMessage saved = invocation.getArgument(0);
                    Field id = BaseEntity.class.getDeclaredField("id");
                    id.setAccessible(true);
                    id.set(saved, messageId);
                    return saved;
                });
        PublicContactMessageSubmissionService service = service();
        PublicContactMessageRequest request = request();

        PublicContactMessageSubmissionResponse response = service.submit(request, "203.0.113.10");

        var ordered = inOrder(abuseProtection, companies, messages);
        ordered.verify(abuseProtection).verify("203.0.113.10", "secret-challenge", "");
        ordered.verify(companies).findByCodeAndStatusAndDeletedAtIsNull("IKAL", CompanyStatus.ACTIVE);
        ArgumentCaptor<ContactMessage> saved = ArgumentCaptor.forClass(ContactMessage.class);
        ordered.verify(messages).save(saved.capture());
        assertThat(saved.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(saved.getValue().getStatus()).isEqualTo(ContactMessageStatus.NEW);
        assertThat(saved.getValue().getSubmittedAt()).isEqualTo(NOW);
        assertThat(response).isEqualTo(new PublicContactMessageSubmissionResponse(
                messageId, ContactMessageStatus.NEW, NOW));
    }

    @Test
    void rejectsWhenConfiguredPublicCompanyIsNotActiveOrAccessible() {
        when(companies.findByCodeAndStatusAndDeletedAtIsNull("IKAL", CompanyStatus.ACTIVE))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().submit(request(), "203.0.113.10"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void publicRequestAndReceiptDoNotExposeServerOwnedOrSensitiveFields() {
        assertThat(PublicContactMessageRequest.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("ikalCompanyId", "status", "submittedAt", "createdAt");
        assertThat(PublicContactMessageSubmissionResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("id", "status", "submittedAt")
                .doesNotContain("senderName", "senderPhone", "senderEmail", "messageBody");
        assertThat(request().toString()).doesNotContain(
                "Ahmed", "+966501234567", "ahmed@example.com", "Please contact me",
                "secret-challenge");
    }

    @Test
    void rateLimitedSubmissionDoesNotResolveTenantOrPersistContactPii() {
        PublicContactMessageRequest request = request();
        doThrow(RateLimitException.publicForm()).when(abuseProtection)
                .verify("203.0.113.10", request.captchaToken(), request.website());

        assertThatThrownBy(() -> service().submit(request, "203.0.113.10"))
                .isInstanceOf(RateLimitException.class);

        verify(companies, never()).findByCodeAndStatusAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(CompanyStatus.class));
        verify(messages, never()).save(org.mockito.ArgumentMatchers.any(ContactMessage.class));
    }

    private PublicContactMessageSubmissionService service() {
        return new PublicContactMessageSubmissionService(companies, messages, abuseProtection,
                "IKAL", Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static PublicContactMessageRequest request() {
        return new PublicContactMessageRequest("Ahmed", "+966501234567", "ahmed@example.com",
                "Help", "Please contact me", "/contact", "IKAL_PUBLIC_APP",
                "secret-challenge", "");
    }
}
