package com.ikal.ops.platformorder.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ExternalOrderIdempotencySqlContractTest {
    @Test
    void databaseOwnsAtomicDuplicateClaimIncludingNullAccountIdentity() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V109__create_platform_order_payloads.sql"),
                StandardCharsets.UTF_8);
        String repository = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/platformorder/repository/"
                        + "JdbcPlatformOrderPayloadRepository.java"), StandardCharsets.UTF_8);

        assertThat(migration)
                .contains("integration_account_key UUID GENERATED ALWAYS AS")
                .contains("COALESCE(integration_account_id")
                .contains("UNIQUE(sales_channel_id,integration_account_key,external_order_id)");
        assertThat(repository)
                .contains("ON CONFLICT (sales_channel_id, integration_account_key, external_order_id)")
                .contains("DO NOTHING RETURNING id");
    }

    @Test
    void duplicateKeyDoesNotCollapseDifferentChannelsOrIntegrationAccounts() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V109__create_platform_order_payloads.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration)
                .contains("sales_channel_id,integration_account_key,external_order_id")
                .doesNotContain("UNIQUE(external_order_id)", "UNIQUE (external_order_id)");
    }
}
