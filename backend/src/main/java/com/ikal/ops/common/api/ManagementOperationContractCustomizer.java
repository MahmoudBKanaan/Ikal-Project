package com.ikal.ops.common.api;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

/** Publishes the runtime security and failure-envelope contract beside every protected operation. */
public final class ManagementOperationContractCustomizer implements OperationCustomizer {
    public static final String PERMISSIONS_EXTENSION = "x-required-permissions";
    public static final String SCOPE_EXTENSION = "x-scope-policy";
    public static final String ERROR_CODES_EXTENSION = "x-error-codes";

    private static final Pattern QUOTED_PERMISSION = Pattern.compile("'([a-z0-9._-]+)'");
    private static final Map<String, List<String>> ERROR_CODES = errorCodes();

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        return customize(operation, handlerMethod.getMethod(), handlerMethod.getBeanType());
    }

    Operation customize(Operation operation, Method method, Class<?> beanType) {
        PreAuthorize authorization = findAuthorization(method, beanType);
        if (authorization == null) {
            return operation;
        }

        List<String> permissions = permissions(authorization.value());
        if (permissions.isEmpty()) {
            return operation;
        }
        operation.addExtension(PERMISSIONS_EXTENSION, permissions);
        operation.addExtension(SCOPE_EXTENSION,
                acceptsCurrentUser(method) ? "EXACT" : "AUTHENTICATED");
        operation.addExtension(ERROR_CODES_EXTENSION, ERROR_CODES);
        if (operation.getResponses() == null) {
            operation.setResponses(new io.swagger.v3.oas.models.responses.ApiResponses());
        }
        ERROR_CODES.forEach((status, codes) -> operation.getResponses().putIfAbsent(
                status, failureResponse(status, codes)));
        return operation;
    }

    static List<String> permissions(String expression) {
        List<String> permissions = new ArrayList<>();
        Matcher matcher = QUOTED_PERMISSION.matcher(expression);
        while (matcher.find()) {
            permissions.add(matcher.group(1));
        }
        return List.copyOf(permissions);
    }

    private static PreAuthorize findAuthorization(Method method, Class<?> beanType) {
        PreAuthorize methodAuthorization = AnnotatedElementUtils.findMergedAnnotation(
                method, PreAuthorize.class);
        return methodAuthorization != null ? methodAuthorization : AnnotatedElementUtils.findMergedAnnotation(
                beanType, PreAuthorize.class);
    }

    private static boolean acceptsCurrentUser(Method method) {
        for (Class<?> parameterType : method.getParameterTypes()) {
            if (parameterType.getName().equals("com.ikal.ops.security.CurrentUser")) {
                return true;
            }
        }
        return false;
    }

    private static ApiResponse failureResponse(String status, List<String> codes) {
        Schema<?> schema = new Schema<>().$ref("#/components/schemas/ApiResponse");
        return new ApiResponse()
                .description("Standard failure envelope (stable codes: " + String.join(", ", codes) + ")")
                .content(new Content().addMediaType(
                        org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                        new MediaType().schema(schema)));
    }

    private static Map<String, List<String>> errorCodes() {
        Map<String, List<String>> codes = new LinkedHashMap<>();
        codes.put("400", List.of(ErrorCodes.VALIDATION_FAILED, ErrorCodes.REQUEST_INVALID));
        codes.put("401", List.of(ErrorCodes.AUTHENTICATION_FAILED));
        codes.put("403", List.of(ErrorCodes.SECURITY_ACCESS_DENIED));
        codes.put("404", List.of(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED, ErrorCodes.RESOURCE_NOT_FOUND));
        codes.put("409", List.of(ErrorCodes.RESOURCE_CONFLICT));
        codes.put("422", List.of(ErrorCodes.BUSINESS_RULE_VIOLATION));
        codes.put("429", List.of(ErrorCodes.RATE_LIMIT_EXCEEDED));
        codes.put("500", List.of(ErrorCodes.INTERNAL_ERROR));
        return Map.copyOf(codes);
    }
}
