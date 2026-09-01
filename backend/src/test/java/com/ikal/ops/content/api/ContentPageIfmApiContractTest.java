package com.ikal.ops.content.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.content.dto.ContentManagementDtos;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class ContentPageIfmApiContractTest {

    @Test
    void exposesCompleteSkbIfmContentPageRouteSurface() {
        assertThat(ContentManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/content");

        assertRoute("listContentPages", GetMapping.class, "/pages", "content.manage");
        assertRoute("createContentPage", PostMapping.class, "/pages", "content.manage");
        assertRoute("getContentPage", GetMapping.class, "/pages/{id}", "content.preview");
        assertRoute("updateContentPage", PatchMapping.class, "/pages/{id}", "content.manage");
        assertRoute("createContentBlock", PostMapping.class, "/pages/{id}/blocks", "content.manage");
        assertRoute("updateContentBlock", PatchMapping.class, "/blocks/{id}", "content.manage");
        assertRoute("reorderContentBlocks", PostMapping.class, "/pages/{id}/blocks/reorder", "content.manage");
        assertRoute("previewContentPage", PostMapping.class, "/pages/{id}/preview", "content.preview");
        assertRoute("publishContentPage", PostMapping.class, "/pages/{id}/publish", "content.publish");
        assertRoute("unpublishContentPage", PostMapping.class, "/pages/{id}/unpublish", "content.publish");
        assertRoute("publishFaq", PostMapping.class, "/faqs/{id}/publish", "content.publish");
        assertRoute("publishLegalDocument", PostMapping.class,
                "/legal-documents/{id}/publish", "legal.publish");
    }

    @Test
    void ifmContentPageContractsContainBilingualWorkflowFields() {
        assertThat(componentNames(ContentManagementDtos.PageRequest.class))
                .containsExactly("slug", "titleEn", "titleAr", "pageType", "version");
        assertThat(componentNames(ContentManagementDtos.PageResponse.class))
                .containsExactly("id", "slug", "titleEn", "titleAr", "pageType",
                        "status", "publishedAt", "version");
        assertThat(componentNames(PageResponse.class))
                .contains("content", "page", "size", "totalElements", "totalPages",
                        "hasNext", "hasPrevious");
    }

    @Test
    void ifmContentPageOperationsEnforceScopeValidationAndPublicationAudit() throws Exception {
        String controller = source("content/api/ContentManagementController.java");
        String service = source("content/service/ContentWorkflowService.java");
        String request = source("content/dto/ContentManagementDtos.java");
        String page = source("content/domain/Page.java");

        assertThat(controller).contains("@Valid @RequestBody PageRequest",
                "PageResponse::from", "requiredWorkflow().publishPage");
        assertThat(service).contains(
                "content.preview", "content.publish", "legal.publish",
                "recordPublicContentPublished", "ContentCommandReceipt");
        assertThat(request).contains("@NotBlank @Size(max = 255) String titleEn",
                "@NotBlank @Size(max = 255) String titleAr", "@NotNull PageType pageType");
        assertThat(page).contains("PageStatus.DRAFT", "PageStatus.PUBLISHED", "publishedAt");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertRoute(
            String methodName,
            Class<? extends java.lang.annotation.Annotation> mappingType,
            String path,
            String authority) {
        Method method = Arrays.stream(ContentManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst().orElseThrow();
        String[] paths;
        if (mappingType == GetMapping.class) {
            paths = method.getAnnotation(GetMapping.class).value();
        } else if (mappingType == PostMapping.class) {
            paths = method.getAnnotation(PostMapping.class).value();
        } else {
            paths = method.getAnnotation(PatchMapping.class).value();
        }
        assertThat(paths).containsExactly(path);
        assertThat(method.getAnnotation(PreAuthorize.class).value()).contains(authority);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
