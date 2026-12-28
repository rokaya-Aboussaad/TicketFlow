package com.ticketflow.bookingservice.controller;

import com.ticketflow.bookingservice.security.BookingAccess;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.ticketflow.bookingservice.domain.Booking;
import com.ticketflow.bookingservice.dto.CreateBookingRequest;
import com.ticketflow.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class BookingController {

    private final BookingService s;

    private final BookingAccess access;

    public BookingController(BookingService s, BookingAccess access) {
        this.s = s;
        this.access = access;
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking create(
        @Valid @RequestBody CreateBookingRequest r,
        @RequestHeader("Idempotency-Key") String key,
        JwtAuthenticationToken auth
    ) {
        var own = new CreateBookingRequest(access.currentCustomerId(auth), r.eventId(), r.quantity(), r.tierId());
        return s.create(own, key);
    }

    @PostMapping("/bookings/{id}/cancel")
    public Booking cancel(@PathVariable Long id, JwtAuthenticationToken auth) {
        access.check(s.get(id).getCustomerId(), auth);
        return s.cancel(id);
    }

    @GetMapping("/me/bookings")
    public List<Booking> mine(JwtAuthenticationToken auth) {
        return s.byCustomer(access.currentCustomerId(auth));
    }

    @GetMapping("/bookings/{id}")
    public Booking get(@PathVariable Long id, JwtAuthenticationToken auth) {
        Booking booking = s.get(id);
        access.check(booking.getCustomerId(), auth);
        return booking;
    }

    @GetMapping("/bookings/customer/{customerId}")
    public List<Booking> customer(@PathVariable Long customerId, JwtAuthenticationToken auth) {
        access.check(customerId, auth);
        return s.byCustomer(customerId);
    }
}
