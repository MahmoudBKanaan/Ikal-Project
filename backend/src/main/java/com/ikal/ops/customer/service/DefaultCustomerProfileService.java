package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerProfileService implements CustomerProfileService {
    private final CustomerRepository customerRepository;
    private final FileAssetRepository fileAssetRepository;
    private final SignedDownloadService signedDownloadService;

    public DefaultCustomerProfileService(
            CustomerRepository customerRepository,
            FileAssetRepository fileAssetRepository,
            SignedDownloadService signedDownloadService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.fileAssetRepository = Objects.requireNonNull(fileAssetRepository);
        this.signedDownloadService = Objects.requireNonNull(signedDownloadService);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileResponse get(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        return toResponse(customer, user);
    }

    @Override
    @Transactional
    public CustomerProfileResponse update(UpdateCustomerProfileRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        customer.updateProfile(request.fullName(), request.phone(), request.email());
        customer.markUpdated(user.userId());
        return toResponse(customerRepository.save(customer), user);
    }

    private CustomerProfileResponse toResponse(Customer customer, CurrentUser user) {
        SignedDownloadUrl image = customer.getProfileImageFileId() == null ? null
                : fileAssetRepository
                        .findAccessibleByIdAndIkalCompanyId(
                                customer.getProfileImageFileId(), user.ikalCompanyId())
                        .filter(file -> file.getPurpose() == FilePurpose.PROFILE_IMAGE)
                        .filter(file -> user.userId().equals(file.getUploadedBy()))
                        .map(file -> signedDownloadService.createAfterAuthorization(file, user))
                        .orElse(null);
        return new CustomerProfileResponse(
                customer.getId(), customer.getFullName(), customer.getPhone(), customer.getEmail(),
                customer.getStatus(), customer.getCreatedAt(), customer.getProfileImageFileId(),
                image == null ? null : image.downloadUrl().toString(),
                image == null ? null : image.expiresAt());
    }
}
