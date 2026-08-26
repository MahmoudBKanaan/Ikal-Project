package com.ikal.ops.content.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class KnowledgeBaseLegalPoliciesTest {

    @Test
    void coversEveryLegalDocumentTypeWithBilingualKnowledgeBaseText() {
        assertThat(KnowledgeBaseLegalPolicies.all().keySet())
                .containsExactlyInAnyOrder(LegalDocumentType.values());
        for (LegalDocumentType type : LegalDocumentType.values()) {
            KnowledgeBaseLegalPolicies.PolicyText text = KnowledgeBaseLegalPolicies.require(type);
            assertThat(text.titleEn()).isNotBlank();
            assertThat(text.titleAr()).isNotBlank();
            assertThat(text.bodyEn()).contains("<h2>").doesNotContain("lorem ipsum");
            assertThat(text.bodyAr()).contains("<h2>").doesNotContain("لوريم");
        }
    }

    @Test
    void customerFacingPoliciesStateBackendAuthorityAndLocalDevLimit() {
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.PRIVACY_POLICY).bodyEn())
                .contains("PDPL")
                .contains("not a production legal compliance claim");
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.TERMS_AND_CONDITIONS).bodyEn())
                .contains("backend")
                .contains("Idempotency-Key");
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.COOKIE_POLICY).bodyEn())
                .contains("off by default");
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.LOYALTY_PROGRAM).bodyEn())
                .contains("available points")
                .contains("eligible redemption option")
                .contains("does not invent a production earning rate");
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.REFUND_POLICY).bodyEn())
                .contains("order state")
                .contains("idempotent");
        assertThat(KnowledgeBaseLegalPolicies.require(LegalDocumentType.DELIVERY_POLICY).bodyEn())
                .contains("Asia/Riyadh")
                .contains("must not invent");
    }
}
