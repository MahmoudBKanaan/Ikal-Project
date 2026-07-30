package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.CreateOutletRequest;
import com.ikal.ops.outlet.dto.OutletResponse;
import jakarta.persistence.Column;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add nullable {@code legal_entity_id} to {@code outlets} (column + API surface).
 *
 * <p>See also {@link MakeOutletsLegalEntityIdNullableTest} for the schema relax
 * (<strong>Make {@code outlets.legal_entity_id} nullable</strong>).
 *
 * <p>SKB §18.4 — outlet may optionally link to a legal entity; brand remains required.
 */
@Tag("unit")
class OutletNullableLegalEntityIdTest {

    private static final Path OUTLET_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "outlet", "domain", "Outlet.java");
    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path OUTLET_README = Path.of("docs", "modules", "outlet", "README.md");

    @Test
    void should_documentNullableLegalEntityIdOnOutlets() throws IOException {
        String domain = Files.readString(OUTLET_DOMAIN, StandardCharsets.UTF_8);
        String migration = Files.readString(V27, StandardCharsets.UTF_8);
        String readme = Files.readString(OUTLET_README, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("legal_entity_id")
                .contains("legalEntityId")
                .contains("linkLegalEntity")
                .contains("unlinkLegalEntity");

        assertThat(migration)
                .contains("Make outlets.legal_entity_id nullable")
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("ALTER TABLE outlets")
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL")
                .contains("Add indexes for outlets.legal_entity_id")
                .contains("ix_outlets_legal_entity_id");

        assertThat(readme)
                .contains("Make `outlets.legal_entity_id` nullable")
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("legal_entity_id");
    }

    @Test
    void domainAndApi_treatLegalEntityIdAsOptional() throws Exception {
        Field field = Outlet.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(OutletResponse.from(outlet).legalEntityId()).isNull();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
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
    }
}
