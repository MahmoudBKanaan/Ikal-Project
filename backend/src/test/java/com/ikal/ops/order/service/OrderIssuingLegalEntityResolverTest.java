package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.repository.OutletRepository;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrderIssuingLegalEntityResolverTest {
    @Mock private BrandRepository brands;
    @Mock private OutletRepository outlets;
    @Mock private LegalEntityRepository legalEntities;
    private OrderIssuingLegalEntityResolver resolver;
    private UUID companyId;
    private UUID brandId;
    private UUID legalEntityId;

    @BeforeEach
    void setUp() {
        resolver = new OrderIssuingLegalEntityResolver(brands, outlets, legalEntities);
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        legalEntityId = UUID.randomUUID();
    }

    @Test
    void derivesLegalEntityFromBrandAndRejectsOutletMismatch() throws Exception {
        Brand brand = brand(companyId, brandId, legalEntityId);
        LegalEntity legalEntity = legalEntity(companyId, legalEntityId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));

        assertThat(resolver.resolve(companyId, brandId, null)).isEqualTo(legalEntityId);

        UUID outletId = UUID.randomUUID();
        Outlet mismatch = outlet(companyId, brandId, outletId, UUID.randomUUID());
        when(outlets.findAccessibleById(outletId)).thenReturn(Optional.of(mismatch));
        assertThatThrownBy(() -> resolver.resolve(companyId, brandId, outletId))
                .isInstanceOf(InvoiceProblemException.class)
                .extracting(exception -> ((InvoiceProblemException) exception).code())
                .isEqualTo(InvoiceProblemCode.LEGAL_ENTITY_BRAND_OUTLET_MISMATCH.code());
    }

    @Test
    void rejectsMissingAndInactiveLegalEntities() throws Exception {
        Brand brand = brand(companyId, brandId, null);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        assertThatThrownBy(() -> resolver.resolve(companyId, brandId, null))
                .isInstanceOf(InvoiceProblemException.class)
                .extracting(exception -> ((InvoiceProblemException) exception).code())
                .isEqualTo(InvoiceProblemCode.LEGAL_ENTITY_MISSING.code());

        Brand linked = brand(companyId, brandId, legalEntityId);
        LegalEntity inactive = legalEntity(companyId, legalEntityId);
        inactive.suspend("test");
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(linked));
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(inactive));
        assertThatThrownBy(() -> resolver.resolve(companyId, brandId, null))
                .isInstanceOf(InvoiceProblemException.class)
                .extracting(exception -> ((InvoiceProblemException) exception).code())
                .isEqualTo(InvoiceProblemCode.LEGAL_ENTITY_NOT_ACTIVE.code());
    }

    private static Brand brand(UUID companyId, UUID id, UUID legalEntityId) throws Exception {
        Brand brand = new Brand(companyId, "Luqma", "لقمة", "LUQMA-TEST", BrandType.RESTAURANT);
        Field field = brand.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(brand, id);
        brand.assignLegalEntity(legalEntityId);
        return brand;
    }

    private static LegalEntity legalEntity(UUID companyId, UUID id) throws Exception {
        LegalEntity entity = new LegalEntity(companyId, "Dev Co", "شركة", "DEV-CR");
        Field field = entity.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
        return entity;
    }

    private static Outlet outlet(UUID companyId, UUID brandId, UUID id, UUID legalEntityId)
            throws Exception {
        Outlet outlet = new Outlet(companyId, brandId, "Abha", "أبها", OutletType.PHYSICAL_BRANCH);
        Field field = outlet.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(outlet, id);
        if (legalEntityId != null) {
            outlet.linkLegalEntity(legalEntityId);
        }
        return outlet;
    }
}
