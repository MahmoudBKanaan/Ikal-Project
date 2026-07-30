package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageSourceTest {

    private static final UUID COMPANY_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-07-15T08:00:00Z");

    @Test
    void storesTrimmedSourcePage() {
        ContactMessage message = contactMessage("  /ar/contact  ", null);

        assertThat(message.getSourcePage()).isEqualTo("/ar/contact");
        assertThat(message.getSourceApp()).isNull();
    }

    @Test
    void storesDataDrivenSourceAppWithoutBrandHardCoding() {
        ContactMessage message = contactMessage(null, "  IKAL_PUBLIC_APP  ");

        assertThat(message.getSourcePage()).isNull();
        assertThat(message.getSourceApp()).isEqualTo("IKAL_PUBLIC_APP");
    }

    @Test
    void supportsPageAndAppTogetherWhenAnAppScreenHasAPath() {
        ContactMessage message = contactMessage("contact/support", "IKAL_APP");

        assertThat(message.getSourcePage()).isEqualTo("contact/support");
        assertThat(message.getSourceApp()).isEqualTo("IKAL_APP");
    }

    @Test
    void permitsMissingSourceForLegacyOrUnattributedSubmissions() {
        ContactMessage message = contactMessage(null, null);

        assertThat(message.getSourcePage()).isNull();
        assertThat(message.getSourceApp()).isNull();
    }

    @Test
    void rejectsOversizedOrUnsafeSourceValues() {
        assertThatThrownBy(() -> contactMessage("p".repeat(501), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sourcePage is invalid");
        assertThatThrownBy(() -> contactMessage(null, "a".repeat(101)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sourceApp is invalid");
        assertThatThrownBy(() -> contactMessage("<script>alert(1)</script>", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sourcePage is invalid");
    }

    private static ContactMessage contactMessage(String sourcePage, String sourceApp) {
        return new ContactMessage(COMPANY_ID, "Ahmed", null, "+966501234567", null,
                "Please contact me", sourcePage, sourceApp, SUBMITTED_AT);
    }
}
