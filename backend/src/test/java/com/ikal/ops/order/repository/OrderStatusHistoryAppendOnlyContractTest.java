package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.domain.OrderStatusHistory;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderStatusHistoryAppendOnlyContractTest {
    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");

    @Test
    void databaseRejectsUpdateDeleteAndTruncate() throws Exception {
        String creation = Files.readString(
                MIGRATIONS.resolve("V118__create_order_status_history.sql"),
                StandardCharsets.UTF_8);
        String truncateProtection = Files.readString(
                MIGRATIONS.resolve("V120__protect_order_status_history_from_truncate.sql"),
                StandardCharsets.UTF_8);

        assertThat(creation)
                .contains("RAISE EXCEPTION 'order_status_history is append-only'")
                .contains("BEFORE UPDATE ON order_status_history")
                .contains("BEFORE DELETE ON order_status_history");
        assertThat(truncateProtection)
                .contains("BEFORE TRUNCATE ON order_status_history")
                .contains("FOR EACH STATEMENT")
                .contains("EXECUTE FUNCTION reject_order_status_history_mutation()");
    }

    @Test
    void persistenceSurfaceExposesAppendAndReadOnly() {
        Set<String> repositoryMethods = Arrays.stream(
                        OrderStatusHistoryRepository.class.getDeclaredMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());

        assertThat(repositoryMethods)
                .containsExactlyInAnyOrder("save", "findAllByOrderIdOrderByChangedAtAsc")
                .doesNotContain("delete", "deleteById", "deleteAll", "saveAll", "flush");
        assertThat(OrderStatusHistory.class.getAnnotation(Immutable.class)).isNotNull();
    }
}
