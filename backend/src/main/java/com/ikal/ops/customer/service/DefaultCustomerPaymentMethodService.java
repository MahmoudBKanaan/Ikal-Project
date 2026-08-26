package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.customer.repository.CustomerPaymentMethodRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerPaymentMethodService implements CustomerPaymentMethodService {
    private final CustomerRepository customerRepository;
    private final CustomerPaymentMethodRepository paymentMethodRepository;

    public DefaultCustomerPaymentMethodService(CustomerRepository customerRepository,
            CustomerPaymentMethodRepository paymentMethodRepository) {
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.paymentMethodRepository = Objects.requireNonNull(paymentMethodRepository);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerPaymentMethod> list(CurrentUser user) {
        Customer customer = currentCustomer(user);
        return paymentMethodRepository
                .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultMethodDescCreatedAtAsc(
                        customer.getId());
    }

    @Override
    @Transactional
    public CustomerPaymentMethod makeDefault(UUID paymentMethodId, CurrentUser user) {
        Customer customer = currentCustomer(user);
        CustomerPaymentMethod selected = owned(paymentMethodId, customer, user);
        if (selected.isDefaultMethod()) return selected;
        paymentMethodRepository
                .findByCustomerIdAndDefaultMethodTrueAndDeletedAtIsNull(customer.getId())
                .ifPresent(previous -> {
                    previous.clearDefault();
                    previous.markUpdated(user.userId());
                    paymentMethodRepository.saveAndFlush(previous);
                });
        selected.makeDefault();
        selected.markUpdated(user.userId());
        return paymentMethodRepository.save(selected);
    }

    @Override
    @Transactional
    public void delete(UUID paymentMethodId, CurrentUser user) {
        Customer customer = currentCustomer(user);
        CustomerPaymentMethod selected = owned(paymentMethodId, customer, user);
        boolean wasDefault = selected.isDefaultMethod();
        selected.markDeleted(user.userId());
        paymentMethodRepository.saveAndFlush(selected);
        if (wasDefault) {
            paymentMethodRepository
                    .findAllByCustomerIdAndDeletedAtIsNullOrderByDefaultMethodDescCreatedAtAsc(
                            customer.getId())
                    .stream().findFirst().ifPresent(next -> {
                        next.makeDefault();
                        next.markUpdated(user.userId());
                        paymentMethodRepository.save(next);
                    });
        }
    }

    private Customer currentCustomer(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.belongsToIkalCompany(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }

    private CustomerPaymentMethod owned(UUID id, Customer customer, CurrentUser user) {
        Objects.requireNonNull(id, "paymentMethodId is required");
        CustomerPaymentMethod result = paymentMethodRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("paymentMethod"));
        if (!result.belongsToCustomer(customer.getId())
                || !result.belongsToIkalCompany(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("paymentMethod");
        }
        return result;
    }
}
