package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class UserTypeTest {

    @Test
    void definesExactlyTheSkbV3UserTypesInDocumentedOrder() {
        assertThat(UserType.values())
                .containsExactly(
                        UserType.INTERNAL,
                        UserType.CUSTOMER,
                        UserType.EMPLOYEE,
                        UserType.APPLICANT,
                        UserType.SYSTEM);
    }

    @Test
    void exposesStableDatabaseAndApiNames() {
        assertThat(Arrays.stream(UserType.values()).map(Enum::name))
                .containsExactly("INTERNAL", "CUSTOMER", "EMPLOYEE", "APPLICANT", "SYSTEM");
    }
}
