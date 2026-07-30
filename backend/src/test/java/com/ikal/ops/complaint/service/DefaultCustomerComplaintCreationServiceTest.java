package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintCommand;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.service.CustomerOrderComplaintEligibility;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerComplaintCreationServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private CustomerOrderComplaintEligibility orderEligibility;
    @Mock private Customer customer;
    @Mock private Brand brand;

    private DefaultCustomerComplaintCreationService service;
    private CurrentUser user;
    private UUID companyId;
    private UUID customerId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        service = new DefaultCustomerComplaintCreationService(
                customerRepository, brandRepository, complaintRepository, orderEligibility);
        lenient().when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customer.getId()).thenReturn(customerId);
        lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
        lenient().when(brandRepository.findAccessibleById(brandId))
                .thenReturn(Optional.of(brand));
        lenient().when(brand.getId()).thenReturn(brandId);
        lenient().when(brand.belongsToIkalCompany(companyId)).thenReturn(true);
        lenient().when(brand.getStatus()).thenReturn(BrandStatus.ACTIVE);
        lenient().when(complaintRepository.save(any(Complaint.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsArabicComplaintForServerResolvedCustomerAndActiveCompanyBrand() {
        UUID orderId = UUID.randomUUID();
        when(orderEligibility.isOrderOwnedByCustomerAndBrand(
                orderId, companyId, customerId, brandId)).thenReturn(true);

        Complaint complaint = service.create(new CreateCustomerComplaintCommand(
                brandId, orderId, ComplaintCategory.ORDER_ACCURACY,
                "الطلب غير مكتمل", "لم تصل جميع عناصر الطلب"), user);

        assertThat(complaint.getCustomerId()).isEqualTo(customerId);
        assertThat(complaint.getOrderId()).isEqualTo(orderId);
        assertThat(complaint.getBrandId()).isEqualTo(brandId);
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.OPEN);
        assertThat(complaint.getCreatedBy()).isEqualTo(user.userId());
        verify(complaintRepository).save(complaint);
    }

    @Test
    void createsComplaintWithoutOrderAndSkipsOrderLookup() {
        Complaint complaint = service.create(new CreateCustomerComplaintCommand(
                brandId, null, ComplaintCategory.SERVICE,
                "الخدمة", "ملاحظة عن الخدمة"), user);

        assertThat(complaint.getOrderId()).isNull();
        verify(orderEligibility, never())
                .isOrderOwnedByCustomerAndBrand(any(), any(), any(), any());
    }

    @Test
    void rejectsForeignOrderBeforeSavingComplaint() {
        UUID orderId = UUID.randomUUID();
        when(orderEligibility.isOrderOwnedByCustomerAndBrand(
                orderId, companyId, customerId, brandId)).thenReturn(false);

        assertThatThrownBy(() -> service.create(new CreateCustomerComplaintCommand(
                        brandId, orderId, ComplaintCategory.DELIVERY,
                        "Delivery", "Description"), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, never()).save(any());
    }

    @Test
    void rejectsInactiveBrandBeforeOrderLookupOrSave() {
        when(brand.getStatus()).thenReturn(BrandStatus.INACTIVE);

        assertThatThrownBy(() -> service.create(command(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(orderEligibility, never())
                .isOrderOwnedByCustomerAndBrand(any(), any(), any(), any());
        verify(complaintRepository, never()).save(any());
    }

    @Test
    void rejectsMissingCustomerOrCrossCompanyBrandWithoutSaving() {
        when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(command(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(brandRepository, never()).findAccessibleById(any());

        when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        when(brand.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(false);
        assertThatThrownBy(() -> service.create(command(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, never()).save(any());
    }

    private CreateCustomerComplaintCommand command() {
        return new CreateCustomerComplaintCommand(
                brandId, null, ComplaintCategory.OTHER, "Subject", "Description");
    }
}
