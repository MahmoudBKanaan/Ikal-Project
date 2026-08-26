package com.ikal.ops.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.LockModeType;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class CustomerRepositoryTest {

    @Test
    void providesIdentityAndSoftDeleteAwareCustomerLookups() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(CustomerRepository.class);
        Method byId = CustomerRepository.class.getMethod("findByIdAndDeletedAtIsNull", UUID.class);
        Method legacyByAppUser = CustomerRepository.class.getMethod("findByAppUserId", UUID.class);
        Method byAppUser = CustomerRepository.class.getMethod(
                "findByAppUserIdAndDeletedAtIsNull", UUID.class);
        Method publicRatingAuthors = CustomerRepository.class.getMethod(
                "findAllByIdInAndDeletedAtIsNull", Collection.class);
        Method byNormalizedPhone = CustomerRepository.class.getMethod(
                "findAllByNormalizedPhoneSearchTextAndDeletedAtIsNullOrderByCreatedAtDesc",
                String.class);
        Method lockedByAppUser = CustomerRepository.class.getMethod(
                "findForUpdateByAppUserId", UUID.class);
        Method lockedById = CustomerRepository.class.getMethod("findForUpdateById", UUID.class);
        Method companyExport = CustomerRepository.class.getMethod(
                "findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc",
                UUID.class);
        Method managementSearch = CustomerRepository.class.getMethod(
                "searchManagementCustomersNormalized",
                UUID.class,
                com.ikal.ops.customer.domain.CustomerStatus.class,
                String.class,
                String.class,
                String.class,
                Pageable.class);

        assertThat(byId.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(legacyByAppUser.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(byAppUser.getReturnType()).isEqualTo(java.util.Optional.class);
        assertThat(publicRatingAuthors.getReturnType()).isEqualTo(List.class);
        assertThat(byNormalizedPhone.getReturnType()).isEqualTo(java.util.List.class);
        assertThat(companyExport.getReturnType()).isEqualTo(List.class);
        assertThat(managementSearch.getReturnType()).isEqualTo(Page.class);
        assertThat(lockedByAppUser.getAnnotation(
                org.springframework.data.jpa.repository.Lock.class).value())
                .isEqualTo(LockModeType.PESSIMISTIC_WRITE);
        assertThat(lockedById.getAnnotation(
                org.springframework.data.jpa.repository.Lock.class).value())
                .isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
