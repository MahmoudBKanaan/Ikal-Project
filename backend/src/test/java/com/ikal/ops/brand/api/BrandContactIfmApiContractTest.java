package com.ikal.ops.brand.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class BrandContactIfmApiContractTest {

    @Test
    void exposesBrandScopedContactReadAndWrite() {
        RequestMapping base = BrandContactController.class.getAnnotation(RequestMapping.class);
        assertThat(base.value()).containsExactly("/api/v1/brands/{brandId}/contact");

        Method get = method("get");
        assertThat(get.isAnnotationPresent(GetMapping.class)).isTrue();
        assertThat(get.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('brand.read')");

        Method upsert = method("upsert");
        assertThat(upsert.isAnnotationPresent(PutMapping.class)).isTrue();
        assertThat(upsert.getAnnotation(PreAuthorize.class).value()).isEqualTo("hasAuthority('brand.manage')");
    }

    @Test
    void publicContactLookupIsAnonymousGetOnly() {
        RequestMapping base = PublicBrandContactController.class.getAnnotation(RequestMapping.class);
        assertThat(base.value()).containsExactly("/api/v1/public");
        Method get = Arrays.stream(PublicBrandContactController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("get"))
                .findFirst()
                .orElseThrow();
        assertThat(get.getAnnotation(GetMapping.class).value()).containsExactly("/brands/{brandCode}/contact");
        assertThat(get.getAnnotation(PreAuthorize.class)).isNull();
    }

    private static Method method(String name) {
        return Arrays.stream(BrandContactController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
