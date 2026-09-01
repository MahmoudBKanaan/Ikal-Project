package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintReplyRepository;
import com.ikal.ops.complaint.repository.ComplaintStatusHistoryRepository;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DefaultManagementComplaintDetailServiceTest {
    @Mock ComplaintRepository complaintRepository;
    @Mock ComplaintAttachmentRepository attachmentRepository;
    @Mock ComplaintReplyRepository replyRepository;
    @Mock ComplaintStatusHistoryRepository historyRepository;
    @Mock FileAssetRepository fileRepository;
    @Mock CustomerRepository customerRepository;
    @Mock BrandRepository brandRepository;
    @Mock PermissionService permissionService;
    @Mock Brand brand;

    @Test
    void returnsCompanyScopedComplaintAfterPermissionCheck() {
        CurrentUser user=user(); UUID id=UUID.randomUUID(), brandId=UUID.randomUUID();
        UUID customerId=UUID.randomUUID();
        Complaint complaint=new Complaint(customerId,null,brandId,
                ComplaintCategory.OTHER,"Subject","Description");
        Customer customer = new Customer(user.ikalCompanyId(), UUID.randomUUID(),
                "Amina Customer", "+966500000001", "amina@example.test");
        when(complaintRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(true);
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));

        var result=service().get(id,user);

        assertThat(result.brandId()).isEqualTo(brandId);
        assertThat(result.description()).isEqualTo("Description");
        assertThat(result.customerName()).isEqualTo("Amina Customer");
        assertThat(result.customerEmail()).isEqualTo("amina@example.test");
        assertThat(result.customerPhone()).isEqualTo("+966500000001");
        verify(permissionService).require(user,"complaint.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void returnsLinkedCleanAttachmentMetadataWithExplicitDetail() {
        CurrentUser user=user();
        UUID id=UUID.randomUUID(), brandId=UUID.randomUUID(), fileId=UUID.randomUUID();
        Complaint complaint=new Complaint(UUID.randomUUID(),null,brandId,
                ComplaintCategory.OTHER,"Subject","Description");
        ComplaintAttachment link=new ComplaintAttachment(id,fileId);
        ReflectionTestUtils.setField(link,"id",UUID.randomUUID());
        FileAsset file=new FileAsset(user.ikalCompanyId(),null,null,
                "evidence.png","evidence.png","files/00000000-0000-4000-8000-000000000123",
                "image/png",128,FilePurpose.COMPLAINT_ATTACHMENT,user.userId());
        ReflectionTestUtils.setField(file,"id",fileId);
        file.markVirusScanPassed();
        when(complaintRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(true);
        when(attachmentRepository.findAllByComplaintIdOrderByCreatedAtAsc(id))
                .thenReturn(java.util.List.of(link));
        when(fileRepository.findAccessibleByIdAndIkalCompanyId(fileId,user.ikalCompanyId()))
                .thenReturn(Optional.of(file));

        var result=service().get(id,user);

        assertThat(result.attachments()).singleElement().satisfies(attachment -> {
            assertThat(attachment.fileAssetId()).isEqualTo(fileId);
            assertThat(attachment.filename()).isEqualTo("evidence.png");
            assertThat(attachment.contentType()).isEqualTo("image/png");
            assertThat(attachment.downloadable()).isTrue();
            assertThat(attachment.scanStatus().name()).isEqualTo("CLEAN");
        });
        assertThat(result.priority().name()).isEqualTo("HIGH");
        assertThat(result.validActions()).isNotEmpty();
        assertThat(result.messages()).isEmpty();
        assertThat(result.statusHistory()).isEmpty();
    }

    @Test
    void hidesCrossCompanyComplaintAsNotFoundOrDenied() {
        CurrentUser user=user(); UUID id=UUID.randomUUID(), brandId=UUID.randomUUID();
        Complaint complaint=new Complaint(UUID.randomUUID(),null,brandId,
                ComplaintCategory.OTHER,"Subject","Description");
        when(complaintRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(false);

        assertThatThrownBy(() -> service().get(id,user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void missingComplaintDoesNotProbeBrand() {
        CurrentUser user=user(); UUID id=UUID.randomUUID();
        when(complaintRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().get(id,user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(brandRepository,never()).findAccessibleById(org.mockito.ArgumentMatchers.any());
    }

    private DefaultManagementComplaintDetailService service() {
        return new DefaultManagementComplaintDetailService(
                complaintRepository,attachmentRepository,replyRepository,historyRepository,
                fileRepository,customerRepository,brandRepository,permissionService);
    }
    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(),UUID.randomUUID(),"manager",
                Set.of("complaint.read"),Set.of());
    }
}
