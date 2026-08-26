package com.ikal.ops.outlet.service;

import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.OutletHoursResponse;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.OutletServiceAreaResponse;
import com.ikal.ops.outlet.dto.OutletSummary;
import com.ikal.ops.outlet.dto.ReplaceOutletHoursRequest;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.outlet.dto.UpsertOutletServiceAreaRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface OutletService {

    OutletResponse createOutlet(CreateOutletCommand command, CurrentUser user);

    OutletResponse updateOutlet(UUID id, UpdateOutletCommand command, CurrentUser user);

    OutletResponse getOutlet(UUID id, CurrentUser user);

    List<OutletSummary> searchOutlets(OutletSearchQuery query, CurrentUser user);

    OutletResponse activateOutlet(UUID id, CurrentUser user);

    OutletResponse deactivateOutlet(UUID id, String reason, CurrentUser user);

    OutletHoursResponse getHours(UUID outletId, CurrentUser user);

    OutletHoursResponse replaceHours(UUID outletId, ReplaceOutletHoursRequest request, CurrentUser user);

    List<OutletServiceAreaResponse> listServiceAreas(UUID outletId, CurrentUser user);

    OutletServiceAreaResponse createServiceArea(
            UUID outletId, UpsertOutletServiceAreaRequest request, CurrentUser user);

    OutletServiceAreaResponse updateServiceArea(
            UUID outletId, UUID areaId, UpsertOutletServiceAreaRequest request, CurrentUser user);

    void deleteServiceArea(UUID outletId, UUID areaId, CurrentUser user);
}
