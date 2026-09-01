package com.ikal.ops.complaint.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import com.ikal.ops.complaint.domain.ComplaintStatus;
import com.ikal.ops.complaint.dto.ManagementComplaintSearchCriteria;
import com.ikal.ops.complaint.service.ManagementComplaintSearchService;
import com.ikal.ops.complaint.service.ManagementComplaintDetailService;
import com.ikal.ops.complaint.service.ComplaintReplyService;
import com.ikal.ops.complaint.service.ComplaintCloseService;
import com.ikal.ops.complaint.domain.ComplaintReply;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.dto.ManagementComplaintSummary;
import com.ikal.ops.complaint.dto.ManagementComplaintDetail;
import java.time.Instant;
import java.time.LocalDate;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.lang.reflect.Method;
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
class ManagementComplaintControllerTest {
    @Mock ManagementComplaintSearchService searchService;
    @Mock ManagementComplaintDetailService detailService;
    @Mock ComplaintReplyService replyService;
    @Mock ComplaintCloseService closeService;
    @Mock ComplaintReply complaintReply;
    @Mock Complaint complaint;
    @Mock CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("complaint.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ManagementComplaintController(
                                searchService, detailService, replyService, closeService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void searchesComplaintsWithFiltersAndBoundedPagination() throws Exception {
        UUID brandId=UUID.randomUUID(), customerId=UUID.randomUUID(), assigneeId=UUID.randomUUID();
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                brandId, customerId, assigneeId, ComplaintCategory.DELIVERY,
                ComplaintStatus.IN_REVIEW, false, "late order",
                LocalDate.parse("2026-07-01"), LocalDate.parse("2026-07-31"));
        PaginationRequest pagination = new PaginationRequest(1, 25);
        when(searchService.search(criteria, pagination, user))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/complaints")
                        .param("brandId",brandId.toString()).param("customerId",customerId.toString())
                        .param("assignedTo",assigneeId.toString()).param("category","DELIVERY")
                        .param("status","IN_REVIEW").param("query","late order")
                        .param("createdFrom", "2026-07-01").param("createdTo", "2026-07-31")
                        .param("page","1").param("size","25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(25));

        verify(searchService).search(criteria, pagination, user);
    }

    @Test
    void forwardsArabicComplaintQueryWithoutEncodingLoss() throws Exception {
        String query = "تَأَخُّر الـطَّلَب";
        PaginationRequest pagination = PaginationRequest.defaults();
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                null, null, null, null, null, false, query, null, null);
        when(searchService.search(criteria, pagination, user))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/complaints")
                        .param("query", query)
                        .characterEncoding("UTF-8"))
                .andExpect(status().isOk());

        verify(searchService).search(criteria, pagination, user);
    }

    @Test
    void exposesOperationalComplaintsAsACompositeQueueFilter() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                null, null, null, null, null, true, null, null, null);
        when(searchService.search(criteria, pagination, user))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/complaints")
                        .param("operationalOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(searchService).search(criteria, pagination, user);
    }

    @Test
    void usesDefaultsAndRequiresComplaintReadAuthority() throws Exception {
        ManagementComplaintSearchCriteria criteria = new ManagementComplaintSearchCriteria(
                null,null,null,null,null,false,null,null,null);
        PaginationRequest pagination = PaginationRequest.defaults();
        when(searchService.search(criteria,pagination,user)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/complaints"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));

        Method method = java.util.Arrays.stream(ManagementComplaintController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("search")).findFirst().orElseThrow();
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('complaint.read')");
    }

    @Test
    void rejectsMalformedFilterBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/complaints").param("brandId","not-a-uuid"))
                .andExpect(status().isBadRequest());
        verify(searchService, org.mockito.Mockito.never()).search(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void getsComplaintDetailById() throws Exception {
        UUID id=UUID.randomUUID(), brandId=UUID.randomUUID();
        ManagementComplaintDetail detail = new ManagementComplaintDetail(
                id,UUID.randomUUID(),"Amina Customer","amina@example.test","+966500000001",
                UUID.randomUUID(),brandId,ComplaintCategory.SERVICE,
                "Service issue","Details",ComplaintStatus.OPEN,
                com.ikal.ops.complaint.domain.ComplaintPriority.HIGH,null,
                Instant.parse("2026-07-14T10:00:00Z"),null,
                java.util.List.of(com.ikal.ops.complaint.domain.ComplaintManagementAction.REPLY),
                java.util.List.of(), java.util.List.of(), java.util.List.of());
        when(detailService.get(id,user)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/complaints/{id}",id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.description").value("Details"))
                .andExpect(jsonPath("$.data.customerName").value("Amina Customer"))
                .andExpect(jsonPath("$.data.customerEmail").value("amina@example.test"))
                .andExpect(jsonPath("$.data.customerPhone").value("+966500000001"))
                .andExpect(jsonPath("$.data.attachments").isArray());
        verify(detailService).get(id,user);
    }

    @Test
    void createsComplaintReplyWithManageAuthorityContract() throws Exception {
        UUID complaintId=UUID.randomUUID(), replyId=UUID.randomUUID();
        Instant createdAt=Instant.parse("2026-07-14T12:00:00Z");
        when(replyService.reply(org.mockito.ArgumentMatchers.eq(complaintId),
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.eq(user)))
                .thenReturn(complaintReply);
        when(complaintReply.getId()).thenReturn(replyId);
        when(complaintReply.getComplaintId()).thenReturn(complaintId);
        when(complaintReply.getAuthorUserId()).thenReturn(user.userId());
        when(complaintReply.getBody()).thenReturn("We are reviewing your complaint");
        when(complaintReply.isCustomerVisible()).thenReturn(true);
        when(complaintReply.getCreatedAt()).thenReturn(createdAt);

        mockMvc.perform(post("/api/v1/complaints/{id}/reply",complaintId)
                        .contentType("application/json")
                        .content("""
                                {"body":"We are reviewing your complaint","customerVisible":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(replyId.toString()))
                .andExpect(jsonPath("$.data.complaintId").value(complaintId.toString()))
                .andExpect(jsonPath("$.data.customerVisible").value(true));

        Method method=java.util.Arrays.stream(ManagementComplaintController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("reply")).findFirst().orElseThrow();
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('complaint.manage')");
    }

    @Test
    void rejectsInvalidReplyBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/complaints/{id}/reply",UUID.randomUUID())
                        .contentType("application/json")
                        .content("{\"body\":\" \",\"customerVisible\":true}"))
                .andExpect(status().isBadRequest());
        verify(replyService,org.mockito.Mockito.never()).reply(
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void closesComplaintAndReturnsFinalState() throws Exception {
        UUID complaintId=UUID.randomUUID(), brandId=UUID.randomUUID();
        Instant createdAt=Instant.parse("2026-07-14T10:00:00Z");
        Instant closedAt=Instant.parse("2026-07-14T12:00:00Z");
        when(closeService.close(org.mockito.ArgumentMatchers.eq(complaintId),
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.eq(user)))
                .thenReturn(complaint);
        when(complaint.getId()).thenReturn(complaintId);
        when(complaint.getBrandId()).thenReturn(brandId);
        when(complaint.getCategory()).thenReturn(ComplaintCategory.SERVICE);
        when(complaint.getSubject()).thenReturn("Service issue");
        when(complaint.getDescription()).thenReturn("Details");
        when(complaint.getStatus()).thenReturn(ComplaintStatus.CLOSED);
        when(complaint.getCreatedAt()).thenReturn(createdAt);
        when(complaint.getClosedAt()).thenReturn(closedAt);

        mockMvc.perform(post("/api/v1/complaints/{id}/close",complaintId)
                        .contentType("application/json")
                        .content("{\"reason\":\"Customer confirmed resolution\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(complaintId.toString()))
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.closedAt").value(closedAt.toString()));

        Method method=java.util.Arrays.stream(ManagementComplaintController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("close")).findFirst().orElseThrow();
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('complaint.manage')");
    }

    @Test
    void rejectsBlankClosureReasonBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/complaints/{id}/close",UUID.randomUUID())
                        .contentType("application/json").content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        verify(closeService,org.mockito.Mockito.never()).close(
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }
}
