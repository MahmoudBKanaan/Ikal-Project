package com.ikal.ops.brand.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandContactProfile;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.UpsertBrandContactRequest;
import com.ikal.ops.brand.repository.BrandContactProfileRepository;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DefaultBrandContactServiceTest {

    @Mock
    private BrandRepository brands;

    @Mock
    private BrandContactProfileRepository contacts;

    @Mock
    private PermissionService permissions;

    @Mock
    private AuditService audits;

    private DefaultBrandContactService service;

    @BeforeEach
    void setUp() {
        service = new DefaultBrandContactService(brands, contacts, permissions, audits);
    }

    @Test
    void publicReadReturnsActiveBrandDestinationsWithoutManagementFields() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Brand brand = brand(companyId, brandId, "LUQMA");
        BrandContactProfile profile = profile(companyId, brandId);
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.of(profile));

        var response = service.getPublic("LUQMA");

        assertThat(response.brandCode()).isEqualTo("LUQMA");
        assertThat(response.phone()).isEqualTo("+966172268400");
        assertThat(response.email()).isEqualTo("hello.luqma@ikal.sa");
        assertThat(response.googleMapsUrl()).contains("google.com/maps");
        assertThat(response.instagramUrl()).contains("instagram.com/luqma.ikal");
        assertThat(response.tiktokUrl()).contains("tiktok.com/@luqma.ikal");
        assertThat(response.snapchatUrl()).contains("snapchat.com/add/luqma.ikal");
    }

    @Test
    void publicReadConcealsInactiveBrandAndMissingContact() throws Exception {
        when(brands.findPublicActiveByBrandCode("MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublic("MISSING"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(brands.findPublicActiveByBrandCode("LUQMA"))
                .thenReturn(Optional.of(brand(companyId, brandId, "LUQMA")));
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublic("LUQMA"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    @Test
    void managementReadRequiresBrandReadAndReturnsEditableFields() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"));
        Brand brand = brand(companyId, brandId, "LUQMA");
        BrandContactProfile profile = profile(companyId, brandId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissions.hasPermission(user, "brand.read", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.of(profile));

        var response = service.get(brandId, user);

        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.phone()).isEqualTo("+966172268400");
        assertThat(response.version()).isNull();
        verify(permissions, never()).require(any(), any(), any());
    }

    @Test
    void managementReadReturnsEmptyEditorProjectionWhenContactIsMissing() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"));
        Brand brand = brand(companyId, brandId, "LUQMA");
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissions.hasPermission(user, "brand.read", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.empty());

        var response = service.get(brandId, user);

        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.brandCode()).isEqualTo("LUQMA");
        assertThat(response.id()).isNull();
        assertThat(response.phone()).isNull();
        assertThat(response.email()).isNull();
    }

    @Test
    void upsertCreatesThenUpdatesAndAudits() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.manage"));
        Brand brand = brand(companyId, brandId, "LUQMA");
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissions.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(true);
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.empty());
        when(contacts.save(any(BrandContactProfile.class))).thenAnswer(invocation -> {
            BrandContactProfile saved = invocation.getArgument(0);
            setId(saved, UUID.fromString("00000000-0000-4000-8000-000000000301"));
            return saved;
        });

        var created = service.upsert(brandId, request("+966172268400"), user);

        assertThat(created.email()).isEqualTo("hello.luqma@ikal.sa");
        ArgumentCaptor<AuditCommand> createdAudit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audits).record(createdAudit.capture());
        assertThat(createdAudit.getValue().action()).isEqualTo("brand.contact.created");
        assertThat(createdAudit.getValue().brandId()).isEqualTo(brandId);

        BrandContactProfile existing = profile(companyId, brandId);
        setId(existing, created.id());
        when(contacts.findActiveByBrandId(brandId)).thenReturn(Optional.of(existing));
        when(contacts.save(existing)).thenReturn(existing);

        var updated = service.upsert(brandId, request("+966172268411"), user);

        assertThat(updated.phone()).isEqualTo("+966172268411");
        ArgumentCaptor<AuditCommand> updatedAudit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audits, org.mockito.Mockito.times(2)).record(updatedAudit.capture());
        assertThat(updatedAudit.getAllValues().get(1).action()).isEqualTo("brand.contact.updated");
    }

    @Test
    void upsertDeniesMissingManagePermission() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of("brand.read"));
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand(companyId, brandId, "LUQMA")));
        when(permissions.hasPermission(user, "brand.manage", RequiredScope.ikalCompany(companyId)))
                .thenReturn(false);
        org.mockito.Mockito.doThrow(new AccessDeniedException("Missing permission: brand.manage"))
                .when(permissions)
                .require(user, "brand.manage", RequiredScope.brand(brandId));

        assertThatThrownBy(() -> service.upsert(brandId, request("+966172268400"), user))
                .isInstanceOf(AccessDeniedException.class);
        verify(contacts, never()).save(any());
        verify(audits, never()).record(any(AuditCommand.class));
    }

    @Test
    void concealsCrossCompanyBrand() throws Exception {
        UUID brandId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), Set.of("brand.read"));
        when(brands.findAccessibleById(brandId))
                .thenReturn(Optional.of(brand(UUID.randomUUID(), brandId, "LUQMA")));

        assertThatThrownBy(() -> service.get(brandId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(permissions, never()).require(any(), any(), any());
    }

    private static UpsertBrandContactRequest request(String phone) {
        return new UpsertBrandContactRequest(
                phone,
                "hello.luqma@ikal.sa",
                "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                "https://www.instagram.com/luqma.ikal",
                "https://www.tiktok.com/@luqma.ikal",
                "https://www.snapchat.com/add/luqma.ikal");
    }

    private static BrandContactProfile profile(UUID companyId, UUID brandId) {
        return new BrandContactProfile(
                companyId,
                brandId,
                "+966172268400",
                "hello.luqma@ikal.sa",
                "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                "https://www.instagram.com/luqma.ikal",
                "https://www.tiktok.com/@luqma.ikal",
                "https://www.snapchat.com/add/luqma.ikal",
                UUID.randomUUID());
    }

    private static Brand brand(UUID companyId, UUID brandId, String code) throws Exception {
        Brand brand = new Brand(companyId, "Luqma", "لقمة", code, BrandType.RESTAURANT);
        setId(brand, brandId);
        return brand;
    }

    private static CurrentUser user(UUID companyId, Set<String> permissions) {
        return new CurrentUser(UUID.randomUUID(), companyId, "oidc-subject", permissions, Set.of());
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
