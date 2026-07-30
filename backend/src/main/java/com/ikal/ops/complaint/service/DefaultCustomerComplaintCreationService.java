package com.ikal.ops.complaint.service;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintCommand;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.service.CustomerOrderComplaintEligibility;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerComplaintCreationService
        implements CustomerComplaintCreationService {
    private final CustomerRepository customerRepository;
    private final BrandRepository brandRepository;
    private final ComplaintRepository complaintRepository;
    private final CustomerOrderComplaintEligibility orderEligibility;

    public DefaultCustomerComplaintCreationService(
            CustomerRepository customerRepository,
            BrandRepository brandRepository,
            ComplaintRepository complaintRepository,
            CustomerOrderComplaintEligibility orderEligibility) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.brandRepository = Objects.requireNonNull(
                brandRepository, "brandRepository is required");
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
        this.orderEligibility = Objects.requireNonNull(
                orderEligibility, "orderEligibility is required");
    }

    @Override
    @Transactional
    public Complaint create(CreateCustomerComplaintCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        Brand brand = brandRepository.findAccessibleById(
                        Objects.requireNonNull(command.brandId(), "brandId is required"))
                .filter(candidate -> candidate.belongsToIkalCompany(user.ikalCompanyId()))
                .filter(candidate -> candidate.getStatus() == BrandStatus.ACTIVE)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (command.orderId() != null
                && !orderEligibility.isOrderOwnedByCustomerAndBrand(
                        command.orderId(), user.ikalCompanyId(), customer.getId(), brand.getId())) {
            throw NotFoundOrAccessDeniedException.forResource("order");
        }
        Complaint complaint = new Complaint(
                customer.getId(), command.orderId(), brand.getId(), command.category(),
                command.subject(), command.description());
        complaint.markCreated(user.userId());
        return complaintRepository.save(complaint);
    }
}
