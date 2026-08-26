package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import com.ikal.ops.menu.dto.SetBranchAvailabilityCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface AvailabilityService {
    BranchAvailabilityResponse setAvailability(
            SetBranchAvailabilityCommand command, CurrentUser user);

    BranchAvailabilityResponse getAvailability(
            UUID menuItemId, UUID outletId, CurrentUser user);

    List<BranchAvailabilityResponse> listItemAvailability(
            UUID menuItemId, CurrentUser user);

    List<BranchAvailabilityResponse> listOutletAvailability(
            UUID outletId, Boolean available, CurrentUser user);

    boolean isAvailable(UUID menuItemId, UUID outletId, CurrentUser user);
}
