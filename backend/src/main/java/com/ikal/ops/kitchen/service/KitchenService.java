package com.ikal.ops.kitchen.service;

import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.CreateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.CreateKitchenCommand;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenSearchQuery;
import com.ikal.ops.kitchen.dto.UpdateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.UpdateKitchenCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface KitchenService {

    KitchenResponse createKitchen(CreateKitchenCommand command, CurrentUser user);

    KitchenResponse updateKitchen(UUID id, UpdateKitchenCommand command, CurrentUser user);

    KitchenResponse getKitchen(UUID id, CurrentUser user);

    List<KitchenResponse> searchKitchens(KitchenSearchQuery query, CurrentUser user);

    BrandKitchenResponse linkBrandToKitchen(CreateBrandKitchenCommand command, CurrentUser user);

    BrandKitchenResponse updateBrandKitchen(UUID id, UpdateBrandKitchenCommand command, CurrentUser user);

    List<BrandKitchenResponse> listBrandKitchens(UUID brandId, UUID kitchenId, CurrentUser user);
}
