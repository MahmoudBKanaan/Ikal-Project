package com.ikal.ops.menu.api;

import com.ikal.ops.menu.service.PublicMenuCategoryIconService;
import io.swagger.v3.oas.annotations.Operation;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/menu-categories")
public class PublicMenuCategoryIconController {
    private final PublicMenuCategoryIconService icons;

    public PublicMenuCategoryIconController(PublicMenuCategoryIconService icons) {
        this.icons = Objects.requireNonNull(icons);
    }

    @GetMapping("/{id}/icon")
    @Operation(operationId = "getPublicMenuCategoryIcon")
    public ResponseEntity<byte[]> content(@PathVariable UUID id) {
        var content = icons.content(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic().immutable())
                .body(content.bytes());
    }
}
