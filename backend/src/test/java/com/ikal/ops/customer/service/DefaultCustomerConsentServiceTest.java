package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.ConsentType;
import com.ikal.ops.customer.domain.ConsentHistoryAction;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerConsent;
import com.ikal.ops.customer.domain.CustomerConsentHistory;
import com.ikal.ops.customer.repository.CustomerConsentHistoryRepository;
import com.ikal.ops.customer.repository.CustomerConsentRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerConsentServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerConsentRepository consentRepository;
    @Mock private CustomerConsentHistoryRepository historyRepository;
    @Mock private Customer customer;

    private DefaultCustomerConsentService service;
    private CurrentUser user;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        service = new DefaultCustomerConsentService(
                customerRepository, consentRepository, historyRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
        lenient().when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customer.getId()).thenReturn(customerId);
        lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
    }

    @Test
    void createsGrantForServerResolvedCustomerUsingServerTime() {
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.CUSTOMER_PRIVACY_NOTICE)).thenReturn(Optional.empty());
        when(consentRepository.save(any(CustomerConsent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerConsent consent = service.grant(
                ConsentType.CUSTOMER_PRIVACY_NOTICE, "MOBILE_APP", user);

        assertThat(consent.getCustomerId()).isEqualTo(customerId);
        assertThat(consent.getType()).isEqualTo(ConsentType.CUSTOMER_PRIVACY_NOTICE);
        assertThat(consent.isGranted()).isTrue();
        assertThat(consent.getGrantedAt()).isEqualTo(NOW);
        assertThat(consent.getSource()).isEqualTo("MOBILE_APP");
        assertThat(consent.getCreatedBy()).isEqualTo(user.userId());
        verify(consentRepository).save(consent);
        ArgumentCaptor<CustomerConsentHistory> event =
                ArgumentCaptor.forClass(CustomerConsentHistory.class);
        verify(historyRepository).save(event.capture());
        assertThat(event.getValue().getAction()).isEqualTo(ConsentHistoryAction.GRANTED);
        assertThat(event.getValue().getOccurredAt()).isEqualTo(NOW);
    }

    @Test
    void regrantsExistingWithdrawnConsentWithoutCreatingDuplicate() {
        CustomerConsent consent = new CustomerConsent(
                customerId, ConsentType.MARKETING, NOW.minusSeconds(120), "WEB");
        consent.withdraw(NOW.minusSeconds(60), "WEB");
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.MARKETING)).thenReturn(Optional.of(consent));
        when(consentRepository.save(consent)).thenReturn(consent);

        CustomerConsent result = service.grant(ConsentType.MARKETING, " MOBILE_APP ", user);

        assertThat(result).isSameAs(consent);
        assertThat(result.isGranted()).isTrue();
        assertThat(result.getGrantedAt()).isEqualTo(NOW);
        assertThat(result.getWithdrawnAt()).isNull();
        assertThat(result.getSource()).isEqualTo("MOBILE_APP");
        assertThat(result.getUpdatedBy()).isEqualTo(user.userId());
        verify(historyRepository).save(any(CustomerConsentHistory.class));
    }

    @Test
    void rejectsInvalidSourceWithoutSavingConsent() {
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.ANALYTICS_COOKIES)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.grant(
                        ConsentType.ANALYTICS_COOKIES, "<script>x</script>", user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("source is invalid");
        verify(consentRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void withdrawsExistingGrantUsingServerTimeAndActor() {
        CustomerConsent consent = new CustomerConsent(
                customerId, ConsentType.MARKETING, NOW.minusSeconds(60), "MOBILE_APP");
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.MARKETING)).thenReturn(Optional.of(consent));
        when(consentRepository.save(consent)).thenReturn(consent);

        CustomerConsent result = service.withdraw(ConsentType.MARKETING, " CUSTOMER_PORTAL ", user);

        assertThat(result).isSameAs(consent);
        assertThat(result.isGranted()).isFalse();
        assertThat(result.getGrantedAt()).isEqualTo(NOW.minusSeconds(60));
        assertThat(result.getWithdrawnAt()).isEqualTo(NOW);
        assertThat(result.getSource()).isEqualTo("CUSTOMER_PORTAL");
        assertThat(result.getUpdatedBy()).isEqualTo(user.userId());
        verify(consentRepository).save(consent);
        ArgumentCaptor<CustomerConsentHistory> event =
                ArgumentCaptor.forClass(CustomerConsentHistory.class);
        verify(historyRepository).save(event.capture());
        assertThat(event.getValue().getAction()).isEqualTo(ConsentHistoryAction.WITHDRAWN);
        assertThat(event.getValue().getOccurredAt()).isEqualTo(NOW);
    }

    @Test
    void repeatedWithdrawalIsIdempotentAndPreservesOriginalWithdrawalTime() {
        Instant firstWithdrawal = NOW.minusSeconds(30);
        CustomerConsent consent = new CustomerConsent(
                customerId, ConsentType.ANALYTICS_COOKIES, NOW.minusSeconds(60), "WEB");
        consent.withdraw(firstWithdrawal, "WEB");
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.ANALYTICS_COOKIES)).thenReturn(Optional.of(consent));
        CustomerConsent result = service.withdraw(
                ConsentType.ANALYTICS_COOKIES, "CUSTOMER_PORTAL", user);

        assertThat(result.isGranted()).isFalse();
        assertThat(result.getWithdrawnAt()).isEqualTo(firstWithdrawal);
        assertThat(result.getSource()).isEqualTo("WEB");
        verify(consentRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void rejectsWithdrawalWhenConsentRecordDoesNotExist() {
        when(consentRepository.findByCustomerIdAndTypeAndDeletedAtIsNull(
                customerId, ConsentType.TERMS_AND_CONDITIONS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.withdraw(
                        ConsentType.TERMS_AND_CONDITIONS, "CUSTOMER_PORTAL", user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(consentRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void rejectsIdentityWithoutCustomerProfileBeforeReadingConsent() {
        when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.grant(ConsentType.MARKETING, "WEB", user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(consentRepository, never())
                .findByCustomerIdAndTypeAndDeletedAtIsNull(any(), any());
        verify(consentRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void returnsOnlyCurrentCustomersHistoryNewestFirst() {
        CustomerConsent consent = new CustomerConsent(
                customerId, ConsentType.MARKETING, NOW.minusSeconds(60), "WEB");
        CustomerConsentHistory event = new CustomerConsentHistory(
                customerId, consent, ConsentType.MARKETING, ConsentHistoryAction.GRANTED,
                "WEB", NOW.minusSeconds(60), user.userId());
        when(historyRepository.findAllByCustomerIdOrderByOccurredAtDescIdDesc(customerId))
                .thenReturn(java.util.List.of(event));

        assertThat(service.history(user)).containsExactly(event);
    }

    @Test
    void rejectsCrossCompanyCustomerBeforeMutatingConsent() {
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.grant(ConsentType.MARKETING, "MOBILE_APP", user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(consentRepository, never())
                .findByCustomerIdAndTypeAndDeletedAtIsNull(any(), any());
        verify(consentRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void rejectsCrossCompanyCustomerBeforeReadingConsentHistory() {
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service.history(user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(historyRepository, never())
                .findAllByCustomerIdOrderByOccurredAtDescIdDesc(any());
    }
}
