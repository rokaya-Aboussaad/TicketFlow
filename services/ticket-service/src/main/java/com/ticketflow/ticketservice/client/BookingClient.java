package com.ticketflow.ticketservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "booking-service")
public interface BookingClient {
    // Répond 404 si l'utilisateur n'a pas le droit de voir la réservation
    @GetMapping("/api/v1/bookings/{id}")
    Object get(@PathVariable("id") Long id);
}
