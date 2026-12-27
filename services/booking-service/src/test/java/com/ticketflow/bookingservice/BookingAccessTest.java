package com.ticketflow.bookingservice;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ticketflow.bookingservice.client.CustomerClient;
import com.ticketflow.bookingservice.security.BookingAccess;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

class BookingAccessTest {

    private final CustomerClient customers = mock(CustomerClient.class);
    private final BookingAccess access = new BookingAccess(customers);

    private JwtAuthenticationToken user(String role) {
        var jwt = new Jwt("t", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "none"), Map.of("sub", "abc"));
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void onlyOwnerOrStaff() {
        when(customers.bySubject("abc")).thenReturn(new CustomerClient.CustomerRef(1L));

        assertDoesNotThrow(() -> access.check(1L, user("client")));
        assertThrows(ResponseStatusException.class, () -> access.check(2L, user("client")));
        assertDoesNotThrow(() -> access.check(2L, user("support")));
    }
}
