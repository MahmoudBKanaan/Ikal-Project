package com.ikal.ops.outlet.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OutletDtoTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createRequestTreatsLegalEntityIdAsOptional() {
        // Add nullable legal_entity_id to outlets — not a required validation field.
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        assertThat(validator.validate(new CreateOutletRequest(
                        companyId,
                        brandId,
                        null,
                        "Branch",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
        assertThat(validator.validate(new CreateOutletRequest(
                        companyId,
                        brandId,
                        UUID.randomUUID(),
                        "Branch",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();

        assertThat(validator.validate(new CreateOutletRequest(
                        null,
                        null,
                        null,
                        "",
                        "",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("ikalCompanyId", "brandId", "nameEn", "nameAr", "outletType")
                .doesNotContain("legalEntityId");

        CreateOutletCommand command = new CreateOutletRequest(
                        companyId,
                        brandId,
                        null,
                        "Branch",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        "Abha",
                        null,
                        null,
                        null,
                        null)
                .toCommand();
        assertThat(command.legalEntityId()).isNull();
        assertThat(command.brandId()).isEqualTo(brandId);
    }

    @Test
    void outletResponseFromMapsEntityFields() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        outlet.linkLegalEntity(legalEntityId);
        outlet.updateLocation("Abha", "Main St", "الشارع الرئيسي", new BigDecimal("18.2"), new BigDecimal("42.5"));
        setId(outlet, UUID.randomUUID());

        OutletResponse response = OutletResponse.from(outlet);

        assertThat(response.id()).isEqualTo(outlet.getId());
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.nameEn()).isEqualTo("Branch");
        assertThat(response.outletType()).isEqualTo(OutletType.PHYSICAL_BRANCH);
        assertThat(response.city()).isEqualTo("Abha");
        assertThat(response.status()).isEqualTo(OutletStatus.ACTIVE);

        Outlet withoutLe = new Outlet(companyId, brandId, "No LE", "بدون", OutletType.PICKUP_POINT);
        assertThat(OutletResponse.from(withoutLe).legalEntityId()).isNull();
    }

    @Test
    void commandsHoldCreateUpdateAndSearchPayloads() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        CreateOutletCommand create = new CreateOutletCommand(
                companyId,
                brandId,
                null,
                "Drive",
                "درايف",
                OutletType.DRIVE_THROUGH,
                "Abha",
                null,
                null,
                null,
                null);
        assertThat(create.legalEntityId()).isNull();
        assertThat(create.outletType()).isEqualTo(OutletType.DRIVE_THROUGH);

        UpdateOutletCommand update = new UpdateOutletCommand(
                "Drive 2",
                "درايف 2",
                OutletType.PICKUP_POINT,
                null,
                true,
                "Abha",
                null,
                null,
                null,
                null,
                OutletStatus.INACTIVE,
                "closed",
                null);
        assertThat(update.clearLegalEntity()).isTrue();
        assertThat(update.status()).isEqualTo(OutletStatus.INACTIVE);

        OutletSearchQuery search = new OutletSearchQuery(
                companyId, brandId, null, OutletType.DRIVE_THROUGH, OutletStatus.ACTIVE, null, "abha");
        assertThat(search.query()).isEqualTo("abha");
    }

    private static void setId(Outlet outlet, UUID id) throws Exception {
        var field = outlet.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
        field.setAccessible(true);
        field.set(outlet, id);
    }
}
