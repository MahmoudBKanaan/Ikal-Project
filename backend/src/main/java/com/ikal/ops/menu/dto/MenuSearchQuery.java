package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.MenuStatus;
import java.util.UUID;

public record MenuSearchQuery(UUID brandId, MenuStatus status, String query) {
}
