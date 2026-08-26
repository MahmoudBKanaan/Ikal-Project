package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemSpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroup;
import com.ikal.ops.menu.domain.SpecificationGroupOption;
import com.ikal.ops.menu.domain.SpecificationType;
import com.ikal.ops.menu.dto.ItemSpecificationValidationResult;
import com.ikal.ops.menu.dto.ValidatedSpecificationOption;
import com.ikal.ops.menu.repository.ItemSpecificationOptionRepository;
import com.ikal.ops.menu.repository.ItemSpecificationRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.MenuItemSpecificationGroupRepository;
import com.ikal.ops.menu.repository.SpecificationGroupOptionRepository;
import com.ikal.ops.menu.repository.SpecificationGroupRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultItemSpecificationValidationServiceTest {
    @Mock private MenuItemRepository itemRepository;
    @Mock private ItemSpecificationRepository specificationRepository;
    @Mock private ItemSpecificationOptionRepository optionRepository;
    @Mock private MenuItemSpecificationGroupRepository groupAssignmentRepository;
    @Mock private SpecificationGroupRepository groupRepository;
    @Mock private SpecificationGroupOptionRepository groupOptionRepository;
    @Mock private PermissionService permissionService;

    private DefaultItemSpecificationValidationService service;
    private UUID companyId;
    private UUID brandId;
    private MenuItem item;
    private CurrentUser user;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        item = new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Chicken Kabsa", "\u0643\u0628\u0633\u0629 \u062f\u062c\u0627\u062c",
                "Traditional rice meal", "\u0648\u062c\u0628\u0629 \u0623\u0631\u0632 \u062a\u0642\u0644\u064a\u062f\u064a\u0629",
                null, 20, null);
        setId(item, UUID.randomUUID());
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "customer-order",
                Set.of("menu.read"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultItemSpecificationValidationService(
                itemRepository, specificationRepository, optionRepository,
                groupAssignmentRepository, groupRepository, groupOptionRepository, permissionService);
        org.mockito.Mockito.lenient()
                .when(itemRepository.findAccessibleById(item.getId()))
                .thenReturn(Optional.of(item));
        org.mockito.Mockito.lenient()
                .when(groupAssignmentRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of());
    }

    @Test
    void validatesOptionsAndReturnsTrustedBilingualSnapshotsAndTotal() throws Exception {
        ItemSpecification size = specification(
                "Serving size", "\u062d\u062c\u0645 \u0627\u0644\u0648\u062c\u0628\u0629", SpecificationType.SIZE, true);
        ItemSpecification rice = specification(
                "Rice type", "\u0646\u0648\u0639 \u0627\u0644\u0623\u0631\u0632", SpecificationType.RICE_TYPE, true);
        ItemSpecificationOption family = option(
                size, "Family", "\u0639\u0627\u0626\u0644\u064a", "25.0000", true);
        ItemSpecificationOption redRice = option(
                rice, "Red rice", "\u0623\u0631\u0632 \u0623\u062d\u0645\u0631", "5.0000", false);
        attach(size, rice);
        when(optionRepository.findAccessibleById(family.getId())).thenReturn(Optional.of(family));
        when(optionRepository.findAccessibleById(redRice.getId())).thenReturn(Optional.of(redRice));

        ItemSpecificationValidationResult result = service.validateSelections(
                item.getId(), List.of(family.getId(), redRice.getId()), user);

        assertThat(result.totalPriceDelta()).isEqualByComparingTo("30.0000");
        assertThat(result.options())
                .extracting(ValidatedSpecificationOption::optionId)
                .containsExactly(family.getId(), redRice.getId());
        assertThat(result.options().get(1).specificationType())
                .isEqualTo(SpecificationType.RICE_TYPE);
        assertThat(result.options().get(1).optionNameAr()).isEqualTo("\u0623\u0631\u0632 \u0623\u062d\u0645\u0631");
        verify(permissionService).require(user, "menu.read", RequiredScope.brand(brandId));
    }

    @Test
    void rejectsMissingRequiredSpecification() throws Exception {
        ItemSpecification required = specification(
                "Meat type", "\u0646\u0648\u0639 \u0627\u0644\u0644\u062d\u0645", SpecificationType.MEAT_TYPE, true);
        attach(required);

        assertThatThrownBy(() -> service.validateSelections(item.getId(), List.of(), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Required item specification option is missing");
    }

    @Test
    void rejectsTwoOptionsForOneSpecification() throws Exception {
        ItemSpecification rice = specification(
                "Rice", "\u0627\u0644\u0623\u0631\u0632", SpecificationType.RICE_TYPE, true);
        ItemSpecificationOption white = option(rice, "White", "\u0623\u0628\u064a\u0636", "0.0000", true);
        ItemSpecificationOption red = option(rice, "Red", "\u0623\u062d\u0645\u0631", "5.0000", false);
        attach(rice);
        when(optionRepository.findAccessibleById(white.getId())).thenReturn(Optional.of(white));
        when(optionRepository.findAccessibleById(red.getId())).thenReturn(Optional.of(red));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(white.getId(), red.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Only one option may be selected per item specification");
    }

    @Test
    void rejectsDuplicateOptionsBeforeLoadingOptionRecords() throws Exception {
        UUID optionId = UUID.randomUUID();

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(optionId, optionId), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Item specification selections contain null or duplicate values");

        verify(optionRepository, never()).findAccessibleById(any());
    }

    @Test
    void rejectsNullOptionBeforeLoadingOptionRecords() {
        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), java.util.Arrays.asList(UUID.randomUUID(), null), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Item specification selections contain null or duplicate values");

        verify(optionRepository, never()).findAccessibleById(any());
    }

    @Test
    void permitsOmittingOptionalSpecificationsAndReturnsZeroDelta() throws Exception {
        ItemSpecification optional = specification(
                "Temperature", "\u062f\u0631\u062c\u0629 \u0627\u0644\u062d\u0631\u0627\u0631\u0629",
                SpecificationType.TEMPERATURE, false);
        attach(optional);

        ItemSpecificationValidationResult result =
                service.validateSelections(item.getId(), null, user);

        assertThat(result.options()).isEmpty();
        assertThat(result.totalPriceDelta()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(optionRepository, never()).findAccessibleById(any());
    }

    @Test
    void validatesAssignedReusableGroupSelectionsAndTheirBounds() throws Exception {
        SpecificationGroup group = new SpecificationGroup(
                brandId, "Sauces", "الصلصات", true, 1, 2);
        setId(group, UUID.randomUUID());
        SpecificationGroupOption garlic = new SpecificationGroupOption(
                group.getId(), "Garlic", "ثوم", new BigDecimal("2.0000"), 1, true);
        setId(garlic, UUID.randomUUID());
        SpecificationGroupOption hot = new SpecificationGroupOption(
                group.getId(), "Hot", "حار", new BigDecimal("1.0000"), 2, false);
        setId(hot, UUID.randomUUID());
        MenuItemSpecificationGroup assignment =
                new MenuItemSpecificationGroup(item.getId(), group.getId(), 0);
        setId(assignment, UUID.randomUUID());
        when(groupAssignmentRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of(assignment));
        when(groupRepository.findAccessibleByIds(Set.of(group.getId()))).thenReturn(List.of(group));
        when(groupOptionRepository.findAccessibleById(garlic.getId())).thenReturn(Optional.of(garlic));
        when(groupOptionRepository.findAccessibleById(hot.getId())).thenReturn(Optional.of(hot));

        ItemSpecificationValidationResult result = service.validateSelections(
                item.getId(), List.of(garlic.getId(), hot.getId()), user);

        assertThat(result.totalPriceDelta()).isEqualByComparingTo("3.0000");
        assertThat(result.options()).extracting(ValidatedSpecificationOption::specificationId)
                .containsOnly(group.getId());
        assertThat(result.options()).extracting(ValidatedSpecificationOption::specificationType)
                .containsOnlyNulls();
    }

    @Test
    void doesNotSilentlyApplyDefaultOptionForRequiredSpecification() throws Exception {
        ItemSpecification required = specification(
                "Serving size", "\u062d\u062c\u0645 \u0627\u0644\u0648\u062c\u0628\u0629",
                SpecificationType.SIZE, true);
        option(required, "Regular", "\u0639\u0627\u062f\u064a", "0.0000", true);
        attach(required);

        assertThatThrownBy(() -> service.validateSelections(item.getId(), List.of(), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Required item specification option is missing");

        verify(optionRepository, never()).findAccessibleById(any());
    }

    @Test
    void rejectsUnknownOptionIdentifierWithSafeUnavailableMessage() {
        UUID unknownOptionId = UUID.randomUUID();
        when(specificationRepository.searchAccessible(item.getId(), null, null))
                .thenReturn(List.of());
        when(optionRepository.findAccessibleById(unknownOptionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(unknownOptionId), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected option is unavailable for this menu item");
    }

    @Test
    void rejectsOptionBelongingToAnotherMenuItemSpecification() throws Exception {
        ItemSpecification attached = specification(
                "Size", "\u0627\u0644\u062d\u062c\u0645", SpecificationType.SIZE, false);
        ItemSpecification foreign = new ItemSpecification(
                UUID.randomUUID(), "Foreign", "\u0622\u062e\u0631", SpecificationType.SIZE, false);
        setId(foreign, UUID.randomUUID());
        ItemSpecificationOption foreignOption = option(
                foreign, "Foreign option", "\u062e\u064a\u0627\u0631 \u0622\u062e\u0631", "1.0000", false);
        attach(attached);
        when(optionRepository.findAccessibleById(foreignOption.getId()))
                .thenReturn(Optional.of(foreignOption));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(foreignOption.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected option is unavailable for this menu item");
    }

    @Test
    void rejectsCrossCompanyMenuItemBeforePermissionCheck() throws Exception {
        MenuItem other = new MenuItem(
                UUID.randomUUID(), brandId, UUID.randomUUID(), UUID.randomUUID(), null,
                "Other", "\u0622\u062e\u0631", "Other", "\u0622\u062e\u0631", null, 1, null);
        setId(other, UUID.randomUUID());
        when(itemRepository.findAccessibleById(other.getId())).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.validateSelections(other.getId(), List.of(), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Menu item not found");

        verify(permissionService, never()).require(any(), any(), any());
    }

    private ItemSpecification specification(
            String nameEn, String nameAr, SpecificationType type, boolean required)
            throws Exception {
        ItemSpecification specification = new ItemSpecification(
                item.getId(), nameEn, nameAr, type, required);
        setId(specification, UUID.randomUUID());
        return specification;
    }

    private ItemSpecificationOption option(
            ItemSpecification specification,
            String nameEn,
            String nameAr,
            String delta,
            boolean defaultOption) throws Exception {
        ItemSpecificationOption option = new ItemSpecificationOption(
                specification.getId(), nameEn, nameAr,
                new BigDecimal(delta), 1, defaultOption);
        setId(option, UUID.randomUUID());
        return option;
    }

    private void attach(ItemSpecification... specifications) {
        when(specificationRepository.searchAccessible(item.getId(), null, null))
                .thenReturn(List.of(specifications));
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
