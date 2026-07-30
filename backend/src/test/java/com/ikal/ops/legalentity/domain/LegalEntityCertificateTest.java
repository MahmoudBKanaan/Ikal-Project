package com.ikal.ops.legalentity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LegalEntityCertificateTest {

    @Test
    void createsActiveCertificateWithKnowledgeBaseFields() {
        UUID legalEntityId = UUID.randomUUID();
        LocalDate issuedAt = LocalDate.of(2026, 1, 1);
        LocalDate expiresAt = LocalDate.of(2026, 12, 31);

        LegalEntityCertificate certificate = new LegalEntityCertificate(
                legalEntityId,
                CertificateType.COMMERCIAL_REGISTRATION,
                " secret://legal-entities/sh-hala/cr.pdf ",
                issuedAt,
                expiresAt);

        assertThat(certificate.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(certificate.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(certificate.getType()).isEqualTo(CertificateType.COMMERCIAL_REGISTRATION);
        assertThat(certificate.getFileSecretRef()).isEqualTo("secret://legal-entities/sh-hala/cr.pdf");
        assertThat(certificate.getIssuedAt()).isEqualTo(issuedAt);
        assertThat(certificate.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(certificate.getStatus()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
    }

    @Test
    void requiresKnowledgeBaseConstructorFields() {
        UUID legalEntityId = UUID.randomUUID();
        LocalDate issuedAt = LocalDate.of(2026, 1, 1);
        LocalDate expiresAt = LocalDate.of(2026, 12, 31);

        assertThatThrownBy(() -> new LegalEntityCertificate(
                        null,
                        CertificateType.VAT_REGISTRATION,
                        "secret://ref",
                        issuedAt,
                        expiresAt))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("legalEntityId is required");
        assertThatThrownBy(() -> new LegalEntityCertificate(
                        legalEntityId,
                        null,
                        "secret://ref",
                        issuedAt,
                        expiresAt))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
        assertThatThrownBy(() -> new LegalEntityCertificate(
                        legalEntityId,
                        CertificateType.VAT_REGISTRATION,
                        " ",
                        issuedAt,
                        expiresAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fileSecretRef is required");
        assertThatThrownBy(() -> new LegalEntityCertificate(
                        legalEntityId,
                        CertificateType.VAT_REGISTRATION,
                        "secret://ref",
                        null,
                        expiresAt))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("issuedAt is required");
        assertThatThrownBy(() -> new LegalEntityCertificate(
                        legalEntityId,
                        CertificateType.VAT_REGISTRATION,
                        "secret://ref",
                        issuedAt,
                        null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("expiresAt is required");
        assertThatThrownBy(() -> new LegalEntityCertificate(
                        legalEntityId,
                        CertificateType.VAT_REGISTRATION,
                        "secret://ref",
                        expiresAt,
                        issuedAt.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("expiresAt must be on or after issuedAt");
    }

    @Test
    void supportsKnowledgeBaseLifecycleMethods() {
        LegalEntityCertificate certificate = new LegalEntityCertificate(
                UUID.randomUUID(),
                CertificateType.ZATCA,
                "secret://old",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));

        certificate.markExpired();
        assertThat(certificate.getStatus()).isEqualTo(LegalEntityCertificateStatus.EXPIRED);
        assertThat(certificate.isExpiredOn(LocalDate.of(2026, 12, 31))).isTrue();

        certificate.replaceWith(" secret://new ");
        assertThat(certificate.getFileSecretRef()).isEqualTo("secret://new");
        assertThat(certificate.getStatus()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);

        certificate.markActive();
        assertThat(certificate.getStatus()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
    }

    @Test
    void validatesReplacementFileSecretReference() {
        LegalEntityCertificate certificate = new LegalEntityCertificate(
                UUID.randomUUID(),
                CertificateType.ZATCA,
                "secret://old",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));

        assertThatThrownBy(() -> certificate.replaceWith(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fileSecretRef is required");
        assertThatThrownBy(() -> certificate.isExpiredOn(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("date is required");
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(LegalEntityCertificate.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(LegalEntityCertificate.class.getAnnotation(Table.class).name())
                .isEqualTo("legal_entity_certificates");

        Constructor<LegalEntityCertificate> constructor = LegalEntityCertificate.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("legalEntityId", "legal_entity_id", false);
        assertField("type", "type", false);
        assertField("fileSecretRef", "file_secret_ref", false);
        assertField("issuedAt", "issued_at", false);
        assertField("expiresAt", "expires_at", false);
        assertField("status", "status", false);

        assertThat(field("type").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return LegalEntityCertificate.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
