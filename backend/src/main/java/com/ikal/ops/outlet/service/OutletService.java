package com.ikal.ops.outlet.service;

import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface OutletService {

    OutletResponse createOutlet(CreateOutletCommand command, CurrentUser user);

    OutletResponse updateOutlet(UUID id, UpdateOutletCommand command, CurrentUser user);

    OutletResponse getOutlet(UUID id, CurrentUser user);

    List<OutletResponse> searchOutlets(OutletSearchQuery query, CurrentUser user);
}
