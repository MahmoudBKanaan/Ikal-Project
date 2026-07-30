package com.ikal.ops.kitchen.mapper;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface KitchenMapper {

    KitchenResponse toResponse(Kitchen kitchen);

    List<KitchenResponse> toResponses(List<Kitchen> kitchens);

    BrandKitchenResponse toBrandKitchenResponse(BrandKitchen brandKitchen);

    List<BrandKitchenResponse> toBrandKitchenResponses(List<BrandKitchen> brandKitchens);
}
