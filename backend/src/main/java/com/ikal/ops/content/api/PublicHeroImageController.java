package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.content.dto.HeroImageDtos.PublicResponse;
import com.ikal.ops.content.service.PublicHeroImageService;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import jakarta.servlet.http.HttpServletResponse;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PublicHeroImageController {
    private final PublicHeroImageService service;

    public PublicHeroImageController(PublicHeroImageService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping("/brands/{brandCode}/hero-images")
    @Operation(operationId = "listPublicHeroImages")
    public ApiResponse<List<PublicResponse>> list(@PathVariable String brandCode,
            HttpServletResponse response) {
        String locale = RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
        response.setHeader("Cache-Control", "public, max-age=30, must-revalidate");
        return ApiResponse.success(service.list(brandCode, locale));
    }

    @GetMapping("/hero-images/{id}/content")
    public ResponseEntity<byte[]> content(@PathVariable UUID id) {
        var content = service.content(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic().mustRevalidate())
                .body(content.bytes());
    }
}
