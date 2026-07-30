package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.dto.PublicContactMessageSubmissionResponse;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicCustomerDataIsolationTest {

    private static final String[] CUSTOMER_DATA_FIELDS = {
            "customerId", "customerUserId", "customerName", "customerEmail",
            "customerPhone", "deliveryAddress", "addressLine", "senderName",
            "senderPhone", "senderEmail", "messageBody"
    };

    @Test
    void publicSubmissionReceiptsContainNoCustomerOrContactPii() {
        assertThat(componentNames(PublicContactMessageSubmissionResponse.class))
                .containsExactly("id", "status", "submittedAt")
                .doesNotContain(CUSTOMER_DATA_FIELDS);
        assertThat(componentNames(PublicJobApplicationSubmissionResponse.class))
                .doesNotContain(CUSTOMER_DATA_FIELDS);
    }

    @Test
    void publicControllersCannotDependOnCustomerOwnedReadModels() throws Exception {
        String publicControllers = publicControllerSources();

        assertThat(publicControllers)
                .doesNotContain(
                        "com.ikal.ops.customer.",
                        "CustomerRepository",
                        "CustomerResponse",
                        "CustomerOrderResponse",
                        "CustomerComplaintResponse",
                        "OrderRepository",
                        "ComplaintRepository");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName())
                .toArray(String[]::new);
    }

    private static String publicControllerSources() throws Exception {
        Path sourceRoot = Path.of("src", "main", "java", "com", "ikal", "ops");
        StringBuilder sources = new StringBuilder();
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(candidate -> candidate.getFileName().toString()
                            .startsWith("Public"))
                    .filter(candidate -> candidate.getFileName().toString()
                            .endsWith("Controller.java"))
                    .toList()) {
                sources.append(Files.readString(path)).append('\n');
            }
        }
        assertThat(sources.length()).as("public controllers discovered").isPositive();
        return sources.toString();
    }
}
