package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.repository.CustomerConsentRepository;
import com.ikal.ops.customer.repository.CustomerConsentHistoryRepository;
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
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailPasswordRegistrationServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-13T10:00:00Z");

    @Mock private IkalCompanyRepository companyRepository;
    @Mock private AppUserRepository userRepository;
    @Mock private UserIdentityRepository identityRepository;
    @Mock private PasswordCredentialService credentialService;
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerConsentRepository consentRepository;
    @Mock private CustomerConsentHistoryRepository consentHistoryRepository;
    @Mock private IkalCompany company;
    @Mock private AppUser savedUser;
    @Mock private Customer savedCustomer;
    @Mock private AuditService auditService;

    private EmailPasswordRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new EmailPasswordRegistrationService(
                companyRepository,
                userRepository,
                identityRepository,
                credentialService,
                customerRepository,
                consentRepository,
                consentHistoryRepository,
                auditService,
                true,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void registersUnverifiedCustomerWithHashedCredentialBoundary() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(false);
        when(companyRepository.findByCode("IKAL")).thenReturn(Optional.of(company));
        when(company.getStatus()).thenReturn(CompanyStatus.ACTIVE);
        when(company.isDeleted()).thenReturn(false);
        when(company.getId()).thenReturn(companyId);
        when(userRepository.save(any(AppUser.class))).thenReturn(savedUser);
        when(savedUser.getId()).thenReturn(userId);
        when(savedUser.getUserType()).thenReturn(UserType.CUSTOMER);
        when(customerRepository.save(any(Customer.class))).thenReturn(savedCustomer);
        when(savedCustomer.getId()).thenReturn(customerId);
        when(savedCustomer.getStatus()).thenReturn(CustomerStatus.PENDING_VERIFICATION);
        when(consentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        EmailPasswordRegistrationResponse response = service.register(
                new EmailPasswordRegistrationRequest(
                        " USER@Example.COM ", "long password 123", " New Customer ", "+966500000000"));

        assertThat(response).isEqualTo(new EmailPasswordRegistrationResponse(
                userId, customerId, UserType.CUSTOMER, CustomerStatus.PENDING_VERIFICATION, true));
        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(userCaptor.getValue().getDisplayName()).isEqualTo("New Customer");
        assertThat(userCaptor.getValue().getUserType()).isEqualTo(UserType.CUSTOMER);
        assertThat(userCaptor.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(userCaptor.getValue().getPhone()).isEqualTo("+966500000000");

        ArgumentCaptor<UserIdentity> identityCaptor = ArgumentCaptor.forClass(UserIdentity.class);
        verify(identityRepository).save(identityCaptor.capture());
        assertThat(identityCaptor.getValue().getProvider()).isEqualTo(LoginProvider.LOCAL_PASSWORD);
        assertThat(identityCaptor.getValue().getProviderSubject()).isEqualTo("user@example.com");
        assertThat(identityCaptor.getValue().isVerified()).isFalse();
        assertThat(identityCaptor.getValue().getPhone()).isEqualTo("+966500000000");
        assertThat(identityCaptor.getValue().getLinkedAt()).isEqualTo(NOW);
        verify(credentialService).setPassword(userId, "long password 123", NOW, false);
        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertThat(customerCaptor.getValue().getAppUserId()).isEqualTo(userId);
        assertThat(customerCaptor.getValue().getFullName()).isEqualTo("New Customer");
        assertThat(customerCaptor.getValue().getStatus()).isEqualTo(CustomerStatus.PENDING_VERIFICATION);
        verify(auditService).recordUserCreated(
                companyId, null, userId, UserType.CUSTOMER, "CUSTOMER_SELF_REGISTRATION");
    }

    @Test
    void rejectsDuplicateEmailBeforeWritingAnything() {
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new EmailPasswordRegistrationRequest(
                        "user@example.com", "long password 123", "Customer", "+966500000000")))
                .isInstanceOf(BusinessRuleException.class);

        verify(companyRepository, never()).findByCode(any());
        verify(userRepository, never()).save(any());
        verify(identityRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
        verify(credentialService, never()).setPassword(any(), any(), any(), any(Boolean.class));
    }

    @Test
    void rejectsDuplicateUsernameWithFieldSpecificViolation() {
        when(userRepository.existsByDisplayNameIgnoreCaseAndUserTypeAndDeletedAtIsNull(
                "Customer", UserType.CUSTOMER)).thenReturn(true);

        assertThatThrownBy(() -> service.register(new EmailPasswordRegistrationRequest(
                        "user@example.com", "long password 123", " Customer ", "+966500000000")))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception -> {
                    assertThat(exception.resolvedMessageKey()).isEqualTo("business.duplicate.username");
                    assertThat(exception.field()).contains("displayName");
                });

        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicatePhoneWithFieldSpecificViolation() {
        when(userRepository.existsByPhoneAndUserTypeAndDeletedAtIsNull(
                "+966500000000", UserType.CUSTOMER)).thenReturn(true);

        assertThatThrownBy(() -> service.register(new EmailPasswordRegistrationRequest(
                        "user@example.com", "long password 123", "Customer", "+966500000000")))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception -> {
                    assertThat(exception.resolvedMessageKey()).isEqualTo("business.duplicate.phone");
                    assertThat(exception.field()).contains("phone");
                });

        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsRegistrationWhenDefaultCompanyIsNotActive() {
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(false);
        when(companyRepository.findByCode("IKAL")).thenReturn(Optional.of(company));
        when(company.getStatus()).thenReturn(CompanyStatus.SUSPENDED);

        assertThatThrownBy(() -> service.register(new EmailPasswordRegistrationRequest(
                        "user@example.com", "long password 123", "Customer", "+966500000000")))
                .isInstanceOf(BusinessRuleException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsRegistrationWhenDefaultCompanyDoesNotExistWithoutPartialWrites() {
        when(userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull("user@example.com")).thenReturn(false);
        when(companyRepository.findByCode("IKAL")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(new EmailPasswordRegistrationRequest(
                        "user@example.com", "long password 123", "Customer", "+966500000000")))
                .isInstanceOf(BusinessRuleException.class);

        verify(userRepository, never()).save(any());
        verify(identityRepository, never()).save(any());
        verify(customerRepository, never()).save(any());
        verify(credentialService, never()).setPassword(any(), any(), any(), any(Boolean.class));
    }
}
