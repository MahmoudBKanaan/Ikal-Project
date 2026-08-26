package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuStatus;
import java.util.UUID;

public record MenuResponse(
        UUID id,
        UUID brandId,
        String nameEn,
        String nameAr,
        MenuStatus status,
        Long version
) {
    public MenuResponse(
            UUID id, UUID brandId, String nameEn, String nameAr, MenuStatus status) {
        this(id, brandId, nameEn, nameAr, status, null);
    }
}
