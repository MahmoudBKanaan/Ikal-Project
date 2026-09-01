package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderItemModifier;
import com.ikal.ops.order.domain.OrderItemSpecificationOption;
import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.repository.OrderItemModifierRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
import com.ikal.ops.order.repository.OrderItemSpecificationOptionRepository;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.platformorder.repository.SalesChannelRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultManagementOrderDetailServiceTest {
    @Mock private OrderRepository orderRepository;
    @Mock private OrderItemRepository itemRepository;
    @Mock private OrderItemModifierRepository modifierRepository;
    @Mock private OrderItemSpecificationOptionRepository specificationRepository;
    @Mock private PermissionService permissionService;
    @Mock private LegalEntityRepository legalEntityRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private OutletRepository outletRepository;
    @Mock private KitchenRepository kitchenRepository;
    @Mock private SalesChannelRepository salesChannelRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private Order order;
    @Mock private Brand brand;
    @Mock private OrderItem item;
    @Mock private OrderItemModifier modifier;
    @Mock private OrderItemSpecificationOption specification;
    @Mock private Payment payment;

    @BeforeEach
    void defaultOrderStatus() {
        org.mockito.Mockito.lenient().when(order.getStatus())
                .thenReturn(com.ikal.ops.order.domain.OrderStatus.PLACED);
    }

    @Test
    void returnsScopedOrderWithImmutableItemAndModifierSnapshots() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID modifierId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getId()).thenReturn(orderId);
        when(order.getBrandId()).thenReturn(brandId);
        when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
        when(brand.getNameEn()).thenReturn("Lugma");
        when(brand.getNameAr()).thenReturn("لقمة");
        when(order.getGrandTotal()).thenReturn(new BigDecimal("42.0000"));
        when(order.getCurrency()).thenReturn("SAR");
        when(paymentRepository
                .findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        orderId, companyId))
                .thenReturn(Optional.of(payment));
        when(payment.getMethod()).thenReturn(PaymentMethod.CASH);
        when(payment.getStatus()).thenReturn(PaymentStatus.INITIATED);
        when(itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId))
                .thenReturn(List.of(item));
        when(item.getId()).thenReturn(itemId);
        when(item.getItemNameSnapshotEn()).thenReturn("Snapshot item");
        when(item.getItemNameSnapshotAr()).thenReturn("صنف محفوظ");
        when(item.getQuantity()).thenReturn(2);
        when(item.getUnitPrice()).thenReturn(new BigDecimal("21.0000"));
        when(item.getTotalPrice()).thenReturn(new BigDecimal("42.0000"));
        when(modifierRepository.findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId))
                .thenReturn(List.of(modifier));
        when(modifier.getModifierId()).thenReturn(modifierId);
        when(modifier.getModifierNameSnapshotEn()).thenReturn("Extra");
        when(modifier.getModifierNameSnapshotAr()).thenReturn("إضافة");
        when(modifier.getPriceDeltaSnapshot()).thenReturn(new BigDecimal("1.0000"));
        when(specificationRepository
                .findAllByOrderItemIdAndDeletedAtIsNullOrderByCreatedAtAsc(itemId))
                .thenReturn(List.of(specification));
        when(specification.getSpecificationNameSnapshotEn()).thenReturn("Size");
        when(specification.getSpecificationNameSnapshotAr()).thenReturn("الحجم");
        when(specification.getOptionNameSnapshotEn()).thenReturn("Big");
        when(specification.getOptionNameSnapshotAr()).thenReturn("كبير");
        when(specification.getPriceDeltaSnapshot()).thenReturn(new BigDecimal("2.0000"));

        ManagementOrderDetail detail = service().getOrder(orderId, user);

        assertThat(detail.id()).isEqualTo(orderId);
        assertThat(detail.grandTotal()).isEqualByComparingTo("42.0000");
        assertThat(detail.brandNameEn()).isEqualTo("Lugma");
        assertThat(detail.brandNameAr()).isEqualTo("لقمة");
        assertThat(detail.paymentMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(detail.paymentStatus()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(detail.items()).singleElement().satisfies(line -> {
            assertThat(line.nameEn()).isEqualTo("Snapshot item");
            assertThat(line.nameAr()).isEqualTo("صنف محفوظ");
            assertThat(line.totalPrice()).isEqualByComparingTo("42.0000");
            assertThat(line.modifiers()).singleElement().satisfies(snapshot -> {
                assertThat(snapshot.modifierId()).isEqualTo(modifierId);
                assertThat(snapshot.nameAr()).isEqualTo("إضافة");
                assertThat(snapshot.priceDelta()).isEqualByComparingTo("1.0000");
            });
            assertThat(line.specifications()).singleElement().satisfies(snapshot -> {
                assertThat(snapshot.specificationNameEn()).isEqualTo("Size");
                assertThat(snapshot.optionNameAr()).isEqualTo("كبير");
                assertThat(snapshot.priceDelta()).isEqualByComparingTo("2.0000");
            });
        });
        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.brand(brandId));
    }

    @Test
    void permitsMatchingKitchenScopeAndUsesMostSpecificScope() {
        UUID companyId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getKitchenId()).thenReturn(kitchenId);
        when(itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId))
                .thenReturn(List.of());

        service().getOrder(orderId, user);

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.kitchen(kitchenId));
    }

    @Test
    void outletScopeTakesPrecedenceOverMatchingBrandAndLegalEntityScopes() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(
                new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId),
                new ResolvedScope(ScopeType.BRAND, brandId),
                new ResolvedScope(ScopeType.OUTLET, outletId)));
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getLegalEntityId()).thenReturn(legalEntityId);
        when(order.getBrandId()).thenReturn(brandId);
        when(order.getOutletId()).thenReturn(outletId);
        when(itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId))
                .thenReturn(List.of());

        service().getOrder(orderId, user);

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.outlet(outletId));
    }

    @Test
    void legalEntityScopeAllowsOrderWhenNoMoreSpecificScopeMatches() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId)));
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getLegalEntityId()).thenReturn(legalEntityId);
        when(order.getBrandId()).thenReturn(UUID.randomUUID());
        when(itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId))
                .thenReturn(List.of());

        service().getOrder(orderId, user);

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.legalEntity(legalEntityId));
    }

    @Test
    void userWithoutNarrowAssignmentsUsesCompanyScope() {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(itemRepository.findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(orderId))
                .thenReturn(List.of());

        service().getOrder(orderId, user);

        verify(permissionService).require(
                user, "orders.order.read", RequiredScope.ikalCompany(companyId));
    }

    @Test
    void rejectsMissingCrossCompanyAndOutOfScopeIdsWithoutLoadingChildren() {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID allowedBrand = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, allowedBrand)));
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.empty());
        assertUnavailable(() -> service().getOrder(orderId, user));

        UUID outOfScopeOrderId = UUID.randomUUID();
        when(orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                outOfScopeOrderId, companyId)).thenReturn(Optional.of(order));
        when(order.getBrandId()).thenReturn(UUID.randomUUID());
        assertUnavailable(() -> service().getOrder(outOfScopeOrderId, user));

        verify(itemRepository, never())
                .findAllByOrderIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void detailProjectionDoesNotExposeGuestContactOrSoftDeleteMetadata() {
        assertThat(java.util.Arrays.stream(ManagementOrderDetail.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("guestFullName", "guestPhone", "guestEmail",
                        "deletedAt", "deletedBy");
    }

    private DefaultManagementOrderDetailService service() {
        return new DefaultManagementOrderDetailService(
                orderRepository, itemRepository, modifierRepository,
                specificationRepository, permissionService, legalEntityRepository,
                brandRepository, outletRepository, kitchenRepository,
                salesChannelRepository, paymentRepository);
    }

    private static CurrentUser user(UUID companyId, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "manager",
                Set.of("orders.order.read"), scopes);
    }

    private static void assertUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }
}
