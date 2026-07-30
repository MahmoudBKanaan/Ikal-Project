package com.ikal.ops.integration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class IntegrationProviderTest {
    @Test
    void createsNormalizedBilingualActiveProvider() {
        IntegrationProvider provider = new IntegrationProvider(
                " hungerstation ", " HungerStation ", " هنقرستيشن ",
                IntegrationProviderType.ORDER_PLATFORM);

        assertThat(provider.getCode()).isEqualTo("HUNGERSTATION");
        assertThat(provider.getNameEn()).isEqualTo("HungerStation");
        assertThat(provider.getNameAr()).isEqualTo("هنقرستيشن");
        assertThat(provider.getType()).isEqualTo(IntegrationProviderType.ORDER_PLATFORM);
        assertThat(provider.getStatus()).isEqualTo(IntegrationProviderStatus.ACTIVE);
        assertThat(provider.isActive()).isTrue();
    }

    @Test
    void supportsAtomicRenameClassificationAndStatusLifecycle() {
        IntegrationProvider provider = provider();
        provider.rename("WhatsApp Business", "واتساب للأعمال");
        provider.changeType(IntegrationProviderType.MESSAGING);
        provider.deactivate();

        assertThat(provider.getNameEn()).isEqualTo("WhatsApp Business");
        assertThat(provider.getNameAr()).isEqualTo("واتساب للأعمال");
        assertThat(provider.getType()).isEqualTo(IntegrationProviderType.MESSAGING);
        assertThat(provider.isActive()).isFalse();
        provider.activate();
        assertThat(provider.isActive()).isTrue();
    }

    @Test
    void rejectsInvalidCodeAndUnsafeNamesWithoutPartialRename() {
        assertThatThrownBy(() -> new IntegrationProvider(
                "whats app", "WhatsApp", "واتساب", IntegrationProviderType.MESSAGING))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("code is invalid");
        IntegrationProvider provider = provider();
        assertThatThrownBy(() -> provider.rename("Changed", "<script>alert(1)</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("nameAr is invalid");
        assertThat(provider.getNameEn()).isEqualTo("WhatsApp");
        assertThat(provider.getNameAr()).isEqualTo("واتساب");
    }

    @Test
    void mapsExactlyToIntegrationProviderSchema() throws Exception {
        assertThat(IntegrationProvider.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(IntegrationProvider.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IntegrationProvider.class.getAnnotation(Table.class).name())
                .isEqualTo("integration_providers");
        assertColumn("code", "code", false, 80, true);
        assertColumn("nameEn", "name_en", false, 255, false);
        assertColumn("nameAr", "name_ar", false, 255, false);
        assertColumn("type", "type", false, 50, false);
        assertColumn("status", "status", false, 30, false);
        assertThat(IntegrationProvider.class.getDeclaredField("type")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(IntegrationProvider.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Modifier.isProtected(IntegrationProvider.class
                .getDeclaredConstructor().getModifiers())).isTrue();
    }

    private static IntegrationProvider provider() {
        return new IntegrationProvider("WHATSAPP", "WhatsApp", "واتساب",
                IntegrationProviderType.MESSAGING);
    }

    private static void assertColumn(String field, String name, boolean nullable, int length,
            boolean unique) throws Exception {
        Column column = IntegrationProvider.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.length()).isEqualTo(length);
        assertThat(column.unique()).isEqualTo(unique);
    }
}
