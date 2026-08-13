package com.ikal.ops.security.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.ConsentHistoryAction;
import com.ikal.ops.customer.domain.ConsentType;
import com.ikal.ops.customer.domain.CustomerConsent;
import com.ikal.ops.customer.domain.CustomerConsentHistory;
import com.ikal.ops.customer.repository.CustomerConsentHistoryRepository;
import com.ikal.ops.customer.repository.CustomerConsentRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.organization.domain.CompanyStatus;
import com.ikal.ops.organization.domain.IkalCompany;
import com.ikal.ops.organization.repository.IkalCompanyRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.domain.LoginProvider;
import com.ikal.ops.security.domain.UserIdentity;
import com.ikal.ops.security.domain.UserType;
import com.ikal.ops.security.dto.EmailPasswordRegistrationRequest;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import com.ikal.ops.security.mapper.AuthMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

/** Public self-registration boundary. SKB v3 permits this flow for customer accounts only. */
@Service
public class EmailPasswordRegistrationService {

    static final String DEFAULT_COMPANY_CODE = "IKAL";
    static final String REGISTRATION_CONSENT_SOURCE = "MOBILE_REGISTRATION";

    private final IkalCompanyRepository companyRepository;
    private final AppUserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final PasswordCredentialService credentialService;
    private final CustomerRepository customerRepository;
    private final CustomerConsentRepository consentRepository;
    private final CustomerConsentHistoryRepository consentHistoryRepository;
    private final boolean requireEmailVerification;
    private final Clock clock;
    private final AuditService auditService;

    @org.springframework.beans.factory.annotation.Autowired
    public EmailPasswordRegistrationService(
            IkalCompanyRepository companyRepository,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            PasswordCredentialService credentialService,
            CustomerRepository customerRepository,
            CustomerConsentRepository consentRepository,
            CustomerConsentHistoryRepository consentHistoryRepository,
            AuditService auditService,
            @Value("${ikal.auth.registration.require-email-verification:true}")
                    boolean requireEmailVerification) {
        this(companyRepository, userRepository, identityRepository, credentialService,
                customerRepository, consentRepository, consentHistoryRepository, auditService,
                requireEmailVerification, Clock.systemUTC());
    }

    EmailPasswordRegistrationService(
            IkalCompanyRepository companyRepository,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            PasswordCredentialService credentialService,
            CustomerRepository customerRepository,
            CustomerConsentRepository consentRepository,
            CustomerConsentHistoryRepository consentHistoryRepository,
            AuditService auditService,
            boolean requireEmailVerification,
            Clock clock) {
        this.companyRepository = Objects.requireNonNull(companyRepository, "companyRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.credentialService = Objects.requireNonNull(credentialService, "credentialService is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.consentRepository = Objects.requireNonNull(consentRepository, "consentRepository is required");
        this.consentHistoryRepository = Objects.requireNonNull(
                consentHistoryRepository, "consentHistoryRepository is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.requireEmailVerification = requireEmailVerification;
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public EmailPasswordRegistrationResponse register(EmailPasswordRegistrationRequest request) {
        Objects.requireNonNull(request, "request is required");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String displayName = request.displayName().trim();
        String phone = request.phone().trim();
        if (userRepository.existsByDisplayNameIgnoreCaseAndUserTypeAndDeletedAtIsNull(
                displayName, UserType.CUSTOMER)) {
            throw BusinessRuleException.duplicateUsername();
        }
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw BusinessRuleException.duplicateEmail();
        }
        if (userRepository.existsByPhoneAndUserTypeAndDeletedAtIsNull(phone, UserType.CUSTOMER)) {
            throw BusinessRuleException.duplicatePhone();
        }

        IkalCompany company = companyRepository.findByCode(DEFAULT_COMPANY_CODE)
                .filter(value -> value.getStatus() == CompanyStatus.ACTIVE && !value.isDeleted())
                .orElseThrow(BusinessRuleException::generic);

        AppUser newUser = new AppUser(company.getId(), email, displayName, UserType.CUSTOMER);
        newUser.changePhone(phone);
        AppUser user = userRepository.save(newUser);
        Instant registeredAt = Instant.now(clock);
        identityRepository.save(new UserIdentity(
                user.getId(),
                LoginProvider.LOCAL_PASSWORD,
                email,
                email,
                phone,
                !requireEmailVerification,
                registeredAt));
        if (!requireEmailVerification) {
            identityRepository.save(new UserIdentity(
                    user.getId(),
                    LoginProvider.WHATSAPP_OTP,
                    phone.substring(1),
                    email,
                    phone,
                    true,
                    registeredAt));
        }
        credentialService.setPassword(user.getId(), request.password(), registeredAt, false);
        Customer newCustomer = new Customer(
                company.getId(), user.getId(), displayName, phone, email);
        if (!requireEmailVerification) newCustomer.activate();
        Customer customer = customerRepository.save(newCustomer);
        recordRequiredConsent(customer.getId(), user.getId(), registeredAt);
        auditService.recordUserCreated(
                company.getId(), null, user.getId(), UserType.CUSTOMER, "CUSTOMER_SELF_REGISTRATION");

        return AuthMapper.INSTANCE.toRegistrationResponse(user, customer, requireEmailVerification);
    }

    private void recordRequiredConsent(UUID customerId, UUID userId, Instant occurredAt) {
        for (ConsentType type : java.util.List.of(
                ConsentType.TERMS_AND_CONDITIONS, ConsentType.CUSTOMER_PRIVACY_NOTICE)) {
            CustomerConsent consent = consentRepository.save(new CustomerConsent(
                    customerId, type, occurredAt, REGISTRATION_CONSENT_SOURCE));
            consentHistoryRepository.save(new CustomerConsentHistory(
                    customerId,
                    consent,
                    type,
                    ConsentHistoryAction.GRANTED,
                    REGISTRATION_CONSENT_SOURCE,
                    occurredAt,
                    userId));
        }
    }
}
