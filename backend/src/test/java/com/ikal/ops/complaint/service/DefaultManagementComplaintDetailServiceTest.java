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
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.repository.ComplaintRepository;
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

@ExtendWith(MockitoExtension.class)
class DefaultManagementComplaintDetailServiceTest {
    @Mock ComplaintRepository complaintRepository;
    @Mock BrandRepository brandRepository;
    @Mock PermissionService permissionService;
    @Mock Brand brand;

    @Test
    void returnsCompanyScopedComplaintAfterPermissionCheck() {
        CurrentUser user=user(); UUID id=UUID.randomUUID(), brandId=UUID.randomUUID();
        Complaint complaint=new Complaint(UUID.randomUUID(),null,brandId,
                ComplaintCategory.OTHER,"Subject","Description");
        when(complaintRepository.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(complaint));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.belongsToIkalCompany(user.ikalCompanyId())).thenReturn(true);

        var result=service().get(id,user);

        assertThat(result.brandId()).isEqualTo(brandId);
        assertThat(result.description()).isEqualTo("Description");
        verify(permissionService).require(user,"complaint.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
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
                complaintRepository,brandRepository,permissionService);
    }
    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(),UUID.randomUUID(),"manager",
                Set.of("complaint.read"),Set.of());
    }
}
