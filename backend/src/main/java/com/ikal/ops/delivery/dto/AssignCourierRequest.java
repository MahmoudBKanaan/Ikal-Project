package com.ikal.ops.delivery.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignCourierRequest(@NotNull UUID courierId) {}
