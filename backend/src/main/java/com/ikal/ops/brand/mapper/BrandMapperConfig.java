package com.ikal.ops.brand.mapper;

import org.mapstruct.factory.Mappers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Explicit bridge for environments where generated mapper component discovery is unavailable. */
@Configuration
public class BrandMapperConfig {

    @Bean
    BrandMapper brandMapper() {
        return Mappers.getMapper(BrandMapper.class);
    }
}
