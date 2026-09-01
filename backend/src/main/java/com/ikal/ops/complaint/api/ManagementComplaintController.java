package com.ikal.ops.complaint.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.ManagementComplaintSearchCriteria;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.dto.ManagementComplaintDetail;
import com.ikal.ops.complaint.service.ManagementComplaintSearchService;
import com.ikal.ops.complaint.service.ManagementComplaintDetailService;
import com.ikal.ops.complaint.service.ComplaintReplyService;
import com.ikal.ops.complaint.service.ComplaintCloseService;
import com.ikal.ops.complaint.dto.CreateComplaintReplyRequest;
import com.ikal.ops.complaint.dto.ComplaintReplyResponse;
import com.ikal.ops.complaint.dto.CloseComplaintRequest;
import com.ikal.ops.complaint.dto.AssignComplaintRequest;
import com.ikal.ops.complaint.dto.ComplaintReasonRequest;
import com.ikal.ops.complaint.dto.ResolveComplaintCommand;
import com.ikal.ops.complaint.dto.RejectComplaintCommand;
import com.ikal.ops.complaint.dto.ReopenComplaintCommand;
import com.ikal.ops.complaint.service.ComplaintAssignmentService;
import com.ikal.ops.complaint.service.ComplaintResolutionService;
import com.ikal.ops.complaint.service.ComplaintRejectionService;
import com.ikal.ops.complaint.service.ComplaintReopenService;
import jakarta.validation.Valid;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/v1/complaints")
public class ManagementComplaintController {
    private final ManagementComplaintSearchService searchService;
    private final ManagementComplaintDetailService detailService;
    private final ComplaintReplyService replyService;
    private final ComplaintCloseService closeService;
    private final ComplaintAssignmentService assignmentService;
    private final ComplaintResolutionService resolutionService;
    private final ComplaintRejectionService rejectionService;
    private final ComplaintReopenService reopenService;

    @org.springframework.beans.factory.annotation.Autowired
    public ManagementComplaintController(
            ManagementComplaintSearchService searchService,
            ManagementComplaintDetailService detailService,
            ComplaintReplyService replyService,
            ComplaintCloseService closeService,
            ComplaintAssignmentService assignmentService,
            ComplaintResolutionService resolutionService,
            ComplaintRejectionService rejectionService,
            ComplaintReopenService reopenService) {
        this.searchService = Objects.requireNonNull(searchService, "searchService is required");
        this.detailService = Objects.requireNonNull(detailService, "detailService is required");
        this.replyService = Objects.requireNonNull(replyService, "replyService is required");
        this.closeService = Objects.requireNonNull(closeService, "closeService is required");
        this.assignmentService = Objects.requireNonNull(assignmentService, "assignmentService is required");
        this.resolutionService = Objects.requireNonNull(resolutionService, "resolutionService is required");
        this.rejectionService = Objects.requireNonNull(rejectionService, "rejectionService is required");
        this.reopenService = Objects.requireNonNull(reopenService, "reopenService is required");
    }

    ManagementComplaintController(
            ManagementComplaintSearchService searchService,
            ManagementComplaintDetailService detailService,
            ComplaintReplyService replyService,
            ComplaintCloseService closeService) {
        this.searchService = Objects.requireNonNull(searchService);
        this.detailService = Objects.requireNonNull(detailService);
        this.replyService = Objects.requireNonNull(replyService);
        this.closeService = Objects.requireNonNull(closeService);
        this.assignmentService = null;
        this.resolutionService = null;
        this.rejectionService = null;
        this.reopenService = null;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('complaint.read')")
    public ApiResponse<PageResponse<ManagementComplaintSummary>> search(
            CurrentUser currentUser,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(required = false) ComplaintCategory category,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "false") boolean operationalOnly,
            @RequestParam(required = false) String query,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(searchService.search(
                new ManagementComplaintSearchCriteria(
                        brandId, customerId, assignedTo, category, status,
                        operationalOnly, query,
                        createdFrom, createdTo),
                PaginationRequest.of(page, size), currentUser));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('complaint.read')")
    public ApiResponse<ManagementComplaintDetail> get(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(detailService.get(id, currentUser));
    }

    @PostMapping(value = "/{id}/reply", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ComplaintReplyResponse> reply(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody CreateComplaintReplyRequest request) {
        return ApiResponse.success(ComplaintReplyResponse.from(
                replyService.reply(id, request.toCommand(), currentUser)));
    }

    @PostMapping(value = "/{id}/close", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> close(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @Valid @RequestBody CloseComplaintRequest request) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                closeService.close(id, request.toCommand(), currentUser)));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> assign(
            @PathVariable UUID id, CurrentUser currentUser,
            @Valid @RequestBody AssignComplaintRequest request) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                assignmentService.assign(id, request.assigneeUserId(), currentUser)));
    }

    @PostMapping("/{id}/unassign")
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> unassign(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                assignmentService.unassign(id, currentUser)));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> resolve(
            @PathVariable UUID id, CurrentUser currentUser,
            @Valid @RequestBody ComplaintReasonRequest request) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                resolutionService.resolve(id, new ResolveComplaintCommand(request.reason()), currentUser)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> reject(
            @PathVariable UUID id, CurrentUser currentUser,
            @Valid @RequestBody ComplaintReasonRequest request) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                rejectionService.reject(id, new RejectComplaintCommand(request.reason()), currentUser)));
    }

    @PostMapping("/{id}/reopen")
    @PreAuthorize("hasAuthority('complaint.manage')")
    public ApiResponse<ManagementComplaintSummary> reopen(
            @PathVariable UUID id, CurrentUser currentUser,
            @Valid @RequestBody ComplaintReasonRequest request) {
        return ApiResponse.success(ManagementComplaintSummary.from(
                reopenService.reopen(id, new ReopenComplaintCommand(request.reason()), currentUser)));
    }
}
