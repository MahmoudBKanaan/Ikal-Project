package com.ikal.ops.platformorder.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class SalesChannelTest {
    @Test
    void createsDatabaseBackedBilingualActiveChannel() {
        SalesChannel channel = new SalesChannel(
                " hungerstation ", " HungerStation ", " هنقرستيشن ",
                SalesChannelType.PLATFORM);

        assertThat(channel.getCode()).isEqualTo("HUNGERSTATION");
        assertThat(channel.getNameEn()).isEqualTo("HungerStation");
        assertThat(channel.getNameAr()).isEqualTo("هنقرستيشن");
        assertThat(channel.getType()).isEqualTo(SalesChannelType.PLATFORM);
        assertThat(channel.getStatus()).isEqualTo(SalesChannelStatus.ACTIVE);
        assertThat(channel.isActive()).isTrue();
    }

    @Test
    void supportsBilingualRenameTypeAndStatusLifecycle() {
        SalesChannel channel = new SalesChannel(
                "IKAL_APP", "Ikal App", "تطبيق إكال", SalesChannelType.PUBLIC);
        channel.rename("Ikal Ordering App", "تطبيق إكال للطلب");
        channel.changeType(SalesChannelType.PLATFORM);
        channel.deactivate();

        assertThat(channel.getNameEn()).isEqualTo("Ikal Ordering App");
        assertThat(channel.getNameAr()).isEqualTo("تطبيق إكال للطلب");
        assertThat(channel.getType()).isEqualTo(SalesChannelType.PLATFORM);
        assertThat(channel.isActive()).isFalse();
        channel.activate();
        assertThat(channel.isActive()).isTrue();
    }

    @Test
    void rejectsInvalidCodeAndUnsafeNamesAtomically() {
        assertThatThrownBy(() -> new SalesChannel(
                "whats app", "WhatsApp", "واتساب", SalesChannelType.PUBLIC))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("code is invalid");
        SalesChannel channel = new SalesChannel(
                "PHONE", "Phone", "الهاتف", SalesChannelType.PUBLIC);
        assertThatThrownBy(() -> channel.rename("Changed", "<script>x</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("nameAr is invalid");
        assertThat(channel.getNameEn()).isEqualTo("Phone");
        assertThat(channel.getNameAr()).isEqualTo("الهاتف");
    }

    @Test
    void mapsExactlyToExistingSalesChannelsSchema() throws Exception {
        assertThat(SalesChannel.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(SalesChannel.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(SalesChannel.class.getAnnotation(Table.class).name()).isEqualTo("sales_channels");
        assertColumn("code", "code", 80, true);
        assertColumn("nameEn", "name_en", 255, false);
        assertColumn("nameAr", "name_ar", 255, false);
        assertColumn("type", "type", 50, false);
        assertColumn("status", "status", 50, false);
        assertThat(SalesChannel.class.getDeclaredField("type").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(SalesChannel.class.getDeclaredField("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static void assertColumn(String field, String name, int length, boolean unique)
            throws Exception {
        Column column=SalesChannel.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(length);
        assertThat(column.unique()).isEqualTo(unique);
    }
}
