package com.ikal.ops.content.api;

import static org.assertj.core.api.Assertions.assertThat;


import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.ManagementContactMessageSummary;
import com.ikal.ops.content.service.ManagementContactMessageSearchService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class ContactMessageManagementControllerTest {
    @Mock private ManagementContactMessageSearchService messages;
    @Mock private CurrentUserResolver userResolver;
    private CurrentUser actor;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        actor = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "content-manager",
                Set.of(ManagementContactMessageSearchService.READ_PERMISSION), Set.of());
        org.mockito.Mockito.lenient().when(userResolver.currentUser()).thenReturn(actor);
        mockMvc = MockMvcBuilders.standaloneSetup(new ContactMessageManagementController(messages))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(userResolver))
                .build();
    }

    @Test
    void searchesManagementContactMessagesByStatusAndQuery() throws Exception {
        UUID id = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-07-15T08:00:00Z");
        when(messages.search(ContactMessageStatus.NEW, "Ahmed", actor)).thenReturn(List.of(
                new ManagementContactMessageSummary(id, "Ahmed", "+966501234567",
                        "ahmed@example.com", "Help", "أحتاج إلى المساعدة", "/contact",
                        null, ContactMessageStatus.NEW, submittedAt, submittedAt)));

        mockMvc.perform(get("/api/v1/content/contact-messages")
                        .param("status", "NEW").param("query", "Ahmed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id.toString()))
                .andExpect(jsonPath("$.data[0].senderName").value("Ahmed"))
                .andExpect(jsonPath("$.data[0].senderEmail").value("ahmed@example.com"))
                .andExpect(jsonPath("$.data[0].messageBody").value("أحتاج إلى المساعدة"))
                .andExpect(jsonPath("$.data[0].status").value("NEW"));
        verify(messages).search(ContactMessageStatus.NEW, "Ahmed", actor);
    }

    @Test
    void supportsEmptyUnfilteredSearch() throws Exception {
        when(messages.search(null, null, actor)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/content/contact-messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(messages).search(null, null, actor);
    }

    @Test
    void endpointRequiresDedicatedContactMessageReadAuthority() throws Exception {
        Method search = ContactMessageManagementController.class.getMethod(
                "search", CurrentUser.class, ContactMessageStatus.class, String.class);

        PreAuthorize authorization = search.getAnnotation(PreAuthorize.class);
        assertThat(authorization).isNotNull();
        assertThat(authorization.value())
                .isEqualTo("hasAuthority('content.contact_message.read')");
    }
}
