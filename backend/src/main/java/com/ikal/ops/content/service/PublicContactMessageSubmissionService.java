package com.ikal.ops.content.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.dto.PublicContactMessageRequest;
import com.ikal.ops.content.dto.PublicContactMessageSubmissionResponse;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional public contact-form submission boundary. */
@Service
public class PublicContactMessageSubmissionService {
    private final IkalCompanyRepository companies;
    private final ContactMessageRepository messages;
    private final ContactFormAbuseProtection abuseProtection;
    private final String companyCode;
    private final Clock clock;

    @Autowired
    public PublicContactMessageSubmissionService(
            IkalCompanyRepository companies,
            ContactMessageRepository messages,
            ContactFormAbuseProtection abuseProtection,
            @Value("${ikal.public.company-code:IKAL}") String companyCode) {
        this(companies, messages, abuseProtection, companyCode, Clock.systemUTC());
    }

    PublicContactMessageSubmissionService(
            IkalCompanyRepository companies,
            ContactMessageRepository messages,
            ContactFormAbuseProtection abuseProtection,
            String companyCode,
            Clock clock) {
        this.companies = Objects.requireNonNull(companies, "companies is required");
        this.messages = Objects.requireNonNull(messages, "messages is required");
        this.abuseProtection = Objects.requireNonNull(abuseProtection, "abuseProtection is required");
        this.companyCode = Objects.requireNonNull(companyCode, "companyCode is required").trim();
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public PublicContactMessageSubmissionResponse submit(
            PublicContactMessageRequest request, String clientIp) {
        PublicContactMessageRequest form = Objects.requireNonNull(request, "request is required");
        abuseProtection.verify(clientIp, form.captchaToken(), form.website());
        IkalCompany company = companies.findByCodeAndStatusAndDeletedAtIsNull(
                        companyCode, CompanyStatus.ACTIVE)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("company"));
        Instant submittedAt = clock.instant();
        ContactMessage message = messages.save(new ContactMessage(
                company.getId(), form.senderName(), form.senderEmail(), form.senderPhone(),
                form.subject(), form.messageBody(), form.sourcePage(), form.sourceApp(), submittedAt));
        return new PublicContactMessageSubmissionResponse(
                message.getId(), message.getStatus(), message.getSubmittedAt());
    }
}
