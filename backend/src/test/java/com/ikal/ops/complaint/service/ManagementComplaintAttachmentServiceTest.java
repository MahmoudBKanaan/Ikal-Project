package com.ikal.ops.complaint.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ManagementComplaintAttachmentServiceTest {
    @Mock ComplaintRepository complaints;
    @Mock ComplaintAttachmentRepository attachments;
    @Mock FileAssetRepository files;
    @Mock BrandRepository brands;
    @Mock PermissionService permissions;
    @Mock SignedDownloadService signedDownloads;
    @Mock Brand brand;

    @Test
    void issuesDownloadOnlyThroughScopedComplaintRelationship() {
        UUID companyId=UUID.randomUUID(), userId=UUID.randomUUID();
        UUID complaintId=UUID.randomUUID(), attachmentId=UUID.randomUUID();
        UUID brandId=UUID.randomUUID(), fileId=UUID.randomUUID();
        CurrentUser actor=new CurrentUser(userId,companyId,"manager",
                Set.of("complaint.read"),Set.of(ResolvedScope.of(ScopeType.BRAND,brandId)));
        Complaint complaint=new Complaint(UUID.randomUUID(),null,brandId,
                ComplaintCategory.SERVICE,"Subject","Description");
        ComplaintAttachment link=new ComplaintAttachment(complaintId,fileId);
        ReflectionTestUtils.setField(link,"id",attachmentId);
        FileAsset file=new FileAsset(companyId,null,null,"evidence.webp","evidence.webp",
                "files/00000000-0000-4000-8000-000000000124", "image/webp",256,
                FilePurpose.COMPLAINT_ATTACHMENT,UUID.randomUUID());
        ReflectionTestUtils.setField(file,"id",fileId);
        file.markVirusScanPassed();
        SignedDownloadUrl grant=new SignedDownloadUrl(
                URI.create("https://storage.invalid/evidence"),Instant.now().plusSeconds(60));
        when(complaints.findByIdAndDeletedAtIsNull(complaintId)).thenReturn(Optional.of(complaint));
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(companyId)).thenReturn(true);
        when(attachments.findByIdAndComplaintId(attachmentId,complaintId)).thenReturn(Optional.of(link));
        when(files.findAccessibleByIdAndIkalCompanyId(fileId,companyId)).thenReturn(Optional.of(file));
        when(signedDownloads.createAfterAuthorization(file,actor)).thenReturn(grant);

        var result=service().createDownloadUrl(complaintId,attachmentId,actor);

        assertThat(result).isEqualTo(grant);
        verify(permissions).require(actor,"complaint.read",RequiredScope.ikalCompany(companyId));
        verify(permissions).require(actor,"complaint.read",RequiredScope.brand(brandId));
    }

    private ManagementComplaintAttachmentService service() {
        return new ManagementComplaintAttachmentService(
                complaints,attachments,files,brands,permissions,signedDownloads);
    }
}
