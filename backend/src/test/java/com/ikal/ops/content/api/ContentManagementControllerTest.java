package com.ikal.ops.content.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.service.ContentManagementService;
import com.ikal.ops.content.service.ContentWorkflowService;
import com.ikal.ops.content.dto.ContentManagementDtos.ContentBlockResponse;
import com.ikal.ops.content.dto.ContentManagementDtos.PageResponse;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class ContentManagementControllerTest {
    @Mock private ContentManagementService content;
    @Mock private ContentWorkflowService workflow;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "content-admin",
                Set.of("content.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new ContentManagementController(content, workflow))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsBilingualPageThroughManagementRoute() throws Exception {
        Page page = withId(new Page("about-us", "About us", "من نحن", PageType.ABOUT));
        when(content.createPage("about-us", "About us", "من نحن", PageType.ABOUT, user))
                .thenReturn(page);

        mockMvc.perform(post("/api/v1/content/pages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug":"about-us","titleEn":"About us",
                                 "titleAr":"من نحن","pageType":"ABOUT"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(page.getId().toString()))
                .andExpect(jsonPath("$.data.slug").value("about-us"))
                .andExpect(jsonPath("$.data.titleEn").value("About us"))
                .andExpect(jsonPath("$.data.titleAr").value("من نحن"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
        verify(content).createPage("about-us", "About us", "من نحن", PageType.ABOUT, user);
    }

    @Test
    void rejectsOversizedPageSlugBeforeCallingManagementService() throws Exception {
        mockMvc.perform(post("/api/v1/content/pages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug":"%s","titleEn":"About us",
                                 "titleAr":"من نحن","pageType":"ABOUT"}
                                """.formatted("a".repeat(161))))
                .andExpect(status().isBadRequest());

        org.mockito.Mockito.verifyNoInteractions(content);
    }

    @Test
    void updatesBilingualPageThroughRequestedPatchRoute() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page updated = withId(new Page(
                "our-services", "Our services", "خدماتنا", PageType.SERVICES), pageId);
        when(content.updatePage(pageId, "our-services", "Our services", "خدماتنا",
                PageType.SERVICES, null, user)).thenReturn(updated);

        mockMvc.perform(patch("/api/v1/content/pages/{id}", pageId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug":"our-services","titleEn":"Our services",
                                 "titleAr":"خدماتنا","pageType":"SERVICES"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(pageId.toString()))
                .andExpect(jsonPath("$.data.slug").value("our-services"))
                .andExpect(jsonPath("$.data.titleEn").value("Our services"))
                .andExpect(jsonPath("$.data.titleAr").value("خدماتنا"))
                .andExpect(jsonPath("$.data.pageType").value("SERVICES"));
        verify(content).updatePage(pageId, "our-services", "Our services", "خدماتنا",
                PageType.SERVICES, null, user);
    }

    @Test
    void publishesPageThroughRequestedActionRoute() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about-us", "About us", "من نحن", PageType.ABOUT), pageId);
        page.publish(Instant.parse("2026-07-14T12:00:00Z"));
        when(workflow.publishPage(pageId, "publish-page", user)).thenReturn(PageResponse.from(page));

        mockMvc.perform(post("/api/v1/content/pages/{id}/publish", pageId)
                        .header("Idempotency-Key", "publish-page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(pageId.toString()))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.publishedAt").value("2026-07-14T12:00:00Z"));
        verify(workflow).publishPage(pageId, "publish-page", user);
    }

    @Test
    void listsManagementPagesWithBothLanguages() throws Exception {
        Page page = withId(new Page("about-us", "About us", "من نحن", PageType.ABOUT));
        when(content.listPages(user)).thenReturn(List.of(page));

        mockMvc.perform(get("/api/v1/content/pages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].slug").value("about-us"))
                .andExpect(jsonPath("$.data[0].titleEn").value("About us"))
                .andExpect(jsonPath("$.data[0].titleAr").value("من نحن"));
        verify(content).listPages(user);
    }

    @Test
    void passesArabicPublicContentSearchQueryWithoutEncodingLoss() throws Exception {
        String query = "مِنْ نَحــن";
        Page page = withId(new Page("about-us", "About us", query, PageType.ABOUT));
        when(content.listPages(query, user)).thenReturn(List.of(page));

        mockMvc.perform(get("/api/v1/content/pages")
                        .param("query", query)
                        .characterEncoding("UTF-8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].titleAr").value(query));

        verify(content).listPages(query, user);
    }

    @Test
    void returnsEmptyArrayWhenNoManagementPagesExist() throws Exception {
        when(content.listPages(user)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/content/pages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(content).listPages(user);
    }

    @Test
    void createsBilingualContentBlockWithOrdering() throws Exception {
        UUID pageId = UUID.randomUUID();
        ContentBlock block = withId(new ContentBlock(pageId, "hero", "<p>Welcome</p>",
                "<p>مرحبا</p>", ContentBlockType.RICH_TEXT, 3));
        when(workflow.createBlock(eq(pageId), any(), eq("create-block"), eq(user)))
                .thenReturn(ContentBlockResponse.from(block));

        mockMvc.perform(post("/api/v1/content/pages/{id}/blocks", pageId)
                        .header("Idempotency-Key", "create-block")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"blockKey":"hero",
                                 "contentEn":"<p>Welcome</p>","contentAr":"<p>مرحبا</p>",
                                 "type":"RICH_TEXT","sortOrder":3}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pageId").value(pageId.toString()))
                .andExpect(jsonPath("$.data.contentEn").value("<p>Welcome</p>"))
                .andExpect(jsonPath("$.data.contentAr").value("<p>مرحبا</p>"))
                .andExpect(jsonPath("$.data.sortOrder").value(3));
    }

    @Test
    void createsVersionedBilingualLegalDocument() throws Exception {
        LegalDocument document = withId(new LegalDocument(LegalDocumentType.PRIVACY_POLICY,
                "1.0", "Privacy", "الخصوصية", "<p>English</p>", "<p>العربية</p>"));
        when(content.createLegalDocument(LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy",
                "الخصوصية", "<p>English</p>", "<p>العربية</p>", user)).thenReturn(document);

        mockMvc.perform(post("/api/v1/content/legal-documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"PRIVACY_POLICY","version":"1.0",
                                 "titleEn":"Privacy","titleAr":"الخصوصية",
                                 "bodyEn":"<p>English</p>","bodyAr":"<p>العربية</p>"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("PRIVACY_POLICY"))
                .andExpect(jsonPath("$.data.version").value("1.0"))
                .andExpect(jsonPath("$.data.titleEn").value("Privacy"))
                .andExpect(jsonPath("$.data.titleAr").value("الخصوصية"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
    }

    @Test
    void rejectsIncompleteManagementPayloadBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/content/pages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verifyNoInteractions(content);
    }

    @Test
    void everyPublicContentEndpointDeclaresAuthorizationAndCurrentUser() {
        for (Method method : ContentManagementController.class.getDeclaredMethods()) {
            if (method.isSynthetic() || !java.lang.reflect.Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            PreAuthorize authorization = method.getAnnotation(PreAuthorize.class);
            org.assertj.core.api.Assertions.assertThat(authorization).as(method.getName()).isNotNull();
            org.assertj.core.api.Assertions.assertThat(authorization.value())
                    .matches(".*(content|legal)\\..*");
            org.assertj.core.api.Assertions.assertThat(Arrays.stream(method.getParameterTypes())
                            .anyMatch(CurrentUser.class::equals))
                    .as(method.getName() + " injects CurrentUser")
                    .isTrue();
        }
    }

    private static <T extends BaseEntity> T withId(T entity) throws Exception {
        return withId(entity, UUID.randomUUID());
    }

    private static <T extends BaseEntity> T withId(T entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
        return entity;
    }
}
