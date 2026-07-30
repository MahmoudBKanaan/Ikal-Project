package com.ikal.ops.legalentity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.legalentity.dto.AddLegalEntityCertificateRequest;
import com.ikal.ops.legalentity.dto.AddCertificateCommand;
import com.ikal.ops.legalentity.dto.LegalEntityCertificateResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class LegalEntityCertificateStorageReferenceTest {

    @Test
    void acceptsOnlyOpaqueExternalSecretReference() {
        LegalEntityCertificate certificate = certificate(" secret://legal-entity/certificate/cr ");

        assertThat(certificate.getFileSecretRef())
                .isEqualTo("secret://legal-entity/certificate/cr");
    }

    @Test
    void rejectsEmbeddedContentPathsUrlsAndPlaintext() {
        for (String unsafe : new String[] {
                "C:\\certificates\\cr.pdf",
                "/var/private/cr.pdf",
                "https://files.example.com/cr.pdf",
                "data:application/pdf;base64,JVBERi0xLjQ=",
                "-----BEGIN CERTIFICATE-----",
                "raw-certificate-or-secret"
        }) {
            assertThatThrownBy(() -> certificate(unsafe))
                    .as("unsafe certificate storage value: %s", unsafe)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("fileSecretRef must be an external secret reference");
        }
    }

    @Test
    void replacementAlsoRejectsCertificateMaterialAndPreservesExistingReference() {
        String existingReference = "secret://legal-entity/certificate/current";
        LegalEntityCertificate certificate = certificate(existingReference);
        certificate.markExpired();

        assertThatThrownBy(() -> certificate.replaceWith(
                "-----BEGIN PRIVATE KEY-----"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fileSecretRef must be an external secret reference");

        assertThat(certificate.getFileSecretRef()).isEqualTo(existingReference);
        assertThat(certificate.getStatus()).isEqualTo(LegalEntityCertificateStatus.EXPIRED);
    }

    @Test
    void enforcesSecretReferenceStorageLengthAtDomainBoundary() {
        String maximumReference = "secret://" + "a".repeat(503);
        String oversizedReference = "secret://" + "a".repeat(504);

        assertThat(certificate(maximumReference).getFileSecretRef())
                .hasSize(512)
                .startsWith("secret://");
        assertThatThrownBy(() -> certificate(oversizedReference))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("fileSecretRef must be an external secret reference");
    }

    @Test
    void secretReferenceIsWriteOnlyAndNeverReturnedByResponse() throws Exception {
        Field field = LegalEntityCertificate.class.getDeclaredField("fileSecretRef");
        Method getter = LegalEntityCertificate.class.getMethod("getFileSecretRef");
        JsonProperty requestProperty = AddLegalEntityCertificateRequest.class
                .getRecordComponents()[1].getAccessor().getAnnotation(JsonProperty.class);

        assertThat(field.getAnnotation(JsonIgnore.class)).isNotNull();
        assertThat(getter.getAnnotation(JsonIgnore.class)).isNotNull();
        assertThat(requestProperty).isNotNull();
        assertThat(requestProperty.access()).isEqualTo(JsonProperty.Access.WRITE_ONLY);
        assertThat(LegalEntityCertificateResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .doesNotContain("fileSecretRef", "fileBytes", "fileContent", "storagePath",
                        "privateKey", "certificatePem", "fileUrl", "downloadUrl");

        String reference = "secret://legal-entity/private/certificate";
        AddLegalEntityCertificateRequest request = new AddLegalEntityCertificateRequest(
                CertificateType.ZATCA, reference,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        AddCertificateCommand command = request.toCommand();
        assertThat(request.toString()).doesNotContain(reference);
        assertThat(command.toString()).doesNotContain(reference);
    }

    @Test
    void schemaAndFileModuleSupportOnlyReferenceBasedCertificateStorage() throws Exception {
        String createMigration = Files.readString(Path.of(
                "src/main/resources/db/migration/V25__create_legal_entity_certificates.sql"),
                StandardCharsets.UTF_8).toLowerCase();
        String constraintMigration = Files.readString(Path.of(
                "src/main/resources/db/migration/V139__constrain_legal_entity_certificate_secret_references.sql"),
                StandardCharsets.UTF_8);

        assertThat(createMigration)
                .contains("file_secret_ref varchar(512) not null")
                .doesNotContain("bytea", "certificate_content", "private_key", "storage_path");
        assertThat(constraintMigration).contains("^secret://[^[:space:]]+$");
        assertThat(FilePurpose.values()).contains(FilePurpose.LEGAL_ENTITY_CERTIFICATE);
    }

    private static LegalEntityCertificate certificate(String reference) {
        return new LegalEntityCertificate(UUID.randomUUID(),
                CertificateType.COMMERCIAL_REGISTRATION, reference,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    }
}
