package com.ticketflow.bookingservice.security;

import com.ticketflow.bookingservice.client.CustomerClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BookingAccess {

    private final CustomerClient customers;

    public BookingAccess(CustomerClient customers) {
        this.customers = customers;
    }

    // L'identité vient toujours du jeton, jamais de la requête
    public Long currentCustomerId(JwtAuthenticationToken auth) {
        var ref = customers.bySubject(auth.getToken().getSubject());
        if (ref == null || ref.id() == null) {
            throw new IllegalStateException("Créez d'abord votre profil : GET /api/v1/customers/me");
        }
        return ref.id();
    }

    // Les autres clients reçoivent 404 pour ne pas révéler l'existence de la donnée
    public void check(Long ownerId, JwtAuthenticationToken auth) {
        boolean staff = auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_admin") || a.getAuthority().equals("ROLE_support"));
        if (staff) return;
        var ref = customers.bySubject(auth.getToken().getSubject());
        if (ref == null || !ownerId.equals(ref.id())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
