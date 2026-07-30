package com.ikal.ops.security.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.customer.domain.Customer;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public self-registration boundary. SKB v3 permits this flow for customer accounts only. */
@Service
public class EmailPasswordRegistrationService {

    static final String DEFAULT_COMPANY_CODE = "IKAL";

    private final IkalCompanyRepository companyRepository;
    private final AppUserRepository userRepository;
    private final UserIdentityRepository identityRepository;
    private final PasswordCredentialService credentialService;
    private final CustomerRepository customerRepository;
    private final Clock clock;
    private final AuditService auditService;

    @org.springframework.beans.factory.annotation.Autowired
    public EmailPasswordRegistrationService(
            IkalCompanyRepository companyRepository,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            PasswordCredentialService credentialService,
            CustomerRepository customerRepository,
            AuditService auditService) {
        this(companyRepository, userRepository, identityRepository, credentialService,
                customerRepository, auditService, Clock.systemUTC());
    }

    EmailPasswordRegistrationService(
            IkalCompanyRepository companyRepository,
            AppUserRepository userRepository,
            UserIdentityRepository identityRepository,
            PasswordCredentialService credentialService,
            CustomerRepository customerRepository,
            AuditService auditService,
            Clock clock) {
        this.companyRepository = Objects.requireNonNull(companyRepository, "companyRepository is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
        this.identityRepository = Objects.requireNonNull(identityRepository, "identityRepository is required");
        this.credentialService = Objects.requireNonNull(credentialService, "credentialService is required");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public EmailPasswordRegistrationResponse register(EmailPasswordRegistrationRequest request) {
        Objects.requireNonNull(request, "request is required");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw BusinessRuleException.duplicateEmail();
        }

        IkalCompany company = companyRepository.findByCode(DEFAULT_COMPANY_CODE)
                .filter(value -> value.getStatus() == CompanyStatus.ACTIVE && !value.isDeleted())
                .orElseThrow(BusinessRuleException::generic);

        AppUser newUser = new AppUser(company.getId(), email, request.displayName().trim(), UserType.CUSTOMER);
        newUser.changePhone(request.phone());
        AppUser user = userRepository.save(newUser);
        Instant registeredAt = Instant.now(clock);
        identityRepository.save(new UserIdentity(
                user.getId(),
                LoginProvider.LOCAL_PASSWORD,
                email,
                email,
                request.phone(),
                false,
                registeredAt));
        credentialService.setPassword(user.getId(), request.password(), registeredAt, false);
        Customer customer = customerRepository.save(new Customer(
                company.getId(), user.getId(), request.displayName(), request.phone(), email));
        auditService.recordUserCreated(
                company.getId(), null, user.getId(), UserType.CUSTOMER, "CUSTOMER_SELF_REGISTRATION");

        return AuthMapper.INSTANCE.toRegistrationResponse(user, customer, true);
    }
}
