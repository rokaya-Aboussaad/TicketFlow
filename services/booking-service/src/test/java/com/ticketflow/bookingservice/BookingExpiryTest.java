package com.ticketflow.bookingservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.bookingservice.client.CustomerClient;
import com.ticketflow.bookingservice.client.EventClient;
import com.ticketflow.bookingservice.domain.Booking;
import com.ticketflow.bookingservice.repo.BookingRepository;
import com.ticketflow.bookingservice.service.BookingService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

class BookingExpiryTest {

    private final BookingRepository repo = mock(BookingRepository.class);
    private final EventClient events = mock(EventClient.class);
    private final BookingService service = new BookingService(
        repo, events, mock(CustomerClient.class), mock(PlatformTransactionManager.class));

    private void pending(long eventId) {
        var booking = new Booking(1L, eventId, null, 2, BigDecimal.TEN, "k" + eventId, Instant.now());
        when(repo.findByStatusAndExpiresAtBefore(eq("PENDING_PAYMENT"), any())).thenReturn(List.of(booking));
    }

    @Test
    void doesNotReleaseWhenAlreadyClosed() {
        pending(5L);
        when(repo.closePending(any(), eq("EXPIRED"))).thenReturn(0);

        service.expirePending();

        verify(events, never()).release(any(), any(Integer.class), any());
    }

    @Test
    void oneFailureDoesNotStopTheOthers() {
        var first = new Booking(1L, 5L, null, 2, BigDecimal.TEN, "a", Instant.now());
        var second = new Booking(1L, 6L, null, 1, BigDecimal.TEN, "b", Instant.now());
        when(repo.findByStatusAndExpiresAtBefore(eq("PENDING_PAYMENT"), any())).thenReturn(List.of(first, second));
        when(repo.closePending(any(), eq("EXPIRED"))).thenReturn(1);
        doThrow(new RuntimeException("indisponible")).when(events).release(5L, 2, null);

        service.expirePending();

        verify(events).release(6L, 1, null);
    }
}
