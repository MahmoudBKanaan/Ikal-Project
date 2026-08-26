package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadGrant;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadRequest;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadResult;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.service.CustomerProfileImageService;
import com.ikal.ops.customer.service.CustomerProfileService;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerProfileUpdateControllerTest {
    @Mock private CustomerProfileService profileService;
    @Mock private CustomerProfileImageService profileImageService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser())
                .thenReturn(currentUser);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new CustomerProfileController(profileService, profileImageService))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void patchesAuthenticatedCustomersArabicProfile() throws Exception {
        when(profileService.update(any(UpdateCustomerProfileRequest.class), same(currentUser)))
                .thenReturn(new CustomerProfileResponse(
                        UUID.randomUUID(), "سارة العتيبي", "+966511111111",
                        "sara@example.com", CustomerStatus.ACTIVE, null,
                        null, null, null));

        mockMvc.perform(patch("/api/v1/customer/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName":"سارة العتيبي",
                                  "phone":"+966511111111",
                                  "email":"sara@example.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("سارة العتيبي"))
                .andExpect(jsonPath("$.data.phone").value("+966511111111"));

        ArgumentCaptor<UpdateCustomerProfileRequest> request =
                ArgumentCaptor.forClass(UpdateCustomerProfileRequest.class);
        verify(profileService).update(request.capture(), same(currentUser));
        assertThat(request.getValue().email()).isEqualTo("sara@example.com");
    }

    @Test
    void rejectsInvalidProfileBeforeServiceCall() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":" ","phone":" ","email":"not-an-email"}
                                """))
                .andExpect(status().isBadRequest());

        verify(profileService, never()).update(any(), any());
    }

    @Test
    void patchEndpointRequiresAuthentication() throws Exception {
        PreAuthorize security = CustomerProfileController.class.getDeclaredMethod(
                        "updateProfile", CurrentUser.class, UpdateCustomerProfileRequest.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
    }

    @Test
    void createsAndCompletesAuthenticatedProfileImageUpload() throws Exception {
        UUID uploadRequestId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        Instant uploadExpiry = Instant.parse("2026-08-13T12:00:00Z");
        Instant downloadExpiry = Instant.parse("2026-08-13T12:05:00Z");
        when(profileImageService.createUploadRequest(
                any(CustomerProfileImageUploadRequest.class), same(currentUser)))
                .thenReturn(new CustomerProfileImageUploadGrant(
                        uploadRequestId,
                        "portrait.jpg",
                        new SignedUploadUrl(
                                URI.create("https://storage.example.test/private-upload"),
                                uploadExpiry,
                                Map.of("Content-Type", "image/jpeg"))));
        when(profileImageService.complete(uploadRequestId, currentUser))
                .thenReturn(new CustomerProfileImageUploadResult(
                        fileId,
                        "https://storage.example.test/private-download",
                        downloadExpiry));

        mockMvc.perform(post("/api/v1/customer/profile/image/upload-request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "originalFilename":"portrait.jpg",
                                  "contentType":"image/jpeg",
                                  "sizeBytes":1024
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.uploadRequestId").value(uploadRequestId.toString()))
                .andExpect(jsonPath("$.data.upload.uploadUrl")
                        .value("https://storage.example.test/private-upload"))
                .andExpect(jsonPath("$.data.upload.requiredHeaders.Content-Type")
                        .value("image/jpeg"));

        mockMvc.perform(post("/api/v1/customer/profile/image/upload-request/{id}/complete",
                        uploadRequestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profileImageFileId").value(fileId.toString()))
                .andExpect(jsonPath("$.data.profileImageUrl")
                        .value("https://storage.example.test/private-download"));

        ArgumentCaptor<CustomerProfileImageUploadRequest> request =
                ArgumentCaptor.forClass(CustomerProfileImageUploadRequest.class);
        verify(profileImageService).createUploadRequest(request.capture(), same(currentUser));
        assertThat(request.getValue().contentType()).isEqualTo("image/jpeg");
        assertThat(request.getValue().sizeBytes()).isEqualTo(1024);
        verify(profileImageService).complete(uploadRequestId, currentUser);
    }

    @Test
    void profileImageEndpointsRequireAuthentication() throws Exception {
        PreAuthorize createSecurity = CustomerProfileController.class.getDeclaredMethod(
                        "createProfileImageUploadRequest",
                        CurrentUser.class,
                        CustomerProfileImageUploadRequest.class)
                .getAnnotation(PreAuthorize.class);
        PreAuthorize completeSecurity = CustomerProfileController.class.getDeclaredMethod(
                        "completeProfileImageUpload", CurrentUser.class, UUID.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(createSecurity.value()).isEqualTo("isAuthenticated()");
        assertThat(completeSecurity.value()).isEqualTo("isAuthenticated()");
    }
}
