package com.ikal.ops.order.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.dto.OrderRefundDecisionRequest;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderRefundRequestService;
import com.ikal.ops.order.service.OrderStatusHistoryQueryService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderHistoryAndRefundController {
    private final OrderStatusHistoryQueryService history;
    private final OrderRefundRequestService refunds;

    public OrderHistoryAndRefundController(
            OrderStatusHistoryQueryService history,
            OrderRefundRequestService refunds) {
        this.history = Objects.requireNonNull(history);
        this.refunds = Objects.requireNonNull(refunds);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAuthority('orders.order.read')")
    public ApiResponse<List<HistoryRow>> history(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(history.list(id, user).stream()
                .map(HistoryRow::from)
                .toList());
    }

    @PostMapping("/{id}/refund-request")
    @PreAuthorize("hasAuthority('orders.order.refund')")
    public ApiResponse<OrderTransitionResult> refund(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(refunds.requestRefund(id, user));
    }

    @PostMapping("/{id}/refund-reject")
    @PreAuthorize("hasAuthority('orders.refund.approve')")
    public ApiResponse<OrderTransitionResult> rejectRefund(
            @PathVariable UUID id,
            @Valid @RequestBody OrderRefundDecisionRequest request,
            CurrentUser user) {
        return ApiResponse.success(refunds.rejectRefund(id, request.reason(), user));
    }

    public record HistoryRow(
            UUID id, String fromStatus, String toStatus, UUID changedBy, String reason, Instant changedAt) {
        static HistoryRow from(OrderStatusHistory value) {
            return new HistoryRow(
                    value.getId(),
                    value.getFromStatus().name(),
                    value.getToStatus().name(),
                    value.getChangedBy(),
                    value.getReason(),
                    value.getChangedAt());
        }
    }
}
