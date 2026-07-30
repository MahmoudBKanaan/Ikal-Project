package com.ikal.ops.outlet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OutletTest {

    @Test
    void createsActiveOutletWithSkbFields() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        Outlet outlet = new Outlet(
                companyId,
                brandId,
                " Abha Branch ",
                " فرع أبها ",
                OutletType.PHYSICAL_BRANCH);

        assertThat(outlet.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(outlet.belongsToIkalCompany(companyId)).isTrue();
        assertThat(outlet.getBrandId()).isEqualTo(brandId);
        assertThat(outlet.belongsToBrand(brandId)).isTrue();
        // Ensure an outlet can exist without legal entity data — default is null.
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        assertThat(outlet.getNameEn()).isEqualTo("Abha Branch");
        assertThat(outlet.getNameAr()).isEqualTo("فرع أبها");
        assertThat(outlet.getOutletType()).isEqualTo(OutletType.PHYSICAL_BRANCH);
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);
    }

    @Test
    void supportsNullableLegalEntityIdWithoutBrandRequirementForLe() {
        // Ensure an outlet can exist without legal entity data (brand still required).
        Outlet outlet = new Outlet(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Cloud Pickup",
                "استلام",
                OutletType.CLOUD_KITCHEN_LOCATION);

        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        assertThat(outlet.belongsToLegalEntity(UUID.randomUUID())).isFalse();
        UUID legalEntityId = UUID.randomUUID();
        outlet.linkLegalEntity(legalEntityId);
        assertThat(outlet.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(outlet.hasNoLegalEntityData()).isFalse();
        outlet.unlinkLegalEntity();
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        outlet.linkLegalEntity(null);
        assertThat(outlet.getLegalEntityId()).isNull();
    }

    @Test
    void outletCanExistWithoutLegalEntityData_throughLifecycle() {
        // Ensure an outlet can exist without legal entity data.
        Outlet outlet = new Outlet(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Abha Branch",
                "فرع أبها",
                OutletType.PHYSICAL_BRANCH);

        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        outlet.deactivate("maintenance");
        outlet.activate();
        outlet.rename("Abha Drive", "أبها درايف");
        outlet.changeOutletType(OutletType.DRIVE_THROUGH);
        outlet.updateLocation("Abha", "Street", "شارع", null, null);
        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);
    }

    @Test
    void requiresSkbConstructorFields() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        assertThatThrownBy(() -> new Outlet(null, brandId, "En", "Ar", OutletType.PHYSICAL_BRANCH))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new Outlet(companyId, null, "En", "Ar", OutletType.PHYSICAL_BRANCH))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        assertThatThrownBy(() -> new Outlet(companyId, brandId, " ", "Ar", OutletType.PHYSICAL_BRANCH))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Outlet(companyId, brandId, "En", " ", OutletType.PHYSICAL_BRANCH))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Outlet(companyId, brandId, "En", "Ar", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("outletType is required");
    }

    @Test
    void supportsOptionalLegalEntityAndLocationLifecycle() {
        Outlet outlet = new Outlet(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Drive Through",
                "درايف ثرو",
                OutletType.DRIVE_THROUGH);
        UUID legalEntityId = UUID.randomUUID();

        outlet.linkLegalEntity(legalEntityId);
        outlet.updateLocation(
                " Abha ",
                " King Fahd Rd ",
                " طريق الملك فهد ",
                new BigDecimal("18.216400"),
                new BigDecimal("42.505300"));
        outlet.changeOutletType(OutletType.PICKUP_POINT);
        outlet.rename("Pickup Point", "نقطة استلام");
        outlet.deactivate("temporary closure");

        assertThat(outlet.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(outlet.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(outlet.getCity()).isEqualTo("Abha");
        assertThat(outlet.getAddressEn()).isEqualTo("King Fahd Rd");
        assertThat(outlet.getAddressAr()).isEqualTo("طريق الملك فهد");
        assertThat(outlet.getLatitude()).isEqualByComparingTo("18.216400");
        assertThat(outlet.getLongitude()).isEqualByComparingTo("42.505300");
        assertThat(outlet.getOutletType()).isEqualTo(OutletType.PICKUP_POINT);
        assertThat(outlet.getNameEn()).isEqualTo("Pickup Point");
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.INACTIVE);

        outlet.unlinkLegalEntity();
        outlet.activate();
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);
    }

    @Test
    void validatesLifecycleAndCoordinateRanges() {
        Outlet outlet = new Outlet(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Branch",
                "فرع",
                OutletType.PHYSICAL_BRANCH);

        assertThatThrownBy(() -> outlet.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> outlet.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
        assertThatThrownBy(() -> outlet.rename(" ", "Ar"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> outlet.changeOutletType(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("outletType is required");
        assertThatThrownBy(() -> outlet.updateLocation("City", null, null, new BigDecimal("91"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("latitude must be between -90 and 90");
        assertThatThrownBy(() -> outlet.updateLocation("City", null, null, null, new BigDecimal("181")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("longitude must be between -180 and 180");
    }

    @Test
    void enforcesActiveAndInactiveStatusLifecycle() {
        Outlet outlet = new Outlet(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Riyadh Branch",
                "فرع الرياض",
                OutletType.PHYSICAL_BRANCH);

        assertThat(OutletStatus.ACTIVE.canTransitionTo(OutletStatus.INACTIVE)).isTrue();
        assertThat(OutletStatus.INACTIVE.canTransitionTo(OutletStatus.ACTIVE)).isTrue();
        assertThat(OutletStatus.ACTIVE.canTransitionTo(OutletStatus.ACTIVE)).isFalse();
        assertThat(OutletStatus.INACTIVE.canTransitionTo(OutletStatus.INACTIVE)).isFalse();
        assertThat(OutletStatus.ACTIVE.canTransitionTo(null)).isFalse();

        outlet.changeStatus(OutletStatus.INACTIVE, "temporary closure");
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.INACTIVE);

        outlet.changeStatus(OutletStatus.INACTIVE, "still closed");
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.INACTIVE);

        outlet.changeStatus(OutletStatus.ACTIVE, null);
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);

        outlet.changeStatus(OutletStatus.ACTIVE, null);
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);
    }

    @Test
    void usesSkbJpaMappingConventions() throws Exception {
        assertThat(Outlet.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Outlet.class.getAnnotation(Table.class).name()).isEqualTo("outlets");

        Constructor<Outlet> constructor = Outlet.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("legalEntityId", "legal_entity_id", true);
        assertField("brandId", "brand_id", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("outletType", "outlet_type", false);
        assertField("addressEn", "address_en", true);
        assertField("addressAr", "address_ar", true);
        assertField("city", "city", true);
        assertField("latitude", "latitude", true);
        assertField("longitude", "longitude", true);
        assertField("status", "status", false);

        assertThat(field("outletType").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    @Test
    void outletTypeEnumMatchesSkbValues() {
        assertThat(OutletType.values())
                .containsExactlyInAnyOrder(
                        OutletType.PHYSICAL_BRANCH,
                        OutletType.DRIVE_THROUGH,
                        OutletType.CLOUD_KITCHEN_LOCATION,
                        OutletType.PICKUP_POINT);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Outlet.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
