package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerAddressTest {

    @Test
    void createsTrimmedArabicAddressWithOptionalCoordinates() {
        UUID customerId = UUID.randomUUID();
        CustomerAddress address = new CustomerAddress(customerId, " المنزل ", " الرياض ",
                " الياسمين ", " شارع أنس بن مالك، مبنى ١٠ ",
                new BigDecimal("24.713552"), new BigDecimal("46.675296"), true);

        assertThat(address.getCustomerId()).isEqualTo(customerId);
        assertThat(address.getLabel()).isEqualTo("المنزل");
        assertThat(address.getCity()).isEqualTo("الرياض");
        assertThat(address.getDistrict()).isEqualTo("الياسمين");
        assertThat(address.getAddressLine()).isEqualTo("شارع أنس بن مالك، مبنى ١٠");
        assertThat(address.isDefaultAddress()).isTrue();
        assertThat(address.belongsToCustomer(customerId)).isTrue();
    }

    @Test
    void allowsMissingCoordinatesAndControlsDefaultFlag() {
        CustomerAddress address = address(null, null);

        assertThat(address.getLatitude()).isNull();
        assertThat(address.getLongitude()).isNull();
        assertThat(address.isDefaultAddress()).isFalse();
        address.makeDefault();
        assertThat(address.isDefaultAddress()).isTrue();
        address.clearDefault();
        assertThat(address.isDefaultAddress()).isFalse();
    }

    @Test
    void validatesCoordinateBoundaries() {
        assertThat(address(new BigDecimal("90"), new BigDecimal("180"))).isNotNull();
        assertThat(address(new BigDecimal("-90"), new BigDecimal("-180"))).isNotNull();
        assertThatThrownBy(() -> address(new BigDecimal("90.000001"), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("latitude must be between -90 and 90");
        assertThatThrownBy(() -> address(BigDecimal.ZERO, new BigDecimal("-180.000001")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("longitude must be between -180 and 180");
    }

    @Test
    void invalidUpdateIsAtomic() {
        CustomerAddress address = address(new BigDecimal("24.700000"), new BigDecimal("46.600000"));

        assertThatThrownBy(() -> address.update(
                        "Work", "Jeddah", "District", "Changed line",
                        new BigDecimal("91"), new BigDecimal("39")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(address.getLabel()).isEqualTo("Home");
        assertThat(address.getCity()).isEqualTo("Riyadh");
        assertThat(address.getLatitude()).isEqualByComparingTo("24.700000");
    }

    @Test
    void rejectsMissingOversizedAndExecutableAddressText() {
        assertThatThrownBy(() -> new CustomerAddress(UUID.randomUUID(), " ", "Riyadh",
                        "Olaya", "Street", null, null, false))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("label is required");
        assertThatThrownBy(() -> new CustomerAddress(UUID.randomUUID(), "L".repeat(101), "Riyadh",
                        "Olaya", "Street", null, null, false))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("label is invalid");
        assertThatThrownBy(() -> new CustomerAddress(UUID.randomUUID(), "Home", "Riyadh",
                        "Olaya", "<script>alert(1)</script>", null, null, false))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("addressLine is invalid");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(CustomerAddress.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(CustomerAddress.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(CustomerAddress.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_addresses");
        Constructor<CustomerAddress> constructor = CustomerAddress.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertColumn("customerId", "customer_id", false);
        assertThat(field("customerId").getAnnotation(Column.class).updatable()).isFalse();
        assertColumn("label", "label", false);
        assertColumn("cityId", "city_id", true);
        assertColumn("neighborhoodId", "neighborhood_id", true);
        assertColumn("city", "city", false);
        assertColumn("district", "district", false);
        assertColumn("addressLine", "address_line", false);
        assertColumn("latitude", "latitude", true);
        assertColumn("longitude", "longitude", true);
        assertColumn("defaultAddress", "default_address", false);
    }

    private static CustomerAddress address(BigDecimal latitude, BigDecimal longitude) {
        return new CustomerAddress(UUID.randomUUID(), "Home", "Riyadh", "Olaya",
                "King Fahd Road", latitude, longitude, false);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return CustomerAddress.class.getDeclaredField(name);
    }

    private static void assertColumn(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
