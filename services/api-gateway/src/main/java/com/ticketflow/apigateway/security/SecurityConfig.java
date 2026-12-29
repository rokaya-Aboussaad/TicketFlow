package com.ticketflow.apigateway.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] CATALOG = {
        "/api/v1/events/**",
        "/api/v1/categories/**",
        "/api/v1/venues/**",
    };

    @Bean
    public SecurityWebFilterChain security(ServerHttpSecurity http) {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);

        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            // La première règle qui correspond s'applique
            .authorizeExchange(x -> x
                .pathMatchers(HttpMethod.OPTIONS).permitAll()
                .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                .pathMatchers("/api/v1/events/manage").hasAnyRole("organisateur", "admin")
                .pathMatchers(HttpMethod.GET, CATALOG).permitAll()
                .pathMatchers("/api/v1/categories/**").hasRole("admin")
                .pathMatchers(CATALOG).hasAnyRole("organisateur", "admin")
                .pathMatchers("/api/v1/tickets/verify/**").hasAnyRole("organisateur", "support", "admin")
                .pathMatchers("/api/v1/notifications/**").hasAnyRole("support", "admin")
                .pathMatchers(HttpMethod.GET, "/api/v1/customers").hasAnyRole("support", "admin")
                .pathMatchers(HttpMethod.DELETE, "/api/v1/customers/**").hasRole("admin")
                .pathMatchers("/api/v1/**").authenticated()
                .anyExchange().denyAll()
            )
            .oauth2ResourceServer(o -> o.jwt(j ->
                j.jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(converter))
            ))
            .build();
    }

    // Keycloak place les rôles dans realm_access.roles
    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> access = jwt.getClaimAsMap("realm_access");
        if (access == null || !(access.get("roles") instanceof Collection<?> roles)) return List.of();
        return roles.stream()
            .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
            .toList();
    }
}
