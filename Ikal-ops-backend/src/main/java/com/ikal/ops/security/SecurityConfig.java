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
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                antMatcher(HttpMethod.GET, "/actuator/health"),
                                antMatcher(HttpMethod.GET, "/actuator/health/**"),
                                antMatcher(HttpMethod.GET, "/actuator/info"),
                                antMatcher(HttpMethod.GET, "/api-docs/**"),
                                antMatcher(HttpMethod.GET, "/swagger-ui/**"),
                                antMatcher(HttpMethod.GET, "/swagger-ui.html"))
                        .permitAll()
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/users"))
                        .hasAuthority("security.user.read")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/security/users"),
                                antMatcher(HttpMethod.PATCH, "/api/v1/security/users/*"),
                                antMatcher(HttpMethod.POST, "/api/v1/security/users/*/roles"))
                        .hasAuthority("security.user.manage")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/users/*/scopes"))
                        .hasAuthority("security.scope.manage")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/security/roles"))
                        .hasAuthority("security.role.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/security/roles"))
                        .hasAuthority("security.role.manage")
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/v1/audit/events/search"),
                                antMatcher(HttpMethod.GET, "/api/v1/audit/events/*"))
                        .hasAuthority("audit.read")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/audit/security-events/search"))
                        .hasAuthority("audit.security.read")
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
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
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
