package com.ikal.ops.menu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.dto.ModifierValidationResult;
import com.ikal.ops.menu.dto.ValidatedModifier;
import com.ikal.ops.menu.repository.MenuItemModifierGroupRepository;
import com.ikal.ops.menu.repository.MenuItemRepository;
import com.ikal.ops.menu.repository.ModifierGroupRepository;
import com.ikal.ops.menu.repository.ModifierRepository;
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
class DefaultModifierValidationServiceTest {
    @Mock private MenuItemRepository itemRepository;
    @Mock private MenuItemModifierGroupRepository itemGroupRepository;
    @Mock private ModifierGroupRepository groupRepository;
    @Mock private ModifierRepository modifierRepository;
    @Mock private PermissionService permissionService;

    private DefaultModifierValidationService service;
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
                "Cheeseburger", "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631",
                "Burger", "\u0628\u0631\u063a\u0631", null, 10, null);
        setId(item, UUID.randomUUID());
        user = new CurrentUser(
                UUID.randomUUID(), companyId, "customer-order",
                Set.of("menu.read"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        service = new DefaultModifierValidationService(
                itemRepository, itemGroupRepository, groupRepository,
                modifierRepository, permissionService);
        org.mockito.Mockito.lenient()
                .when(itemRepository.findAccessibleById(item.getId()))
                .thenReturn(Optional.of(item));
    }

    @Test
    void validatesSelectionsAndReturnsTrustedSnapshotsAndTotal() throws Exception {
        ModifierGroup cheese = group("Choose cheese", true, 1, 1);
        ModifierGroup addOns = group("Add-ons", false, 0, 2);
        Modifier cheddar = modifier(cheese, "Cheddar", "\u0634\u064a\u062f\u0631", "0.0000");
        Modifier extraMeat = modifier(addOns, "Extra meat", "\u0644\u062d\u0645 \u0625\u0636\u0627\u0641\u064a", "20.0000");
        attach(cheese, addOns);
        when(modifierRepository.findAccessibleById(cheddar.getId()))
                .thenReturn(Optional.of(cheddar));
        when(modifierRepository.findAccessibleById(extraMeat.getId()))
                .thenReturn(Optional.of(extraMeat));

        ModifierValidationResult result = service.validateSelections(
                item.getId(), List.of(cheddar.getId(), extraMeat.getId()), user);

        assertThat(result.totalPriceDelta()).isEqualByComparingTo("20.0000");
        assertThat(result.modifiers())
                .extracting(ValidatedModifier::modifierId)
                .containsExactly(cheddar.getId(), extraMeat.getId());
        assertThat(result.modifiers().get(1).nameAr()).isEqualTo("\u0644\u062d\u0645 \u0625\u0636\u0627\u0641\u064a");
        assertThat(result.modifiers().get(1).priceDelta()).isEqualByComparingTo("20.0000");
        verify(permissionService).require(user, "menu.read", RequiredScope.brand(brandId));
    }

    @Test
    void rejectsWhenRequiredGroupMinimumIsNotMet() throws Exception {
        ModifierGroup required = group("Choose cheese", true, 1, 1);
        attach(required);

        assertThatThrownBy(() -> service.validateSelections(item.getId(), List.of(), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Modifier group minimum selections not met");
    }

    @Test
    void rejectsWhenMaximumSelectionsAreExceeded() throws Exception {
        ModifierGroup sauces = group("Sauces", false, 0, 1);
        Modifier first = modifier(sauces, "Garlic", "\u062b\u0648\u0645", "1.0000");
        Modifier second = modifier(sauces, "Spicy", "\u062d\u0627\u0631", "1.0000");
        attach(sauces);
        when(modifierRepository.findAccessibleById(first.getId())).thenReturn(Optional.of(first));
        when(modifierRepository.findAccessibleById(second.getId())).thenReturn(Optional.of(second));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(first.getId(), second.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Modifier group maximum selections exceeded");
    }

    @Test
    void rejectsDuplicateSelectionsBeforeLoadingModifiers() throws Exception {
        ModifierGroup optional = group("Add-ons", false, 0, 2);
        Modifier modifier = modifier(optional, "Extra", "\u0625\u0636\u0627\u0641\u064a", "2.0000");

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(modifier.getId(), modifier.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Modifier selections contain null or duplicate values");

        verify(modifierRepository, never()).findAccessibleById(any());
    }

    @Test
    void rejectsNullSelectionBeforeLoadingModifiers() {
        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), java.util.Arrays.asList(UUID.randomUUID(), null), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Modifier selections contain null or duplicate values");

        verify(modifierRepository, never()).findAccessibleById(any());
    }

    @Test
    void rejectsInactiveModifierEvenWhenItsGroupIsAttached() throws Exception {
        ModifierGroup group = group("Cheese", false, 0, 1);
        Modifier modifier = modifier(group, "Cheddar", "\u0634\u064a\u062f\u0631", "2.0000");
        modifier.deactivate("Temporarily unavailable");
        attach(group);
        when(modifierRepository.findAccessibleById(modifier.getId()))
                .thenReturn(Optional.of(modifier));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(modifier.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected modifier is unavailable for this menu item");
    }

    @Test
    void ignoresInactiveModifierGroupIncludingItsMinimumRequirement() throws Exception {
        ModifierGroup inactiveRequired = group("Cheese", true, 1, 1);
        inactiveRequired.deactivate("Not offered");
        attach(inactiveRequired);

        ModifierValidationResult result = service.validateSelections(item.getId(), null, user);

        assertThat(result.modifiers()).isEmpty();
        assertThat(result.totalPriceDelta()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(modifierRepository, never()).findAccessibleById(any());
    }

    @Test
    void rejectsActiveModifierWhenItsAttachedGroupIsInactive() throws Exception {
        ModifierGroup inactive = group("Seasonal add-ons", false, 0, 2);
        Modifier modifier = modifier(
                inactive, "Seasonal extra", "\u0625\u0636\u0627\u0641\u0629 \u0645\u0648\u0633\u0645\u064a\u0629", "3.0000");
        inactive.deactivate("Season ended");
        attach(inactive);
        when(modifierRepository.findAccessibleById(modifier.getId()))
                .thenReturn(Optional.of(modifier));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(modifier.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected modifier is unavailable for this menu item");
    }

    @Test
    void rejectsCorruptAttachmentWhenModifierGroupCannotBeLoaded() throws Exception {
        UUID missingGroupId = UUID.randomUUID();
        when(itemGroupRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of(new MenuItemModifierGroup(item.getId(), missingGroupId, 1)));
        when(groupRepository.findAccessibleById(missingGroupId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validateSelections(item.getId(), List.of(), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Attached modifier group not found");
    }

    @Test
    void rejectsCorruptCrossBrandModifierGroupAttachment() throws Exception {
        ModifierGroup otherBrandGroup = new ModifierGroup(
                UUID.randomUUID(), "Foreign", "\u0645\u062c\u0645\u0648\u0639\u0629 \u0623\u062e\u0631\u0649",
                false, 0, 1);
        setId(otherBrandGroup, UUID.randomUUID());
        when(itemGroupRepository.findAccessibleByMenuItemId(item.getId()))
                .thenReturn(List.of(new MenuItemModifierGroup(
                        item.getId(), otherBrandGroup.getId(), 1)));
        when(groupRepository.findAccessibleById(otherBrandGroup.getId()))
                .thenReturn(Optional.of(otherBrandGroup));

        assertThatThrownBy(() -> service.validateSelections(item.getId(), List.of(), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Attached modifier group belongs to another brand");
    }

    @Test
    void rejectsModifierFromGroupNotAttachedToItem() throws Exception {
        ModifierGroup attached = group("Cheese", false, 0, 1);
        ModifierGroup foreign = group("Foreign", false, 0, 1);
        Modifier modifier = modifier(foreign, "Foreign option", "\u062e\u064a\u0627\u0631 \u0622\u062e\u0631", "1.0000");
        attach(attached);
        when(modifierRepository.findAccessibleById(modifier.getId()))
                .thenReturn(Optional.of(modifier));

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(modifier.getId()), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected modifier is unavailable for this menu item");
    }

    @Test
    void rejectsUnknownModifierIdentifierWithSafeUnavailableMessage() throws Exception {
        ModifierGroup attached = group("Cheese", false, 0, 1);
        UUID unknownModifierId = UUID.randomUUID();
        attach(attached);
        when(modifierRepository.findAccessibleById(unknownModifierId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validateSelections(
                        item.getId(), List.of(unknownModifierId), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected modifier is unavailable for this menu item");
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

    private ModifierGroup group(String name, boolean required, int min, int max) throws Exception {
        ModifierGroup group = new ModifierGroup(
                brandId, name, name + " Arabic", required, min, max);
        setId(group, UUID.randomUUID());
        return group;
    }

    private Modifier modifier(
            ModifierGroup group, String nameEn, String nameAr, String delta) throws Exception {
        Modifier modifier = new Modifier(
                group.getId(), nameEn, nameAr, new BigDecimal(delta));
        setId(modifier, UUID.randomUUID());
        return modifier;
    }

    private void attach(ModifierGroup... groups) {
        List<MenuItemModifierGroup> links = java.util.Arrays.stream(groups)
                .map(group -> new MenuItemModifierGroup(item.getId(), group.getId(), 1))
                .toList();
        when(itemGroupRepository.findAccessibleByMenuItemId(item.getId())).thenReturn(links);
        for (ModifierGroup group : groups) {
            when(groupRepository.findAccessibleById(group.getId())).thenReturn(Optional.of(group));
        }
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
