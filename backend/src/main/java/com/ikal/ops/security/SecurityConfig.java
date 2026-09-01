package com.ikal.ops.security;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;
import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @ConditionalOnBean(LocalMobileAuthenticationFilter.class)
    FilterRegistrationBean<LocalMobileAuthenticationFilter> localMobileAuthenticationFilterRegistration(
            LocalMobileAuthenticationFilter filter) {
        var registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    FilterRegistrationBean<MfaEnforcementFilter> mfaEnforcementFilterRegistration(
            MfaEnforcementFilter filter) {
        var registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectProvider<LocalMobileAuthenticationFilter> localMobileAuthenticationFilter,
            ObjectProvider<ManagementJwtAuthenticationConverter> managementJwtAuthenticationConverter,
            MfaEnforcementFilter mfaEnforcementFilter,
            SafeAuthenticationEntryPoint authenticationEntryPoint,
            AuditingAccessDeniedHandler accessDeniedHandler,
            @Value("${ikal.security.require-https:false}") boolean requireHttps,
            @Value("${ikal.security.cookie-sessions-enabled:false}") boolean cookieSessionsEnabled)
            throws Exception {
        if (requireHttps) {
            http.requiresChannel(channel -> channel.anyRequest().requiresSecure());
        }
        if (cookieSessionsEnabled) {
            // Browser cookies are sent automatically, so every state-changing request requires a
            // CSRF token. The non-HttpOnly XSRF cookie is intentionally readable by SPA clients;
            // authentication/session cookies remain HttpOnly and Secure at the deployment edge.
            // Cookie CSRF protects authenticated browser sessions (IFM). Anonymous Public SPA
            // writes are permitAll, use credentials:omit, and are protected by CAPTCHA + rate
            // limits instead — do not require XSRF for those reviewed public endpoints.
            http.csrf(csrf -> csrf
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                    .ignoringRequestMatchers(
                            SecurityConfig::hasExplicitTokenAuthorization,
                            antMatcher(HttpMethod.POST, "/api/v1/auth/login"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/customer/login"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/otp/**"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/password-reset/**"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/refresh"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/logout"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/register"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/biometric/challenge"),
                            antMatcher(HttpMethod.POST, "/api/v1/auth/biometric/login"),
                            antMatcher(HttpMethod.POST, "/api/v1/webhooks/payments/*"),
                            antMatcher(HttpMethod.POST, "/api/v1/webhooks/platform-orders/*"),
                            antMatcher(HttpMethod.POST, "/api/v1/webhooks/files/scan-results"),
                            antMatcher(HttpMethod.POST, "/api/v1/public/contact-messages"),
                            antMatcher(HttpMethod.POST, "/api/v1/public/job-applications"),
                            antMatcher(
                                    HttpMethod.POST,
                                    "/api/v1/public/job-applications/cv/upload-request"),
                            antMatcher(
                                    HttpMethod.POST,
                                    "/api/v1/public/job-applications/cv/upload-request/*/complete")));
            http.sessionManagement(session ->
                    session.sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED));
        } else {
            // Bearer tokens are supplied explicitly and the API does not create browser sessions.
            http.csrf(AbstractHttpConfigurer::disable);
            http.sessionManagement(session -> session.sessionCreationPolicy(STATELESS));
        }
        LocalMobileAuthenticationFilter mobileFilter = localMobileAuthenticationFilter.getIfAvailable();
        if (mobileFilter != null) {
            http.addFilterBefore(mobileFilter, BearerTokenAuthenticationFilter.class);
        }

        return http
                .cors(Customizer.withDefaults())
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER))
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'"))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .preload(true)
                                .maxAgeInSeconds(31_536_000))
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Permissions-Policy",
                                "camera=(), microphone=(), geolocation=(), payment=(), usb=(), browsing-topics=()"))
                        .addHeaderWriter((request, response) -> response.setHeader(
                                "Cross-Origin-Resource-Policy",
                                isPublicEmbeddableAsset(request)
                                        ? "cross-origin"
                                        : "same-origin"))
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Cross-Origin-Opener-Policy", "same-origin")))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/actuator/health"),
                                antMatcher(HttpMethod.GET, "/actuator/health/**"),
                                antMatcher(HttpMethod.GET, "/actuator/info"),
                                antMatcher(HttpMethod.GET, "/api/v1/runtime-config"),
                                antMatcher(HttpMethod.GET, "/api-docs/ikal-public-api-v1"),
                                antMatcher(HttpMethod.GET, "/api-docs/ikal-public-api-v1/**"))
                        .permitAll()
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/api-docs"),
                                antMatcher(HttpMethod.GET, "/api-docs/**"),
                                antMatcher(HttpMethod.GET, "/swagger-ui/**"),
                                antMatcher(HttpMethod.GET, "/swagger-ui.html"))
                        .authenticated()
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/auth/login"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/customer/login"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/otp/request"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/otp/verify"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/otp/whatsapp/request"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/otp/whatsapp/verify"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/password-reset/request"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/password-reset/confirm"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/refresh"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/logout"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/register"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/biometric/challenge"),
                                antMatcher(HttpMethod.POST, "/api/v1/auth/biometric/login"))
                        .permitAll()
                        .requestMatchers(antMatcher(
                                HttpMethod.POST, "/api/v1/webhooks/payments/*"))
                        .permitAll()
                        .requestMatchers(antMatcher(
                                HttpMethod.POST, "/api/v1/webhooks/platform-orders/*"))
                        .permitAll()
                        .requestMatchers(antMatcher(
                                HttpMethod.POST, "/api/v1/webhooks/files/scan-results"))
                        .permitAll()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/public/**"))
                        .permitAll()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/catalog/**"))
                        .permitAll()
                        .requestMatchers(antMatcher(
                                HttpMethod.POST, "/api/v1/public/job-applications"))
                        .permitAll()
                        .requestMatchers(antMatcher(
                                HttpMethod.POST, "/api/v1/public/contact-messages"))
                        .permitAll()
                        .requestMatchers(
                                antMatcher(HttpMethod.POST,
                                        "/api/v1/public/job-applications/cv/upload-request"),
                                antMatcher(HttpMethod.POST,
                                        "/api/v1/public/job-applications/cv/upload-request/*/complete"))
                        .permitAll()
                        // Customer profile, loyalty/offers, and order history are account data.
                        // Keep this boundary explicit so new customer routes cannot become public
                        // when the anonymous API allowlist evolves.
                        .requestMatchers(antMatcher("/api/v1/customer/**"))
                        .authenticated()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/users"))
                        .hasAuthority("security.user.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/users/*/sessions"))
                        .hasAuthority("security.user.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/users/*"))
                        .hasAuthority("security.user.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/recruitment/jobs"))
                        .hasAuthority("recruitment.job.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/jobs"))
                        .hasAuthority("recruitment.job.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/recruitment/jobs/*"))
                        .hasAuthority("recruitment.job.manage")
                        .requestMatchers(antMatcher("/api/v1/recruitment/jobs/*/questions/**"),
                                antMatcher("/api/v1/recruitment/questions/*"))
                        .hasAuthority("recruitment.job.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/applications"))
                        .hasAuthority("recruitment.application.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/applications/*"))
                        .hasAuthority("recruitment.application.read")
                        .requestMatchers(antMatcher(
                                HttpMethod.GET, "/api/v1/content/contact-messages"),
                                antMatcher(HttpMethod.GET, "/api/v1/content/contact-messages/*"))
                        .hasAuthority("content.contact_message.read")
                        .requestMatchers(antMatcher(HttpMethod.POST,
                                "/api/v1/recruitment/applications/*/status"))
                        .hasAuthority("recruitment.application.manage")
                        .requestMatchers(antMatcher("/api/v1/recruitment/applications/*/interviews/**"),
                                antMatcher("/api/v1/recruitment/applications/*/messages"),
                                antMatcher("/api/v1/recruitment/interviews/*"))
                        .hasAuthority("recruitment.application.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/hr/employees"))
                        .hasAuthority("hr.employee.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/hr/employees"))
                        .hasAuthority("hr.employee.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/hr/employees/orchestration"),
                                antMatcher(HttpMethod.POST, "/api/v1/hr/employees/*/orchestration"))
                        .hasAuthority("hr.employee.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/hr/employees/*"))
                        .hasAuthority("hr.employee.sensitive.read")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/hr/employees/*"))
                        .hasAuthority("hr.employee.sensitive.update")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/hr/requests"))
                        .hasAuthority("hr.request.read")
                        .requestMatchers(antMatcher(HttpMethod.POST,
                                "/api/v1/hr/requests/*/approve"))
                        .hasAuthority("hr.request.manage")
                        .requestMatchers(antMatcher(HttpMethod.POST,
                                "/api/v1/hr/requests/*/reject"))
                        .hasAuthority("hr.request.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/security/users"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/internal-users"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/disable"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/activate"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/sessions/revoke-all"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/security/users/*"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/roles"))
                        .hasAuthority("security.user.manage")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/users/*/scopes"))
                        .hasAuthority("security.scope.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/roles"))
                        .hasAuthority("security.role.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/roles/*"))
                        .hasAuthority("security.role.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/permissions"))
                        .hasAuthority("security.permission.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/roles"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/security/roles/*"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/security/roles/*/activate"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/roles/*/deactivate"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/scopes"))
                        .hasAuthority("security.scope.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/scopes/*"))
                        .hasAuthority("security.scope.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/api/v1/audit/events"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/events/*"))
                        .hasAuthority("audit.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/audit/security-events/search"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/security-events"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/security-events/*"))
                        .hasAuthority("audit.security.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/audit/security-events/*/resolve"))
                        .hasAuthority("audit.security_event.resolve")
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/api/v1/reports/definitions"),
                                antMatcher(HttpMethod.POST, "/api/v1/reports/*/run"))
                        .hasAuthority("analytics.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/reports/*/exports"))
                        .hasAuthority("analytics.export")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/reports/exports/*"))
                        .hasAnyAuthority("analytics.export", "audit.export")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/ikal/company"))
                        .hasAuthority("organization.company.read")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/ikal/company"))
                        .hasAuthority("organization.company.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/organization/departments"))
                        .hasAuthority("organization.department.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/organization/departments/*"))
                        .hasAuthority("organization.department.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/organization/departments"))
                        .hasAuthority("organization.department.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/organization/departments/*"))
                        .hasAuthority("organization.department.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/organization/departments/*/activate"),
                                antMatcher(HttpMethod.POST, "/api/v1/organization/departments/*/deactivate"))
                        .hasAuthority("organization.department.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/organization/cost-centres"))
                        .hasAuthority("accounting.cost_center.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/organization/cost-centres/*"))
                        .hasAuthority("accounting.cost_center.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/organization/cost-centres"))
                        .hasAuthority("accounting.cost_center.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/organization/cost-centres/*"))
                        .hasAuthority("accounting.cost_center.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/organization/cost-centres/*/activate"),
                                antMatcher(HttpMethod.POST, "/api/v1/organization/cost-centres/*/deactivate"))
                        .hasAuthority("accounting.cost_center.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/api/v1/products/categories"),
                                antMatcher(HttpMethod.GET, "/api/v1/products/allergens"),
                                antMatcher(HttpMethod.GET, "/api/v1/products"),
                                antMatcher(HttpMethod.GET, "/api/v1/products/*/recipes"),
                                antMatcher(HttpMethod.GET, "/api/v1/products/*"))
                        .hasAuthority("product.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/products/categories"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/products/categories/*"),
                                antMatcher(HttpMethod.POST, "/api/v1/products"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/products/*"),
                                antMatcher(HttpMethod.POST, "/api/v1/products/*/variants"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/products/*/variants/*"),
                                antMatcher(HttpMethod.PUT, "/api/v1/products/*/allergens"),
                                antMatcher(HttpMethod.POST, "/api/v1/products/*/recipes"))
                        .hasAuthority("product.manage")
                        .requestMatchers(
                                antMatcher("/api/v1/**"),
                                antMatcher("/actuator/**"))
                        .authenticated()
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .jwt(jwt -> managementJwtAuthenticationConverter.ifAvailable(
                                jwt::jwtAuthenticationConverter)))
                .addFilterBefore(mfaEnforcementFilter, AuthorizationFilter.class)
                .build();
    }

    private static boolean isPublicEmbeddableAsset(HttpServletRequest request) {
        return antMatcher(HttpMethod.GET, "/catalog/**").matches(request)
                || antMatcher(HttpMethod.GET, "/api/v1/public/menu-categories/*/icon")
                        .matches(request)
                || antMatcher(HttpMethod.GET, "/api/v1/public/menu-items/*/image")
                        .matches(request);
    }

    static boolean hasExplicitTokenAuthorization(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authorization)) return false;
        int separator = authorization.indexOf(' ');
        if (separator < 1 || !StringUtils.hasText(authorization.substring(separator + 1))) {
            return false;
        }
        String scheme = authorization.substring(0, separator);
        return "Bearer".equalsIgnoreCase(scheme) || "Local".equalsIgnoreCase(scheme);
    }

    /**
     * Uses BREACH protection when publishing a token while accepting the plain
     * cookie value that browser SPAs return through the X-XSRF-TOKEN header.
     */
    private static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
        private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
        private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(
                HttpServletRequest request,
                HttpServletResponse response,
                Supplier<CsrfToken> deferredCsrfToken) {
            xor.handle(request, response, deferredCsrfToken);
            deferredCsrfToken.get();
        }

        @Override
        public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
            String headerValue = request.getHeader(csrfToken.getHeaderName());
            CsrfTokenRequestHandler handler = StringUtils.hasText(headerValue) ? plain : xor;
            return handler.resolveCsrfTokenValue(request, csrfToken);
        }
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${ikal.cors.allowed-origins}") List<String> allowedOrigins,
            @Value("${ikal.security.cookie-sessions-enabled:false}") boolean cookieSessionsEnabled) {
        List<String> normalizedOrigins = allowedOrigins.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList();

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(normalizedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept",
                "Accept-Language",
                "X-XSRF-TOKEN",
                "X-Request-Id",
                "X-Correlation-Id",
                "Idempotency-Key"));
        configuration.setExposedHeaders(List.of("X-Request-Id", "X-Correlation-Id"));
        configuration.setAllowCredentials(cookieSessionsEnabled);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
