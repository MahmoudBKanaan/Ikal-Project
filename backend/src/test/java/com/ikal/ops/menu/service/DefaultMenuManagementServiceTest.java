package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuStatus;
import com.ikal.ops.menu.dto.CreateMenuCommand;
import com.ikal.ops.menu.dto.MenuResponse;
import com.ikal.ops.menu.dto.MenuSearchQuery;
import com.ikal.ops.menu.dto.UpdateMenuCommand;
import com.ikal.ops.menu.mapper.MenuMapper;
import com.ikal.ops.menu.repository.MenuRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMenuManagementServiceTest {
    @Mock private MenuRepository menuRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private PermissionService permissionService;
    @Mock private AuditService auditService;
    @Mock private MenuMapper menuMapper;

    private DefaultMenuManagementService service;
    private UUID companyId;
    private UUID brandId;
    private Brand brand;
    private CurrentUser user;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        brand = new Brand(companyId, "Luqma", "\u0644\u0642\u0645\u0629", "LUQMA", BrandType.CLOUD);
        setId(brand, brandId);
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "menu-manager",
                Set.of("menu.read", "menu.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        org.mockito.Mockito.lenient()
                .when(permissionService.hasPermission(any(), any(), any()))
                .thenReturn(true);
        service = new DefaultMenuManagementService(
                menuRepository, brandRepository, permissionService, auditService, menuMapper);
    }

    @Test
    void createsMenuWithBrandPermissionAndAudit() {
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menuRepository.save(any(Menu.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createMenu(new CreateMenuCommand(
                brandId, "Premium Menu", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629"), user);

        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menuRepository).save(captor.capture());
        assertThat(captor.getValue().getBrandId()).isEqualTo(brandId);
        assertThat(captor.getValue().getNameEn()).isEqualTo("Premium Menu");
        assertThat(captor.getValue().getNameAr())
                .isEqualTo("\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629");
        verify(auditService).record(any());
    }

    @Test
    void updatesAndDeactivatesMenuWithAudit() throws Exception {
        Menu menu = menu();
        stub(menu);
        when(menuRepository.save(menu)).thenReturn(menu);

        service.updateMenu(menu.getId(), new UpdateMenuCommand(
                "Updated Menu", "\u0642\u0627\u0626\u0645\u0629 \u0645\u062d\u062f\u062b\u0629", menu.getVersion()), user);
        service.deactivateMenu(menu.getId(), "Season ended", menu.getVersion(), user);

        assertThat(menu.getNameEn()).isEqualTo("Updated Menu");
        assertThat(menu.getStatus()).isEqualTo(MenuStatus.INACTIVE);
        verify(menuRepository, org.mockito.Mockito.times(2)).save(menu);
        verify(auditService, org.mockito.Mockito.times(2)).record(any());
    }

    @Test
    void readsAndSearchesWithinBrandScope() throws Exception {
        Menu menu = menu();
        MenuResponse response = new MenuResponse(
                menu.getId(), brandId, menu.getNameEn(), menu.getNameAr(), menu.getStatus());
        stub(menu);
        when(menuMapper.toResponse(menu)).thenReturn(response);
        when(menuRepository.searchAccessible(brandId, MenuStatus.ACTIVE, "Premium"))
                .thenReturn(List.of(menu));
        when(menuMapper.toResponses(List.of(menu))).thenReturn(List.of(response));

        assertThat(service.getMenu(menu.getId(), user)).isEqualTo(response);
        assertThat(service.searchMenus(
                        new MenuSearchQuery(brandId, MenuStatus.ACTIVE, " Premium "), user))
                .containsExactly(response);

        verify(menuRepository).searchAccessible(brandId, MenuStatus.ACTIVE, "Premium");
    }

    @Test
    void doesNotPersistOrAuditAnAlreadyActiveMenu() throws Exception {
        Menu menu = menu();
        stub(menu);

        service.activateMenu(menu.getId(), menu.getVersion(), user);

        verify(menuRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsConcurrentMenuEditWithStaleVersion() throws Exception {
        Menu menu = menu();
        setVersion(menu, 5L);
        stub(menu);

        assertThatThrownBy(() -> service.updateMenu(
                        menu.getId(), new UpdateMenuCommand("Changed", "معدلة", 4L), user))
                .isInstanceOf(OptimisticLockException.class)
                .hasMessage("Menu version is stale");

        verify(menuRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsBrandFromAnotherCompanyBeforePermissionCheck() throws Exception {
        Brand otherBrand = new Brand(
                UUID.randomUUID(), "Other", "\u0623\u062e\u0631\u0649", "OTHER", BrandType.RESTAURANT);
        setId(otherBrand, brandId);
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(otherBrand));

        assertThatThrownBy(() -> service.createMenu(
                        new CreateMenuCommand(brandId, "Menu", "\u0642\u0627\u0626\u0645\u0629"), user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class)
                .hasMessage("menu.not_found_or_access_denied");

        verify(permissionService, never()).require(any(), any(), any());
        verify(menuRepository, never()).save(any());
    }

    @Test
    void doesNotAuditMenuCreationWhenPersistenceFails() {
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(menuRepository.save(any(Menu.class)))
                .thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.createMenu(
                        new CreateMenuCommand(
                                brandId, "Premium Menu",
                                "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629"),
                        user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(auditService, never()).record(any());
    }

    @Test
    void rejectsExistingMenuOwnedByBrandFromAnotherCompany() throws Exception {
        Menu menu = menu();
        Brand otherCompanyBrand = new Brand(
                UUID.randomUUID(), "Other", "\u0623\u062e\u0631\u0649", "OTHER", BrandType.RESTAURANT);
        setId(otherCompanyBrand, brandId);
        when(menuRepository.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(otherCompanyBrand));

        assertThatThrownBy(() -> service.getMenu(menu.getId(), user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class)
                .hasMessage("menu.not_found_or_access_denied");

        verify(permissionService, never()).require(any(), any(), any());
        verify(menuMapper, never()).toResponse(any());
    }

    private void stub(Menu menu) {
        when(menuRepository.findAccessibleById(menu.getId())).thenReturn(Optional.of(menu));
        when(brandRepository.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
    }

    private Menu menu() throws Exception {
        Menu menu = new Menu(brandId, "Premium Menu", "\u0627\u0644\u0642\u0627\u0626\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631\u0629");
        setId(menu, UUID.randomUUID());
        return menu;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    private static void setVersion(BaseEntity entity, Long version) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("version");
        field.setAccessible(true);
        field.set(entity, version);
    }
}
