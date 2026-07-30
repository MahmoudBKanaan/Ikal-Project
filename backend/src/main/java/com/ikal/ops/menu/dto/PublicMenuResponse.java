package com.ikal.ops.menu.dto;

import java.util.UUID;

public record PublicMenuResponse(
        UUID id, UUID brandId, String nameEn, String nameAr, String displayName) {
}
