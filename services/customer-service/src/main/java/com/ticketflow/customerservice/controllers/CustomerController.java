package com.ticketflow.customerservice.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.dto.CustomerResponse;
import com.ticketflow.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('admin', 'support')")
    ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse created = CustomerResponse.from(service.create(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/me")
    CustomerResponse me(@AuthenticationPrincipal Jwt jwt) {
        return CustomerResponse.from(service.forAccount(
            jwt.getSubject(),
            jwt.getClaimAsString("email"),
            Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")),
            jwt.getClaimAsString("given_name"),
            jwt.getClaimAsString("family_name")
        ));
    }

    public record Preferences(boolean notificationsEnabled) {}

    @GetMapping("/me/preferences")
    Preferences preferences(@AuthenticationPrincipal Jwt jwt) {
        return new Preferences(service.wantsNotifications(me(jwt).id()));
    }

    @PutMapping("/me/preferences")
    Preferences updatePreferences(@AuthenticationPrincipal Jwt jwt, @RequestBody Preferences request) {
        return new Preferences(service.setNotifications(me(jwt).id(), request.notificationsEnabled()));
    }

    // Le propriétaire ou le personnel ; pour les autres, le profil "n'existe pas"
    private void checkAccess(Long id, JwtAuthenticationToken auth) {
        boolean staff = auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_admin") || a.getAuthority().equals("ROLE_support"));
        if (!staff && !id.equals(service.idForAccount(auth.getToken().getSubject()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable Long id, JwtAuthenticationToken auth) {
        checkAccess(id, auth);
        return CustomerResponse.from(service.get(id));
    }

    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('admin', 'support')")
    List<CustomerResponse> list() {
        return service.list().stream().map(CustomerResponse::from).toList();
    }

    @PutMapping("/{id}")
    CustomerResponse update(
        @PathVariable Long id,
        @Valid @RequestBody CustomerRequest request,
        JwtAuthenticationToken auth
    ) {
        checkAccess(id, auth);
        return CustomerResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('admin')")
    ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
