package com.ikal.ops.security.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.security.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccessScopeTest {

    @Test
    void createsCompanyScopedAccessScope() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        AccessScope accessScope = new AccessScope(
                companyId, ScopeType.BRAND, brandId, " Riyadh Brands ", "علامات الرياض");

        assertThat(accessScope.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(accessScope.getScopeType()).isEqualTo(ScopeType.BRAND);
        assertThat(accessScope.getScopeId()).isEqualTo(brandId);
        assertThat(accessScope.getNameEn()).isEqualTo("Riyadh Brands");
        assertThat(accessScope.getNameAr()).isEqualTo("علامات الرياض");
        assertThat(accessScope.matches(ScopeType.BRAND, brandId)).isTrue();
    }

    @Test
    void doesNotMatchDifferentScopeTypeOrScopeId() {
        UUID outletId = UUID.randomUUID();
        AccessScope accessScope = new AccessScope(
                UUID.randomUUID(), ScopeType.OUTLET, outletId, "Outlet Scope", null);

        assertThat(accessScope.matches(ScopeType.BRAND, outletId)).isFalse();
        assertThat(accessScope.matches(ScopeType.OUTLET, UUID.randomUUID())).isFalse();
    }

    @Test
    void requiresKnowledgeBaseFields() {
        UUID companyId = UUID.randomUUID();
        UUID scopeId = UUID.randomUUID();

        assertThatThrownBy(() -> new AccessScope(companyId, null, scopeId, "Scope", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("scopeType is required");
        assertThatThrownBy(() -> new AccessScope(companyId, ScopeType.BRAND, null, "Scope", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("scopeId is required");
        assertThatThrownBy(() -> new AccessScope(companyId, ScopeType.BRAND, scopeId, " ", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }

    @Test
    void treatsBlankArabicNameAsAbsent() {
        AccessScope accessScope = new AccessScope(
                UUID.randomUUID(), ScopeType.IKAL_COMPANY, UUID.randomUUID(), "Company Scope", " ");

        assertThat(accessScope.getNameAr()).isNull();
    }

    @Test
    void usesKnowledgeBaseJpaMappingConventions() throws Exception {
        assertThat(AccessScope.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(AccessScope.class.getAnnotation(Table.class).name()).isEqualTo("access_scopes");

        Constructor<AccessScope> constructor = AccessScope.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("scopeType", "scope_type", false);
        assertField("scopeId", "scope_id", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", true);

        Enumerated enumerated = field("scopeType").getAnnotation(Enumerated.class);
        assertThat(enumerated).isNotNull();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return AccessScope.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
