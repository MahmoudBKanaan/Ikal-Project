package com.ikal.ops.menu.dto;

import java.util.UUID;

public record MenuItemPriceContextOptionResponse(
        UUID id,
        String code,
        String nameEn,
        String nameAr) {
}
