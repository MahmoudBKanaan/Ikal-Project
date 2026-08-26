package com.ikal.ops.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.audit.service.PermissionDeniedRiskService;
import com.ikal.ops.common.context.RequestContextProvider;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ComplaintAuditTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    @Mock AuditEventRepository repository;
    @Mock RequestContextProvider contextProvider;
    @Mock PermissionDeniedRiskService riskService;
    private AuditService service;

    @BeforeEach
    void setUp() {
        service = new AuditService(repository, contextProvider, riskService);
        org.mockito.Mockito.lenient().when(contextProvider.current()).thenReturn(Optional.empty());
        org.mockito.Mockito.lenient().when(repository.save(any(AuditEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void replyAuditContainsRoutingMetadataButNeverReplyContent() throws Exception {
        UUID company=UUID.randomUUID(), brand=UUID.randomUUID(), actor=UUID.randomUUID(), complaint=UUID.randomUUID();

        service.recordComplaintReplied(company,brand,actor,complaint,
                "OPEN","WAITING_CUSTOMER",true);

        AuditEvent event=captured(); Map<String,String> details=details(event);
        assertAttribution(event,company,brand,actor,complaint,"complaint.replied");
        assertThat(details).containsEntry("fromStatus","OPEN")
                .containsEntry("toStatus","WAITING_CUSTOMER")
                .containsEntry("customerVisible","true")
                .containsEntry("replyContentIncluded","false")
                .doesNotContainKeys("body","reply","content","description");
    }

    @Test
    void closureAuditRecordsControlledTransitionAndRedactsSecretsInReason() throws Exception {
        UUID company=UUID.randomUUID(), brand=UUID.randomUUID(), actor=UUID.randomUUID(), complaint=UUID.randomUUID();

        service.recordComplaintClosed(company,brand,actor,complaint,
                "RESOLVED","CLOSED","Confirmed; token=secret-value");

        AuditEvent event=captured(); Map<String,String> details=details(event);
        assertAttribution(event,company,brand,actor,complaint,"complaint.closed");
        assertThat(details).containsEntry("fromStatus","RESOLVED")
                .containsEntry("toStatus","CLOSED");
        assertThat(details.get("reason")).contains("token=[REDACTED]")
                .doesNotContain("secret-value");
    }

    @Test
    void resolutionAndRejectionUseOnlySkbTerminalStatuses() throws Exception {
        service.recordComplaintClosed(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),
                UUID.randomUUID(),"IN_REVIEW","RESOLVED","Resolved");
        assertThat(details(captured()).get("toStatus")).isEqualTo("RESOLVED");

        org.mockito.Mockito.reset(repository);
        when(repository.save(any(AuditEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.recordComplaintClosed(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),
                UUID.randomUUID(),"WAITING_CUSTOMER","REJECTED","Insufficient evidence");
        assertThat(details(captured()).get("toStatus")).isEqualTo("REJECTED");
    }

    @Test
    void invalidOrRepeatedLifecycleEventsNeverReachAuditRepository() {
        UUID company=UUID.randomUUID(), brand=UUID.randomUUID(), actor=UUID.randomUUID(), complaint=UUID.randomUUID();

        assertThatThrownBy(() -> service.recordComplaintClosed(
                company,brand,actor,complaint,"RESOLVED","RESOLVED","duplicate"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recordComplaintClosed(
                company,brand,actor,complaint,"OPEN","IN_REVIEW","not closure"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recordComplaintReplied(
                company,brand,actor,complaint,"CLOSED","CLOSED",true))
                .isInstanceOf(IllegalArgumentException.class);

        verify(repository,never()).save(any());
    }

    @Test
    void reopenAuditRecordsMetadataWithoutComplaintText() throws Exception {
        UUID company=UUID.randomUUID(), brand=UUID.randomUUID(), actor=UUID.randomUUID(), complaint=UUID.randomUUID();

        service.recordComplaintReopened(company,brand,actor,complaint,
                "REJECTED","IN_REVIEW","Customer sent extra evidence; token=secret-value");

        AuditEvent event=captured(); Map<String,String> details=details(event);
        assertAttribution(event,company,brand,actor,complaint,"complaint.reopened");
        assertThat(details).containsEntry("fromStatus","REJECTED")
                .containsEntry("toStatus","IN_REVIEW")
                .containsEntry("complaintTextIncluded","false")
                .doesNotContainKeys("body","description","subject");
        assertThat(details.get("reason")).contains("token=[REDACTED]").doesNotContain("secret-value");
    }

    private AuditEvent captured() {
        ArgumentCaptor<AuditEvent> captor=ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static Map<String,String> details(AuditEvent event) throws Exception {
        return JSON.readValue(event.getDetailsJson(),new TypeReference<>() { });
    }

    private static void assertAttribution(AuditEvent event, UUID company, UUID brand,
            UUID actor, UUID complaint, String action) {
        assertThat(event.getIkalCompanyId()).isEqualTo(company);
        assertThat(event.getBrandId()).isEqualTo(brand);
        assertThat(event.getActorUserId()).isEqualTo(actor);
        assertThat(event.getResourceType()).isEqualTo("COMPLAINT");
        assertThat(event.getResourceId()).isEqualTo(complaint);
        assertThat(event.getAction()).isEqualTo(action);
    }
}
