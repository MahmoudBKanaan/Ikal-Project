package com.ikal.ops.content.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.content.domain.BannerStatus;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class BannerRepositoryTest {

    @Test
    void exposesActiveBrandAndGlobalBannerQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(BannerRepository.class);
        Method brandBanners = BannerRepository.class.getMethod(
                "findAllByBrandIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                UUID.class, BannerStatus.class);
        Method globalBanners = BannerRepository.class.getMethod(
                "findAllByBrandIdIsNullAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc",
                BannerStatus.class);

        assertThat(brandBanners.getReturnType()).isEqualTo(java.util.List.class);
        assertThat(globalBanners.getReturnType()).isEqualTo(java.util.List.class);
    }
}
