package com.ikal.ops.menu.dto;

import java.util.UUID;

public record CreateMenuCommand(UUID brandId, String nameEn, String nameAr) {
}
