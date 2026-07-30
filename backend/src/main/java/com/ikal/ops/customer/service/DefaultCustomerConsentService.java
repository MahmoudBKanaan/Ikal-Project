package com.ikal.ops.customer.service;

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
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerConsentService implements CustomerConsentService {
    private final CustomerRepository customerRepository;
    private final CustomerConsentRepository consentRepository;
    private final CustomerConsentHistoryRepository historyRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultCustomerConsentService(
            CustomerRepository customerRepository,
            CustomerConsentRepository consentRepository,
            CustomerConsentHistoryRepository historyRepository) {
        this(customerRepository, consentRepository, historyRepository, Clock.systemUTC());
    }

    DefaultCustomerConsentService(
            CustomerRepository customerRepository,
            CustomerConsentRepository consentRepository,
            CustomerConsentHistoryRepository historyRepository,
            Clock clock) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.consentRepository = Objects.requireNonNull(
                consentRepository, "consentRepository is required");
        this.historyRepository = Objects.requireNonNull(
                historyRepository, "historyRepository is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public CustomerConsent grant(ConsentType type, String source, CurrentUser user) {
        Objects.requireNonNull(type, "type is required");
        Customer customer = currentCustomerForUpdate(user);
        Instant now = clock.instant();
        CustomerConsent consent = consentRepository
                .findByCustomerIdAndTypeAndDeletedAtIsNull(customer.getId(), type)
                .map(existing -> {
                    existing.grant(now, source);
                    existing.markUpdated(user.userId());
                    return existing;
                })
                .orElseGet(() -> {
                    CustomerConsent created = new CustomerConsent(
                            customer.getId(), type, now, source);
                    created.markCreated(user.userId());
                    return created;
                });
        CustomerConsent saved = consentRepository.save(consent);
        historyRepository.save(new CustomerConsentHistory(
                customer.getId(), saved, type, ConsentHistoryAction.GRANTED,
                saved.getSource(), now, user.userId()));
        return saved;
    }

    @Override
    @Transactional
    public CustomerConsent withdraw(ConsentType type, String source, CurrentUser user) {
        Objects.requireNonNull(type, "type is required");
        Customer customer = currentCustomerForUpdate(user);
        CustomerConsent consent = consentRepository
                .findByCustomerIdAndTypeAndDeletedAtIsNull(customer.getId(), type)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customerConsent"));
        boolean wasGranted = consent.isGranted();
        consent.withdraw(clock.instant(), source);
        if (!wasGranted) {
            return consent;
        }
        consent.markUpdated(user.userId());
        CustomerConsent saved = consentRepository.save(consent);
        historyRepository.save(new CustomerConsentHistory(
                customer.getId(), saved, type, ConsentHistoryAction.WITHDRAWN,
                saved.getSource(), saved.getWithdrawnAt(), user.userId()));
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerConsentHistory> history(CurrentUser user) {
        Customer customer = currentCustomer(user);
        return historyRepository.findAllByCustomerIdOrderByOccurredAtDescIdDesc(customer.getId());
    }

    private Customer currentCustomerForUpdate(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }

    private Customer currentCustomer(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }
}
