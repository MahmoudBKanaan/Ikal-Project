package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MoneyColumnStandardsDocumentationTest {

    private static final Path STANDARD_DOC = Path.of("docs/database/MONEY_COLUMN_STANDARDS.md");

    @Test
    void moneyColumnStandardsDocumentKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STANDARD_DOC);

        assertThat(STANDARD_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Money Column Standards")
                .contains("java.math.BigDecimal")
                .contains("Do not use floating-point types for money")
                .contains("amount numeric(19, 4) not null")
                .contains("currency varchar(3) not null")
                .contains("ISO 4217")
                .contains("amount >= 0")
                .contains("Add database constraints for nonnegative money values")
                .contains("ikal_nonnegative_money")
                .contains("V32__add_nonnegative_money_value_constraints.sql")
                .contains("Scale and rounding");
    }
}
