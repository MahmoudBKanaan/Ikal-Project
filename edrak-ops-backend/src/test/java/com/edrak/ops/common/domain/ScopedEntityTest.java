package com.edrak.ops.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ScopedEntityTest {

    @Test
    void edrakScopedEntityMatchesOnlyItsCompany() {
        UUID companyId = UUID.randomUUID();
        TestEdrakScopedEntity entity = new TestEdrakScopedEntity(companyId);

        assertThat(entity.belongsToEdrakCompany(companyId)).isTrue();
        assertThat(entity.belongsToEdrakCompany(UUID.randomUUID())).isFalse();
        assertThat(entity.belongsToEdrakCompany(null)).isFalse();
    }

    @Test
    void legalEntityScopedEntityCarriesCompanyAndLegalEntityScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        TestLegalEntityScopedEntity entity = new TestLegalEntityScopedEntity(companyId, legalEntityId);

        assertThat(entity.belongsToEdrakCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToLegalEntity(UUID.randomUUID())).isFalse();
    }

    @Test
    void brandScopedEntityCarriesCompanyLegalEntityAndBrandScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        TestBrandScopedEntity entity = new TestBrandScopedEntity(companyId, legalEntityId, brandId);

        assertThat(entity.belongsToEdrakCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.belongsToBrand(UUID.randomUUID())).isFalse();
    }

    @Test
    void outletScopedEntityCarriesOutletScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        TestOutletScopedEntity entity = new TestOutletScopedEntity(companyId, legalEntityId, brandId, outletId);

        assertThat(entity.belongsToEdrakCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.belongsToOutlet(outletId)).isTrue();
        assertThat(entity.belongsToOutlet(UUID.randomUUID())).isFalse();
    }

    @Test
    void kitchenScopedEntityCarriesKitchenScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        TestKitchenScopedEntity entity = new TestKitchenScopedEntity(companyId, legalEntityId, brandId, kitchenId);

        assertThat(entity.belongsToEdrakCompany(companyId)).isTrue();
        assertThat(entity.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(entity.belongsToBrand(brandId)).isTrue();
        assertThat(entity.belongsToKitchen(kitchenId)).isTrue();
        assertThat(entity.belongsToKitchen(UUID.randomUUID())).isFalse();
    }

    private static final class TestEdrakScopedEntity extends EdrakScopedEntity {
        private TestEdrakScopedEntity(UUID edrakCompanyId) {
            super(edrakCompanyId);
        }
    }

    private static final class TestLegalEntityScopedEntity extends LegalEntityScopedEntity {
        private TestLegalEntityScopedEntity(UUID edrakCompanyId, UUID legalEntityId) {
            super(edrakCompanyId, legalEntityId);
        }
    }

    private static final class TestBrandScopedEntity extends BrandScopedEntity {
        private TestBrandScopedEntity(UUID edrakCompanyId, UUID legalEntityId, UUID brandId) {
            super(edrakCompanyId, legalEntityId, brandId);
        }
    }

    private static final class TestOutletScopedEntity extends OutletScopedEntity {
        private TestOutletScopedEntity(UUID edrakCompanyId, UUID legalEntityId, UUID brandId, UUID outletId) {
            super(edrakCompanyId, legalEntityId, brandId, outletId);
        }
    }

    private static final class TestKitchenScopedEntity extends KitchenScopedEntity {
        private TestKitchenScopedEntity(UUID edrakCompanyId, UUID legalEntityId, UUID brandId, UUID kitchenId) {
            super(edrakCompanyId, legalEntityId, brandId, kitchenId);
        }
    }
}
