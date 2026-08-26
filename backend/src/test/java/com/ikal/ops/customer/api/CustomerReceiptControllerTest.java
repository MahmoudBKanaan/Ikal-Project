package com.ikal.ops.customer.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.accounting.dto.CustomerReceiptResponse;
import com.ikal.ops.accounting.service.CustomerReceiptService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.math.BigDecimal;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class CustomerReceiptControllerTest {
    @Mock private CustomerReceiptService receipts;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerReceiptController(receipts))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void ensureReceiptRequiresIdempotencyAndReturnsExistingDocument() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(receipts.ensure(eq(orderId), eq("idem-1"), any())).thenReturn(response(orderId));
        mockMvc.perform(post("/api/v1/customer/orders/" + orderId + "/receipt")
                        .header("Idempotency-Key", "idem-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.invoiceNumber").value("SIM-SINV-2026-000001"))
                .andExpect(jsonPath("$.data.documentTitleAr").value("فاتورة ضريبية مبسطة"));
        verify(receipts).ensure(orderId, "idem-1", user);
    }

    @Test
    void pdfUsesRequestedEnglishLocaleAndPrivateNoStoreHeaders() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(receipts.pdf(eq(orderId), eq(user), any())).thenReturn("%PDF-A4".getBytes());
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId + "/receipt/pdf")
                        .header("Accept-Language", "en"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"))
                .andExpect(header().string("Content-Disposition",
                        "inline; filename=\"simplified-tax-invoice-en.pdf\""));
        verify(receipts).pdf(eq(orderId), eq(user),
                argThat(locale -> "en".equals(locale.getLanguage())));
    }

    @Test
    void pdfUsesRequestedArabicLocaleAndLocalizedFilename() throws Exception {
        UUID orderId = UUID.randomUUID();
        when(receipts.pdf(eq(orderId), eq(user), any())).thenReturn("%PDF-A4".getBytes());
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId + "/receipt/pdf")
                        .header("Accept-Language", "ar-SA"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "inline; filename=\"simplified-tax-invoice-ar.pdf\""));
        verify(receipts).pdf(eq(orderId), eq(user),
                argThat(locale -> "ar".equals(locale.getLanguage())));
    }

    private static CustomerReceiptResponse response(UUID orderId) {
        return new CustomerReceiptResponse(
                UUID.randomUUID(), orderId, "SIM-SINV-2026-000001", UUID.randomUUID(),
                "SIMPLIFIED_TAX_INVOICE", "ISSUED", Instant.parse("2026-08-18T09:00:00Z"),
                "SAR", new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1.5000"), new BigDecimal("11.5000"), new BigDecimal("11.5000"),
                "CASH", "LQ-1", "شركة", "Company", "399999999900003", true,
                "فاتورة ضريبية مبسطة", "Simplified Tax Invoice", List.of(), List.of());
    }
}
