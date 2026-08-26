package com.ikal.ops.integration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class IntegrationAccountTest {
    @Test
    void createsInactiveAccountWithOptionalScopesAndExternalSecretReference() {
        UUID provider = UUID.randomUUID();
        IntegrationAccount account = new IntegrationAccount(
                UUID.randomUUID(), provider, null, null, " merchant-42 ", " حساب هنقرستيشن ",
                "secret://integrations/hungerstation/merchant-42");

        assertThat(account.getProviderId()).isEqualTo(provider);
        assertThat(account.getLegalEntityId()).isNull();
        assertThat(account.getBrandId()).isNull();
        assertThat(account.getExternalAccountId()).isEqualTo("merchant-42");
        assertThat(account.getDisplayName()).isEqualTo("حساب هنقرستيشن");
        assertThat(account.getStatus()).isEqualTo(IntegrationAccountStatus.INACTIVE);
        assertThat(account.isActive()).isFalse();
    }

    @Test
    void supportsScopeCredentialAndStatusLifecycle() {
        IntegrationAccount account = account();
        UUID legalEntity = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        account.changeScope(legalEntity, brand);
        account.activate();

        assertThat(account.belongsToLegalEntity(legalEntity)).isTrue();
        assertThat(account.belongsToBrand(brand)).isTrue();
        assertThat(account.isActive()).isTrue();
        account.markError();
        account.rotateCredential("secret://integrations/rotated");
        assertThat(account.getStatus()).isEqualTo(IntegrationAccountStatus.INACTIVE);
        assertThat(account.getCredentialSecretRef()).isEqualTo("secret://integrations/rotated");
    }

    @Test
    void rejectsEmbeddedCredentialsUnsafeTextAndInvalidRenameAtomically() {
        assertThatThrownBy(() -> new IntegrationAccount(UUID.randomUUID(), UUID.randomUUID(), null, null,
                "external", "Account", "plain-text-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("credentialSecretRef must be an external secret reference");
        assertThatThrownBy(() -> new IntegrationAccount(UUID.randomUUID(), UUID.randomUUID(), null, null,
                "external", "Account", "secret://"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("credentialSecretRef must be an external secret reference");
        IntegrationAccount account = account();
        assertThatThrownBy(() -> account.rename("<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("displayName is invalid");
        assertThat(account.getDisplayName()).isEqualTo("Provider account");
    }

    @Test
    void mapsExactlyToIntegrationAccountSchema() throws Exception {
        assertThat(IntegrationAccount.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(IntegrationAccount.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IntegrationAccount.class.getAnnotation(Table.class).name())
                .isEqualTo("integration_accounts");
        assertColumn("ikalCompanyId", "ikal_company_id", false, 255, false);
        assertColumn("providerId", "provider_id", false, 255, false);
        assertColumn("legalEntityId", "legal_entity_id", true, 255, true);
        assertColumn("brandId", "brand_id", true, 255, true);
        assertColumn("externalAccountId", "external_account_id", false, 255, false);
        assertColumn("displayName", "display_name", false, 255, true);
        assertColumn("credentialSecretRef", "credential_secret_ref", false, 512, true);
        assertColumn("status", "status", false, 30, true);
        assertThat(IntegrationAccount.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Modifier.isProtected(IntegrationAccount.class
                .getDeclaredConstructor().getModifiers())).isTrue();
        assertThat(IntegrationAccount.class.getDeclaredField("credentialSecretRef")
                .getAnnotation(JsonIgnore.class)).isNotNull();
    }

    @Test
    void persistsOnlyCredentialReferenceMetadataNotSecretMaterial() {
        assertThat(IntegrationAccount.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .contains("credentialSecretRef")
                .doesNotContain("password", "apiKey", "accessToken", "refreshToken",
                        "clientSecret", "credentialValue", "secretValue");
    }

    private static IntegrationAccount account() {
        return new IntegrationAccount(UUID.randomUUID(), UUID.randomUUID(), null, null, "external-1",
                "Provider account", "secret://integrations/provider/account-1");
    }

    private static void assertColumn(String field, String name, boolean nullable, int length,
            boolean updatable) throws Exception {
        Column column = IntegrationAccount.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.length()).isEqualTo(length);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
