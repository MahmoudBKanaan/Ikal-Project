package com.ikal.ops.file.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.file.service.FileService;
import com.ikal.ops.security.CurrentUser;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

class FileControllerTest {
    private final FileService service = mock(FileService.class);
    private final FileController controller = new FileController(service);

    @Test
    void exposesAuthenticatedUploadRequestEndpoint() throws Exception {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "upload-user", Set.of("file.manage"), Set.of());
        CreateUploadRequest request = new CreateUploadRequest(
                "menu.png", "image/png", 128, FilePurpose.MENU_IMAGE);
        UploadRequestResponse expected = new UploadRequestResponse(
                UUID.randomUUID(),
                "menu.png",
                FilePurpose.MENU_IMAGE,
                new SignedUploadUrl(
                        URI.create("https://storage.example/signed-put"),
                        Instant.parse("2026-07-14T10:05:00Z"),
                        Map.of()));
        when(service.createUploadRequest(request, user)).thenReturn(expected);

        ApiResponse<UploadRequestResponse> response =
                controller.createUploadRequest(user, request);

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isSameAs(expected);
        verify(service).createUploadRequest(request, user);

        assertThat(FileController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/files");
        var method = FileController.class.getDeclaredMethod(
                "createUploadRequest", CurrentUser.class, CreateUploadRequest.class);
        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly("/upload-request");
        assertThat(method.getAnnotation(ResponseStatus.class).value())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('file.manage')");
    }

    @Test
    void exposesAuthenticatedUploadCompletionEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "completeUpload", UUID.class, CurrentUser.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
                .containsExactly("/upload-request/{id}/complete");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('file.manage')");
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();
    }

    @Test
    void exposesAuthenticatedDownloadUrlEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "createDownloadUrl", UUID.class, CurrentUser.class);

        assertThat(method.getAnnotation(GetMapping.class).value())
                .containsExactly("/{id}/download-url");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("isAuthenticated()");
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();
    }

    @Test
    void exposesAuthenticatedSoftDeleteEndpoint() throws Exception {
        var method = FileController.class.getDeclaredMethod(
                "deactivateFile", UUID.class, CurrentUser.class);

        assertThat(method.getAnnotation(DeleteMapping.class).value()).containsExactly("/{id}");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("isAuthenticated()");
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();
    }
}
