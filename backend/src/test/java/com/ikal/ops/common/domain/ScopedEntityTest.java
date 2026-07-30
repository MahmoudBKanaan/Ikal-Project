package com.ikal.ops.common.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.lang.reflect.Field;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ScopedEntityTest {

    @Test
    void ikalScopedEntityMatchesOnlyItsCompany() {
        UUID companyId = UUID.randomUUID();
        TestIkalScopedEntity entity = new TestIkalScopedEntity(companyId);

        assertThat(entity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(entity.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(entity.belongsToIkalCompany(UUID.randomUUID())).isFalse();
        assertThat(entity.belongsToIkalCompany(null)).isFalse();
    }

    @Test
    void ikalScopedEntityRequiresCompanyScope() {
        assertThatThrownBy(() -> new TestIkalScopedEntity(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
    }

    @Test
    void ikalScopedEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException {
        assertThat(IkalScopedEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();

        Field field = IkalScopedEntity.class.getDeclaredField("ikalCompanyId");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("ikal_company_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void legalEntityScopedEntityCarriesCompanyAndLegalEntityScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        TestLegalEntityScopedEntity entity = new TestLegalEntityScopedEntity(companyId, legalEntityId);

        assertThat(entity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(entity.belongsToLegalEntity(UUID.randomUUID())).isFalse();
    }

    @Test
    void legalEntityScopedEntityRequiresLegalEntityScope() {
        assertThatThrownBy(() -> new TestLegalEntityScopedEntity(UUID.randomUUID(), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("legalEntityId is required");
    }

    @Test
    void legalEntityScopedEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException {
        assertThat(LegalEntityScopedEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();

        Field field = LegalEntityScopedEntity.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void brandScopedEntityCarriesCompanyLegalEntityAndBrandScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        TestBrandScopedEntity entity = new TestBrandScopedEntity(companyId, legalEntityId, brandId);

        assertThat(entity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.getBrandId()).isEqualTo(brandId);
        assertThat(entity.belongsToBrand(UUID.randomUUID())).isFalse();
    }

    @Test
    void brandScopedEntityRequiresBrandScope() {
        assertThatThrownBy(() -> new TestBrandScopedEntity(UUID.randomUUID(), UUID.randomUUID(), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
    }

    @Test
    void brandScopedEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException {
        assertThat(BrandScopedEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();

        Field field = BrandScopedEntity.class.getDeclaredField("brandId");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("brand_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void outletScopedEntityCarriesOutletScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        TestOutletScopedEntity entity = new TestOutletScopedEntity(companyId, legalEntityId, brandId, outletId);

        assertThat(entity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.belongsToOutlet(outletId)).isTrue();
        assertThat(entity.getOutletId()).isEqualTo(outletId);
        assertThat(entity.belongsToOutlet(UUID.randomUUID())).isFalse();
    }

    @Test
    void outletScopedEntityRequiresOutletScope() {
        assertThatThrownBy(() -> new TestOutletScopedEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("outletId is required");
    }

    @Test
    void outletScopedEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException {
        assertThat(OutletScopedEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();

        Field field = OutletScopedEntity.class.getDeclaredField("outletId");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("outlet_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void kitchenScopedEntityCarriesKitchenScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        TestKitchenScopedEntity entity = new TestKitchenScopedEntity(companyId, legalEntityId, brandId, kitchenId);

        assertThat(entity.belongsToIkalCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.belongsToKitchen(kitchenId)).isTrue();
        assertThat(entity.getKitchenId()).isEqualTo(kitchenId);
        assertThat(entity.belongsToKitchen(UUID.randomUUID())).isFalse();
    }

    @Test
    void kitchenScopedEntityRequiresKitchenScope() {
        assertThatThrownBy(() -> new TestKitchenScopedEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("kitchenId is required");
    }

    @Test
    void kitchenScopedEntityUsesKnowledgeBaseJpaMappingConventions() throws NoSuchFieldException {
        assertThat(KitchenScopedEntity.class.getAnnotation(MappedSuperclass.class)).isNotNull();

        Field field = KitchenScopedEntity.class.getDeclaredField("kitchenId");
        Column column = field.getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("kitchen_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    private static final class TestIkalScopedEntity extends IkalScopedEntity {
        private TestIkalScopedEntity(UUID ikalCompanyId) {
            super(ikalCompanyId);
        }
    }

    private static final class TestLegalEntityScopedEntity extends LegalEntityScopedEntity {
        private TestLegalEntityScopedEntity(UUID ikalCompanyId, UUID legalEntityId) {
            super(ikalCompanyId, legalEntityId);
        }
    }

    private static final class TestBrandScopedEntity extends BrandScopedEntity {
        private TestBrandScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId) {
            super(ikalCompanyId, legalEntityId, brandId);
        }
    }

    private static final class TestOutletScopedEntity extends OutletScopedEntity {
        private TestOutletScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID outletId) {
            super(ikalCompanyId, legalEntityId, brandId, outletId);
        }
    }

    private static final class TestKitchenScopedEntity extends KitchenScopedEntity {
        private TestKitchenScopedEntity(UUID ikalCompanyId, UUID legalEntityId, UUID brandId, UUID kitchenId) {
            super(ikalCompanyId, legalEntityId, brandId, kitchenId);
        }
    }
}
