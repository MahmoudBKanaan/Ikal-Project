package com.ikal.ops.common.api;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.util.UriComponentsBuilder;

/** Adds bounded pagination to legacy management list responses at the HTTP boundary. */
@ControllerAdvice
public class ManagementListPaginationAdvice implements ResponseBodyAdvice<Object> {
    private static final SortAllowlist SAFE_SORTS = SortAllowlist.builder()
            .allow("id").allow("code").allow("createdAt").allow("updatedAt")
            .allow("nameEn").allow("nameAr").allow("titleEn").allow("titleAr")
            .allow("status").defaultSort("id", SortDirection.ASC).maxSortClauses(2).build();
    private static final Set<String> SAFE_FILTERS = Set.of(
            "id", "code", "nameEn", "nameAr", "titleEn", "titleAr", "status");

    @Override
    public boolean supports(
            MethodParameter returnType,
            Class<? extends HttpMessageConverter<?>> converterType) {
        return ApiResponse.class.isAssignableFrom(returnType.getParameterType())
                && !returnType.hasMethodAnnotation(UnpagedManagementList.class);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType,
            Class<? extends HttpMessageConverter<?>> converterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        if (!(body instanceof ApiResponse<?> envelope)
                || !envelope.success()
                || !(envelope.data() instanceof List<?> items)
                || !isManagementPath(request.getURI().getPath())) {
            return body;
        }
        var parameters = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
        PaginationRequest pagination = PaginationRequest.of(
                integerParameter(parameters.getFirst("page"), "page"),
                integerParameter(parameters.getFirst("size"), "size"));
        List<?> filtered = safelyFilter(items, parameters.getFirst("filterField"),
                parameters.getFirst("filterValue"));
        List<?> ordered = safelySort(filtered, parameters.getFirst("sort"),
                parameters.getFirst("direction"));
        int fromIndex = Math.min(pagination.offset(), ordered.size());
        int toIndex = Math.min(fromIndex + pagination.size(), ordered.size());
        PageResponse<?> page = PageResponse.of(
                ordered.subList(fromIndex, toIndex), pagination, ordered.size());
        return ApiResponse.success(page, envelope.meta());
    }

    private static boolean isManagementPath(String path) {
        return path != null
                && path.startsWith("/api/v1/")
                && !path.startsWith("/api/v1/public/")
                && !path.startsWith("/api/v1/customer/")
                && !path.startsWith("/api/v1/auth/");
    }

    private static Integer integerParameter(String value, String name) {
        if (value == null || value.isBlank()) return null;
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(name + " must be an integer");
        }
    }

    private static List<?> safelySort(List<?> items, String fields, String direction) {
        if (fields == null || fields.isBlank()) return items;
        List<ResolvedSort> sorts = SAFE_SORTS.resolveAll(fields, direction);
        if (items.size() < 2) return items;
        List<Object> ordered = new ArrayList<>(items);
        Comparator<Object> comparator = null;
        for (ResolvedSort sort : sorts) {
            Comparator<Object> next = (left, right) -> compareValues(
                    comparableValue(left, sort.apiField()),
                    comparableValue(right, sort.apiField()));
            if (sort.direction() == SortDirection.DESC) next = next.reversed();
            comparator = comparator == null ? next : comparator.thenComparing(next);
        }
        ordered.sort(comparator);
        return List.copyOf(ordered);
    }

    private static List<?> safelyFilter(List<?> items, String field, String value) {
        if ((field == null || field.isBlank()) && (value == null || value.isBlank())) return items;
        if (field == null || field.isBlank() || value == null || value.isBlank()) {
            throw new IllegalArgumentException("filterField and filterValue must be provided together");
        }
        String resolvedField = SAFE_FILTERS.stream()
                .filter(candidate -> candidate.equalsIgnoreCase(field.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("filter field is not allowed"));
        String normalizedValue = safeFilterValue(value);
        boolean containsMatch = resolvedField.startsWith("name") || resolvedField.startsWith("title");
        return items.stream().filter(item -> {
            Comparable<Object> candidate = comparableValue(item, resolvedField);
            if (candidate == null) return false;
            String normalizedCandidate = String.valueOf(candidate).toLowerCase(Locale.ROOT);
            return containsMatch
                    ? normalizedCandidate.contains(normalizedValue)
                    : normalizedCandidate.equals(normalizedValue);
        }).toList();
    }

    private static String safeFilterValue(String value) {
        String normalized = value.trim();
        if (normalized.length() > 200) {
            throw new IllegalArgumentException("filterValue is too long");
        }
        if (normalized.chars().anyMatch(character -> Character.isISOControl(character))) {
            throw new IllegalArgumentException("filterValue contains control characters");
        }
        return normalized.toLowerCase(Locale.ROOT);
    }

    private static int compareValues(Comparable<Object> left, Comparable<Object> right) {
        if (left == null && right == null) return 0;
        if (left == null) return 1;
        if (right == null) return -1;
        return left.compareTo(right);
    }

    @SuppressWarnings("unchecked")
    private static Comparable<Object> comparableValue(Object item, String field) {
        if (item == null) return null;
        try {
            Method accessor;
            try {
                accessor = item.getClass().getMethod(field);
            } catch (NoSuchMethodException ignored) {
                accessor = item.getClass().getMethod(
                        "get" + Character.toUpperCase(field.charAt(0)) + field.substring(1));
            }
            Object value = accessor.invoke(item);
            if (value == null) return null;
            if (!(value instanceof Comparable<?> comparable)) {
                throw new IllegalArgumentException("sort field is not comparable: " + field);
            }
            return (Comparable<Object>) comparable;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("sort field is not available on this response: " + field);
        }
    }
}
