package com.ikal.ops.brand.service;

import com.ikal.ops.brand.dto.BrandContactResponse;
import com.ikal.ops.brand.dto.PublicBrandContactResponse;
import com.ikal.ops.brand.dto.UpsertBrandContactRequest;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;

public interface BrandContactService {

    PublicBrandContactResponse getPublic(String brandCode);

    BrandContactResponse get(UUID brandId, CurrentUser user);

    BrandContactResponse upsert(UUID brandId, UpsertBrandContactRequest request, CurrentUser user);
}
