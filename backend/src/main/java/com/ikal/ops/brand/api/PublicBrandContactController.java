package com.ikal.ops.brand.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.brand.dto.PublicBrandContactResponse;
import com.ikal.ops.brand.service.BrandContactService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
public class PublicBrandContactController {

    private final BrandContactService contacts;

    public PublicBrandContactController(BrandContactService contacts) {
        this.contacts = Objects.requireNonNull(contacts, "contacts is required");
    }

    @GetMapping("/brands/{brandCode}/contact")
    public ApiResponse<PublicBrandContactResponse> get(@PathVariable String brandCode) {
        return RequestContextHolder.get()
                .map(context -> ApiResponse.success(contacts.getPublic(brandCode), context.requestId(), context.locale()))
                .orElseGet(() -> ApiResponse.success(
                        contacts.getPublic(brandCode), UUID.randomUUID(), ApiMeta.DEFAULT_LOCALE));
    }
}
