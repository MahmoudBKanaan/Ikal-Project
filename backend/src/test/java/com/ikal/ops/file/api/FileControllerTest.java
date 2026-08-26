package com.ikal.ops.file.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.ikal.ops.file.service.FileLifecycleService;
import com.ikal.ops.security.CurrentUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestHeader;

class FileControllerTest {
    private final FileController controller = new FileController(mock(FileLifecycleService.class));

    @Test
    void exposesCanonicalPluralUploadRequestEndpoint() throws Exception {
        assertThat(FileController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/files");
        var method = FileController.class.getDeclaredMethod(
                "createFileUploadRequest", CurrentUser.class, String.class,
                com.ikal.ops.file.dto.CreateUploadRequest.class);
        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly("/upload-requests");
        assertThat(method.getAnnotation(ResponseStatus.class).value())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('file.manage')");
        assertThat(method.getParameters()[1].getAnnotation(RequestHeader.class).value())
                .isEqualTo("Idempotency-Key");
    }

    @Test
    void exposesCanonicalUploadCompletionEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "completeFileUploadRequest", UUID.class, CurrentUser.class, String.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly("/upload-requests/{id}/complete");
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();
    }

    @Test
    void exposesMetadataAndScanStatusEndpoints() throws Exception {
        var metadata = FileController.class.getDeclaredMethod(
                "getFileMetadata", UUID.class, CurrentUser.class);
        var scan = FileController.class.getDeclaredMethod(
                "getFileScanStatus", UUID.class, CurrentUser.class);

        assertThat(metadata.getAnnotation(GetMapping.class).value()).containsExactly("/{id}");
        assertThat(scan.getAnnotation(GetMapping.class).value()).containsExactly("/{id}/scan-status");
    }

    @Test
    void exposesIdempotentDownloadUrlEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "createFileDownloadUrl", UUID.class, CurrentUser.class, String.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly("/{id}/download-url");
    }

    @Test
    void exposesIdempotentDeactivateEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "deactivateFile", UUID.class, CurrentUser.class, String.class);

        assertThat(method.getAnnotation(PostMapping.class).value()).containsExactly("/{id}/deactivate");
    }
}
