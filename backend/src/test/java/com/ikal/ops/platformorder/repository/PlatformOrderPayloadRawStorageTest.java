package com.ikal.ops.platformorder.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import jakarta.persistence.Column;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PlatformOrderPayloadRawStorageTest {
    private static final Path MIGRATION = Path.of(
            "src/main/resources/db/migration/V109__create_platform_order_payloads.sql");
    private static final Path REPOSITORY = Path.of(
            "src/main/java/com/ikal/ops/platformorder/repository/"
                    + "JdbcPlatformOrderPayloadRepository.java");

    @Test
    void migrationStoresRawPayloadInDedicatedRestrictedJsonbColumn() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE platform_order_payloads")
                .contains("raw_payload_json JSONB NOT NULL")
                .contains("COMMENT ON COLUMN platform_order_payloads.raw_payload_json")
                .contains("Restricted: never expose through general APIs or logs.");
    }

    @Test
    void ingestionWritesRawJsonButMetadataReadsNeverSelectIt() throws Exception {
        String source = Files.readString(REPOSITORY, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("external_order_id, raw_payload_json, payload_hash, status")
                .contains("CAST(? AS jsonb)");
        String selectSource = source.substring(
                source.indexOf("@Override public PlatformOrderPayload findByExternalKey"),
                source.indexOf("@Override public Optional<String> findRestrictedRawPayloadById"));
        assertThat(selectSource).doesNotContain("SELECT raw_payload_json", ",raw_payload_json");
    }

    @Test
    void rawPayloadFieldIsExcludedFromSerializationAndHasNoPublicAccessor() throws Exception {
        var field = PlatformOrderPayload.class.getDeclaredField("rawPayloadJson");
        Column column = field.getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("raw_payload_json");
        assertThat(column.nullable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("jsonb");
        assertThat(field.getAnnotation(JsonIgnore.class)).isNotNull();
        assertThat(PlatformOrderPayload.class.getMethods())
                .noneMatch(method -> method.getName().equals("getRawPayloadJson")
                        || method.getName().equals("rawPayloadJson"));
        assertThat(Modifier.isPublic(PlatformOrderPayload.class
                .getDeclaredMethod("restrictedRawPayloadJson").getModifiers())).isFalse();
    }
}
