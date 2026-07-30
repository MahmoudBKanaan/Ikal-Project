package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DefaultCompanyAccessScopeSeedTest {

    private static final Path SEED =
            Path.of("src/main/resources/db/migration/V41__seed_security_default_company_scope.sql");

    @Test
    void defaultCompanyScopeSeedUsesStableCompanyIdentityAndScopeKey() throws IOException {
        String sql = Files.readString(SEED, StandardCharsets.UTF_8);

        assertThat(SEED).exists().isRegularFile();
        assertThat(sql)
                .contains("INSERT INTO access_scopes")
                .contains("'00000000-0000-0000-0000-000000000201'")
                .contains("'00000000-0000-0000-0000-000000000001'")
                .contains("'IKAL_COMPANY'")
                .contains("'Ikal Company'")
                .contains("'شركة إكال'")
                .contains("ON CONFLICT (ikal_company_id, scope_type, scope_id) DO UPDATE SET")
                .doesNotContain("INSERT INTO user_access_scopes")
                .doesNotContain("INSERT INTO user_roles");
    }
}
