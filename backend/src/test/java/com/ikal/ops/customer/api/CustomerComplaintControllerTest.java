package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.service.CustomerComplaintCreationService;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.common.ratelimit.PublicFormRateLimits;
import com.ikal.ops.complaint.service.CustomerComplaintDetailService;
import com.ikal.ops.customer.service.CustomerComplaintListService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerComplaintControllerTest {
    @Mock private CustomerComplaintListService complaintListService;
    @Mock private CustomerComplaintCreationService complaintCreationService;
    @Mock private CustomerComplaintDetailService complaintDetailService;
    @Mock private PublicFormRateLimits rateLimits;
    @Mock private ClientIpResolver clientIpResolver;
    @Mock private Complaint complaint;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser())
                .thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerComplaintController(
                        complaintListService, complaintCreationService, complaintDetailService,
                        rateLimits, clientIpResolver))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsCurrentCustomersComplaintsWithBoundedPagination() throws Exception {
        PaginationRequest pagination = new PaginationRequest(0, 25);
        when(complaintListService.list(pagination, currentUser))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/customer/complaints")
                        .param("page", "0").param("size", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(25));

        verify(complaintListService).list(pagination, currentUser);
    }

    @Test
    void usesGlobalPaginationDefaults() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        when(complaintListService.list(pagination, currentUser))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/customer/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));
    }

    @Test
    void returnsCustomerSafeComplaintSummariesAndPaginationMetadata() throws Exception {
        PaginationRequest pagination = new PaginationRequest(0, 20);
        UUID complaintId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-14T10:00:00Z");
        CustomerComplaintSummary summary = new CustomerComplaintSummary(
                complaintId, orderId, brandId, "DELIVERY", "Late order", "IN_REVIEW",
                createdAt, null);
        when(complaintListService.list(pagination, currentUser))
                .thenReturn(PageResponse.of(List.of(summary), pagination, 1));

        mockMvc.perform(get("/api/v1/customer/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(complaintId.toString()))
                .andExpect(jsonPath("$.data.content[0].orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.content[0].brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.content[0].category").value("DELIVERY"))
                .andExpect(jsonPath("$.data.content[0].subject").value("Late order"))
                .andExpect(jsonPath("$.data.content[0].status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.data.content[0].description").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].assignedTo").doesNotExist())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void endpointRequiresAuthenticationAndProjectionHidesInternalFields() throws Exception {
        PreAuthorize security = CustomerComplaintController.class.getDeclaredMethod(
                        "list", CurrentUser.class, Integer.class, Integer.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerComplaintSummary.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("customerId", "description", "assignedTo", "deletedAt",
                        "deletedBy", "updatedBy", "version");
    }

    @Test
    void createsAuthenticatedCustomerComplaintAndReturnsSafeProjection() throws Exception {
        UUID complaintId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-07-14T11:00:00Z");
        when(clientIpResolver.resolve(org.mockito.ArgumentMatchers.any())).thenReturn("127.0.0.1");
        when(complaintCreationService.create(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(currentUser))).thenReturn(complaint);
        when(complaint.getId()).thenReturn(complaintId);
        when(complaint.getBrandId()).thenReturn(brandId);
        when(complaint.getCategory()).thenReturn(ComplaintCategory.DELIVERY);
        when(complaint.getSubject()).thenReturn("Late order");
        when(complaint.getStatus()).thenReturn(ComplaintStatus.OPEN);
        when(complaint.getCreatedAt()).thenReturn(createdAt);

        mockMvc.perform(post("/api/v1/customer/complaints")
                        .contentType("application/json")
                        .content("""
                                {"brandId":"%s","category":"delivery",
                                 "subject":"Late order","description":"Order arrived late"}
                                """.formatted(brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(complaintId.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.description").doesNotExist())
                .andExpect(jsonPath("$.data.assignedTo").doesNotExist());

        verify(rateLimits).complaint(currentUser.userId().toString(), "127.0.0.1");
    }

    @Test
    void rejectsInvalidComplaintBeforeRateLimitOrService() throws Exception {
        mockMvc.perform(post("/api/v1/customer/complaints")
                        .contentType("application/json")
                        .content("""
                                {"category":"OTHER","subject":" ","description":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(rateLimits, org.mockito.Mockito.never())
                .complaint(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(complaintCreationService, org.mockito.Mockito.never())
                .create(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
