package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.content.dto.PublicOfferResponse;
import com.ikal.ops.content.service.PublicOfferService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/offers")
public class PublicOfferController {
    private final PublicOfferService service;

    public PublicOfferController(PublicOfferService service) {
        this.service = Objects.requireNonNull(service, "service is required");
    }

    @GetMapping
    public ApiResponse<PageResponse<PublicOfferResponse>> list(
            @RequestParam String brandCode,
            @RequestParam(name = "menuItemId", required = false) List<UUID> menuItemIds,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        String locale = RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
        return ApiResponse.success(service.list(
                brandCode, PaginationRequest.of(page, size), locale, menuItemIds));
    }
}
