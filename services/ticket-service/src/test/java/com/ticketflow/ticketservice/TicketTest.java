package com.ticketflow.ticketservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.ticketservice.controller.TicketController;
import com.ticketflow.ticketservice.domain.Ticket;
import com.ticketflow.ticketservice.listener.TicketEventListener;
import com.ticketflow.ticketservice.repo.TicketRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TicketTest {

    private final TicketRepository repo = mock(TicketRepository.class);
    private final Map<String, Object> confirmed =
        Map.of("bookingId", 1, "customerId", 2, "eventId", 3, "quantity", 2, "tierId", 4);

    @Test
    void issuesOneTicketPerSeat() {
        new TicketEventListener(repo).onConfirmed(confirmed);

        verify(repo, times(2)).save(any(Ticket.class));
    }

    @Test
    void ignoresDuplicateMessage() {
        when(repo.findByBookingId(1L)).thenReturn(List.of(new Ticket(1L, 2L, 3L, 4L)));

        new TicketEventListener(repo).onConfirmed(confirmed);

        verify(repo, never()).save(any(Ticket.class));
    }

    @Test
    void verifiesByCodeOnly() {
        var ticket = new Ticket(1L, 2L, 3L, 4L);
        when(repo.findByCode(ticket.getCode())).thenReturn(Optional.of(ticket));
        var controller = new TicketController(repo, mock(com.ticketflow.ticketservice.client.BookingClient.class));

        assertEquals("VALID", controller.verify(ticket.getCode()).status());
        assertThrows(ResponseStatusException.class, () -> controller.verify("inconnu"));
    }
}
