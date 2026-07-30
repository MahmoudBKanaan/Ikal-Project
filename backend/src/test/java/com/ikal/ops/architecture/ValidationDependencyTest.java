package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;

class ValidationDependencyTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void jakartaBeanValidationIsAvailableForApiDtos() {
        CompanyRequest invalidRequest = new CompanyRequest("", "KSA", "Riyal");

        assertThat(validator.validate(invalidRequest))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("name", "countryCode", "defaultCurrency");
    }

    @Test
    void validDtoPassesBeanValidation() {
        CompanyRequest validRequest = new CompanyRequest("Ikal Operations", "SA", "SAR");

        assertThat(validator.validate(validRequest)).isEmpty();
    }

    private record CompanyRequest(
            @NotBlank String name,
            @NotBlank @Size(min = 2, max = 2) String countryCode,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String defaultCurrency) {
    }
}
