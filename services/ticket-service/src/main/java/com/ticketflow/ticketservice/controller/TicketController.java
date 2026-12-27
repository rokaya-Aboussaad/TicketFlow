package com.ticketflow.ticketservice.controller;

import com.ticketflow.ticketservice.domain.Ticket;
import com.ticketflow.ticketservice.repo.TicketRepository;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketRepository r;

    private final com.ticketflow.ticketservice.client.BookingClient bookings;

    public TicketController(TicketRepository r, com.ticketflow.ticketservice.client.BookingClient bookings) {
        this.r = r;
        this.bookings = bookings;
    }

    @GetMapping("/booking/{id}")
    public List<Ticket> byBooking(@PathVariable Long id) {
        bookings.get(id);
        return r.findByBookingId(id);
    }

    // Contrôle d'un billet : aucune donnée personnelle dans la réponse
    public record TicketCheck(String status, Long eventId, Long tierId) {}

    @GetMapping("/verify/{code}")
    public TicketCheck verify(@PathVariable String code) {
        return r
            .findByCode(code)
            .map(t -> new TicketCheck(t.getStatus(), t.getEventId(), t.getTierId()))
            .orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND
                )
            );
    }

    @GetMapping("/{id}")
    public Ticket get(@PathVariable Long id) {
        Ticket ticket = r
            .findById(id)
            .orElseThrow(() ->
                new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND
                )
            );
        bookings.get(ticket.getBookingId());
        return ticket;
    }
}
