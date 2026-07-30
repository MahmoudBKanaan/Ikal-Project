package com.ikal.ops.security;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;
import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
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
            http.csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()));
            http.sessionManagement(session ->
                    session.sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED));
        } else {
            // Bearer tokens are supplied explicitly and the API does not create browser sessions.
            http.csrf(AbstractHttpConfigurer::disable);
            http.sessionManagement(session -> session.sessionCreationPolicy(STATELESS));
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
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Cross-Origin-Resource-Policy", "same-origin"))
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
                                antMatcher(HttpMethod.POST, "/api/v1/auth/register"))
                        .permitAll()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/public/**"))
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
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/users"))
                        .hasAuthority("security.user.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/recruitment/jobs"))
                        .hasAuthority("recruitment.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/jobs"))
                        .hasAuthority("recruitment.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/recruitment/jobs/*"))
                        .hasAuthority("recruitment.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/applications"))
                        .hasAuthority("recruitment.application.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/recruitment/applications/*"))
                        .hasAuthority("recruitment.application.read")
                        .requestMatchers(antMatcher(
                                HttpMethod.GET, "/api/v1/content/contact-messages"))
                        .hasAuthority("content.contact_message.read")
                        .requestMatchers(antMatcher(HttpMethod.POST,
                                "/api/v1/recruitment/applications/*/status"))
                        .hasAuthority("recruitment.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/hr/employees"))
                        .hasAuthority("hr.employee.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/hr/employees"))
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
                                antMatcher(HttpMethod.PATCH, "/api/v1/security/users/*"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/roles"))
                        .hasAuthority("security.user.manage")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/users/*/scopes"))
                        .hasAuthority("security.scope.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/roles"))
                        .hasAuthority("security.role.read")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/permissions"))
                        .hasAuthority("security.permission.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/roles"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/security/roles/*"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/audit/events/search"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/events"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/events/*"))
                        .hasAuthority("audit.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/audit/security-events/search"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/security-events"))
                        .hasAuthority("audit.security.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/audit/security-events/*/resolve"))
                        .hasAuthority("audit.security_event.resolve")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/ikal/company"))
                        .hasAuthority("organization.company.read")
                        .requestMatchers(antMatcher(HttpMethod.PATCH, "/api/v1/ikal/company"))
                        .hasAuthority("organization.company.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/departments"))
                        .hasAuthority("organization.department.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/departments"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/departments/*"))
                        .hasAuthority("organization.department.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/cost-centers"))
                        .hasAuthority("accounting.cost_center.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/cost-centers"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/cost-centers/*"))
                        .hasAuthority("accounting.cost_center.manage")
                        .requestMatchers(
                                antMatcher("/api/v1/**"),
                                antMatcher("/actuator/**"))
                        .authenticated()
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .jwt(Customizer.withDefaults()))
                .addFilterBefore(mfaEnforcementFilter, AuthorizationFilter.class)
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${ikal.cors.allowed-origins}") List<String> allowedOrigins) {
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
                "X-Request-Id"));
        configuration.setExposedHeaders(List.of("X-Request-Id"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
