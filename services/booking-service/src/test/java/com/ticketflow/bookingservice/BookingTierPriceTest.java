package com.ticketflow.bookingservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ticketflow.bookingservice.client.CustomerClient;
import com.ticketflow.bookingservice.client.EventClient;
import com.ticketflow.bookingservice.domain.Booking;
import com.ticketflow.bookingservice.dto.CreateBookingRequest;
import com.ticketflow.bookingservice.repo.BookingRepository;
import com.ticketflow.bookingservice.service.BookingService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookingTierPriceTest {

    private final BookingRepository repo = mock(BookingRepository.class);
    private final EventClient events = mock(EventClient.class);
    private final BookingService service = new BookingService(repo, events, mock(CustomerClient.class),
        mock(org.springframework.transaction.PlatformTransactionManager.class));

    private void eventWithVipTier() {
        var vip = new EventClient.TierView(7L, "VIP", new BigDecimal("300"));
        when(events.getEvent(1L)).thenReturn(new EventClient.EventView(
            1L, "Concert", null, "Salle", null, null, 10, 10, new BigDecimal("100"), "PUBLISHED", List.of(vip)));
    }

    @Test
    void usesTierPrice() {
        eventWithVipTier();
        when(repo.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        Booking booking = service.create(new CreateBookingRequest(1L, 1L, 2, 7L), "key-1");

        assertEquals(new BigDecimal("600"), booking.getTotalPrice());
    }

    @Test
    void requiresTierWhenEventHasTiers() {
        eventWithVipTier();

        assertThrows(IllegalArgumentException.class,
            () -> service.create(new CreateBookingRequest(1L, 1L, 1, null), "key-2"));
    }
}
