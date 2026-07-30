package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Unit tests for sorting allowlist utilities.
 *
 * <p><strong>Add sorting allowlist utilities.</strong>
 */
@Tag("unit")
class SortAllowlistTest {

    private final SortAllowlist allowlist = SortAllowlist.builder()
            .allow("createdAt", "created_at")
            .allow("nameEn", "name_en")
            .allow("status")
            .defaultSort("createdAt", SortDirection.DESC)
            .maxSortClauses(2)
            .build();

    @Test
    void resolve_defaultsWhenFieldBlank() {
        ResolvedSort sort = allowlist.resolve((String) null, (String) null);
        assertThat(sort.apiField()).isEqualTo("createdAt");
        assertThat(sort.propertyOrColumn()).isEqualTo("created_at");
        assertThat(sort.direction()).isEqualTo(SortDirection.DESC);

        ResolvedSort blank = allowlist.resolve("  ", "asc");
        assertThat(blank.apiField()).isEqualTo("createdAt");
        assertThat(blank.direction()).isEqualTo(SortDirection.ASC);
    }

    @Test
    void resolve_acceptsAllowlistedFieldCaseInsensitive() {
        ResolvedSort sort = allowlist.resolve("NAMEEN", "DESC");
        assertThat(sort.apiField()).isEqualTo("nameEn");
        assertThat(sort.propertyOrColumn()).isEqualTo("name_en");
        assertThat(sort.direction()).isEqualTo(SortDirection.DESC);
    }

    @Test
    void resolve_rejectsUnknownField() {
        assertThatThrownBy(() -> allowlist.resolve("passwordHash", "asc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sort field is not allowed");
        assertThatThrownBy(() -> allowlist.resolve("created_at; drop table", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(allowlist.isAllowed("passwordHash")).isFalse();
        assertThat(allowlist.isAllowed("createdAt")).isTrue();
    }

    @Test
    void resolve_rejectsInvalidDirection() {
        assertThatThrownBy(() -> allowlist.resolve("status", "sideways"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sort direction");
    }

    @Test
    void resolveAll_multiFieldAndDefault() {
        List<ResolvedSort> multi = allowlist.resolveAll("nameEn,status", "asc");
        assertThat(multi).hasSize(2);
        assertThat(multi.get(0).propertyOrColumn()).isEqualTo("name_en");
        assertThat(multi.get(1).propertyOrColumn()).isEqualTo("status");

        List<ResolvedSort> defaults = allowlist.resolveAll(null, null);
        assertThat(defaults).containsExactly(allowlist.defaultSort());
    }

    @Test
    void resolveAll_rejectsTooManyClausesAndUnknown() {
        assertThatThrownBy(() -> allowlist.resolveAll("createdAt,nameEn,status", "asc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("too many sort fields");
        assertThatThrownBy(() -> allowlist.resolveAll("createdAt,secret", "asc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not allowed");
    }

    @Test
    void toSpringSort_and_toSqlOrderBy() {
        ResolvedSort sort = allowlist.resolve("createdAt", "desc");
        Sort spring = sort.toSpringSort();
        assertThat(spring.getOrderFor("created_at").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sort.toSqlOrderBy()).isEqualTo("created_at DESC");

        List<ResolvedSort> multi = allowlist.resolveAll("nameEn,status", "asc");
        assertThat(ResolvedSort.toSqlOrderBy(multi)).isEqualTo("name_en ASC, status ASC");
    }

    @Test
    void toPageable_combinesPaginationAndAllowlistedSort() {
        PaginationRequest page = PaginationRequest.of(1, 20);
        Pageable pageable = allowlist.toPageable(page, "nameEn", "asc");
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        assertThat(pageable.getSort().getOrderFor("name_en").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void paginationRequest_toPageable_withResolvedSort() {
        ResolvedSort sort = allowlist.resolve("status", "desc");
        Pageable pageable = PaginationRequest.defaults().toPageable(sort);
        assertThat(pageable.getSort().getOrderFor("status").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void of_factory_and_allowedApiFields() {
        SortAllowlist simple = SortAllowlist.of("id", SortDirection.ASC, "id", "name");
        assertThat(simple.allowedApiFields()).containsExactlyInAnyOrder("id", "name");
        assertThat(simple.defaultSort().apiField()).isEqualTo("id");
        assertThat(simple.defaultSort().direction()).isEqualTo(SortDirection.ASC);
    }

    @Test
    void builder_rejectsDuplicateAndMissingDefault() {
        assertThatThrownBy(() -> SortAllowlist.builder().allow("a").allow("a").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicate");
        assertThatThrownBy(() -> SortAllowlist.builder()
                        .allow("a")
                        .defaultSort("missing", SortDirection.ASC)
                        .build())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not on the allowlist");
    }

    @Test
    void allowedSortField_rejectsUnsafeIdentifiers() {
        assertThatThrownBy(() -> AllowedSortField.of("created at"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AllowedSortField.of("name", "name;drop"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AllowedSortField.of(""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sortDirection_from_parsesAndDefaults() {
        assertThat(SortDirection.from(null)).isEqualTo(SortDirection.ASC);
        assertThat(SortDirection.from("desc")).isEqualTo(SortDirection.DESC);
        assertThat(SortDirection.from("ASCENDING")).isEqualTo(SortDirection.ASC);
        assertThat(SortDirection.DESC.toSql()).isEqualTo("DESC");
    }
}
