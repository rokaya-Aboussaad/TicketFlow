package com.ticketflow.apigateway.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.reactive.server.WebTestClient;

// Sans route dans les tests : 404 signifie que la sécurité a laissé passer
@SpringBootTest
class SecurityRulesTest {

    @Autowired
    ApplicationContext context;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToApplicationContext(context).apply(springSecurity()).configureClient().build();
    }

    private void expect(String role, HttpMethod method, String path, int status) {
        WebTestClient c = role == null
            ? client
            : client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)));
        c.method(method).uri(path).exchange().expectStatus().isEqualTo(status);
    }

    @Test
    void appliesRoles() {
        expect(null, HttpMethod.GET, "/api/v1/events", 404);
        expect(null, HttpMethod.GET, "/api/v1/events/manage", 401);
        expect("client", HttpMethod.GET, "/api/v1/events/manage", 403);
        expect(null, HttpMethod.POST, "/api/v1/events", 401);
        expect("client", HttpMethod.POST, "/api/v1/events", 403);
        expect("organisateur", HttpMethod.POST, "/api/v1/events", 404);
        expect("organisateur", HttpMethod.POST, "/api/v1/categories", 403);
        expect(null, HttpMethod.POST, "/api/v1/bookings", 401);
        expect("client", HttpMethod.POST, "/api/v1/bookings", 404);
        expect("client", HttpMethod.GET, "/api/v1/customers", 403);
        expect("client", HttpMethod.GET, "/api/v1/tickets/verify/x", 403);
        expect("admin", HttpMethod.GET, "/internal/events/1", 403);
    }

    @Test
    void readsKeycloakRoles() {
        var jwt = new Jwt("t", Instant.now(), Instant.now().plusSeconds(60),
            Map.of("alg", "none"), Map.of("realm_access", Map.of("roles", List.of("admin"))));

        assertEquals("ROLE_admin", SecurityConfig.realmRoles(jwt).iterator().next().getAuthority());
    }
}
